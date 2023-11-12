import uuid
from dataclasses import dataclass, field
from datetime import datetime
from typing import List, Optional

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

    def estimated_size_mb(self) -> float:
        # Calculate the total size in bytes
        total_size_bytes = len(self.encrypted_data.encode('utf-8')) + \
                           len(self.encrypted_secret_key.encode('utf-8')) + \
                           len(self.encrypted_iv.encode('utf-8'))

        # Convert bytes to megabytes
        size_in_mb = total_size_bytes / (1024 * 1024)
        return size_in_mb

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

    @classmethod
    def get_instances_after_time_within_size(
        cls,
        alarm_id: uuid.UUID,
        last_received: Optional[datetime],
        session: Session,
        max_size_mb: int = 10
    ) -> List["UserLiveData"]:
        total_size = 0
        instances = []

        query = session.query(cls).filter(cls.alarm_id == alarm_id).order_by(cls.created_time)

        # Check if last_received is provided, if not, start from the earliest record
        if last_received is not None:
            query = query.filter(cls.created_time > last_received)

        # Iterate and fetch records until the size limit is reached
        for instance in query:
            instance_size = instance.estimated_size_mb()  # Method to calculate the size of instance
            if total_size + instance_size > max_size_mb and instances:
                break
            instances.append(instance)
            total_size += instance_size

        return instances
