from fastapi import FastAPI
from starlette.middleware.cors import CORSMiddleware

from api.router import register_routes


def create_app() -> FastAPI:
    """Create a FastAPI instance"""
    fastapi_app = FastAPI()
    register_routes(fastapi_app)
    fastapi_app.add_middleware(
        CORSMiddleware,
        allow_origins=["*"],
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    return fastapi_app
