package co.edu.ufpso.sentir.push

import co.edu.ufpso.sentir.SentirApp
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class SentirFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        (application as? SentirApp)?.container?.pushTokenManager?.onNuevoToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val datos = buildMap {
            putAll(message.data)
            message.notification?.let { notificacion ->
                notificacion.title?.let { putIfAbsent("titulo", it) }
                notificacion.body?.let { putIfAbsent("cuerpo", it) }
            }
        }
        val target = NotificationTarget.fromData(datos) ?: return
        NotificationHelper.mostrar(this, target)
    }
}
