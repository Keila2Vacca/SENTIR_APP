package co.edu.ufpso.sentir.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class RegistroDispositivo(
    @SerialName("token_fcm") val tokenFcm: String,
    val plataforma: String = "android",
)

@Serializable
data class MensajeAutenticar(
    val tipo: String = "autenticar",
    val token: String,
)

@Serializable
data class MensajePing(
    val tipo: String = "ping",
)

/** Sobre común del canal en tiempo real. */
@Serializable
data class MensajeCanal(
    val tipo: String,
    val rol: String? = null,
    val codigo: String? = null,
    val mensaje: String? = null,
    @SerialName("id_evento") val idEvento: String? = null,
    val nombre: String? = null,
    val version: Int? = null,
    val fecha: String? = null,
    val datos: JsonElement? = null,
)
