import enum
import uuid

from db.models.alarm import Alarm, AlarmStatus
from pydantic import BaseModel


class AlarmCreate(BaseModel):
    """Input Alarm model"""

    routine_id: uuid.UUID


class AlarmResponse(BaseModel):
    """Response Alarm model"""

    id: uuid.UUID
    status: AlarmStatus

    @classmethod
    def from_db(cls, alarm: Alarm) -> "AlarmResponse":
        """Generate Alarm model from DB Alarm model"""
        return AlarmResponse(id=alarm.id, status=alarm.status)
