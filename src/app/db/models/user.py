# mypy: ignore-errors
"""General Models"""
from dataclasses import dataclass, field
from typing import List

from db.types.password import Password, PasswordHash
from sqlalchemy import Column, String, Table
from sqlalchemy.orm import Session, relationship, validates

from . import Base, guardy_models, metadata_obj, routine

users_table = Table(
    "users",
    metadata_obj,
    *guardy_models(),
    Column("email", String, index=True, nullable=False, unique=True),
    Column("password", Password(rounds=12), nullable=False),
)


@dataclass
class User(Base):  # pylint: disable=R0903
    """User DB model"""

    __table__ = users_table

    email: str
    password: PasswordHash

    routines: List[routine.Routine] = field(init=False)

    __mapper_args__ = {  # type: ignore
        "properties": {
            "routines": relationship("Routine", uselist=True),
        }
    }

    @validates("email")
    def validate_email(self, key, address):
        if "@" not in address:
            raise ValueError("failed simple email validation")
        return address

    @validates("password")
    def _validate_password(self, key, password):
        return getattr(type(self), key).type.validator(password)

    @classmethod
    def get_by_email(cls, email: str, session: Session) -> "User":
        return session.query(User).filter_by(email=email).first()
