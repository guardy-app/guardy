# Python Guardy Backend App

### Getting started

#### Local development
1. Install it!

        cd src
        pip install pre-commit
        pre-commit install --hook-type pre-commit

2. Install a new python dependency!

        cd src
        pipenv shell
        pipenv install <dependency_name>
        pipenv lock
        # To reflect in pycharm edit Python Interpreter to rescan dependencies

3. Configure pycharm!

        Go to Pycharm -> Open -> Select guardy repo directory
        # Setup structure
        Preferences -> Python structure -> Mark guardy as source directory and exclude other directories
        # Setup Interpreter
        Open docker engine and in pycharm: Preferences -> Python Interpreter -> Add interpreter -> On Docker -> Image Pull and write down python-guardy -> Next -> Create


#### Docker config

1. Run it!

        docker-compose up

2. Get inside a docker shell

         docker run -it python-guardy /bin/bash
