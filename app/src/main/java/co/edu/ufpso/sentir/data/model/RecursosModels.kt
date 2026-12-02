package co.edu.ufpso.sentir.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PorEstado(
    val disponible: Int = 0,
    val ocupada: Int = 0,
    val mantenimiento: Int = 0,
    @SerialName("fuera_servicio") val fueraServicio: Int = 0,
)

@Serializable
data class CategoriaInventario(
    val categoria: String,
    val total: Int = 0,
    val disponible: Int = 0,
    val ocupada: Int = 0,
    val mantenimiento: Int = 0,
    @SerialName("fuera_servicio") val fueraServicio: Int = 0,
)

@Serializable
data class PersonalInventario(
    val total: Int = 0,
    val disponible: Int = 0,
)

@Serializable
data class Inventario(
    @SerialName("total_unidades") val totalUnidades: Int = 0,
    val operativas: Int = 0,
    @SerialName("porcentaje_operativo") val porcentajeOperativo: Int = 0,
    @SerialName("por_estado") val porEstado: PorEstado = PorEstado(),
    @SerialName("por_categoria") val porCategoria: List<CategoriaInventario> = emptyList(),
    val personal: PersonalInventario = PersonalInventario(),
)

@Serializable
data class BaseUnidad(
    val latitud: Double? = null,
    val longitud: Double? = null,
    val direccion: String? = null,
)

@Serializable
data class Unidad(
    val id: String,
    val nombre: String,
    val categoria: String = "",
    val especialidades: List<String> = emptyList(),
    val personal: Int = 0,
    val estado: String = "",
    val base: BaseUnidad? = null,
    @SerialName("distancia_km") val distanciaKm: Double? = null,
    @SerialName("tiempo_estimado_min") val tiempoEstimadoMin: Int? = null,
)

@Serializable
data class NuevaAsignacion(
    @SerialName("solicitud_id") val solicitudId: String,
    @SerialName("unidad_ids") val unidadIds: List<String>,
)

@Serializable
data class Asignacion(
    val id: String,
    @SerialName("solicitud_id") val solicitudId: String? = null,
    val estado: String = "activa",
    @SerialName("creada_en") val creadaEn: String? = null,
    val unidades: List<Unidad> = emptyList(),
)

@Serializable
data class CambioAsignacion(
    val estado: String,
)

@Serializable
data class NuevoApoyo(
    @SerialName("solicitud_id") val solicitudId: String,
    @SerialName("tipos_apoyo") val tiposApoyo: List<String>,
    @SerialName("personal_adicional") val personalAdicional: Int,
    val prioridad: String,
    val mensaje: String,
)

@Serializable
data class Aceptacion(
    val personas: Int = 1,
    @SerialName("unidad_ids") val unidadIds: List<String>? = null,
)

@Serializable
data class CambioApoyo(
    val estado: String,
)

@Serializable
data class ApoyoUbicacion(
    val latitud: Double? = null,
    val longitud: Double? = null,
    val direccion: String? = null,
)

@Serializable
data class AceptacionApoyo(
    val operador: OperadorResumen? = null,
    val personas: Int = 1,
    @SerialName("asignacion_id") val asignacionId: String? = null,
    val fecha: String = "",
)

@Serializable
data class Apoyo(
    val id: String,
    @SerialName("codigo_solicitud") val codigoSolicitud: String,
    @SerialName("tipos_apoyo") val tiposApoyo: List<String> = emptyList(),
    @SerialName("personal_adicional") val personalAdicional: Int = 0,
    @SerialName("personal_asignado") val personalAsignado: Int = 0,
    val faltan: Int = 0,
    val prioridad: String = "",
    val estado: String = "abierta",
    val mensaje: String = "",
    val ubicacion: ApoyoUbicacion? = null,
    @SerialName("distancia_km") val distanciaKm: Double? = null,
    @SerialName("aceptado_por_mi") val aceptadoPorMi: Boolean = false,
    val aceptaciones: List<AceptacionApoyo> = emptyList(),
    val solicitante: OperadorResumen? = null,
    @SerialName("creada_en") val creadaEn: String = "",
)

@Serializable
data class ReferenciaApoyo(
    @SerialName("solicitud_id") val solicitudId: String,
    val codigo: String,
)

@Serializable
data class ListaApoyos(
    val total: Int = 0,
    val pagina: Int = 1,
    val limite: Int = 50,
    val referencia: ReferenciaApoyo? = null,
    val elementos: List<Apoyo> = emptyList(),
)
