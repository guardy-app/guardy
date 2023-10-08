from functools import lru_cache
from typing import Generator

from fastapi import Depends
from fastapi_utils.session import FastAPISessionMaker
from sqlalchemy.orm import Session

from api.config import APIEnvironment, get_api_environment
from common.aws import AWS
from db.db_session_creator import get_db_session_proxy, get_db_uri
from db.models import metadata_obj


def get_db(
    env: APIEnvironment = Depends(get_api_environment), aws: AWS = Depends(AWS)
) -> Generator[Session, None, None]:
    """
    Generator function for dependency injection to fetch a new session.
    """
    secrets = aws.secretsmanager()

    postgres_url = get_db_uri(
        environment=env.environment,
        secret_id=env.db_secret_id,
        proxy_endpoint=env.db_endpoint,
        secrets_client=secrets,
    )

    session = get_db_session_proxy(
        postgres_url=postgres_url,
        echo=True,
    )

    try:
        yield session
    finally:
        session.close()


@lru_cache()
def get_fastapi_sessionmaker() -> FastAPISessionMaker:
    """This function could be replaced with a global variable if preferred"""
    env = get_api_environment()
    postgres_url = get_db_uri(
        environment=env.environment,
        secret_id=env.db_secret_id,
        proxy_endpoint=env.db_endpoint,
        secrets_client=AWS().secretsmanager(),
    )
    return FastAPISessionMaker(postgres_url)


def start_db() -> None:
    """Create database tables"""
    engine = get_fastapi_sessionmaker().cached_engine

    with engine.connect() as con:
        query = 'CREATE EXTENSION IF NOT EXISTS "uuid-ossp";'
        con.execute(query)

    metadata_obj.create_all(bind=engine)
