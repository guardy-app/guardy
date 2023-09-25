import uuid
from dataclasses import dataclass

from sqlalchemy import Column, ForeignKey, Table
from sqlalchemy.dialects import postgresql
from sqlalchemy.dialects.postgresql import UUID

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
    Column("encrypted_data", postgresql.BYTEA, nullable=False),
    Column("encrypted_secret_key", postgresql.BYTEA, nullable=False),
    Column("encrypted_iv", postgresql.BYTEA, nullable=False),
)


@dataclass
class AlarmSensibleData(Base):  # pylint: disable=R0903
    """AlarmsSensibleData DB model"""

    __table__ = alarms_table

    alarm_id: uuid.UUID
    friend_id: uuid.UUID

    encrypted_data: bytes
    encrypted_secret_key: bytes
    encrypted_iv: bytes
