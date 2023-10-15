import uuid

from pydantic import BaseModel


class PositionPost(BaseModel):
    """Position create model"""

    latitude: float
    longitude: float
    timestamp: int
    alarm_id: uuid.UUID

    class Config:
        orm_mode = True
