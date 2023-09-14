import json
import os
from functools import partial, wraps
from typing import Any, Callable

import sqlalchemy
from mypy_boto3_secretsmanager.client import SecretsManagerClient
from sqlalchemy.orm import Session, sessionmaker

from common.aws import AWS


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
    environment: str,
    secrets_client: SecretsManagerClient,
    secret_id: str,
    proxy_endpoint: str,
    **kwargs: Any,
) -> Session:
    postgres_url = get_db_uri(
        environment=environment,
        secret_id=secret_id,
        proxy_endpoint=proxy_endpoint,
        secrets_client=secrets_client,
    )

    # https://docs.sqlalchemy.org/en/14/changelog/migration_20.html#migration-to-2-0-step-two-turn-on-removedin20warnings
    os.environ["SQLALCHEMY_WARN_20"] = "true"
    engine = sqlalchemy.create_engine(postgres_url, **kwargs)
    session_maker = sessionmaker(bind=engine)
    return session_maker()


def db_session_decorator(func: Any = None, *args: Any, **kwargs: Any) -> Callable:
    db_session_kwargs = kwargs

    if func is None:
        return partial(db_session_decorator, *args, **kwargs)

    @wraps(func)
    def wrapper(*args: Any, **kwargs: Any) -> Callable:
        environment = os.environ["environment"]
        db_secret_id = os.environ["db_secret_id"]
        db_endpoint = os.environ["db_endpoint"]
        secrets_client: SecretsManagerClient = AWS().secretsmanager()
        kwargs["db_session"] = get_db_session_proxy(
            environment=environment,
            secret_id=db_secret_id,
            proxy_endpoint=db_endpoint,
            secrets_client=secrets_client,
            echo=True,
        )

        try:
            response = func(*args, **kwargs)
        except Exception as e:
            kwargs["db_session"].rollback()
            kwargs["db_session"].close()
            raise e

        kwargs["db_session"].close()

        return response

    return wrapper
