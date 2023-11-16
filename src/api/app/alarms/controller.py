import uuid
from datetime import datetime
from typing import List

from fastapi import Depends, Query, status
from fastapi.responses import Response

from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.aws import AWS
from common.exceptions import (Forbidden, InvalidRequest, NotFound,
                               ResourceExists)
from db.models.alarm import Alarm, AlarmStatus
from db.models.alarm_sensible_data import AlarmSensibleData
from db.models.routine import Routine
from db.models.user import User
from db.models.user_live_data import UserLiveData
from db.models.viewed_alarm import ViewedAlarm

from .types import (AlarmCreate, AlarmResponse, AlarmSensibleDataPost,
                    EncryptedUserLiveDataPost, IncomingAlarm,
                    UserLiveDataRequest, ViewedAlarmsResponse)

router = get_api_router()


@router.post("/", response_model=AlarmResponse)
async def create_alarm(
    alarm: AlarmCreate, db_session: Session = Depends(get_db)
) -> AlarmResponse:
    """Generate a new alarm"""
    try:
        routine = Routine.get_by_id(id=alarm.routine_id, session=db_session)
        if not routine:
            raise InvalidRequest()

        created_alarm = Alarm.get_active_for_user_and_routine(
            user_id=routine.user.id, routine_id=routine.id, session=db_session
        )
        if created_alarm:
            raise ResourceExists("Alarm already active")

        db_alarm = Alarm(
            routine_id=alarm.routine_id,
            status=AlarmStatus.ACTIVE,
            minutes_until_activation=alarm.minutes_until_activation,
        )
        db_session.add(db_alarm)
        db_session.commit()
        return AlarmResponse.from_db(alarm=db_alarm)
    except IntegrityError:
        raise ResourceExists()


@router.get("/", response_model=List[AlarmResponse])
async def get_alarms(
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> List[AlarmResponse]:
    """Get a specific alarm"""
    alarms = Alarm.list_all_active_for_user(user_id=auth_user.id, session=db_session)
    return [AlarmResponse.from_db(alarm=alarm) for alarm in alarms]


@router.get("/incoming", response_model=List[IncomingAlarm])
async def get_incoming_alarms(
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> List[IncomingAlarm]:
    """Get a specific alarm"""
    alarms = Alarm.list_all_triggered_for_target_user(
        user_id=auth_user.id, session=db_session
    )
    result = []
    for alarm in alarms:
        # TODO: esto SEGURO se puede optimizar y hacer en una sola query, capaz incluso sumado a
        #  list_all_triggered_for_target_user. Pero medio que no importa porque alarms siempre va a ser una lista
        #  pequeña
        sensible_data = AlarmSensibleData.get_by_alarm_and_target_user(
            alarm_id=alarm.id, target_user=auth_user.id, session=db_session
        )
        if not sensible_data:
            continue
        result.append(
            IncomingAlarm.from_db(alarm=alarm, alarm_sensible_data=sensible_data)
        )

    return result


@router.get("/{alarm_id}", response_model=AlarmResponse)
async def get_alarm(
    alarm_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> AlarmResponse:
    """Get a specific alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=db_session)
    if not alarm:
        raise NotFound()
    if alarm.routine.user.id != auth_user.id:
        raise Forbidden()
    return AlarmResponse.from_db(alarm=alarm)


@router.post("/sensible-data", response_model=AlarmResponse)
async def add_sensible_data(
    sensible_data: AlarmSensibleDataPost,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> AlarmResponse:
    """Add sensible data to an alarm"""
    alarm = Alarm.get_by_id(id=sensible_data.alarm_id, session=db_session)
    if not alarm:
        print("ERROR Alarm not found")
        raise NotFound()
    if alarm.routine.user.id != auth_user.id:
        print("ERROR alarm.routine.user.id != auth_user.id")
        raise Forbidden()
    if alarm.status != AlarmStatus.ACTIVE:
        print("ERROR alarm.status != AlarmStatus.ACTIVE")
        raise InvalidRequest("Alarm is not active")

    alarm_sensible_data = AlarmSensibleData(
        alarm_id=alarm.id,
        friend_id=sensible_data.friend_id,
        encrypted_data=sensible_data.encrypted_data,
        encrypted_secret_key=sensible_data.encrypted_secret_key,
        encrypted_iv=sensible_data.encrypted_iv,
    )

    print("Adding sensible data")

    db_session.add(alarm_sensible_data)
    db_session.commit()

    print("Sensible data added")
    return AlarmResponse.from_db(alarm=alarm)


@router.post("/user-live-data", response_model=AlarmResponse)
async def add_user_live_data(
    encrypted_user_live_data: EncryptedUserLiveDataPost,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> AlarmResponse:
    """Add userlivedata data to an alarm"""
    alarm = Alarm.get_by_id(id=encrypted_user_live_data.alarm_id, session=db_session)
    if not alarm:
        print("ERROR Alarm not found")
        raise NotFound()
    if alarm.routine.user.id != auth_user.id:
        print("ERROR alarm.routine.user.id != auth_user.id")
        raise Forbidden()
    if not alarm.status_allows_location_updates():
        print("Alarm status is not valid for location updates")
        raise InvalidRequest("Alarm status is not valid for location updates " + alarm.status.value)

    user_live_data = UserLiveData(
        alarm_id=encrypted_user_live_data.alarm_id,
        friend_id=encrypted_user_live_data.friend_id,
        encrypted_data=encrypted_user_live_data.encrypted_data,
        encrypted_secret_key=encrypted_user_live_data.encrypted_secret_key,
        encrypted_iv=encrypted_user_live_data.encrypted_iv,
        is_in_zone=encrypted_user_live_data.is_in_zone,
    )

    print("Adding UserLiveData")

    db_session.add(user_live_data)

    if not user_live_data.is_in_zone:
        print("UserLiveData is out of bounds, triggering alarm")
        if alarm.status == AlarmStatus.ACTIVE:
            alarm.status = AlarmStatus.LOCATION_TRIGGERED_HOLD
            alarm.execution_time = datetime.utcnow()

    elif (
        user_live_data.is_in_zone
        and alarm.status == AlarmStatus.LOCATION_TRIGGERED_HOLD
    ):
        print("UserLiveData is in bounds, setting alarm to active")
        alarm.status = AlarmStatus.ACTIVE
        alarm.execution_time = None

    db_session.commit()

    print("UserLiveData added")
    return AlarmResponse.from_db(alarm=alarm)


@router.get(
    "/{alarm_id}/user-live-data", response_model=List[EncryptedUserLiveDataPost]
)
def get_user_live_data(
    alarm_id: uuid.UUID,
    last_received: datetime = Query(
        None, description="The datetime of the last received data"
    ),
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> List[EncryptedUserLiveDataPost]:
    """
    Get UserLiveData for an alarm
    """
    alarm = Alarm.get_by_id(id=alarm_id, session=db_session)
    if not alarm:
        raise NotFound(message=f"Alarm with id {alarm_id} not found")

    if (
        alarm.routine.user_id != auth_user.id
        and not alarm.routine.is_friend_associated(auth_user.id, session=db_session)
    ):
        raise NotFound(message=f"Alarm with id {alarm_id} is not associated with user")

    user_live_data_list = UserLiveData.get_instances_after_time_within_size(
        alarm_id=alarm_id, last_received=last_received, session=db_session
    )

    return [
        EncryptedUserLiveDataPost.from_orm(user_live_data)
        for user_live_data in user_live_data_list
    ]


@router.delete("/{alarm_id}", response_model=AlarmResponse)
async def delete_alarm(
    alarm_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    session: Session = Depends(get_db),
) -> AlarmResponse:
    """Change alarm status to CANCELLED"""
    alarm = Alarm.get_by_id(id=alarm_id, session=session)
    if not alarm:
        raise InvalidRequest()
    if alarm.routine.user.id != auth_user.id:
        raise Forbidden()

    alarm.cancel(session=session)

    session.query(AlarmSensibleData).filter(
        AlarmSensibleData.alarm_id == alarm_id
    ).delete()
    session.query(UserLiveData).filter(UserLiveData.alarm_id == alarm_id).delete()

    return AlarmResponse.from_db(alarm=alarm)


@router.put("/{alarm_id}", response_model=AlarmResponse)
async def trigger_alarm(
    alarm_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    session: Session = Depends(get_db),
) -> AlarmResponse:
    """Triggers an alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=session)
    if not alarm:
        raise InvalidRequest()

    if alarm.routine.user.id != auth_user.id:
        raise Forbidden()

    if alarm.status != AlarmStatus.ACTIVE:
        raise InvalidRequest("Alarm is not active")
    print("Triggering alarm")
    alarm.trigger(
        session=session,
        trigger_type=AlarmStatus.MANUALLY_TRIGGERED,
    )

    return AlarmResponse.from_db(alarm=alarm)


@router.put("/{alarm_id}/seen", response_class=Response, status_code=status.HTTP_200_OK)
async def seen_alarm(
    alarm_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    session: Session = Depends(get_db),
):
    """Triggers an alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=session)
    if not alarm:
        raise InvalidRequest()

    if auth_user.email not in [
        friend.email for friend in alarm.routine.associated_friends(session=session)
    ]:
        raise Forbidden()

    viewed_alarm = ViewedAlarm(
        alarm_id=alarm_id,
        friend_id=auth_user.id,
    )
    session.add(viewed_alarm)
    session.commit()
    return Response(status_code=status.HTTP_200_OK)


@router.get("/{alarm_id}/seen", response_model=ViewedAlarmsResponse)
async def get_seen_alarms(
    alarm_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    session: Session = Depends(get_db),
) -> ViewedAlarmsResponse:
    """Get all the users that have seen an alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=session)
    if not alarm:
        raise InvalidRequest()

    if alarm.routine.user.id != auth_user.id:
        raise Forbidden()

    viewed_alarms = ViewedAlarm.get_by_alarm_id(alarm_id=alarm_id, session=session)
    return ViewedAlarmsResponse.from_db(viewed_alarms=viewed_alarms)
