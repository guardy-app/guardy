import time
import traceback

import sqlalchemy
from pydantic import BaseSettings
from sqlalchemy.orm import Session, sessionmaker

from api.dependencies.db import get_db_uri
from common.aws import AWS
from db.models.alarm import Alarm


class TriggerAlarmSettings(BaseSettings):
    environment: str
    DB_USERNAME: str
    DB_PASSWORD: str
    DB_HOST: str
    SQLALCHEMY_WARN_20: bool = False
    sender_email: str = "tomasortiz@frba.utn.edu.ar"


settings = TriggerAlarmSettings()


def trigger_alarms() -> None:
    postgres_url = get_db_uri(settings=settings)
    engine = sqlalchemy.create_engine(postgres_url)
    session_maker = sessionmaker(bind=engine)
    session: Session = session_maker()
    aws: AWS = AWS()
    ses_client = aws.ses()
    while True:
        time.sleep(5)
        print("Starting trigger alarms")
        for alarm in Alarm.list_all_active(session):
            print(f"checking alarm {alarm.id}")
            if alarm.should_trigger():
                print(f"triggering alarm {alarm.id}")
                alarm.trigger(
                    session=session,
                    ses_client=ses_client,
                    sender_email=settings.sender_email,
                )
                print(f"triggered alarm {alarm.id}")

        print("Finished trigger alarms")


if __name__ == "__main__":
    try:
        print("triggering alarms")
        trigger_alarms()
        exit(0)
    except Exception:
        print(traceback.format_exc())
        exit(1)
