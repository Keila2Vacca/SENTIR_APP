package co.edu.ufpso.sentir.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Credenciales(
    val identificador: String,
    val contrasena: String,
)

@Serializable
data class Usuario(
    val id: String,
    @SerialName("nombre_completo") val nombreCompleto: String,
    val rol: String,
    val activo: Boolean,
    val correo: String,
    @SerialName("creado_en") val creadoEn: String,
)

@Serializable
data class Sesion(
    val usuario: Usuario,
    val token: String,
    val expira: String,
)

@Serializable
data class TipoEmergencia(
    val codigo: String,
    val nombre: String,
    @SerialName("severidad_por_defecto") val severidadPorDefecto: String,
)

@Serializable
data class UbicacionResumen(
    val latitud: Double? = null,
    val longitud: Double? = null,
    val direccion: String? = null,
)

@Serializable
data class ResumenSolicitud(
    val id: String,
    val codigo: String,
    val estado: String,
    val severidad: String,
    val tipo: TipoResumen,
    val ubicacion: UbicacionResumen,
    @SerialName("fecha_hora_dispositivo") val fechaHoraDispositivo: String,
    val diferida: Boolean = false,
)

@Serializable
data class TipoResumen(
    val codigo: String,
    val nombre: String,
)

@Serializable
data class Pagina<T>(
    val total: Int,
    val pagina: Int,
    val limite: Int,
    val elementos: List<T>,
)

@Serializable
data class ErrorEnvelope(
    val error: ErrorBody,
)

@Serializable
data class ErrorBody(
    val codigo: String,
    val mensaje: String? = null,
    val detalles: kotlinx.serialization.json.JsonElement? = null,
)

@Serializable
data class StoredSession(
    val token: String,
    val usuario: Usuario,
)
