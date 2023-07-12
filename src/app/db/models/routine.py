"""General Models"""
import uuid
from dataclasses import dataclass, field
from enum import Enum
from typing import List, Optional

from sqlalchemy import Column, Integer, String, Table
from sqlalchemy.dialects import postgresql
from sqlalchemy.orm import Session, relationship

from . import (Base, UserIdColumn, alarm, contact, guardy_models, metadata_obj,
               user)


class TriggerType(Enum):
    MANUAL = "MANUAL"
    SCHEDULED = "SCHEDULED"


routines_table = Table(
    "routines",
    metadata_obj,
    *guardy_models(),
    UserIdColumn(),
    Column("name", String, index=True, nullable=False),
    Column("information", String, nullable=True),
    Column("trigger_type", postgresql.ENUM(TriggerType, name="trigger_type_enum")),
    Column("alarm_minutes", Integer, nullable=True)
)


@dataclass
class Routine(Base):  # pylint: disable=R0903
    """Routine DB model"""

    __table__ = routines_table

    user_id: uuid.UUID
    name: str
    trigger_type: TriggerType
    information: Optional[str]

    alarm_minutes: Optional[int]  # Interfaz comun?

    user: "user.User" = field(init=False)  # noqa: F811
    contacts: List["contact.Contact"] = field(init=False)  # noqa: F811
    alarms: List["alarm.Alarm"] = field(init=False)  # noqa: F811

    __mapper_args__ = {  # type: ignore
        "properties": {
            "user": relationship("User", uselist=False, back_populates="routines"),
            "contacts": relationship("Contact", uselist=True),
            "alarms": relationship("Alarm", uselist=True),
        }
    }

    @classmethod
    def get_by_user_id(cls, id: uuid.UUID, session: Session) -> list["Routine"]:
        return session.query(cls).filter_by(user_id=id).all()
