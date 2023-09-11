"""Login controller."""
from datetime import datetime, timedelta
from typing import Optional

from fastapi import Depends
from fastapi.security import OAuth2PasswordRequestForm
from jose import jwt
from sqlalchemy.orm import Session
from typing_extensions import Annotated

from api.app.login.types import Token, FCMToken
from api.config import settings
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import Unauthorized
from db.models.user import User

router = get_api_router()


@router.post("/", response_model=Token)
async def login_for_access_token(
    form_data: Annotated[OAuth2PasswordRequestForm, Depends()],
    fcm_data: FCMToken = None,
    session: Session = Depends(get_db),
) -> Token:
    user = User.get_by_email(email=form_data.username, session=session)
    if not user:
        raise Unauthorized()
    if user.password != form_data.password:
        raise Unauthorized()

    if fcm_data:
        user.fcm_token = fcm_data.fcm_token
        session.commit()
    access_token_expires = timedelta(minutes=settings.ACCESS_TOKEN_EXPIRE_MINUTES)
    access_token = create_access_token(
        data={"sub": user.email}, expires_delta=access_token_expires
    )
    return Token(
        access_token=access_token,
        email=user.email,
        id=user.id,
        first_name=user.first_name,
        last_name=user.last_name,
        born_date=user.born_date,
        fcm_token=fcm_data.fcm_token
    )


def create_access_token(data: dict, expires_delta: Optional[timedelta] = None) -> str:
    to_encode = data.copy()
    if expires_delta:
        expire = datetime.utcnow() + expires_delta
    else:
        expire = datetime.utcnow() + timedelta(minutes=15)
    to_encode.update({"exp": expire})
    encoded_jwt = jwt.encode(
        to_encode, settings.SSL_SECRET_KEY, algorithm=settings.SSL_ALGORITHM
    )
    return encoded_jwt
