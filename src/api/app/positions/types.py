import datetime
import uuid

from pydantic import BaseModel


class PositionPost(BaseModel):
    """Position create model"""

    latitude: str
    longitude: str
    timestamp: datetime.datetime
    alarm_id: uuid.UUID

    class Config:
        orm_mode = True
