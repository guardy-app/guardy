"""General Models"""
import uuid
from dataclasses import dataclass, field
from typing import TYPE_CHECKING

import db.models.user
from sqlalchemy import Column, ForeignKey, Table, BigInteger, Float, String
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import relationship

from . import Base, guardy_models, metadata_obj

if TYPE_CHECKING:
    import db.models.alarm
    import db.models.user

positions_table = Table(
    "positions",
    metadata_obj,
    *guardy_models(),
    Column("timestamp", BigInteger, index=True, nullable=False, unique=True),
    Column("latitude", Float, nullable=False),
    Column("longitude", Float, nullable=False),
    Column("battery_percentage", BigInteger, nullable=False),
    Column("event_type", String, nullable=True),
    Column("event_sub_type", String, nullable=True),
    Column("event_data", String, nullable=True),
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
    timestamp: int  # unix timestamp
    latitude: float
    longitude: float
    battery_percentage: int
    event_type: str
    event_sub_type: str
    event_data: str

    alarm: "db.models.alarm.Alarm" = field(init=False)  # noqa: F811

    __mapper_args__ = {  # type: ignore
        "properties": {
            "alarm": relationship("Alarm", uselist=False, back_populates="positions"),
        }
    }
