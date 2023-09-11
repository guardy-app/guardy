from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import (ResourceExists)
from db.models.user import User
from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from common import firebase_utils
from .types import TokenCreate, FirebaseTokenUpdateResponse

router = get_api_router()


@router.put("/", response_model=FirebaseTokenUpdateResponse)
async def post_token(
        request: TokenCreate,
        auth_user: User = Depends(get_current_user),
        db_session: Session = Depends(get_db),
) -> FirebaseTokenUpdateResponse:
    try:

        auth_user.firebase_token = request.token
        db_session.add(auth_user)
        db_session.commit()

        response = firebase_utils.send_notification(
            token=auth_user.firebase_token,
            title="Guardy",
            body="Welcome to Guardy!",
            data={"type": "welcome", "go_to": "friends"}, # probando nomas

        )

        print('Sent message, response:', response)

        return FirebaseTokenUpdateResponse(message="Token updated")
    except IntegrityError:
        db_session.rollback()
        raise ResourceExists()
