import uuid
from typing import List

from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import NotFound, ResourceExists
from db.models.alarm import Alarm, AlarmStatus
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
    """Persist positions"""
    return persist_positions(auth_user, db_session, requests)


@router.post("/out-of-bounds", response_model=List[PositionPost])
def post_positions_out_of_bounds(
        requests: List[PositionPost],
        auth_user: User = Depends(get_current_user),
        db_session: Session = Depends(get_db),
) -> List[PositionPost]:
    """Persist positions and trigger alarm"""
    position_response = persist_positions(auth_user, db_session, requests)

    alarm = Alarm.get_by_id(id=requests[0].alarm_id, session=db_session)
    alarm.trigger(session=db_session, ses_client=None, trigger_type=AlarmStatus.LOCATION_TRIGGERED)

    return position_response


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

    if alarm.routine.user_id != auth_user.id and not alarm.routine.is_friend_associated(auth_user.id,
                                                                                        session=db_session):
        raise NotFound(message=f"Alarm with id {alarm_id} not found")

    return [PositionPost.from_orm(pos) for pos in alarm.positions]


def persist_positions(auth_user, db_session, requests):
    positions = []
    for request in requests:
        try:
            alarm = Alarm.get_by_id(id=request.alarm_id, session=db_session)
            if not alarm:
                raise NotFound(message=f"Alarm with id {request.alarm_id} not found")

            if alarm.routine.user_id != auth_user.id:
                raise NotFound(message=f"Alarm with id {request.alarm_id} not found")

            # Check for an existing position with the same timestamp and alarm_id
            # TODO: probably not best solution, does not matter, will encrpyt
            existing_position = db_session.query(Position).filter(
                Position.timestamp == request.timestamp,
                Position.alarm_id == request.alarm_id
            ).first()

            if existing_position is None:
                # No existing position with the same timestamp and alarm_id, so add a new position
                position = Position(
                    alarm_id=request.alarm_id,
                    timestamp=request.timestamp,
                    latitude=request.latitude,
                    longitude=request.longitude,
                    battery_percentage=request.battery_percentage,
                    event_type=request.event_type,
                    event_sub_type=request.event_sub_type,
                    event_data=request.event_data,

                )
                db_session.add(position)
                positions.append(position)
            else:
                # An existing position was found, so skip this record
                print(
                    f"Skipping position with timestamp {request.timestamp} for alarm_id {request.alarm_id} as it already exists.")


        except IntegrityError:
            db_session.rollback()
            raise ResourceExists()
    db_session.commit()
    return [PositionPost.from_orm(pos) for pos in positions]
