import uuid
from dataclasses import dataclass, field
from datetime import datetime
from enum import Enum
from typing import Optional

from sqlalchemy import Column, DateTime, ForeignKey, Table
from sqlalchemy.dialects import postgresql
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

from . import Base, guardy_models, metadata_obj, routine


class AlarmStatus(Enum):
    ACTIVE = "ACTIVE"
    CANCELED = "CANCELED"
    TRIGGERED = "TRIGGERED"


alarms_table = Table(
    "alarms",
    metadata_obj,
    *guardy_models(),
    Column(
        "routine_id",
        UUID(as_uuid=True),
        ForeignKey("routines.id", ondelete="RESTRICT"),
        nullable=False,
        index=True,
        unique=False,
    ),
    Column("execution_time", DateTime),
    Column("status", postgresql.ENUM(AlarmStatus, name="alarm_status_enum")),
)


@dataclass
class Alarm(Base):  # pylint: disable=R0903
    """Contact DB model"""

    __table__ = alarms_table

    routine_id: uuid.UUID
    execution_time: Optional[datetime]
    status: AlarmStatus

    routine: "routine.Routine" = field(init=False)  # noqa: F811

    __mapper_args__ = {  # type: ignore
        "properties": {
            "routine": relationship("Routine", uselist=False, back_populates="alarms"),
        }
    }

    def cancel(self, session: Session):
        self.status = AlarmStatus.CANCELED
        session.commit()

    def trigger(self, session: Session):
        self.execution_time = datetime.utcnow()
        self.status = AlarmStatus.TRIGGERED
        session.commit()
