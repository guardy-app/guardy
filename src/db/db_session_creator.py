import json
import os
from functools import partial, wraps
from typing import Any, Callable

import sqlalchemy
from mypy_boto3_secretsmanager.client import SecretsManagerClient
from sqlalchemy.orm import Session, sessionmaker

from common.aws import AWS
from db.models import metadata_obj


def get_db_uri(
    environment: str,
    secret_id: str,
    proxy_endpoint: str,
    secrets_client: SecretsManagerClient,
) -> str:
    if environment == "production":
        secrets_string = secrets_client.get_secret_value(SecretId=secret_id).get(
            "SecretString"
        )
        if secrets_string is None:
            raise Exception("Unable to retrieve secrets string")

        db_config = json.loads(secrets_string)
        return "postgresql://{}:{}@{}/{}".format(
            db_config["username"],
            db_config["password"],
            proxy_endpoint,
            db_config["dbname"],
        )

    return f"postgresql://{os.environ['DB_USERNAME']}:{os.environ['DB_PASSWORD']}@{os.environ['DB_HOST']}:5432/guardy"


def get_db_session_proxy(
    postgres_url: str,
    create_engine: bool = False,
    **kwargs: Any,
) -> Session:
    # https://docs.sqlalchemy.org/en/14/changelog/migration_20.html#migration-to-2-0-step-two-turn-on-removedin20warnings
    os.environ["SQLALCHEMY_WARN_20"] = "true"
    engine = sqlalchemy.create_engine(postgres_url, **kwargs)
    if create_engine:
        metadata_obj.create_all(bind=engine)
    session_maker = sessionmaker(bind=engine)
    return session_maker()


def db_session_decorator(func: Any = None, *args: Any, **kwargs: Any) -> Callable:
    if func is None:
        return partial(db_session_decorator, *args, **kwargs)

    @wraps(func)
    def wrapper(*args: Any, **kwargs: Any) -> Callable:
        secrets_client: SecretsManagerClient = AWS().secretsmanager()
        print("Getting db uri")
        postgres_url = get_db_uri(
            environment=os.environ["environment"],
            secret_id=os.environ["db_secret_id"],
            proxy_endpoint=os.environ["db_endpoint"],
            secrets_client=secrets_client,
        )
        print(postgres_url)

        kwargs["db_session"] = get_db_session_proxy(
            postgres_url=postgres_url,
            create_engine=True,
            # echo=True,
        )
        print("Got db session")

        try:
            response = func(*args, **kwargs)
        except Exception as e:
            kwargs["db_session"].rollback()
            kwargs["db_session"].close()
            raise e

        kwargs["db_session"].close()

        return response

    return wrapper
