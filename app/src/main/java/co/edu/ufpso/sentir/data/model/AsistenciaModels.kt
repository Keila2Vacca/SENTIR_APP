package co.edu.ufpso.sentir.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Igual que en ApiModels: todos los campos con valor por defecto para que la
 * deserialización del detalle no falle si producción manda `null` o agrega
 * campos. Ver `NetworkModule.json` (`ignoreUnknownKeys` + `coerceInputValues`).
 */

@Serializable
data class OperadorResumen(
    val id: String = "",
    @SerialName("nombre_completo") val nombreCompleto: String = "",
)

@Serializable
data class CiudadanoResumen(
    val id: String = "",
    @SerialName("nombre_completo") val nombreCompleto: String = "",
)

@Serializable
data class UbicacionDetalle(
    val latitud: Double? = null,
    val longitud: Double? = null,
    // Double y no Int: producción puede mandar 15 o 15.0 y ambos deben entrar.
    @SerialName("precision_metros") val precisionMetros: Double? = null,
    val direccion: String? = null,
)

@Serializable
data class HistorialEstado(
    val estado: String = "",
    val fecha: String = "",
    val operador: OperadorResumen? = null,
    val motivo: String? = null,
)

@Serializable
data class Observacion(
    val id: String = "",
    val texto: String = "",
    val autor: OperadorResumen? = null,
    val fecha: String = "",
)

@Serializable
data class SolicitudDetalle(
    val id: String = "",
    val codigo: String = "",
    val estado: String = "",
    val severidad: String = "",
    val tipo: TipoResumen = TipoResumen(),
    val ubicacion: UbicacionDetalle? = null,
    @SerialName("fecha_hora_dispositivo") val fechaHoraDispositivo: String = "",
    val diferida: Boolean = false,
    val descripcion: String = "",
    val ciudadano: CiudadanoResumen? = null,
    @SerialName("fecha_hora_recepcion") val fechaHoraRecepcion: String? = null,
    val responsable: OperadorResumen? = null,
    val historial: List<HistorialEstado> = emptyList(),
    val observaciones: List<Observacion> = emptyList(),
)

@Serializable
data class CambioEstado(
    val estado: String,
    val motivo: String? = null,
)

@Serializable
data class CambioSeveridad(
    val severidad: String,
)

@Serializable
data class NuevaObservacion(
    val texto: String,
)
