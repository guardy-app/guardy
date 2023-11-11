FROM --platform=linux/amd64 public.ecr.aws/lambda/python:3.9

COPY . ./

RUN ls -las ./

RUN python -m pip install --upgrade pip
RUN pip install pipenv && pipenv install --dev --system --deploy

CMD ["tasks.trigger_alarms.handler"]
