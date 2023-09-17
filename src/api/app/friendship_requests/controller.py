import uuid
from typing import List

from fastapi import Depends
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import (Forbidden, InvalidRequest, NotFound,
                               ResourceExists)
from db.models.friendship import Friendship
from db.models.friendship_request import (FriendshipRequest,
                                          FriendshipRequestStatus)
from db.models.user import User

from .types import (FriendshipRequestCreate, FriendshipRequestResponse,
                    FriendshipToAcceptRequestResponse)
from common import firebase_utils

router = get_api_router()


@router.post("/", response_model=FriendshipRequestResponse)
async def create_friendship_request(
        friendship_request: FriendshipRequestCreate,
        db_session: Session = Depends(get_db),
        auth_user: User = Depends(get_current_user),
) -> FriendshipRequestResponse:
    """Generate a new friendship_requests"""
    try:
        if friendship_request.email == auth_user.email:
            raise InvalidRequest()

        if friendship_request.email in [
            user.email for user in auth_user.friends(session=db_session)
        ]:
            raise InvalidRequest("You are already friends")

        pending = FriendshipRequest.list_pending_by_user_id_and_friend_email(
            email=friendship_request.email, user_id=auth_user.id, session=db_session
        )
        if pending:
            raise ResourceExists()

        invited_user = User.get_by_email(
            email=friendship_request.email, session=db_session
        )
        if invited_user:
            pending = FriendshipRequest.list_pending_by_user_id_and_friend_email(
                email=auth_user.email, user_id=invited_user.id, session=db_session
            )
            if pending:
                raise ResourceExists(
                    "You already have a pending friendship request from this user"
                )

            firebase_utils.send_notification(
                token=invited_user.firebase_token,
                title="Guardy",
                body=f"{auth_user.first_name} quiere ser tu amigo!",
                data={"type": "new_notification"},
            )

        db_friendship_request = FriendshipRequest(
            user_id=auth_user.id,
            friend_email=friendship_request.email,
            status=FriendshipRequestStatus.PENDING,
        )
        db_session.add(db_friendship_request)
        db_session.commit()
        return FriendshipRequestResponse.from_orm(db_friendship_request)
    except IntegrityError:
        raise ResourceExists()


@router.get("/", response_model=List[FriendshipRequestResponse])
async def get_friendship_requests(
        auth_user: User = Depends(get_current_user),
) -> List[FriendshipRequestResponse]:
    """Get a specific friendship_requests"""
    return [
        FriendshipRequestResponse.from_orm(friendship_request)
        for friendship_request in auth_user.friendship_requests
    ]


@router.get("/to-accept", response_model=List[FriendshipToAcceptRequestResponse])
async def get_friendship_requests_to_accept(
        auth_user: User = Depends(get_current_user),
        db_session: Session = Depends(get_db),
) -> List[FriendshipToAcceptRequestResponse]:
    """Get a specific friendship_requests"""
    friendship_requests = FriendshipRequest.list_pending_by_email(
        email=auth_user.email, session=db_session
    )
    return [
        FriendshipToAcceptRequestResponse.from_req(friendship_request)
        for friendship_request in friendship_requests
    ]


@router.get("/{friendship_request_id}", response_model=FriendshipRequestResponse)
async def get_friendship_request(
        friendship_request_id: uuid.UUID,
        auth_user: User = Depends(get_current_user),
        db_session: Session = Depends(get_db),
) -> FriendshipRequestResponse:
    """Get a specific friendship_request"""
    friendship_request = FriendshipRequest.get_by_id(
        id=friendship_request_id, session=db_session
    )
    if not friendship_request:
        raise NotFound()
    if not (
            friendship_request.user_id == auth_user.id
            or friendship_request.friend_email == auth_user.email
    ):
        raise Forbidden()
    return FriendshipRequestResponse.from_orm(friendship_request)


@router.delete(
    "/{friendship_request_id}", response_model=List[FriendshipRequestResponse]
)
async def cancel_friendship_requests(
        friendship_request_id: uuid.UUID,
        db_session: Session = Depends(get_db),
        auth_user: User = Depends(get_current_user),
) -> List[FriendshipRequestResponse]:
    """Delete an existing friendship_request"""
    friendship_req = FriendshipRequest.get_by_id(
        id=friendship_request_id, session=db_session
    )
    if not friendship_req:
        raise NotFound()
    if not (
            friendship_req.user_id == auth_user.id
            or friendship_req.friend_email == auth_user.email
    ):
        raise Forbidden()

    db_session.delete(friendship_req)
    db_session.commit()

    return [
        FriendshipRequestResponse.from_orm(friendship_request)
        for friendship_request in auth_user.friendship_requests
    ]


@router.put("/{friendship_request_id}", response_model=FriendshipRequestResponse)
async def accept_friendship_request(
        friendship_request_id: uuid.UUID,
        db_session: Session = Depends(get_db),
        auth_user: User = Depends(get_current_user),
) -> FriendshipRequestResponse:
    """Accept an existing friendship_request"""
    db_friendship_request = FriendshipRequest.get_by_id(
        id=friendship_request_id, session=db_session
    )
    if not db_friendship_request:
        raise NotFound()
    if db_friendship_request.friend_email != auth_user.email:
        raise Forbidden()
    if db_friendship_request.status != FriendshipRequestStatus.PENDING:
        raise InvalidRequest()

    friendship = Friendship.get_by_user_id_and_friend_id(
        user_id=db_friendship_request.user_id,
        friend_id=auth_user.id,
        session=db_session,
    )
    if friendship:
        raise ResourceExists()

    try:
        db_friendship = Friendship(
            user_id_1=db_friendship_request.user_id, user_id_2=auth_user.id
        )
        db_session.add(db_friendship)
        db_friendship_request.status = FriendshipRequestStatus.ACCEPTED
        db_session.commit()

        firebase_utils.send_notification(
            token=User.get_by_id(db_friendship_request.user_id, db_session).firebase_token,
            title="Guardy",
            body=f"{auth_user.first_name} ha aceptado tu solicitud de amistad!",
            data={"type": "friendship_request_accepted"},
        )

        return FriendshipRequestResponse.from_orm(db_friendship_request)
    except IntegrityError:
        raise InvalidRequest()
