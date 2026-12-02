package co.edu.ufpso.sentir.data.network

import android.util.Log
import co.edu.ufpso.sentir.BuildConfig
import co.edu.ufpso.sentir.data.model.ErrorEnvelope
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.HttpException
import java.io.IOException

const val SIN_CONEXION = "Sin conexión con el servidor"

private const val TAG = "SENTIR_API"

sealed class SentirError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    abstract val msg: String

    data class Red(override val msg: String = SIN_CONEXION) : SentirError(msg)

    data class Http(
        val status: Int,
        val codigo: String?,
        val mensajeServidor: String?,
        val detalles: JsonElement?,
        val reintentarSegundos: Long?,
        override val msg: String = mensajeServidor ?: "No fue posible completar la solicitud",
    ) : SentirError(msg)

    data class Validacion(override val msg: String) : SentirError(msg)

    class Desconocido(
        override val msg: String = "Ocurrió un error inesperado",
        cause: Throwable? = null,
    ) : SentirError(msg, cause)
}

/**
 * Texto corto y seguro de una excepción: solo la clase y la primera línea del
 * mensaje. Nunca el volcado del JSON (kotlinx lo agrega después del primer
 * salto de línea y podría contener datos personales).
 */
private fun Throwable.detalleTecnico(): String {
    val clase = this::class.simpleName ?: "Error"
    val mensaje = message
        ?.lineSequence()
        ?.firstOrNull()
        ?.trim()
        ?.take(180)
        ?.takeIf { it.isNotBlank() }
    return if (mensaje == null) clase else "$clase: $mensaje"
}

/** Agrega la causa real solo en compilaciones de depuración. */
private fun conDetalleTecnico(base: String, e: Throwable): String =
    if (BuildConfig.DEBUG) "$base [${e.detalleTecnico()}]" else base

private fun fallo(e: Throwable, base: String): SentirError.Desconocido {
    if (BuildConfig.DEBUG) {
        // Se registra solo la primera línea: el cuerpo de la respuesta no se
        // escribe en logcat (regla de datos sensibles de AGENTS.md).
        Log.e(TAG, "$base -> ${e.detalleTecnico()}")
    }
    return SentirError.Desconocido(msg = conDetalleTecnico(base, e), cause = e)
}

/** Mensaje listo para la interfaz. En depuración incluye HTTP y código. */
fun Throwable.mensajeParaUi(): String = when (this) {
    is SentirError.Http -> buildString {
        append(msg)
        if (BuildConfig.DEBUG) {
            append(" [HTTP $status")
            codigo?.let { append(" · $it") }
            append("]")
        }
    }

    is SentirError -> msg
    else -> conDetalleTecnico("Ocurrió un error inesperado", this)
}

fun Throwable.userMessage(): String = mensajeParaUi()

private val errorJson = Json { ignoreUnknownKeys = true }

fun parseHttpError(exception: HttpException): SentirError {
    val response = exception.response()
    val status = exception.code()
    val raw = try {
        response?.errorBody()?.string()
    } catch (_: Exception) {
        null
    }

    var codigo: String? = null
    var mensaje: String? = null
    var detalles: JsonElement? = null
    if (!raw.isNullOrBlank()) {
        try {
            val envelope = errorJson.decodeFromString<ErrorEnvelope>(raw)
            codigo = envelope.error.codigo.ifBlank { null }
            mensaje = envelope.error.mensaje
            detalles = envelope.error.detalles
        } catch (_: Exception) {
            // No logueamos el cuerpo: puede contener datos del servicio.
        }
    }

    val retryAfter = response?.headers()?.get("Retry-After")?.toLongOrNull()

    return SentirError.Http(
        status = status,
        codigo = codigo,
        mensajeServidor = mensaje,
        detalles = detalles,
        reintentarSegundos = retryAfter,
        msg = when (status) {
            503 -> SIN_CONEXION
            429 -> "Demasiados intentos, espera unos minutos"
            401 -> "Tu sesión expiró. Ingresa de nuevo"
            // Si el servidor no explica el error, al menos se ve el código HTTP.
            else -> mensaje ?: "No fue posible completar la solicitud (HTTP $status)"
        },
    )
}

suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: HttpException) {
    Result.failure(parseHttpError(e))
} catch (e: SerializationException) {
    // Respuesta con forma distinta a la esperada: se reporta el campo exacto
    // que falló (p. ej. "at path: $.descripcion") en vez de ocultarlo.
    Result.failure(fallo(e, "La respuesta del servidor no tiene el formato esperado"))
} catch (e: IOException) {
    Result.failure(SentirError.Red())
} catch (e: Exception) {
    Result.failure(fallo(e, "Ocurrió un error inesperado"))
}
