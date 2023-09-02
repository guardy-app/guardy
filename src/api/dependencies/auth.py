"""Authentication module."""
import traceback

from fastapi import Depends
from fastapi.security import OAuth2PasswordBearer
from jose import JWTError, jwt
from sqlalchemy.orm import Session

from api.config import settings
from api.dependencies.db import get_db
from common.exceptions import Unauthorized
from db.models.user import User

oauth2_scheme = OAuth2PasswordBearer(tokenUrl="token", auto_error=False)


def get_current_user(
    token: str = Depends(oauth2_scheme), session: Session = Depends(get_db)
):
    try:
        if not token:
            raise Unauthorized()
        payload = jwt.decode(
            token, settings.SSL_SECRET_KEY, algorithms=[settings.SSL_ALGORITHM]
        )
        username: str = payload.get("sub")
        if username is None:
            raise Unauthorized()
    except JWTError:
        print("JWTError")
        print(traceback.format_exc())
        raise Unauthorized()

    user = User.get_by_email(username, session)

    if user is None:
        raise Unauthorized()
    return user
