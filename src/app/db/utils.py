"""Initial Database"""
import json
import os
from functools import lru_cache

from api.settings import settings
from common.aws import AWS
from fastapi_utils.session import FastAPISessionMaker


def get_db_uri() -> str:
    """
    Generator function for dependency injection to fetch a new session.
    """
    if os.environ["environment"] == "production":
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
    return FastAPISessionMaker(get_db_uri())
