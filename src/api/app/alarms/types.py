import datetime
import uuid
from typing import List, Optional

from db.models.alarm import Alarm, AlarmStatus
from db.models.alarm_sensible_data import AlarmSensibleData
from db.models.viewed_alarm import ViewedAlarm
from pydantic import BaseModel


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
        return AlarmResponse(
            id=alarm.id,
            status=alarm.status,
            minutes_until_activation=alarm.minutes_until_activation,
        )


class IncomingAlarm(BaseModel):
    """
    Should include all the information needed to visualize an alarm
    This includes routine details, alarm details, and user details
    """

    alarm_id: uuid.UUID
    alarm_created_time: datetime.datetime
    routine_name: str
    routine_user_name: str
    routine_user_last_name: str
    routine_user_email: str
    routine_is_time_based: bool
    routine_is_location_based: bool
    routine_share_location_history: bool
    routine_share_events: bool
    alarm_status: str
    execution_time: datetime.datetime
    encrypted_data: str
    encrypted_secret_key: str
    encrypted_iv: str

    @classmethod
    def from_db(
        cls, alarm: Alarm, alarm_sensible_data: AlarmSensibleData
    ) -> "IncomingAlarm":
        """Generate Alarm model from DB Alarm model"""
        return IncomingAlarm(
            alarm_id=alarm.id,
            alarm_created_time=alarm.created_time,
            routine_name=alarm.routine.name,
            routine_user_name=alarm.routine.user.first_name,
            routine_user_last_name=alarm.routine.user.last_name,
            routine_user_email=alarm.routine.user.email,
            routine_is_time_based=alarm.routine.is_time_based,
            routine_is_location_based=alarm.routine.is_location_based,
            routine_share_location_history=alarm.routine.share_location_history,
            routine_share_events=alarm.routine.share_events,
            alarm_status=alarm.status.value,
            execution_time=alarm.execution_time,
            encrypted_data=alarm_sensible_data.encrypted_data,
            encrypted_secret_key=alarm_sensible_data.encrypted_secret_key,
            encrypted_iv=alarm_sensible_data.encrypted_iv,
        )


class AlarmSensibleDataPost(BaseModel):
    """Input Alarm model"""

    friend_id: uuid.UUID
    alarm_id: uuid.UUID

    encrypted_data: str
    encrypted_secret_key: str
    encrypted_iv: str


class EncryptedUserLiveDataPost(BaseModel):
    """Input Alarm model"""

    created_time: Optional[datetime.datetime]
    friend_id: uuid.UUID
    alarm_id: uuid.UUID

    encrypted_data: str
    encrypted_secret_key: str
    encrypted_iv: str
    is_in_zone: bool

    class Config:
        orm_mode = True


class UserLiveDataRequest(BaseModel):
    alarm_id: uuid.UUID
    ignore_uuids: List[uuid.UUID]


class ViewedAlarmsResponse(BaseModel):
    friends_ids: List[uuid.UUID]

    @classmethod
    def from_db(cls, viewed_alarms: List[ViewedAlarm]) -> "ViewedAlarmsResponse":
        return ViewedAlarmsResponse(
            friends_ids=[viewed_alarm.friend_id for viewed_alarm in viewed_alarms]
        )
