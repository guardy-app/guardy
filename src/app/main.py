"""First approach for fastapi REST API"""

from api.router import register_routes
from db import start_db
from fastapi import FastAPI
from fastapi_utils.tasks import repeat_every


def create_app() -> FastAPI:
    """Create a FastAPI instance"""
    fastapi_app = FastAPI()
    start_db()
    register_routes(fastapi_app)

    return fastapi_app


app = create_app()


@app.get("/")
async def alive() -> str:
    """Alive endpoint"""
    return "It's alive"


@app.on_event("startup")
@repeat_every(seconds=5)
def trigger_alarms() -> None:
    print("triggering alarms")
    pass
