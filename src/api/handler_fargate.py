#!/bin/python3
"""First approach for fastapi REST API"""
from api.app import create_app

app = create_app()


@app.get("/")
async def alive() -> str:
    """Alive endpoint"""
    return "It's alive"
