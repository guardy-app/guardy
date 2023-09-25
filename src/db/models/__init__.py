import uuid
from dataclasses import dataclass, field
from datetime import datetime
from typing import List, Optional

from sqlalchemy import Column, DateTime, ForeignKey, MetaData, text
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Session, declarative_base

__all__ = ["user", "friendship", "routine", "Base"]


@dataclass
class GuardyModel:
    id: uuid.UUID = field(
        default_factory=uuid.uuid4
    )  # Resolver tipado de id de forma automatica
    created_time: datetime = field(default_factory=datetime.utcnow)
    updated_time: datetime = field(default_factory=datetime.utcnow)

    @classmethod
    def get_by_id(cls, id: uuid.UUID, session: Session) -> Optional["GuardyModel"]:
        return session.query(cls).filter_by(id=id).one_or_none()


Base = declarative_base(cls=GuardyModel)

metadata_obj = MetaData()


def AutoUUIDPrimaryKeyColumn() -> Column:
    return Column(
        "id",
        UUID(as_uuid=True),
        primary_key=True,
        server_default=text("uuid_generate_v4()"),
    )


def CreatedTimeColumn() -> Column:
    return Column(
        name="created_time",
        type_=DateTime,
        nullable=False,
        server_default=text("(now() AT TIME ZONE 'UTC')::timestamp"),
        primary_key=False,
        index=False,
    )


def UpdatedTimeColumn() -> Column:
    return Column(
        name="updated_time",
        type_=DateTime,
        nullable=True,  # We should make this false sometime
        server_default=text("(now() AT TIME ZONE 'UTC')::timestamp"),
        onupdate=text("(now() AT TIME ZONE 'UTC')::timestamp"),
        index=False,
    )


def UserIdColumn(unique: bool = False) -> Column:
    return Column(
        "user_id",
        UUID(as_uuid=True),
        ForeignKey("users.id", ondelete="RESTRICT"),
        nullable=False,
        index=True,
        unique=unique,
    )


def guardy_models() -> List[Column]:
    return [AutoUUIDPrimaryKeyColumn(), CreatedTimeColumn(), UpdatedTimeColumn()]
