import uuid
from typing import List

from api.auth import get_current_user
from api.exceptions import Forbidden, NotFound, ResourceExists
from api.router import get_api_router
from db.models.contact import Contact
from db.models.routine import Routine
from db.models.user import User
from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from .. import get_db
from .types import RoutineCreate, RoutineResponse

router = get_api_router()


@router.get("/{routine_id}", response_model=RoutineResponse)
async def get_routine(
    routine_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> RoutineResponse:
    """Get a specific routine"""
    routine = Routine.get_by_id(id=routine_id, session=db_session)
    if not routine:
        raise NotFound()
    if routine.user.id != auth_user.id:
        raise Forbidden()
    return RoutineResponse.from_db(routine=routine)


@router.get("/", response_model=List[RoutineResponse])
async def get_routines(
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> List[RoutineResponse]:
    """Get a specific routine"""
    routines = Routine.get_by_user_id(id=auth_user.id, session=db_session)
    if not routines:
        return []
    return [RoutineResponse.from_db(routine=routine) for routine in routines]


@router.post("/", response_model=RoutineResponse)
async def create_routine(
    routine: RoutineCreate,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> RoutineResponse:
    """Generate a new routine"""
    try:
        db_routine = Routine(
            user_id=auth_user.id,
            name=routine.name,
            trigger_type=routine.trigger_type.db_type,
            information=routine.information,
            alarm_minutes=routine.alarm_minutes,
        )
        db_session.add(db_routine)
        db_session.commit()
        # Add rollback logic here
        for contact in routine.contacts:
            db_contact = Contact(
                email=contact,
                routine_id=db_routine.id,
            )
            db_session.add(db_contact)
        db_session.commit()
        return RoutineResponse.from_db(routine=db_routine)
    except IntegrityError:
        raise ResourceExists()
