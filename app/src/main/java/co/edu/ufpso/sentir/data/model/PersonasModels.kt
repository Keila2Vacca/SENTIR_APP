package co.edu.ufpso.sentir.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ContactoEmergencia(
    @SerialName("nombre_completo") val nombreCompleto: String,
    val telefono: String,
    val parentesco: String,
)

@Serializable
data class PerfilPersona(
    @SerialName("ciudadano_id") val ciudadanoId: String,
    @SerialName("solicitud_id") val solicitudId: String,
    @SerialName("nombre_completo") val nombreCompleto: String,
    @SerialName("tipo_documento") val tipoDocumento: String,
    @SerialName("numero_documento") val numeroDocumento: String,
    @SerialName("fecha_nacimiento") val fechaNacimiento: String,
    val edad: Int,
    val telefono: String,
    @SerialName("tipo_sangre") val tipoSangre: String = "desconocido",
    val alergias: List<String> = emptyList(),
    @SerialName("condiciones_cronicas") val condicionesCronicas: List<String> = emptyList(),
    val medicamentos: List<String> = emptyList(),
    @SerialName("contactos_emergencia") val contactosEmergencia: List<ContactoEmergencia> = emptyList(),
    @SerialName("fecha_actualizacion") val fechaActualizacion: String,
)
