import uuid

from api.auth import get_current_user
from api.exceptions import Forbidden, InvalidRequest, NotFound, ResourceExists
from api.router import get_api_router
<<<<<<< HEAD
from common.aws import AWS
=======
from db import get_db
>>>>>>> parent of 507740a (Merge branch 'dev' of https://github.com/guardy-app/guardy into dev)
from db.models.alarm import Alarm, AlarmStatus
from db.models.routine import Routine
from db.models.user import User
from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from .. import get_db
from ..settings import settings
from .types import AlarmCreate, AlarmResponse

router = get_api_router()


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


@router.post("/", response_model=AlarmResponse)
async def create_alarm(
    alarm: AlarmCreate, db_session: Session = Depends(get_db)
) -> AlarmResponse:
    """Generate a new alarm"""
    try:
        routine = Routine.get_by_id(id=alarm.routine_id, session=db_session)
        if not routine:
            raise InvalidRequest()
        db_alarm = Alarm(
            routine_id=alarm.routine_id,
            status=AlarmStatus.ACTIVE,
        )
        db_session.add(db_alarm)
        db_session.commit()
        return AlarmResponse.from_db(alarm=db_alarm)
    except IntegrityError:
        raise ResourceExists()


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
<<<<<<< HEAD


@router.post("/{alarm_id}", response_model=AlarmResponse)
async def trigger_alarm(
    alarm_id: uuid.UUID, session: Session = Depends(get_db), aws: AWS = Depends(AWS)
) -> AlarmResponse:
    """Triggers an alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=session)
    if not alarm:
        raise InvalidRequest()

    if alarm.should_trigger():
        alarm.trigger(
            session=session, ses_client=aws.ses(), sender_email=settings.sendder_email
        )

    return AlarmResponse.from_db(alarm=alarm)
=======
>>>>>>> parent of 507740a (Merge branch 'dev' of https://github.com/guardy-app/guardy into dev)
