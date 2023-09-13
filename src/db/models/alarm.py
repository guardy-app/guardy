import uuid
from dataclasses import dataclass, field
from datetime import datetime, timedelta
from enum import Enum
from typing import List

from mypy_boto3_ses.client import SESClient
from sqlalchemy import Column, ForeignKey, Table
from sqlalchemy.dialects import postgresql
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

import db.models.routine
from common.notifications.email import send_email
from common import firebase_utils

from . import Base, guardy_models, metadata_obj


class AlarmStatus(Enum):
    ACTIVE = "ACTIVE"
    CANCELED = "CANCELED"
    TRIGGERED = "TRIGGERED"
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
)


@dataclass
class Alarm(Base):  # pylint: disable=R0903
    """Contact DB model"""

    __table__ = alarms_table

    routine_id: uuid.UUID
    status: AlarmStatus

    routine: "db.models.routine.Routine" = field(init=False)  # type: ignore

    __mapper_args__ = {  # type: ignore
        "properties": {
            "routine": relationship("Routine", uselist=False, back_populates="alarms"),
        }
    }

    def cancel(self, session: Session):
        self.status = AlarmStatus.CANCELED
        session.commit()

    def trigger(
            self, session: Session, ses_client: SESClient, sender_email: str
    ) -> None:
        self.execution_time = datetime.utcnow()
        print(f"Notifying to {self.routine.associated_friends(session=session)}")
        for friend in self.routine.associated_friends(session=session):
            print(f"Sending email to {friend.email}")

            # TODO: fix this
            # send_email(
            #    ses_client=ses_client,
            #    recipient=friend.email,
            #    html_body=f"<h1>{self.routine.information}</h1>",
            #    subject="Tremendo lio",
            #    sender_email=sender_email,
            # )

            print(f"Sending notification to {friend.email}")
            firebase_utils.send_notification(
                token=friend.firebase_token,
                title="Guardy",
                body=f"{self.routine.user.first_name} te envio una alerta!",
                data={"type": "new_notification"},
            )

        self.status = AlarmStatus.TRIGGERED
        session.commit()

    def should_trigger(self) -> bool:
        return (
                self.status == AlarmStatus.ACTIVE
                and self.routine.trigger_type == db.models.routine.TriggerType.SCHEDULED
                and self.routine.alarm_minutes is not None
                and self.routine.created_time
                + timedelta(minutes=self.routine.alarm_minutes)
                <= datetime.utcnow()
        )

    @classmethod
    def list_all_active(cls, session: Session) -> List["Alarm"]:
        return session.query(cls).filter_by(status=AlarmStatus.ACTIVE).all()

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

    @classmethod
    def list_all_active_for_target_user(
            cls, user_id: uuid.UUID, session: Session
    ) -> List["Alarm"]:
        return (
            session.query(cls)
            .join(
                db.models.routine_friends_association.RoutineFriendsAssociation,
                cls.routine_id == db.models.routine_friends_association.RoutineFriendsAssociation.routine_id
            )
            .filter(
                db.models.routine_friends_association.RoutineFriendsAssociation.friend_id == user_id,
                cls.status == AlarmStatus.TRIGGERED,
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
