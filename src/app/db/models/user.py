# mypy: ignore-errors
"""General Models"""
from dataclasses import dataclass, field
from typing import TYPE_CHECKING, List

import db.models.friendship
import db.models.friendship_request
from db.types.password import Password, PasswordHash
from pydantic import EmailStr
from sqlalchemy import Column, String, Table
from sqlalchemy.orm import Session, relationship, validates

from . import Base, guardy_models, metadata_obj

if TYPE_CHECKING:
    import db.models.routine


users_table = Table(
    "users",
    metadata_obj,
    *guardy_models(),
    Column("email", String, index=True, nullable=False, unique=True),
    Column("password", Password(rounds=12), nullable=False),
    Column("first_name", String, nullable=False),
    Column("last_name", String, nullable=False),
)


@dataclass
class User(Base):  # pylint: disable=R0903
    """User DB model"""

    __table__ = users_table

    email: EmailStr
    password: PasswordHash
    first_name: str
    last_name: str

    routines: List["db.models.routine.Routine"] = field(init=False)
    friendship_requests: List["db.models.friendship_request.FriendshipRequest"] = field(
        init=False
    )

    __mapper_args__ = {  # type: ignore
        "properties": {
            "routines": relationship("Routine", uselist=True),
            "friendship_requests": relationship("FriendshipRequest", uselist=True),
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
