"""First approach for fastapi REST API"""
from api.router import register_routes
from db import get_db, start_db
from db.models.alarm import Alarm
from fastapi import Depends, FastAPI
from fastapi_utils.tasks import repeat_every
from sqlalchemy.orm import Session


def create_app() -> FastAPI:
    """Create a FastAPI instance"""
    fastapi_app = FastAPI()
    register_routes(fastapi_app)

    return fastapi_app


app = create_app()


@app.on_event("startup")
async def startup_event():
    print("startup_event")
    start_db()


@app.get("/")
async def alive() -> str:
    """Alive endpoint"""
    return "It's alive"


@app.on_event("startup")
@repeat_every(seconds=5)
def trigger_alarms(session: Session = Depends(get_db)) -> None:
    print("triggering alarms")
    for alarm in Alarm.list_all_active(session):
        if alarm.should_trigger():
            alarm.trigger(session=session)
            print(f"triggered alarm {alarm.id}")

    pass
