import uuid
from dataclasses import dataclass, field
from typing import List

from sqlalchemy import Boolean, Column, ForeignKey, String, Table
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, relationship

from . import Base, guardy_models, metadata_obj

user_live_data_table = Table(
    "user_live_data",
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
    Column("is_in_zone", Boolean, nullable=False),
)


@dataclass
class UserLiveData(Base):  # pylint: disable=R0903
    """UserLiveData DB model"""

    __table__ = user_live_data_table

    alarm_id: uuid.UUID
    friend_id: uuid.UUID

    encrypted_data: str
    encrypted_secret_key: str
    encrypted_iv: str
    is_in_zone: bool

    @classmethod
    def get_by_alarm_and_target_user(
        cls,
        alarm_id: uuid.UUID,
        target_user_id: uuid.UUID,
        session: Session,
        page_number: int,
        page_size: int,
    ) -> List["UserLiveData"]:

        return (
            session.query(cls)
            .filter(
                cls.alarm_id == alarm_id,
                cls.friend_id == target_user_id,
            )
            .limit(page_size)
            .offset(page_number * page_size)
            .all()
        )
