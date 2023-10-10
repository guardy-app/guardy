import uuid
from typing import List

from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import NotFound, ResourceExists
from db.models.alarm import Alarm
from db.models.position import Position
from db.models.user import User
from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from .types import PositionPost

router = get_api_router()


@router.post("/", response_model=List[PositionPost])
async def create_position(
        requests: List[PositionPost],
        auth_user: User = Depends(get_current_user),
        db_session: Session = Depends(get_db),
) -> List[PositionPost]:
    """Generate a new routine"""
    positions = []
    for request in requests:
        try:
            alarm = Alarm.get_by_id(id=request.alarm_id, session=db_session)
            if not alarm:
                raise NotFound(message=f"Alarm with id {request.alarm_id} not found")

            if alarm.routine.user_id != auth_user.id:
                raise NotFound(message=f"Alarm with id {request.alarm_id} not found")

            position = Position(
                alarm_id=request.alarm_id,
                timestamp=request.timestamp,
                latitude=request.latitude,
                longitude=request.longitude,
            )
            db_session.add(position)
            positions.append(position)

        except IntegrityError:
            db_session.rollback()
            raise ResourceExists()

    db_session.commit()
    return [PositionPost.from_orm(pos) for pos in positions]


@router.get("/{alarm_id}", response_model=List[PositionPost])
def get_positions(
        alarm_id: uuid.UUID,
        auth_user: User = Depends(get_current_user),
        db_session: Session = Depends(get_db),
) -> List[PositionPost]:
    """Get positions for an alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=db_session)
    if not alarm:
        raise NotFound(message=f"Alarm with id {alarm_id} not found")

    if alarm.routine.user_id != auth_user.id and not alarm.routine.is_friend_associated(auth_user.id, session=db_session):
        raise NotFound(message=f"Alarm with id {alarm_id} not found")

    return [PositionPost.from_orm(pos) for pos in alarm.positions]
