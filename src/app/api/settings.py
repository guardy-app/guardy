from pydantic import BaseSettings


class Settings(BaseSettings):
    environment: str
    DB_USERNAME: str
    DB_PASSWORD: str
    DB_HOST: str
    SSL_SECRET_KEY: str
    SSL_ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 30
    SQLALCHEMY_WARN_20: bool = False


settings = Settings()
