import os
from typing import Any, Literal

import boto3
from mypy_boto3_ecs.client import ECSClient
from mypy_boto3_s3.client import S3Client
from mypy_boto3_secretsmanager.client import SecretsManagerClient
from mypy_boto3_ses.client import SESClient
from mypy_boto3_sns.client import SNSClient
from mypy_boto3_sqs.client import SQSClient

AwsService = Literal[
    "ecs",
    "sns",
    "s3",
    "sqs",
    "secretsmanager",
    "ses",
]


class AWS:
    def __init__(self) -> None:
        self.clients: dict[str, Any] = {}
        if os.environ["environment"] == "production":
            self.session = boto3.session.Session()
        else:
            self.session = boto3.session.Session(
                aws_access_key_id=os.environ.get("AWS_ACCESS_KEY_ID"),
                aws_secret_access_key=os.environ.get("AWS_SECRET_ACCESS_KEY"),
            )

    def client(self, service: AwsService, **kw: Any) -> Any:
        return self.clients.setdefault(service, self.session.client(service, **kw))

    def ecs(self, **kw: Any) -> ECSClient:
        return self.client("ecs", **kw)

    def sns(self, **kw: Any) -> SNSClient:
        return self.client("sns", **kw)

    def s3(self, **kw: Any) -> S3Client:
        return self.client("s3", **kw)

    def sqs(self, **kw: Any) -> SQSClient:
        return self.client("sqs", **kw)

    def secretsmanager(self, **kw: Any) -> SecretsManagerClient:
        return self.client("secretsmanager", **kw)

    def ses(self, **kw: Any) -> SESClient:
        return self.client("ses", **kw)
