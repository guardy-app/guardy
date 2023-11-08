from pydantic import BaseSettings


class APIEnvironment(BaseSettings):
    environment: str
    SSL_SECRET_KEY: str
    db_secret_id: str
    db_endpoint: str
    SQLALCHEMY_WARN_20: bool = False
    SSL_ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 300000


def get_api_environment() -> APIEnvironment:
    return APIEnvironment()
