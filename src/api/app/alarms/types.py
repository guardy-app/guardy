import uuid

from pydantic import BaseModel

from db.models.alarm import Alarm, AlarmStatus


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


class IncomingAlarm(BaseModel):
    """
    Should include all the information needed to visualize an alarm
    This includes routine details, alarm details, and user details
    """

    alarm_id: uuid.UUID

    routine_name: str
    routine_information: str
    routine_trigger_type: str

    routine_user_name: str
    routine_user_email: str

    alarm_status: str
    alarm_created_time: str
    alarm_triggered_time: str

    @classmethod
    def from_db(cls, alarm: Alarm) -> "IncomingAlarm":
        """Generate Alarm model from DB Alarm model"""
        return IncomingAlarm(
            alarm_id=alarm.id,
            routine_name=alarm.routine.name,
            routine_information=alarm.routine.information,
            routine_trigger_type=alarm.routine.trigger_type.value,
            routine_user_name=alarm.routine.user.first_name,
            routine_user_email=alarm.routine.user.email,
            alarm_status=alarm.status.value,
            alarm_created_time=alarm.created_time,
            alarm_triggered_time=alarm.triggered_time
        )
