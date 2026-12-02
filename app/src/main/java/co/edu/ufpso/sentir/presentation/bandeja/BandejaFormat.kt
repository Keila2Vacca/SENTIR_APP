package co.edu.ufpso.sentir.presentation.bandeja

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.ufpso.sentir.data.model.UbicacionResumen
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario
import co.edu.ufpso.sentir.ui.theme.SentirVerde
import co.edu.ufpso.sentir.ui.theme.SeveridadAlto
import co.edu.ufpso.sentir.ui.theme.SeveridadBajo
import co.edu.ufpso.sentir.ui.theme.SeveridadCritico
import co.edu.ufpso.sentir.ui.theme.SeveridadMedio
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object BandejaFormat {
    private val zonaBogota: ZoneId = ZoneId.of("America/Bogota")
    private val formatoHora: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun estadoTexto(estado: String): String = when (estado) {
        "pendiente" -> "Nuevo"
        "en_atencion" -> "En atención"
        "atendido" -> "Atendido"
        "descartado" -> "Descartado"
        else -> estado.replace('_', ' ')
    }

    fun severidadTexto(severidad: String): String = when (severidad) {
        "critico" -> "Crítico"
        "alto" -> "Alto"
        "medio" -> "Medio"
        "bajo" -> "Bajo"
        else -> severidad.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    fun severidadColor(severidad: String): Color = when (severidad) {
        "critico" -> SeveridadCritico
        "alto" -> SeveridadAlto
        "medio" -> SeveridadMedio
        "bajo" -> SeveridadBajo
        else -> SeveridadBajo
    }

    fun tipoIcon(codigo: String): ImageVector = when (codigo) {
        "terremoto" -> Icons.Filled.Warning
        "tsunami" -> Icons.Filled.Waves
        "incendio" -> Icons.Filled.LocalFireDepartment
        "derrumbe" -> Icons.Filled.Construction
        "inundacion" -> Icons.Filled.WaterDrop
        else -> Icons.AutoMirrored.Filled.HelpOutline
    }

    fun ubicacionTexto(ubicacion: UbicacionResumen): String {
        val direccion = ubicacion.direccion?.takeIf { it.isNotBlank() }
        if (direccion != null) return direccion
        val lat = ubicacion.latitud
        val lon = ubicacion.longitud
        if (lat != null && lon != null) {
            return String.format(Locale.US, "%.5f, %.5f", lat, lon)
        }
        return "Ubicación no disponible"
    }

    fun tiempoRelativo(fechaIso: String): String {
        val fecha = Instant.parse(fechaIso)
        val minutos = Duration.between(fecha, Instant.now()).toMinutes().coerceAtLeast(0)
        val hace = when {
            minutos < 1 -> "ahora mismo"
            minutos < 60 -> "hace $minutos min"
            minutos < 24 * 60 -> "hace ${minutos / 60} h"
            else -> "hace ${minutos / (24 * 60)} d"
        }
        val hora = fecha.atZone(zonaBogota).format(formatoHora)
        return "$hace · $hora"
    }

    private val formatoFechaHora: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, h:mm a", Locale.forLanguageTag("es-CO"))

    fun fechaHoraBogota(fechaIso: String?): String {
        if (fechaIso.isNullOrBlank()) return "Sin registro"
        return try {
            Instant.parse(fechaIso).atZone(zonaBogota).format(formatoFechaHora)
        } catch (_: Exception) {
            fechaIso
        }
    }

    fun coordenadas(latitud: Double?, longitud: Double?): String? {
        if (latitud == null || longitud == null) return null
        return String.format(Locale.US, "%.5f, %.5f", latitud, longitud)
    }

    fun distanciaTexto(km: Double?, minutos: Int? = null): String? {
        if (km == null) return null
        val distancia = String.format(Locale.forLanguageTag("es-CO"), "%.1f km", km)
        return if (minutos != null) "$distancia · ~$minutos min" else distancia
    }

    fun categoriaTexto(categoria: String): String = when (categoria) {
        "brigada" -> "Brigada"
        "vehiculo_socorro" -> "Vehículo de socorro"
        "equipo_tactico" -> "Equipo táctico"
        "equipamiento_rescate" -> "Herramientas y equipamiento de rescate"
        else -> categoria.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    fun especialidadTexto(especialidad: String): String = when (especialidad) {
        "rescate_busqueda" -> "Rescate y búsqueda"
        "atencion_medica" -> "Atención médica"
        "control_incendio" -> "Control de incendio"
        "logistica_traslado" -> "Logística y traslado"
        else -> especialidad.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    fun unidadEstadoTexto(estado: String): String = when (estado) {
        "disponible" -> "Disponible"
        "ocupada" -> "Ocupada"
        "mantenimiento" -> "Mantenimiento"
        "fuera_servicio" -> "Fuera de servicio"
        else -> estado.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    fun unidadEstadoColor(estado: String): Color = when (estado) {
        "disponible" -> SentirVerde
        "ocupada" -> SentirAzul
        "mantenimiento" -> SeveridadMedio
        "fuera_servicio" -> SeveridadCritico
        else -> SentirTextoSecundario
    }
}

@Composable
fun SeveridadBadge(severidad: String) {
    val color = BandejaFormat.severidadColor(severidad)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.background(
            color = color.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50),
        ),
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .padding(start = 6.dp, top = 4.dp, bottom = 4.dp)
                .size(13.dp),
        )
        Text(
            text = BandejaFormat.severidadTexto(severidad),
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 8.dp),
        )
    }
}
