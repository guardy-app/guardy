import time
import traceback

from sqlalchemy.orm import Session

import db.models
from common.aws import AWS
from db.db_session_creator import db_session_decorator
from db.models.alarm import Alarm, AlarmStatus


@db_session_decorator
def trigger_alarms(aws: AWS, db_session: Session) -> None:
    ses_client = aws.ses()
    print("Starting trigger alarms")
    for alarm in Alarm.list_all_active(db_session):
        print(f"checking alarm {alarm.id}")
        if alarm.should_trigger():
            print(f"triggering alarm {alarm.id}")
            alarm.trigger(
                session=db_session,
                ses_client=ses_client,
                trigger_type=AlarmStatus.TIME_TRIGGERED,
            )
            print(f"triggered alarm {alarm.id}")

    print("Finished trigger alarms")


def handler(event, context):
    try:
        aws = AWS()
        print("triggering alarms")
        trigger_alarms(aws=aws)
    except Exception:
        print("Error while triggering alarms handler")
        print(traceback.format_exc())
        exit(1)


if __name__ == "__main__":
    try:
        aws = AWS()
        print("triggering alarms")
        while True:
            time.sleep(20)
            trigger_alarms(aws=aws)
    except Exception:
        print("Error while triggering alarms main")
        print(traceback.format_exc())
        exit(1)
