import uuid

from pydantic import BaseModel
from typing import Optional


class PositionPost(BaseModel):
    """Position create model"""

    latitude: float
    longitude: float
    timestamp: int
    alarm_id: uuid.UUID
    battery_percentage: int
    event_type: Optional[str] = None
    event_sub_type: Optional[str] = None
    event_data: Optional[str] = None

    class Config:
        orm_mode = True
