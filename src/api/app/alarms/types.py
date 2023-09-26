import uuid

from pydantic import BaseModel

from db.models.alarm import Alarm, AlarmStatus


class AlarmCreate(BaseModel):
    """Input Alarm model"""

    routine_id: uuid.UUID
    minutes_until_activation: int


class AlarmResponse(BaseModel):
    """Response Alarm model"""

    id: uuid.UUID
    minutes_until_activation: int
    status: AlarmStatus

    @classmethod
    def from_db(cls, alarm: Alarm) -> "AlarmResponse":
        """Generate Alarm model from DB Alarm model"""
        return AlarmResponse(id=alarm.id, status=alarm.status, minutes_until_activation=alarm.minutes_until_activation)


class IncomingAlarm(BaseModel):
    """
    Should include all the information needed to visualize an alarm
    This includes routine details, alarm details, and user details
    """

    alarm_id: uuid.UUID

    routine_name: str

    routine_user_name: str
    routine_user_email: str
    routine_user_last_name: str

    alarm_status: str


    @classmethod
    def from_db(cls, alarm: Alarm) -> "IncomingAlarm":
        """Generate Alarm model from DB Alarm model"""
        return IncomingAlarm(
            alarm_id=alarm.id,
            routine_name=alarm.routine.name,
            routine_user_name=alarm.routine.user.first_name,
            routine_user_last_name=alarm.routine.user.last_name,
            routine_user_email=alarm.routine.user.email,
            alarm_status=alarm.status.value,
        )


class AlarmSensibleDataPost(BaseModel):
    """Input Alarm model"""

    friend_id: uuid.UUID
    alarm_id: uuid.UUID

    encrypted_data: bytes
    encrypted_secret_key: bytes
    encrypted_iv: bytes
