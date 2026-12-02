package co.edu.ufpso.sentir.data.realtime

import android.util.Log
import co.edu.ufpso.sentir.data.model.MensajeAutenticar
import co.edu.ufpso.sentir.data.model.MensajeCanal
import co.edu.ufpso.sentir.data.model.MensajePing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.encodeToString
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.Collections

sealed interface EventoRealtime {
    /** Conexión autenticada (primera vez o reconexión): hay que recargar la lista. */
    data object Autenticado : EventoRealtime

    data class Evento(
        val nombre: String,
        val idEvento: String?,
        val datos: JsonElement?,
    ) : EventoRealtime

    /** El servidor rechazó el token o el rol: no se debe reconectar. */
    data class AutenticacionFallida(val codigo: String?) : EventoRealtime

    data class Conexion(val conectado: Boolean) : EventoRealtime
}

/**
 * Canal en tiempo real de Alertas. El token viaja como primer mensaje, nunca
 * en la URL. Reintenta 1, 2, 4 y 8 segundos y luego cada 30 segundos.
 */
class RealtimeClient(
    private val httpClient: OkHttpClient,
    private val url: String,
    private val scope: CoroutineScope,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _eventos = MutableSharedFlow<EventoRealtime>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val eventos: SharedFlow<EventoRealtime> = _eventos.asSharedFlow()

    private val _conectado = MutableStateFlow(false)
    val conectado: StateFlow<Boolean> = _conectado.asStateFlow()

    private val vistos: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    @Volatile
    private var activo = false

    @Volatile
    private var token: String? = null

    @Volatile
    private var socket: WebSocket? = null

    private var intento = 0
    private var pingJob: Job? = null
    private var reintentoJob: Job? = null

    fun iniciar(tokenJwt: String) {
        token = tokenJwt
        activo = true
        intento = 0
        conectar()
    }

    fun detener() {
        activo = false
        token = null
        reintentoJob?.cancel()
        pingJob?.cancel()
        socket?.close(1000, "sesión cerrada")
        socket = null
        _conectado.value = false
    }

    private fun conectar() {
        if (!activo) return
        val jwt = token ?: return

        reintentoJob?.cancel()
        pingJob?.cancel()
        socket?.cancel()

        val request = Request.Builder().url(url).build()
        val nuevo = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (!activo) {
                    webSocket.close(1000, "sesión cerrada")
                    return
                }
                socket = webSocket
                val mensaje = json.encodeToString(MensajeAutenticar(token = jwt))
                webSocket.send(mensaje)
                iniciarPing(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                procesar(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (socket === webSocket) socket = null
                _conectado.value = false
                pingJob?.cancel()
                // No se registran tokens ni cuerpos: solo el motivo de la caída.
                Log.w(TAG, "Canal en tiempo real interrumpido: ${t.javaClass.simpleName}")
                programarReintento()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (socket === webSocket) socket = null
                _conectado.value = false
                pingJob?.cancel()
                if (activo) programarReintento()
            }
        })
        socket = nuevo
    }

    private fun iniciarPing(webSocket: WebSocket) {
        pingJob?.cancel()
        pingJob = scope.launch {
            val ping = json.encodeToString(MensajePing())
            while (activo && socket === webSocket) {
                delay(30_000)
                if (!webSocket.send(ping)) break
            }
        }
    }

    private fun procesar(texto: String) {
        val mensaje = try {
            json.decodeFromString<MensajeCanal>(texto)
        } catch (_: Exception) {
            return
        }

        when (mensaje.tipo) {
            "autenticado" -> {
                intento = 0
                _conectado.value = true
                _eventos.tryEmit(EventoRealtime.Autenticado)
                _eventos.tryEmit(EventoRealtime.Conexion(true))
            }

            "pong" -> Unit

            "error" -> {
                if (mensaje.codigo == "NO_AUTENTICADO" || mensaje.codigo == "ROL_NO_PERMITIDO") {
                    activo = false
                    _conectado.value = false
                    _eventos.tryEmit(EventoRealtime.AutenticacionFallida(mensaje.codigo))
                }
            }

            "evento" -> {
                val id = mensaje.idEvento
                if (id != null && !vistos.add(id)) return
                if (vistos.size > 1_000) vistos.clear()
                _eventos.tryEmit(
                    EventoRealtime.Evento(
                        nombre = mensaje.nombre.orEmpty(),
                        idEvento = id,
                        datos = mensaje.datos,
                    ),
                )
            }
        }
    }

    private fun programarReintento() {
        if (!activo) return
        reintentoJob?.cancel()
        val segundos = when {
            intento <= 0 -> 1L
            intento == 1 -> 2L
            intento == 2 -> 4L
            intento == 3 -> 8L
            else -> 30L
        }
        intento++
        reintentoJob = scope.launch {
            delay(segundos * 1_000)
            if (activo) conectar()
        }
    }

    private companion object {
        const val TAG = "SENTIR_WS"
    }
}
