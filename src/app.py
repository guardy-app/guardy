"""First approach for fastapi REST API"""
from fastapi import FastAPI

app = FastAPI()


# Read all items
@app.get("/alive")
def alive() -> str:
    """Method to ensure application is live"""
    return "I'm alive"
