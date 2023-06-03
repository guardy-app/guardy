"""First approach for fastapi REST API"""
import uuid

from fastapi import Depends, FastAPI
from pydantic import BaseModel
from sqlalchemy.orm import Session

from .database import engine, get_db
from .models import Base, User

app = FastAPI()

Base.metadata.create_all(bind=engine)


class UserCreate(BaseModel):
    """Input User model"""

    phone: str


class UserResponse(BaseModel):
    """Response User model"""

    id: uuid.UUID
    phone: str

    @classmethod
    def from_db(cls, user: User) -> "UserResponse":
        """Generate User model from DB User model"""
        return UserResponse(id=user.id, phone=user.phone)


@app.get("/")
async def alive() -> str:
    """Alive endpoint"""
    return "It's alive"


@app.get("/users/{user_id}", response_model=UserCreate)
async def read_user(
    user_id: str, db_session: Session = Depends(get_db)
) -> UserResponse:
    """Normal Get User"""
    user = db_session.query(User).filter(User.id == uuid.UUID(user_id)).first()
    return UserResponse.from_db(user=user)


@app.post("/users/", response_model=UserResponse)
async def create_user(
    user: UserCreate, db_session: Session = Depends(get_db)
) -> UserResponse:
    """Generate a new user"""
    db_user = User(phone=user.phone, id=uuid.uuid4())
    db_session.add(db_user)
    db_session.commit()
    db_session.refresh(db_user)
    return UserResponse.from_db(user=db_user)
