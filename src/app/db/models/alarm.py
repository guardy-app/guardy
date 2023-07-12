import uuid
from dataclasses import dataclass, field
from datetime import datetime, timedelta
from enum import Enum

from sqlalchemy import Column, ForeignKey, Table
from sqlalchemy.dialects import postgresql
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

from . import Base, guardy_models, metadata_obj, routine
from .routine import TriggerType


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
    Column("status", postgresql.ENUM(AlarmStatus, name="alarm_status_enum")),
)


@dataclass
class Alarm(Base):  # pylint: disable=R0903
    """Contact DB model"""

    __table__ = alarms_table

    routine_id: uuid.UUID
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

    def should_trigger(self) -> bool:
        return (
            self.status == AlarmStatus.ACTIVE
            and self.routine.trigger_type == TriggerType.SCHEDULED
            and self.routine.alarm_minutes is not None
            and self.routine.created_time
            + timedelta(minutes=self.routine.alarm_minutes)
            <= datetime.utcnow()
        )

    @classmethod
    def list_all_active(cls, session: Session) -> list["Alarm"]:
        return session.query(cls).filter_by(status=AlarmStatus.ACTIVE).all()
