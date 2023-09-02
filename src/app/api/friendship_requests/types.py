import datetime
import uuid

from db.models.friendship_request import (FriendshipRequest,
                                          FriendshipRequestStatus)
from db.models.user import User
from pydantic import BaseModel, EmailStr


class FriendshipRequestCreate(BaseModel):
    """Input Contact model"""

    email: EmailStr


class FriendshipRequestResponse(BaseModel):
    """Response Contact model"""

    friend_email: EmailStr
    status: FriendshipRequestStatus
    updated_time: datetime.datetime

    class Config:
        orm_mode = True


class FriendshipToAcceptRequestResponse(BaseModel):
    """Response Contact model"""

    friendship_request_id: uuid.UUID
    from_email: EmailStr
    from_first_name: str
    from_last_name: str
    created_at: datetime.datetime
    status: FriendshipRequestStatus

    @classmethod
    def from_req(
        cls, friendship_request: FriendshipRequest
    ) -> "FriendshipToAcceptRequestResponse":
        return cls(
            friendship_request_id=friendship_request.id,
            from_email=friendship_request.user.email,
            from_first_name=friendship_request.user.first_name,
            from_last_name=friendship_request.user.last_name,
            created_at=friendship_request.created_time,
            status=friendship_request.status,
        )
