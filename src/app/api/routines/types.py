import enum
import uuid
from typing import List, Optional

from db.models.routine import Routine, TriggerType
from pydantic import BaseModel


class ApiTriggerType(enum.Enum):
    """Enum for API trigger types"""

    MANUAL = "MANUAL"
    SCHEDULED = "SCHEDULED"

    @classmethod
    def from_db(cls, trigger_type: TriggerType) -> "ApiTriggerType":
        """Generate ApiTriggerType from DB trigger_type"""
        trigger_types = {
            TriggerType.MANUAL: ApiTriggerType.MANUAL,
            TriggerType.SCHEDULED: ApiTriggerType.SCHEDULED,
        }
        return trigger_types[trigger_type]

    @property
    def db_type(self) -> TriggerType:
        """Convert ApiTriggerType to DB TriggerType"""
        trigger_types = {
            ApiTriggerType.MANUAL: TriggerType.MANUAL,
            ApiTriggerType.SCHEDULED: TriggerType.SCHEDULED,
        }
        return trigger_types[self]


class RoutineCreate(BaseModel):
    """Input Routine model"""

    name: str
    trigger_type: ApiTriggerType
    information: Optional[str]
    alarm_minutes: Optional[int]
    contacts: List[str]


class RoutineResponse(BaseModel):
    """Response User model"""

    id: uuid.UUID
    name: str
    trigger_type: ApiTriggerType
    information: Optional[str]
    alarm_minutes: Optional[int]
    contacts: List[str]

    @classmethod
    def from_db(cls, routine: Routine) -> "RoutineResponse":
        """Generate Routine model from DB Routine model"""
        return RoutineResponse(
            id=routine.id,
            name=routine.name,
            trigger_type=ApiTriggerType.from_db(routine.trigger_type),
            information=routine.information,
            alarm_minutes=routine.alarm_minutes,
            contacts=[contact.email for contact in routine.contacts],
        )
