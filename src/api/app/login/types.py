"""Login API types"""
import uuid

from pydantic import BaseModel

from db.models.user import User


class UserCreate(BaseModel):
    """Input User model"""

    email: str
    password: str


class UserResponse(BaseModel):
    """Response User model"""

    id: uuid.UUID

    @classmethod
    def from_db(cls, user: User) -> "UserResponse":
        """Generate User model from DB User model"""
        return UserResponse(id=user.id)


class Token(BaseModel):
    """Token model"""

    access_token: str
    email: str
    id: uuid.UUID
    token_type: str = "bearer"
