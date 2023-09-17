from pydantic import BaseModel


class TokenCreate(BaseModel):
    """Input Routine model"""

    token: str


class FirebaseTokenUpdateResponse(BaseModel):
    message: str
