import uuid
from dataclasses import dataclass

from sqlalchemy import Column, ForeignKey, Table
from sqlalchemy.dialects import postgresql
from sqlalchemy.dialects.postgresql import UUID

from . import Base, guardy_models, metadata_obj

alarms_table = Table(
    "alarmSensibleData",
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
        ForeignKey("user.id"),
        nullable=False,
        index=False,
        unique=False,
    ),
    Column("encryptedData", postgresql.BYTEA, nullable=False),
    Column("encryptedSecretKey", postgresql.BYTEA, nullable=False),
    Column("encryptedIv", postgresql.BYTEA, nullable=False),
)


@dataclass
class AlarmsSensibleData(Base):  # pylint: disable=R0903
    """AlarmsSensibleData DB model"""

    __table__ = alarms_table

    alarm_id: uuid.UUID
    friend_id: uuid.UUID

    encryptedData: bytes
    encryptedSecretKey: bytes
    encryptedIv: bytes
