import uuid
from dataclasses import dataclass
from typing import List, Optional

from sqlalchemy import Column, ForeignKey, String, Table
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

from . import Base, guardy_models, metadata_obj

viewed_alarms_table = Table(
    "viewed_alarms",
    metadata_obj,
    *guardy_models(),
    Column(
        "alarm_id",
        UUID(as_uuid=True),
        ForeignKey("alarms.id"),
        nullable=False,
        index=True,
        unique=False,
    ),
    Column(
        "friend_id",
        UUID(as_uuid=True),
        ForeignKey("users.id"),
        nullable=False,
        index=False,
        unique=False,
    ),
)


@dataclass
class ViewedAlarm(Base):  # pylint: disable=R0903
    """ViewedAlarm DB model"""

    __table__ = viewed_alarms_table

    alarm_id: uuid.UUID
    friend_id: uuid.UUID

    @classmethod
    def get_by_alarm(cls, alarm_id: uuid.UUID, session: Session) -> List["ViewedAlarm"]:
        return (
            session.query(cls)
            .filter(
                cls.alarm_id == alarm_id,
            )
            .all()
        )
