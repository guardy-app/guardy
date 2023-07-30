from functools import lru_cache
from typing import Iterator

from api.settings import settings
from db.models import metadata_obj
from db.utils import get_db_uri
from fastapi_utils.session import FastAPISessionMaker
from sqlalchemy.orm import Session


@lru_cache()
def get_fastapi_sessionmaker() -> FastAPISessionMaker:
    """This function could be replaced with a global variable if preferred"""
    return FastAPISessionMaker(get_db_uri(settings=settings))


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
