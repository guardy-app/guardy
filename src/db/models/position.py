"""General Models"""
import datetime
import uuid
from dataclasses import dataclass, field
from typing import TYPE_CHECKING, List

from sqlalchemy import Boolean, Column, DateTime, ForeignKey, String, Table
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

import db.models.user

from . import Base, UserIdColumn, guardy_models, metadata_obj

if TYPE_CHECKING:
    import db.models.alarm
    import db.models.user

positions_table = Table(
    "positions",
    metadata_obj,
    *guardy_models(),
    Column("timestamp", DateTime, index=True, nullable=False, unique=True),
    Column("latitude", String, nullable=False),
    Column("longitude", String, nullable=False),
    Column(
        "alarm_id",
        UUID(as_uuid=True),
        ForeignKey("alarms.id", ondelete="RESTRICT"),
        nullable=False,
        index=True,
        unique=False,
    ),
)


@dataclass
class Position(Base):  # pylint: disable=R0903
    """Routine DB model"""

    __table__ = positions_table

    alarm_id: uuid.UUID
    timestamp: datetime.datetime
    latitude: str
    longitude: str

    alarm: "db.models.alarm.Alarm" = field(init=False)  # noqa: F811

    __mapper_args__ = {  # type: ignore
        "properties": {
            "alarm": relationship("Alarm", uselist=False, back_populates="positions"),
        }
    }
