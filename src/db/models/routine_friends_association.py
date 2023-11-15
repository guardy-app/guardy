import uuid
from dataclasses import field
from typing import TYPE_CHECKING, List, Optional

from sqlalchemy import Column, ForeignKey, Table
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

from . import Base, guardy_models, metadata_obj

if TYPE_CHECKING:
    import db.models.routine
    import db.models.user


# Define the intermediate table
routine_friends_association_table = Table(
    "routine_friends_association",
    metadata_obj,
    *guardy_models(),
    Column("friend_id", UUID(as_uuid=True), ForeignKey("users.id"), primary_key=True),
    Column(
        "routine_id", UUID(as_uuid=True), ForeignKey("routines.id"), primary_key=True
    )
)


class RoutineFriendsAssociation(Base):  # pylint: disable=R0903
    """RoutineFriendsAssociation DB model"""

    __table__ = routine_friends_association_table

    routine_id: UUID
    friend_id: UUID

    routine: "db.models.routine.Routine" = field(init=False)
    friend: "db.models.user.User" = field(init=False)

    __mapper_args__ = {  # type: ignore
        "properties": {
            "routine": relationship("Routine", uselist=False),
            "friend": relationship("User", uselist=False),
        }
    }

    @classmethod
    def get_by_friend_and_routine_id(
        cls, friend_id: uuid.UUID, routine_id: uuid.UUID, session: Session
    ) -> Optional["RoutineFriendsAssociation"]:
        return (
            session.query(cls)
            .filter_by(friend_id=friend_id, routine_id=routine_id)
            .one_or_none()
        )

    @classmethod
    def list_by_friend_id(
        cls, friend_id: uuid.UUID, session: Session
    ) -> List["RoutineFriendsAssociation"]:
        return session.query(cls).filter_by(friend_id=friend_id).all()

    @classmethod
    def delete_by_routine_id(
        cls, routine_id: uuid.UUID, session: Session
    ) -> None:
        session.query(cls).filter_by(routine_id=routine_id).delete()
