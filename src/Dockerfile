FROM tiangolo/uvicorn-gunicorn-fastapi:python3.10

WORKDIR /app

COPY ./requirements.txt .

RUN apt-get update \
    && apt-get -y install libpq-dev gcc \
    && pip install psycopg2


RUN pip install -r requirements.txt

COPY ./app /app


# Set the environment variables for the database credentials
ENV DB_USERNAME="postgres"
ENV DB_PASSWORD="3ZwpA%<fP12p7jde?DZOphM+W0f*"
ENV DB_HOST="guardy.cxk4zidqqj4p.us-east-2.rds.amazonaws.com"
ENV DB_PORT="5432"
ENV DB_NAME="guardy"

EXPOSE 80
CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "80", "--reload"]
