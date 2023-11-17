import time
import traceback

from sqlalchemy.orm import Session

from db.db_session_creator import db_session_decorator
from db.models.alarm import Alarm, AlarmStatus


@db_session_decorator
def trigger_alarms(db_session: Session) -> None:
    print("Starting trigger alarms")
    for alarm in Alarm.list_all_active(db_session):
        print(f"checking alarm {alarm.id}")
        if alarm.should_trigger():
            print(f"triggering alarm {alarm.id}")
            alarm.trigger(
                session=db_session,
                trigger_type=AlarmStatus.LOCATION_TRIGGERED
                if alarm.status == AlarmStatus.LOCATION_TRIGGERED_HOLD
                else AlarmStatus.TIME_TRIGGERED,
                set_execution_time=alarm.status != AlarmStatus.LOCATION_TRIGGERED_HOLD,
            )
            print(f"triggered alarm {alarm.id}")

    print("Finished trigger alarms")


def handler(event, context):
    try:
        print("triggering alarms")
        trigger_alarms()
    except Exception:
        print("Error while triggering alarms handler")
        print(traceback.format_exc())
        exit(1)


if __name__ == "__main__":
    try:
        print("triggering alarms")
        while True:
            time.sleep(20)
            trigger_alarms()
    except Exception:
        print("Error while triggering alarms main")
        print(traceback.format_exc())
        exit(1)
