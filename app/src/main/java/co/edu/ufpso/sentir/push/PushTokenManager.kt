package co.edu.ufpso.sentir.push

import android.util.Log
import co.edu.ufpso.sentir.data.repository.SessionManager
import co.edu.ufpso.sentir.domain.repository.DispositivosRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Registra el token FCM después de iniciar sesión y lo elimina al cerrar sesión.
 * Si el proyecto aún no tiene google-services.json, todas las llamadas fallan
 * silenciosamente y la app sigue funcionando sin push.
 */
class PushTokenManager(
    private val sessionManager: SessionManager,
    private val repository: DispositivosRepository,
    private val scope: CoroutineScope,
) {
    @Volatile
    private var tokenRegistrado: String? = null

    private var iniciado = false

    fun iniciar() {
        if (iniciado) return
        iniciado = true
        scope.launch {
            sessionManager.session.collect { sesion ->
                if (sesion == null) {
                    eliminarRegistro()
                } else {
                    tokenFcm()?.let { registrar(it) }
                }
            }
        }
    }

    fun onNuevoToken(token: String) {
        scope.launch {
            if (sessionManager.session.value != null) registrar(token)
        }
    }

    private suspend fun registrar(token: String) {
        if (token.isBlank() || token == tokenRegistrado) return
        val resultado = repository.registrar(token)
        if (resultado.isSuccess) {
            tokenRegistrado = token
        } else {
            Log.w(TAG, "No fue posible registrar el token de notificaciones")
        }
    }

    private suspend fun eliminarRegistro() {
        val token = tokenRegistrado ?: return
        tokenRegistrado = null
        repository.eliminar(token)
    }

    private suspend fun tokenFcm(): String? = runCatching {
        suspendCancellableCoroutine { cont ->
            FirebaseMessaging.getInstance().token
                .addOnCompleteListener { tarea ->
                    if (tarea.isSuccessful) cont.resume(tarea.result) else cont.resume(null)
                }
        }
    }.getOrNull()

    private companion object {
        const val TAG = "SENTIR_PUSH"
    }
}
