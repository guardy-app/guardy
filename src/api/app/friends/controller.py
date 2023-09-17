import uuid
from typing import List

from fastapi import Depends
from sqlalchemy.orm import Session

from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import NotFound
from db.models.friendship import Friendship
from db.models.routine_friends_association import RoutineFriendsAssociation
from db.models.user import User

from .types import FriendResponse

router = get_api_router()


@router.get("/", response_model=List[FriendResponse])
async def list_friends(
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> List[FriendResponse]:
    """List friends"""
    return [
        FriendResponse.from_friend(friend)
        for friend in auth_user.friends(session=db_session)
    ]


@router.get("/{friend_id}", response_model=FriendResponse)
async def get_friend(
    friend_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> FriendResponse:
    """Get a specific friendship"""
    friendship = Friendship.get_by_user_id_and_friend_id(
        user_id=auth_user.id, friend_id=friend_id, session=db_session
    )
    if not friendship:
        raise NotFound()
    friend = User.get_by_id(id=friend_id, session=db_session)
    if not friend:
        raise NotFound()

    return FriendResponse.from_friend(friend)


@router.delete("/{friend_id}", response_model=List[FriendResponse])
async def cancel_friend(
    friend_id: uuid.UUID,
    db_session: Session = Depends(get_db),
    auth_user: User = Depends(get_current_user),
) -> List[FriendResponse]:
    """Delete an existing friendship"""
    friendship = Friendship.get_by_user_id_and_friend_id(
        user_id=auth_user.id, friend_id=friend_id, session=db_session
    )
    if not friendship:
        raise NotFound()

    for routine_friend_association in RoutineFriendsAssociation.list_by_friend_id(
        friend_id=friend_id, session=db_session
    ):
        db_session.delete(routine_friend_association)

    db_session.delete(friendship)
    db_session.commit()
    return [
        FriendResponse.from_friend(friend)
        for friend in auth_user.friends(session=db_session)
    ]
