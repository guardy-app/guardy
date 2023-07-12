import uuid

from api.auth import get_current_user
from api.exceptions import Forbidden, NotFound, ResourceExists
from api.router import get_api_router
from db import get_db
from db.models.user import User
from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from .types import UserCreate, UserResponse

router = get_api_router()


@router.get("/{user_id}", response_model=UserResponse)
async def get_user(
    user_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> UserResponse:
    """Get a specific User"""
    user = User.get_by_id(id=user_id, session=db_session)
    if not user:
        raise NotFound()
    print(user.id, auth_user.id)
    if user.id != auth_user.id:
        raise Forbidden()
    return UserResponse.from_db(user=user)


@router.post("/", response_model=UserResponse)
async def create_user(
    user: UserCreate, db_session: Session = Depends(get_db)
) -> UserResponse:
    """Generate a new user"""
    try:
        db_user = User(
            email=user.email,
            password=user.password,
        )
        db_session.add(db_user)
        db_session.commit()
        return UserResponse.from_db(user=db_user)
    except IntegrityError:
        raise ResourceExists()
