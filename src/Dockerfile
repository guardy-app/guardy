FROM tiangolo/uvicorn-gunicorn-fastapi:python3.8


WORKDIR /app

COPY Pipfile Pipfile.lock ./

RUN mkdir ./.aws
COPY credentials ./.aws/credentials

RUN python -m pip install --upgrade pip
RUN pip install pipenv && pipenv install --dev --system --deploy



COPY ./app /app

RUN adduser -u 5678 --disabled-password --gecos "" appuser && chown -R appuser /app
USER appuser

EXPOSE 80
EXPOSE 5432
