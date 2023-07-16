from settings import GuardySettings


class APISettings(GuardySettings):
    SSL_SECRET_KEY: str
    SSL_ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 30


settings = APISettings()
