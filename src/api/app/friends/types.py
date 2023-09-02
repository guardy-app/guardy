import uuid

from pydantic import BaseModel, EmailStr

from db.models.user import User


class FriendResponse(BaseModel):
    """Response Friends model"""

    email: EmailStr
    friend_id: uuid.UUID
    first_name: str
    last_name: str

    @classmethod
    def from_friend(cls, friend: User) -> "FriendResponse":
        return cls(
            email=friend.email,
            friend_id=friend.id,
            first_name=friend.first_name,
            last_name=friend.last_name,
        )
