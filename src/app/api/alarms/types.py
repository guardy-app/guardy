import enum
import uuid

from db.models.alarm import Alarm, AlarmStatus
from pydantic import BaseModel


class ApiAlarmStatus(enum.Enum):
    """Enum for API alarm statuses"""

    ACTIVE = "ACTIVE"
    CANCELED = "CANCELED"
    TRIGGERED = "TRIGGERED"

    @classmethod
    def from_db(cls, alarm_status: AlarmStatus) -> "ApiAlarmStatus":
        """Generate ApiAlarmStatus from DB alarm_status"""
        alarm_statuses = {
            AlarmStatus.ACTIVE: ApiAlarmStatus.ACTIVE,
            AlarmStatus.CANCELED: ApiAlarmStatus.CANCELED,
            AlarmStatus.TRIGGERED: ApiAlarmStatus.TRIGGERED,
        }
        return alarm_statuses[alarm_status]


class AlarmCreate(BaseModel):
    """Input Alarm model"""

    routine_id: uuid.UUID


class AlarmResponse(BaseModel):
    """Response Alarm model"""

    id: uuid.UUID
    status: ApiAlarmStatus

    @classmethod
    def from_db(cls, alarm: Alarm) -> "AlarmResponse":
        """Generate Alarm model from DB Alarm model"""
        return AlarmResponse(id=alarm.id, status=ApiAlarmStatus.from_db(alarm.status))
