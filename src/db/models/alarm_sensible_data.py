import uuid
from dataclasses import dataclass
from typing import Optional

from sqlalchemy import Column, ForeignKey, String, Table
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

from . import Base, guardy_models, metadata_obj

alarms_table = Table(
    "alarm_sensible_data",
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
    Column("encrypted_data", String, nullable=False),
    Column("encrypted_secret_key", String, nullable=False),
    Column("encrypted_iv", String, nullable=False),
)


@dataclass
class AlarmSensibleData(Base):  # pylint: disable=R0903
    """AlarmsSensibleData DB model"""

    __table__ = alarms_table

    alarm_id: uuid.UUID
    friend_id: uuid.UUID

    encrypted_data: str
    encrypted_secret_key: str
    encrypted_iv: str

    @classmethod
    def get_by_alarm_and_target_user(
        cls, alarm_id: uuid.UUID, target_user: uuid.UUID, session: Session
    ) -> Optional["AlarmSensibleData"]:
        return (
            session.query(cls)
            .filter(
                cls.alarm_id == alarm_id,
                cls.friend_id == target_user,
            )
            .one_or_none()
        )
