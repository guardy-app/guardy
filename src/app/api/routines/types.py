import enum
import uuid
from typing import List, Optional

from db.models.routine import Routine, TriggerType
from pydantic import BaseModel
from sqlalchemy.orm import Session


class RoutineCreate(BaseModel):
    """Input Routine model"""

    name: str
    trigger_type: TriggerType
    information: Optional[str]
    alarm_minutes: Optional[int]
    friends_ids: List[uuid.UUID]
    is_favourite: bool


class RoutinePatch(BaseModel):
    """Input Routine model"""

    name: Optional[str]
    trigger_type: Optional[TriggerType]
    information: Optional[str]
    alarm_minutes: Optional[int]
    is_favourite: Optional[bool]


class RoutineResponse(BaseModel):
    """Response User model"""

    id: uuid.UUID
    name: str
    trigger_type: TriggerType
    information: Optional[str]
    alarm_minutes: Optional[int]
    is_favourite: bool
    friends_ids: List[uuid.UUID]

    @classmethod
    def from_db(cls, routine: Routine, session: Session) -> "RoutineResponse":
        return cls(
            id=routine.id,
            name=routine.name,
            trigger_type=routine.trigger_type,
            information=routine.information,
            alarm_minutes=routine.alarm_minutes,
            is_favourite=routine.is_favourite,
            friends_ids=[
                friend.id for friend in routine.associated_friends(session=session)
            ],
        )


class RoutineFriendAssociationCreate(BaseModel):
    """Input RoutineFriendAssociationCreate model"""

    friend_id: uuid.UUID
    routine_id: uuid.UUID
