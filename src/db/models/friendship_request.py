import uuid
from dataclasses import dataclass, field
from enum import Enum
from typing import TYPE_CHECKING, List, Optional

from pydantic import EmailStr
from sqlalchemy import Column, String, Table
from sqlalchemy.dialects.postgresql import ENUM
from sqlalchemy.orm import Session, relationship

from . import Base, UserIdColumn, guardy_models, metadata_obj

if TYPE_CHECKING:
    import db.models.user


class FriendshipRequestStatus(str, Enum):
    PENDING = "PENDING"
    ACCEPTED = "ACCEPTED"


friendship_requests_table = Table(
    "friendship_requests",
    metadata_obj,
    *guardy_models(),
    UserIdColumn(),
    Column("friend_email", String, index=True, nullable=False),
    Column(
        "status",
        ENUM(FriendshipRequestStatus, name="friendship_request_status"),
        index=True,
        nullable=False,
    )
)


@dataclass
class FriendshipRequest(Base):  # pylint: disable=R0903
    """Friendship req DB model"""

    __table__ = friendship_requests_table
    user_id: uuid.UUID
    friend_email: EmailStr
    status: FriendshipRequestStatus

    user: "db.models.user.User" = field(init=False)  # noqa: F811

    __mapper_args__ = {  # type: ignore
        "properties": {
            "user": relationship(
                "User", uselist=False, back_populates="friendship_requests"
            ),
        }
    }

    @classmethod
    def list_pending_by_email(
        cls, email: EmailStr, session: Session
    ) -> List["FriendshipRequest"]:
        return (
            session.query(cls)
            .filter(
                cls.friend_email == email, cls.status == FriendshipRequestStatus.PENDING
            )
            .all()
        )

    @classmethod
    def list_by_user_id(
        cls, id: uuid.UUID, session: Session
    ) -> List["FriendshipRequest"]:
        return session.query(cls).filter(cls.user_id == id).all()

    @classmethod
    def list_pending_by_user_id_and_friend_email(
        cls, user_id: uuid.UUID, email: EmailStr, session: Session
    ) -> Optional["FriendshipRequest"]:
        return (
            session.query(cls)
            .filter(
                cls.user_id == user_id,
                cls.friend_email == email,
                cls.status == FriendshipRequestStatus.PENDING,
            )
            .one_or_none()
        )
