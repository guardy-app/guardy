"""General Models"""
import uuid
from dataclasses import dataclass, field
from typing import TYPE_CHECKING, List, Optional

from sqlalchemy import Boolean, Column, String, Table
from sqlalchemy.orm import Session, relationship

import db.models.routine_friends_association
import db.models.user

from . import Base, UserIdColumn, guardy_models, metadata_obj

if TYPE_CHECKING:
    import db.models.alarm
    import db.models.user

routines_table = Table(
    "routines",
    metadata_obj,
    *guardy_models(),
    UserIdColumn(),
    Column("name", String, index=True, nullable=False),
    Column("is_time_based", Boolean, nullable=False),
    Column("is_location_based", Boolean, nullable=False),
    Column("is_favourite", Boolean, nullable=False),
    Column("share_location_history", Boolean, nullable=False),
    Column("share_events", Boolean, nullable=False),
)


@dataclass
class Routine(Base):  # pylint: disable=R0903
    """Routine DB model"""

    __table__ = routines_table

    user_id: uuid.UUID
    name: str
    is_time_based: bool
    is_location_based: bool
    is_favourite: bool
    share_location_history: bool
    share_events: bool

    user: "db.models.user.User" = field(init=False)  # noqa: F811
    alarms: List["db.models.alarm.Alarm"] = field(init=False)  # noqa: F811

    __mapper_args__ = {  # type: ignore
        "properties": {
            "user": relationship("User", uselist=False, back_populates="routines"),
            "alarms": relationship("Alarm", uselist=True),
        }
    }

    @classmethod
    def list_by_user_id(cls, id: uuid.UUID, session: Session) -> List["Routine"]:
        return session.query(cls).filter_by(user_id=id).all()

    @classmethod
    def get_by_user_and_routine_id(
        cls, user_id: uuid.UUID, routine_id: uuid.UUID, session: Session
    ) -> Optional["Routine"]:
        return (
            session.query(cls).filter_by(user_id=user_id, id=routine_id).one_or_none()
        )

    def associated_friends(self, session: Session) -> List["db.models.user.User"]:
        return (
            session.query(db.models.user.User)
            .join(db.models.routine_friends_association.RoutineFriendsAssociation)
            .join(Routine)
            .filter(Routine.id == self.id)
            .all()
        )

    def is_friend_associated(self, friend_id: uuid.UUID, session: Session) -> bool:
        return (
            session.query(db.models.user.User)
            .join(db.models.routine_friends_association.RoutineFriendsAssociation)
            .join(Routine)
            .filter(Routine.id == self.id, db.models.user.User.id == friend_id)
            .one_or_none()
            is not None
        )
