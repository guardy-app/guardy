import uuid
from typing import List

from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from api.config import settings
from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.aws import AWS
from common.exceptions import (Forbidden, InvalidRequest, NotFound,
                               ResourceExists)
from db.models.alarm import Alarm, AlarmStatus
from db.models.routine import Routine
from db.models.user import User

from .types import AlarmCreate, AlarmResponse, IncomingAlarm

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
    alarms = Alarm.list_all_active_for_target_user(user_id=auth_user.id, session=db_session)
    return [IncomingAlarm.from_db(alarm=alarm) for alarm in alarms]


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


@router.delete("/{alarm_id}", response_model=AlarmResponse)
async def delete_alarm(
        alarm_id: uuid.UUID, session: Session = Depends(get_db)
) -> AlarmResponse:
    """Generate a new alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=session)
    if not alarm:
        raise InvalidRequest()

    alarm.cancel(session=session)

    return AlarmResponse.from_db(alarm=alarm)


@router.put("/{alarm_id}", response_model=AlarmResponse)
async def trigger_alarm(
        alarm_id: uuid.UUID, session: Session = Depends(get_db), aws: AWS = Depends(AWS)
) -> AlarmResponse:
    """Triggers an alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=session)
    if not alarm:
        raise InvalidRequest()

    if alarm.status != AlarmStatus.ACTIVE:
        raise InvalidRequest("Alarm is not active")

    print("Triggering alarm")
    alarm.trigger(
        session=session, ses_client=aws.ses(), sender_email=settings.sender_email
    )

    return AlarmResponse.from_db(alarm=alarm)
