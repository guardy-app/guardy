"""First approach for fastapi REST API"""
from api import get_db, start_db
from api.router import register_routes
from common.aws import AWS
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
