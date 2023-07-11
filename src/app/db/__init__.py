from typing import Iterator

from db.models import metadata_obj
from db.utils import get_fastapi_sessionmaker
from sqlalchemy.orm import Session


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
