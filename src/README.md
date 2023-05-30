# Python Guardy Backend App

### Getting started

#### Local development
1. Install it!

        cd src
        mkdir .venv
        pipenv install --dev
        pre-commit install --hook-type pre-commit

2. Run it!

        pipenv shell
        python app.py

3. To install a new python dependency just run

        pipenv install <dependency_name>

#### Docker config

1. Build the Docker image:

        docker build -t python-guardy .

2. Run the Docker container:

        docker run -d -p 5000:5000 python-guardy
