import json
import os
from functools import lru_cache
from typing import Iterator

from fastapi_utils.session import FastAPISessionMaker
from sqlalchemy.orm import Session

from api.config import APISettings, get_api_settings
from common.aws import AWS
from db.models import metadata_obj


def get_db_uri(settings: APISettings) -> str:
    """
    Generator function for dependency injection to fetch a new session.
    """
    if settings.environment == "production":
        os.environ["SQLALCHEMY_WARN_20"] = "true"
        secrets = AWS().secretsmanager()
        secrets_string = secrets.get_secret_value(
            SecretId="rds!db-10ccfcbc-6ef0-4230-84ba-1b5560354dd3-GDK5vz"
        ).get("SecretString")
        if secrets_string is None:
            raise Exception("Unable to retrieve secrets string")

        db_config = json.loads(secrets_string)

        username, password, host = (
            db_config["username"],
            db_config["password"],
            "guardy.cxk4zidqqj4p.us-east-2.rds.amazonaws.com",
        )
    else:
        username, password, host = (
            settings.DB_USERNAME,
            settings.DB_PASSWORD,
            settings.DB_HOST,
        )

    return f"postgresql://{username}:{password}@{host}:5432/guardy"


@lru_cache()
def get_fastapi_sessionmaker() -> FastAPISessionMaker:
    """This function could be replaced with a global variable if preferred"""
    return FastAPISessionMaker(get_db_uri(settings=get_api_settings()))


def get_db() -> Iterator[Session]:
    """FastAPI dependency that provides a sqlalchemy session"""
    yield from get_fastapi_sessionmaker().get_db()


def start_db() -> None:
    """Create database tables"""
    engine = get_fastapi_sessionmaker().cached_engine

    with engine.connect() as con:
        query = 'CREATE EXTENSION IF NOT EXISTS "uuid-ossp";'
        con.execute(query)

    metadata_obj.create_all(bind=engine)
