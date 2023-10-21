import datetime
import uuid
from dataclasses import dataclass, field
from enum import Enum
from typing import Optional

from sqlalchemy import Column, Integer, Table
from sqlalchemy.dialects.postgresql import ENUM
from sqlalchemy.orm import Session, relationship

import db.models.user

from . import Base, UserIdColumn, guardy_models, metadata_obj


class PasswordResetRequestStatus(str, Enum):
    PENDING = "PENDING"
    ACCEPTED = "ACCEPTED"


EXPIRATION_MINS = 30


password_reset_requests_table = Table(
    "password_reset_requests",
    metadata_obj,
    *guardy_models(),
    UserIdColumn(),
    Column("code", Integer, index=True, nullable=False),
    Column(
        "status",
        ENUM(PasswordResetRequestStatus, name="password_recovery_request_status"),
        index=True,
        nullable=False,
    )
)


@dataclass
class PasswordResetRequest(Base):  # pylint: disable=R0903
    """PasswordResetRequest DB model"""

    __table__ = password_reset_requests_table
    user_id: uuid.UUID
    # Random 6 digits int code
    code: int

    status: PasswordResetRequestStatus

    user: "db.models.user.User" = field(init=False)  # noqa: F811

    __mapper_args__ = {  # type: ignore
        "properties": {
            "user": relationship(
                "User", uselist=False, back_populates="password_reset_requests"
            ),
        }
    }

    @classmethod
    def get_pending_by_user_id(
        cls, user_id: uuid.UUID, session: Session
    ) -> Optional["PasswordResetRequest"]:
        return (
            session.query(PasswordResetRequest)
            .filter(
                PasswordResetRequest.user_id == user_id,
                PasswordResetRequest.status == PasswordResetRequestStatus.PENDING,
            )
            .one_or_none()
        )

    @property
    def is_expired(self) -> bool:
        return (
            self.created_time + datetime.timedelta(minutes=EXPIRATION_MINS)
            < datetime.datetime.now()
        )
