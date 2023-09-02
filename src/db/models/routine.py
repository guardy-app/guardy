"""General Models"""
import uuid
from dataclasses import dataclass, field
from enum import Enum
from typing import TYPE_CHECKING, List, Optional

from sqlalchemy import Boolean, Column, Integer, String, Table
from sqlalchemy.dialects import postgresql
from sqlalchemy.orm import Session, relationship

import db.models.routine_friends_association
import db.models.user

from . import Base, UserIdColumn, guardy_models, metadata_obj

if TYPE_CHECKING:
    import db.models.alarm
    import db.models.user


class TriggerType(Enum):
    MANUAL = "MANUAL"
    SCHEDULED = "SCHEDULED"


routines_table = Table(
    "routines",
    metadata_obj,
    *guardy_models(),
    UserIdColumn(),
    Column("name", String, index=True, nullable=False, unique=True),
    Column("information", String, nullable=True),
    Column("trigger_type", postgresql.ENUM(TriggerType, name="trigger_type_enum")),
    Column("alarm_minutes", Integer, nullable=True),
    Column("is_favourite", Boolean, nullable=False)
)


@dataclass
class Routine(Base):  # pylint: disable=R0903
    """Routine DB model"""

    __table__ = routines_table

    user_id: uuid.UUID
    name: str
    trigger_type: TriggerType
    is_favourite: bool
    information: Optional[str]

    alarm_minutes: Optional[int]  # Interfaz comun?

    user: "db.models.user.User" = field(init=False)  # noqa: F811
    alarms: List["db.models.alarm.Alarm"] = field(
        default_factory=lambda: []
    )  # noqa: F811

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
