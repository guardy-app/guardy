from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session
from datetime import datetime
from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import Forbidden, NotFound, ResourceExists
from db.models.user import User

from .types import UserCreate, UserResponse

router = get_api_router()


@router.get("/", response_model=UserResponse)
async def get_user(
        auth_user: User = Depends(get_current_user),
        db_session: Session = Depends(get_db),
) -> UserResponse:
    """Get a specific User"""
    user = User.get_by_id(id=auth_user.id, session=db_session)
    if not user:
        raise NotFound()
    if user.id != auth_user.id:
        raise Forbidden()
    return UserResponse.from_orm(user)


@router.post("/", response_model=UserResponse)
async def create_user(
        user: UserCreate, db_session: Session = Depends(get_db)
) -> UserResponse:
    """Generate a new user"""
    try:
        print(f"Received user: {user}")  # TODO: remove this. Only for debugging

        db_user = User(
            email=user.email,
            password=user.password,
            first_name=user.first_name,
            last_name=user.last_name,
            born_date=user.born_date
        )
        db_session.add(db_user)

        db_session.commit()
        return UserResponse.from_orm(db_user)
    except IntegrityError:
        raise ResourceExists()
