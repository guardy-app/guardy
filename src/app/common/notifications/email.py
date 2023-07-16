from mypy_boto3_ses.client import SESClient


def send_email(
        ses_client: SESClient,
        recipient: str,
        html_body: str,
        subject: str,
        sender_email: str,
) -> None:
    ses_client.send_email(
        ConfigurationSetName="",
        Destination={"ToAddresses": [recipient]},
        Message={
            "Body": {
                "Html": {
                    "Charset": "UTF-8",
                    "Data": html_body,
                },
            },
            "Subject": {
                "Charset": "UTF-8",
                "Data": subject,
            },
        },
        Source=f"The Guardy Team <{sender_email}>",
    )