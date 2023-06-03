# mypy: ignore-errors
"""General Models"""
import uuid

from sqlalchemy import UUID, Column, String
from sqlalchemy.orm import declarative_base

Base = declarative_base()


class User(Base):  # pylint: disable=R0903
    """User DB model"""

    __tablename__ = "users"

    id: uuid.UUID = Column(UUID(as_uuid=True), primary_key=True, index=True)
    phone: str = Column(String, index=True)
