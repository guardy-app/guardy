# mypy: ignore-errors
"""General Models"""
import datetime
from dataclasses import dataclass, field
from typing import List

from pydantic import EmailStr
from sqlalchemy import Column, Date, String, Table
from sqlalchemy.orm import Session, relationship, validates

import db.models.friendship
import db.models.friendship_request
import db.models.password_reset_request
import db.models.position
from db.types.password import Password, PasswordHash

from . import Base, guardy_models, metadata_obj

users_table = Table(
    "users",
    metadata_obj,
    *guardy_models(),
    Column("email", String, index=True, nullable=False, unique=True),
    Column("password", Password(rounds=12), nullable=False),
    Column("first_name", String, nullable=False),
    Column("last_name", String, nullable=False),
    Column("born_date", Date, nullable=False),
    Column("firebase_token", String, nullable=True),
    Column("public_key", String, nullable=True),
)


@dataclass
class User(Base):  # pylint: disable=R0903
    """User DB model"""

    __table__ = users_table

    email: EmailStr
    password: PasswordHash
    first_name: str
    last_name: str
    born_date: datetime.date
    firebase_token: str = None
    public_key: str = None

    routines: List["db.models.routine.Routine"] = field(init=False)
    friendship_requests: List["db.models.friendship_request.FriendshipRequest"] = field(
        init=False
    )
    password_reset_requests: List[
        "db.models.password_reset_request.PasswordResetRequest"
    ] = field(init=False)

    __mapper_args__ = {  # type: ignore
        "properties": {
            "routines": relationship("Routine", uselist=True),
            "friendship_requests": relationship("FriendshipRequest", uselist=True),
            "password_reset_requests": relationship(
                "PasswordResetRequest", uselist=True
            ),
        }
    }

    @validates("password")
    def _validate_password(self, key, password):
        return getattr(type(self), key).type.validator(password)

    @classmethod
    def get_by_email(cls, email: str, session: Session) -> "User":
        return session.query(User).filter_by(email=email).first()

    def friends(self, session: Session) -> List["User"]:
        frs = []
        for friendship in db.models.friendship.Friendship.list_by_user_id(
            self.id, session
        ):
            if friendship.user_id_2 == self.id:
                frs.append(friendship.user_1)
            else:
                frs.append(friendship.user_2)
        return frs
