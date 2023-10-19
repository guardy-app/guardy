import uuid
from datetime import date
from typing import Optional

from pydantic import BaseModel, EmailStr


class UserCreate(BaseModel):
    """Input User model"""

    email: EmailStr
    password: str
    first_name: str
    last_name: str
    born_date: date


class UserResponse(BaseModel):
    """Response User model"""

    id: uuid.UUID
    first_name: str
    last_name: str
    email: EmailStr
    born_date: date

    class Config:
        orm_mode = True


class Notification(BaseModel):
    name: str
    information: Optional[str]

    class Config:
        orm_mode = True


class PublicKeyData(BaseModel):
    """Input PublicKey model"""

    public_key: str


class UpdatePasswordRequest(BaseModel):
    code: int
    new_password: str
    email: EmailStr


class PasswordResRequest(BaseModel):
    email: EmailStr
