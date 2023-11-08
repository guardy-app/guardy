import json
import firebase_admin
from firebase_admin import messaging

# TODO: move to env or AWS secret manager
firebase_config = {
    "type": "service_account",
    "project_id": "guardy-ba594",
    "private_key_id": "e5e9ee1ba6ec2874ecf2514ae37eac252076c0ab",
    "private_key": "-----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC10yPXqfSJj9D9\ntcH1No2oZFLi1p2Xot/TqhQeXnpt1cCybTcZHEl7oq8PZ17Hrqo/IvIGxtUp+hmQ\nezZa019GPjfjbI3u10u8NcVFXa1zcQ1j2czE9+0WL0PYuUfJUAW/ogr8HVpvjaSD\n0JB8z6plwLBd7qG25H43nlL1NfDQpQ5Vd1gFE+QWGnjT7la+pzlq4WuHr1PDUGxZ\nkQ7moHrPVERiOd5SoGvmLNu6bo1ywdqx37Sgx/nJbeqyFWcjbM/QQ/36AWbAPYcb\naaVJKH3e/o0Ydvq7P7HbXISVuO/Pjo9mo1W0wOJwEckz39tEEC20325vNrHoX4y4\nkrUw7IiLAgMBAAECggEAQLxvbvoSWCXttV8QswMc1X7+qcfarSHuyhgseJGPympH\n5N8Qtm6FVTEbXgMiUjsEX11MSZBiVcM3deMAe771FXfSgzTjpc1eqCCG34cWWds+\n9rWVe+1/qp3ibJevEOReX5fMjG3RBJWsJMhNoTp4wyijQpZTWmAo9hl3FNoDJu15\nonOQ4YBgreUtSzeQ/6x6UWVXWCv08CZjXPQOzdLwYOKGEfqPBo66reGwf0IB8ygk\nwUaRIBWtamf8+gN0qqX17/Mw4TiJGF+0NqtaAbIDOjaBLkqks/Si/He5x1ZHgnKS\n3PgBXu4Dd33wItDegwIDjmLg8yRap+573CxCxV+PxQKBgQD+TQ8RoDEc/JydvZJJ\nzjDAfECdy4z6jOJUxdW8To7BX1QgW9YZBulDCFWJiMNJwx98P7FQ9LMeTkxYvBoF\nqiOcaSJEGgikZH1nrIfOpZKHijgReijue4zo/TmCnSp9u4PraJsZmYWwTHgX12yt\nLb0iHFN8k5qvVfXp5ytsAPWXPwKBgQC3Ch9EmXrLdpL6pGE3Nvs8nlfyHaIdOFix\nPPGYVxa4N1RAyUzCG3i9s+NaPJGpFNxCnjpHI7iBiXSNofVnpkXG29la/Xl/wgAL\n4MqgaZ+6QrKN+cZjHQfaBTFDI9quhb9q6Gzv5QR/078WVrIFNC1aPr8zAADnoO6D\nJyd6JUIntQKBgB2Caa487ZYUhkQTvIcOA0BC6uiktz5X3OfDcVMBtrUfz85Vedm7\noJPjwrFMCoVjvCKZ7YSccLCim19srIRdwvYiiRRoBPq2oorGTZggRImv82OrzlYm\nRiq/P841WLnwaZWGtQDafNYBeaoimHzcIudzbAi3xCp2iivTZImK7vTXAoGAOQud\njRqsS4cL7bOXXMb07AKJdDrKEINEGRDeVtUljoon5v0VwBUhvzW2MKRZ3TFUKCr6\nDLvUQALf4VhNjF0kuAJCrnn7CNckfo8zd2UT08//qAHlU3Rzwv4FSWB+QhALBT2k\n3espSNFsZ4DjgH2veMW/fxyMK6RbUWK9ifLcuFUCgYEAzU5lpyzM55tdtmSkRpzw\nR7ZAtf0QEzjszqoQM0p2Rzp6/mctjUnwf1OfHveEZXWoP9QmEikiBmIqOyIkHR/w\ni4NvMKEcVAHQdAR6QFyTyzyccd4iNwlOldiIPsIVqncLUfszK+kkGKOcja2AuwcZ\n4ztTS12SGqwVnrYSUpVdQ9M=\n-----END PRIVATE KEY-----\n",
    "client_email": "firebase-adminsdk-jxm0n@guardy-ba594.iam.gserviceaccount.com",
    "client_id": "103763634049916273397",
    "auth_uri": "https://accounts.google.com/o/oauth2/auth",
    "token_uri": "https://oauth2.googleapis.com/token",
    "auth_provider_x509_cert_url": "https://www.googleapis.com/oauth2/v1/certs",
    "client_x509_cert_url": "https://www.googleapis.com/robot/v1/metadata/x509/firebase-adminsdk-jxm0n%40guardy-ba594.iam.gserviceaccount.com",
    "universe_domain": "googleapis.com"
}

# Convert the Python dictionary to a JSON string
firebase_config_str = json.dumps(firebase_config)

# cred = firebase_admin.credentials.RefreshToken( '/src/guardy-ba594-firebase-adminsdk-jxm0n-e5e9ee1ba6.json')
cred = firebase_admin.credentials.Certificate(firebase_config)
default_app = firebase_admin.initialize_app(cred)


def send_notification(token, title, body, data=None):
    """
    Send a notification to a specific device token.
    """
    if not token:
        print('No token provided, not sending notification')  # TODO: better handling?
        return

    try:
        message = messaging.Message(
            notification=messaging.Notification(
                title=title,
                body=body,
            ),
            token=token,
            data=data or {},
            android=messaging.AndroidConfig(
                notification=messaging.AndroidNotification(
                    click_action="OPEN_NOTIFICATIONS",  # Include the click_action here
                ),
            ),

        )
        response = messaging.send(message)
        print('Sent message, response is:', response)
        return response
    except Exception as e:
        print('Error sending firebase message:', e)
        return None


