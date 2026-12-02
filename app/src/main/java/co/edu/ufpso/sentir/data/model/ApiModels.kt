package co.edu.ufpso.sentir.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Todos los campos llevan valor por defecto a propósito. Combinado con
 * `coerceInputValues = true` en NetworkModule, esto hace que un `null` o un
 * campo ausente en la respuesta de producción no tumbe la pantalla: se usa el
 * valor por defecto y la interfaz muestra lo que sí llegó.
 */

@Serializable
data class Credenciales(
    val identificador: String,
    val contrasena: String,
)

@Serializable
data class Usuario(
    val id: String = "",
    @SerialName("nombre_completo") val nombreCompleto: String = "",
    val rol: String = "",
    val activo: Boolean = true,
    val correo: String = "",
    @SerialName("creado_en") val creadoEn: String = "",
)

@Serializable
data class Sesion(
    val usuario: Usuario = Usuario(),
    val token: String = "",
    val expira: String = "",
)

@Serializable
data class TipoEmergencia(
    val codigo: String = "",
    val nombre: String = "",
    @SerialName("severidad_por_defecto") val severidadPorDefecto: String = "bajo",
)

@Serializable
data class UbicacionResumen(
    val latitud: Double? = null,
    val longitud: Double? = null,
    val direccion: String? = null,
)

@Serializable
data class TipoResumen(
    val codigo: String = "otro",
    val nombre: String = "Otro",
)

@Serializable
data class ResumenSolicitud(
    val id: String = "",
    val codigo: String = "",
    val estado: String = "",
    val severidad: String = "",
    val tipo: TipoResumen = TipoResumen(),
    val ubicacion: UbicacionResumen = UbicacionResumen(),
    @SerialName("fecha_hora_dispositivo") val fechaHoraDispositivo: String = "",
    val diferida: Boolean = false,
    // La bandeja no siempre lo trae; el detalle sí. Se usa para saber qué
    // reportes en atención pertenecen al operador autenticado.
    val responsable: OperadorResumen? = null,
)

@Serializable
data class Pagina<T>(
    val total: Int = 0,
    val pagina: Int = 1,
    val limite: Int = 0,
    val elementos: List<T> = emptyList(),
)

@Serializable
data class ErrorEnvelope(
    val error: ErrorBody = ErrorBody(),
)

@Serializable
data class ErrorBody(
    val codigo: String = "",
    val mensaje: String? = null,
    val detalles: kotlinx.serialization.json.JsonElement? = null,
)

@Serializable
data class StoredSession(
    val token: String = "",
    val usuario: Usuario = Usuario(),
)
