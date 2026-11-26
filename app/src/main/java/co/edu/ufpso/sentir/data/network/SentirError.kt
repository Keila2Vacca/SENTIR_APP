package co.edu.ufpso.sentir.data.network

import co.edu.ufpso.sentir.data.model.ErrorEnvelope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.HttpException
import java.io.IOException

const val SIN_CONEXION = "Sin conexión con el servidor"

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

fun Throwable.userMessage(): String = when (this) {
    is SentirError -> msg
    else -> "Ocurrió un error inesperado"
}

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
            codigo = envelope.error.codigo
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
            else -> mensaje ?: "No fue posible completar la solicitud"
        },
    )
}

suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: HttpException) {
    Result.failure(parseHttpError(e))
} catch (e: IOException) {
    Result.failure(SentirError.Red())
} catch (e: Exception) {
    Result.failure(SentirError.Desconocido(cause = e))
}
