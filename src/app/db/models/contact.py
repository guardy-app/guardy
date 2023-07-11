import uuid
from dataclasses import dataclass, field

from sqlalchemy import Column, ForeignKey, String, Table
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import relationship, validates

from . import Base, UserIdColumn, guardy_models, metadata_obj, routine

contacts_table = Table(
    "contacts",
    metadata_obj,
    *guardy_models(),
    UserIdColumn(),
    Column(
        "routine_id",
        UUID(as_uuid=True),
        ForeignKey("routines.id", ondelete="RESTRICT"),
        nullable=False,
        index=True,
        unique=False,
    ),
    Column("email", String, index=True, nullable=False, unique=True),
)


@dataclass
class Contact(Base):  # pylint: disable=R0903
    """Contact DB model"""

    __table__ = contacts_table

    routine_id: uuid.UUID
    email: str

    routine: "routine.Routine" = field(init=False)  # noqa: F811

    __mapper_args__ = {  # type: ignore
        "properties": {
            "routine": relationship(
                "Routine", uselist=False, back_populates="contacts"
            ),
        }
    }

    @validates("email")
    def validate_email(self, key, address):
        if "@" not in address:
            raise ValueError("failed simple email validation")
        return address
