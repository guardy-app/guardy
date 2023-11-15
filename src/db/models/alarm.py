import uuid
from dataclasses import dataclass, field
from datetime import datetime, timedelta
from enum import Enum
from typing import List, Optional

from sqlalchemy import Column, ForeignKey, Table
from sqlalchemy.dialects import postgresql
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

import db.models.routine
from common import firebase_utils

from . import Base, guardy_models, metadata_obj


class AlarmStatus(Enum):
    ACTIVE = "ACTIVE"
    CANCELED = "CANCELED"
    MANUALLY_TRIGGERED = "MANUALLY_TRIGGERED"
    TIME_TRIGGERED = "TIME_TRIGGERED"
    LOCATION_TRIGGERED = "LOCATION_TRIGGERED"
    LOCATION_TRIGGERED_HOLD = "LOCATION_TRIGGERED_HOLD"
    SOLVED = "SOLVED"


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
    Column("seen", postgresql.BOOLEAN, nullable=False, default=False),
    Column("minutes_until_activation", postgresql.INTEGER, nullable=False),
    Column("execution_time", postgresql.TIMESTAMP(timezone=True), nullable=True),
)


@dataclass
class Alarm(Base):  # pylint: disable=R0903
    """Contact DB model"""

    __table__ = alarms_table

    routine_id: uuid.UUID

    minutes_until_activation: int
    status: AlarmStatus
    execution_time: datetime
    seen: bool = field(default=False)
    routine: "db.models.routine.Routine" = field(init=False)  # type: ignore

    __mapper_args__ = {  # type: ignore
        "properties": {
            "routine": relationship("Routine", uselist=False, back_populates="alarms"),
        }
    }

    def cancel(self, session: Session):
        if self.is_triggered():
            for friend in self.routine.associated_friends(session=session):
                print(f"Sending notification to {friend.email}")
                firebase_utils.send_notification(
                    token=friend.firebase_token,
                    title="Guardy",
                    body=f"{self.routine.user.first_name} ha anulado su alarma disparada",
                    data={"type": "new_notification"},
                )

            # Triggered goes to solved
            self.status = AlarmStatus.SOLVED

        # Active goes to canceled

        if self.status in [AlarmStatus.ACTIVE, AlarmStatus.LOCATION_TRIGGERED_HOLD]:

            self.status = AlarmStatus.CANCELED

        session.commit()

    def trigger(
        self,
        session: Session,
        trigger_type: AlarmStatus,
        set_execution_time: bool = True,
    ) -> None:
        print(
            f"Triggering alarm {self.id}. Status: {self.status}, new status: {trigger_type}"
        )
        if self.is_triggered():
            print("Alarm already triggered. Skipping")
            return

        if set_execution_time:
            self.execution_time = datetime.utcnow()

        print(f"Notifying to {self.routine.associated_friends(session=session)}")
        for friend in self.routine.associated_friends(session=session):
            print(f"Sending notification to {friend.email}")
            firebase_utils.send_notification(
                token=friend.firebase_token,
                title="Guardy",
                body=f"{self.routine.user.first_name} te envio una alerta!",
                data={"type": "new_notification"},
            )

        self.status = trigger_type
        session.commit()

    @classmethod
    def list_all_active(cls, session: Session) -> List["Alarm"]:
        return (
            session.query(cls)
            .filter(
                cls.status.in_(
                    [
                        AlarmStatus.ACTIVE,
                        AlarmStatus.LOCATION_TRIGGERED_HOLD,
                    ]
                )
            )
            .all()
        )

    def status_allows_location_updates(self):
        return self.status in [
            AlarmStatus.ACTIVE,
            AlarmStatus.LOCATION_TRIGGERED_HOLD,
            AlarmStatus.LOCATION_TRIGGERED,
            AlarmStatus.TIME_TRIGGERED,
            AlarmStatus.MANUALLY_TRIGGERED,
        ]

    def should_trigger(self) -> bool:
        if self.status == AlarmStatus.LOCATION_TRIGGERED_HOLD:
            assert self.execution_time is not None
            if self.execution_time + timedelta(minutes=5) <= datetime.utcnow():
                return True

        if self.status != AlarmStatus.ACTIVE or not self.routine.is_time_based:
            return False

        print(
            f"Checking if alarm {self.id} should trigger created_time: {self.created_time}, minutes_until_activation: {self.minutes_until_activation}, created_time + timedelta(minutes=self.minutes_until_activation): {self.routine.created_time + timedelta(minutes=self.minutes_until_activation)}, datetime.utcnow(): {datetime.utcnow()} = {self.routine.created_time + timedelta(minutes=self.minutes_until_activation) <= datetime.utcnow()}"
        )
        return (
            self.created_time + timedelta(minutes=self.minutes_until_activation)
            <= datetime.utcnow()
        )

    @classmethod
    def list_all_active_for_user(
        cls, user_id: uuid.UUID, session: Session
    ) -> List["Alarm"]:
        return (
            session.query(cls)
            .join(db.models.routine.Routine)
            .filter(
                db.models.routine.Routine.user_id == user_id,
                cls.status == AlarmStatus.ACTIVE,
            )
            .all()
        )

    def is_triggered(self):
        return self.status in [
            AlarmStatus.MANUALLY_TRIGGERED,
            AlarmStatus.TIME_TRIGGERED,
            AlarmStatus.LOCATION_TRIGGERED,
        ]

    @classmethod
    def list_all_triggered_for_target_user(
        cls, user_id: uuid.UUID, session: Session
    ) -> List["Alarm"]:
        return (
            session.query(cls)
            .join(
                db.models.routine_friends_association.RoutineFriendsAssociation,
                cls.routine_id
                == db.models.routine_friends_association.RoutineFriendsAssociation.routine_id,
            )
            .filter(
                db.models.routine_friends_association.RoutineFriendsAssociation.friend_id
                == user_id,
                cls.status.in_(
                    [
                        AlarmStatus.MANUALLY_TRIGGERED,
                        AlarmStatus.TIME_TRIGGERED,
                        AlarmStatus.LOCATION_TRIGGERED,
                    ]
                ),
            )
            .all()
        )

    @classmethod
    def get_active_for_user_and_routine(
        cls, user_id: uuid.UUID, routine_id: uuid.UUID, session: Session
    ) -> List["Alarm"]:
        return (
            session.query(cls)
            .join(db.models.routine.Routine)
            .filter(
                db.models.routine.Routine.user_id == user_id,
                cls.status == AlarmStatus.ACTIVE,
                cls.routine_id == routine_id,
            )
            .all()
        )

    @classmethod
    def delete_by_routine_id(
            cls, routine_id: uuid.UUID, session: Session
    ) -> None:
        session.query(cls).filter_by(routine_id=routine_id).delete()

