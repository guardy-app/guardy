from pydantic import BaseSettings


class APISettings(BaseSettings):
    environment: str
    DB_USERNAME: str
    DB_PASSWORD: str
    SSL_SECRET_KEY: str
    DB_HOST: str
    SQLALCHEMY_WARN_20: bool = False
    sender_email: str = "tomasortiz@frba.utn.edu.ar"
    SSL_ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 3600


def get_api_settings() -> APISettings:
    return APISettings()


settings = get_api_settings()
