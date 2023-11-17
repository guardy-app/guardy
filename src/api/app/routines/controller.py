import uuid
from typing import List

from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import (Forbidden, InternalServerError, NotFound,
                               ResourceExists)
from db.models.alarm_sensible_data import AlarmSensibleData
from db.models.friendship import Friendship
from db.models.routine import Routine
from db.models.routine_friends_association import RoutineFriendsAssociation
from db.models.user import User
from db.models.user_live_data import UserLiveData
from db.models.viewed_alarm import ViewedAlarm

from .types import RoutineCreate, RoutinePatch, RoutineResponse

router = get_api_router()


@router.post("/", response_model=RoutineResponse)
async def create_routine(
    request: RoutineCreate,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> RoutineResponse:
    """Generate a new routine"""
    try:
        routine_id = uuid.uuid4()
        routine = Routine(
            id=routine_id,
            user_id=auth_user.id,
            name=request.name,
            is_time_based=request.is_time_based,
            is_location_based=request.is_location_based,
            share_location_history=request.share_location_history,
            is_favourite=request.is_favourite,
            share_events=request.share_events if request.share_events else False,
        )
        db_session.add(routine)

        for friend_id in request.friends_ids:
            friendship = Friendship.get_by_user_id_and_friend_id(
                user_id=auth_user.id, friend_id=friend_id, session=db_session
            )
            if not friendship:
                raise NotFound(message=f"Friendship with id {friend_id} not found")

            routine_friend_association = RoutineFriendsAssociation(
                routine_id=routine_id,
                friend_id=friend_id,
            )
            db_session.add(routine_friend_association)
        db_session.commit()
        return RoutineResponse.from_db(routine=routine, session=db_session)
    except IntegrityError:
        db_session.rollback()
        raise ResourceExists()


@router.patch("/{routine_id}", response_model=RoutineResponse)
async def update_routine(
    routine_id: uuid.UUID,
    routine_update: RoutinePatch,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> RoutineResponse:
    """Update an existing routine"""
    db_routine = Routine.get_by_id(id=routine_id, session=db_session)
    if not db_routine:
        raise NotFound()
    if db_routine.user.id != auth_user.id:
        raise Forbidden()

    try:
        if routine_update.name is not None:
            db_routine.name = routine_update.name
        if routine_update.is_time_based is not None:
            db_routine.is_time_based = routine_update.is_time_based
        if routine_update.is_location_based is not None:
            db_routine.is_location_based = routine_update.is_location_based
        if routine_update.is_favourite is not None:
            db_routine.is_favourite = routine_update.is_favourite

        db_session.commit()
        return RoutineResponse.from_db(db_routine, session=db_session)
    except Exception:
        db_session.rollback()
        raise InternalServerError()


@router.get("/", response_model=List[RoutineResponse])
async def get_routines(
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> List[RoutineResponse]:
    """Get a specific routine"""
    routines = Routine.list_by_user_id(id=auth_user.id, session=db_session)
    return [
        RoutineResponse.from_db(routine, session=db_session) for routine in routines
    ]


@router.get("/{routine_id}", response_model=RoutineResponse)
async def get_routine(
    routine_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> RoutineResponse:
    """Get a specific routine"""
    routine = Routine.get_by_user_and_routine_id(
        routine_id=routine_id, user_id=auth_user.id, session=db_session
    )
    if not routine:
        raise NotFound()
    return RoutineResponse.from_db(routine=routine, session=db_session)


@router.delete("/{routine_id}", response_model=None)
async def delete_routine(
    routine_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> None:
    """Delete a specific routine"""
    routine = Routine.get_by_user_and_routine_id(
        routine_id=routine_id, user_id=auth_user.id, session=db_session
    )
    if not routine:
        raise NotFound()

    try:
        RoutineFriendsAssociation.delete_by_routine_id(
            routine_id=routine_id, session=db_session
        )
        for alarm in routine.alarms:
            db_session.query(AlarmSensibleData).filter(
                AlarmSensibleData.alarm_id == alarm.id
            ).delete()
            db_session.query(UserLiveData).filter(
                UserLiveData.alarm_id == alarm.id
            ).delete()
            db_session.query(ViewedAlarm).filter(
                ViewedAlarm.alarm_id == alarm.id
            ).delete()
            db_session.delete(alarm)

        db_session.delete(routine)
        db_session.commit()
    except Exception:
        db_session.rollback()
        raise InternalServerError()


@router.put("/{routine_id}/{friend_id}", response_model=RoutineResponse)
async def create_friend_routine_association(
    routine_id: uuid.UUID,
    friend_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> RoutineResponse:
    """Create a new contact-routine association"""
    routine = Routine.get_by_user_and_routine_id(
        routine_id=routine_id, user_id=auth_user.id, session=db_session
    )
    if not routine:
        raise NotFound()

    friendship = Friendship.get_by_user_id_and_friend_id(
        user_id=auth_user.id, friend_id=friend_id, session=db_session
    )
    if not friendship:
        raise NotFound()

    association = RoutineFriendsAssociation.get_by_friend_and_routine_id(
        friend_id=friend_id, routine_id=routine_id, session=db_session
    )
    if association:
        raise ResourceExists()

    new_association = RoutineFriendsAssociation(
        routine_id=routine.id,
        friend_id=friend_id,
    )

    try:
        db_session.add(new_association)
        db_session.commit()
        return RoutineResponse.from_db(routine, session=db_session)
    except Exception:
        db_session.rollback()
        raise InternalServerError()


@router.delete("/{routine_id}/{friend_id}", response_model=bool)
async def delete_routine_friend_association(
    routine_id: uuid.UUID,
    friend_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> None:
    """Delete a specific routine friend association"""
    routine_friend_assoc = RoutineFriendsAssociation.get_by_friend_and_routine_id(
        friend_id=friend_id, routine_id=routine_id, session=db_session
    )
    if not routine_friend_assoc:
        raise NotFound()

    if routine_friend_assoc.routine.user_id != auth_user.id:
        raise NotFound()

    try:
        db_session.delete(routine_friend_assoc)
        db_session.commit()
    except Exception:
        db_session.rollback()
        raise InternalServerError()
