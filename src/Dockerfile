FROM tiangolo/uvicorn-gunicorn-fastapi:python3.8


WORKDIR /app

COPY Pipfile Pipfile.lock ./

RUN python -m pip install --upgrade pip
RUN pip install pipenv && pipenv install --dev --system --deploy

COPY . /app

EXPOSE 5432
