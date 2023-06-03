"""Initial Database"""
import os
from typing import Type

from sqlalchemy import create_engine
from sqlalchemy.ext.declarative import DeclarativeMeta
from sqlalchemy.orm import Session, sessionmaker

# Retrieve database credentials from AWS Secrets Manager
# Assuming you have already created a secret with the following key-value pairs:
#   - db_user: the username for the database
#   - db_password: the password for the database
db_username = os.environ.get("DB_USERNAME")
db_password = os.environ.get("DB_PASSWORD")
db_host = os.environ.get("DB_HOST")
db_port = os.environ.get("DB_PORT")
db_name = os.environ.get("DB_NAME")

DATABASE_URL = f"postgresql://{db_username}:{db_password}@{db_host}:{db_port}/{db_name}"
# Construct the database URL
engine = create_engine(DATABASE_URL)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)


def get_db() -> Session:
    """Function to get DB session instance"""
    db_session: Type[DeclarativeMeta] = SessionLocal()
    try:
        yield db_session
    except Exception as exception:  # pylint: disable=W0718:
        print(exception)
        db_session.rollback()
    finally:
        db_session.close()
