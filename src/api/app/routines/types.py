import uuid
from typing import List, Optional

from pydantic import BaseModel
from sqlalchemy.orm import Session

from db.models.routine import Routine


class RoutineCreate(BaseModel):
    """Input Routine model"""

    name: str
    friends_ids: List[uuid.UUID]
    is_time_based: bool
    is_location_based: bool
    is_favourite: bool
    share_location_history: bool
    share_events: Optional[bool]


class RoutinePatch(BaseModel):
    """Input Routine model"""

    name: Optional[str]
    is_time_based: Optional[bool]
    is_location_based: Optional[bool]
    is_favourite: Optional[bool]
    share_location_history: Optional[bool]
    share_events: Optional[bool]


class RoutineResponse(BaseModel):
    """Response User model"""

    id: uuid.UUID
    name: str
    is_time_based: bool
    is_location_based: bool
    is_favourite: bool
    share_location_history: bool
    share_events: bool
    friends_ids: List[uuid.UUID]

    @classmethod
    def from_db(cls, routine: Routine, session: Session) -> "RoutineResponse":
        return cls(
            id=routine.id,
            name=routine.name,
            is_time_based=routine.is_time_based,
            is_location_based=routine.is_location_based,
            is_favourite=routine.is_favourite,
            share_location_history=routine.share_location_history,
            share_events=routine.share_events,
            friends_ids=[
                friend.id for friend in routine.associated_friends(session=session)
            ],
        )


class RoutineFriendAssociationCreate(BaseModel):
    """Input RoutineFriendAssociationCreate model"""

    friend_id: uuid.UUID
    routine_id: uuid.UUID
