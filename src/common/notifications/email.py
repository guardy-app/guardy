import smtplib
from email import encoders
from email.mime.base import MIMEBase
from email.mime.multipart import MIMEMultipart
from email.mime.text import MIMEText
from typing import List


def send_email(
    recipient: str,
    html_body: str,
    subject: str,
) -> None:
    email = "guaryapp@gmail.com"
    # pwd = "guardyappadmin"
    # pwd = "kwcyuqqbuwdxlxej"
    pwd = "kapcqxkofqdopesx"

    s = smtplib.SMTP("smtp.gmail.com", 587)
    s.starttls()
    s.login(email, pwd)
    s.sendmail(email, recipient, html_body)
    s.quit()


def sendEmail(
    *,
    subject: str,
    html_body: str,
    recepientsMailList: List[str],
    smtpHost: str = "smtp.gmail.com",
    smtpPort: int = 587,
    mailUname: str = "guardyapp@gmail.com",
    mailPwd: str = "kapcqxkofqdopesx",
    fromEmail: str = "guaryapp@gmail.com",
):
    # create message object
    msg = MIMEMultipart()
    msg["From"] = fromEmail
    msg["To"] = ",".join(recepientsMailList)
    msg["Subject"] = subject
    # msg.attach(MIMEText(mailContentText, 'plain'))
    msg.attach(MIMEText(html_body, "html"))

    # Send message object as email using smptplib
    s = smtplib.SMTP(smtpHost, smtpPort)
    s.starttls()
    s.login(mailUname, mailPwd)
    msgText = msg.as_string()
    sendErrs = s.sendmail(fromEmail, recepientsMailList, msgText)
    s.quit()

    # check if errors occured and handle them accordingly
    if not len(sendErrs.keys()) == 0:
        raise Exception("Errors occurred while sending email", sendErrs)
