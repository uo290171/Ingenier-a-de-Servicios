import os
import firebase_admin
from firebase_admin import credentials, messaging

# el json de credenciales esta en la misma carpeta que este fichero
json_secrets = os.path.join(os.path.dirname(__file__), "serviceAccount.json")

try:
    cred = credentials.Certificate(json_secrets)
    firebase_admin.initialize_app(cred)
except Exception as e:
    print(f"Error al inicializar firebase: {e}")
    cred = None


def notificar_amigos(tokens, body):
    if not tokens or cred is None:
        print("fcm: no hay tokens o no hay credenciales, no se notifica")
        return
    try:
        notification_payload = messaging.Notification(
            title="Amigos",
            body=body
        )
        message = messaging.MulticastMessage(
            notification=notification_payload,
            tokens=tokens
        )
        response = messaging.send_each_for_multicast(message)
        print(f"fcm: enviados {response.success_count}, fallidos {response.failure_count}")
    except Exception as e:
        print(f"Error al enviar la notificacion: {e}")
