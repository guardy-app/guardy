"""First approach for fastapi REST API"""
from api import start_db
from api.router import register_routes
from fastapi import FastAPI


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
