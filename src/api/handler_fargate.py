#!/bin/python3
"""First approach for fastapi REST API"""
from api.app import create_app
from api.dependencies.db import start_db

app = create_app()


@app.on_event("startup")
async def startup_event():
    print("startup_event")
    start_db()


@app.get("/")
async def alive() -> str:
    """Alive endpoint"""
    return "It's alive"
