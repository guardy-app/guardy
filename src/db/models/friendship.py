import uuid
from dataclasses import dataclass
from typing import List, Optional

from sqlalchemy import Column, ForeignKey, Table, and_, or_
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

from . import Base, guardy_models, metadata_obj

friendships_table = Table(
    "friendships",
    metadata_obj,
    *guardy_models(),
    Column("user_id_1", UUID(as_uuid=True), ForeignKey("users.id"), nullable=False),
    Column("user_id_2", UUID(as_uuid=True), ForeignKey("users.id"), nullable=False),
)


@dataclass
class Friendship(Base):  # pylint: disable=R0903
    """Friendship DB model"""

    __table__ = friendships_table
    user_id_1: uuid.UUID
    user_id_2: uuid.UUID

    user_1 = relationship("User", foreign_keys=[__table__.c.user_id_1])
    user_2 = relationship("User", foreign_keys=[__table__.c.user_id_2])

    @classmethod
    def list_by_user_id(cls, id: uuid.UUID, session: Session) -> List["Friendship"]:
        return (
            session.query(cls)
            .filter(or_(Friendship.user_id_1 == id, Friendship.user_id_2 == id))
            .all()
        )

    @classmethod
    def get_by_user_id_and_friend_id(
        cls, user_id: uuid.UUID, friend_id: uuid.UUID, session: Session
    ) -> Optional["Friendship"]:
        return (
            session.query(cls)
            .filter(
                or_(
                    and_(
                        Friendship.user_id_1 == user_id,
                        Friendship.user_id_2 == friend_id,
                    ),
                    and_(
                        Friendship.user_id_1 == friend_id,
                        Friendship.user_id_2 == user_id,
                    ),
                )
            )
            .one_or_none()
        )
