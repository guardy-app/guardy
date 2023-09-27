import datetime
import uuid
from typing import List

from fastapi import Depends
from pydantic import BaseModel
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import NotFound, ResourceExists
from db.models.alarm import Alarm
from db.models.position import Position as DbPosition
from db.models.user import User

router = get_api_router()


class Position(BaseModel):
    """Position create model"""

    id: uuid.UUID
    latitude: str
    longitude: str
    timestamp: datetime.datetime
    alarm_id: uuid.UUID

    class Config:
        orm_mode = True


@router.post("/", response_model=List[Position])
async def create_position(
    request: Position,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> List[Position]:
    """Generate a new routine"""
    try:
        alarm = Alarm.get_by_id(id=request.alarm_id, session=db_session)
        if not alarm:
            raise NotFound(message=f"Alarm with id {request.alarm_id} not found")

        if alarm.routine.user_id != auth_user.id:
            raise NotFound(message=f"Alarm with id {request.alarm_id} not found")

        position = DbPosition(
            id=request.id,
            alarm_id=request.alarm_id,
            timestamp=request.timestamp,
            latitude=request.latitude,
            longitude=request.longitude,
        )
        db_session.add(position)

        db_session.commit()
        return [Position.from_orm(pos) for pos in alarm.positions]
    except IntegrityError:
        db_session.rollback()
        raise ResourceExists()


@router.get("/{alarm_id}", response_model=List[Position])
def get_positions(
    alarm_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> List[Position]:
    """Get positions for an alarm"""
    alarm = Alarm.get_by_id(id=alarm_id, session=db_session)
    if not alarm:
        raise NotFound(message=f"Alarm with id {alarm_id} not found")

    if alarm.routine.user_id != auth_user.id:
        raise NotFound(message=f"Alarm with id {alarm_id} not found")

    return [Position.from_orm(pos) for pos in alarm.positions]
