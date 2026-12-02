package co.edu.ufpso.sentir.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.edu.ufpso.sentir.R
import co.edu.ufpso.sentir.ui.theme.SentirFondo
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/**
 * Mapa OpenStreetMap (osmdroid) con un marcador rojo en la ubicación del
 * reporte.
 *
 * Acepta coordenadas nulas: si el backend no las trae, o si osmdroid no puede
 * inicializarse (dispositivos antiguos, almacenamiento no disponible), se
 * muestra un recuadro informativo en vez de lanzar una excepción.
 */
@Composable
fun MapaUbicacion(
    latitud: Double?,
    longitud: Double?,
    modifier: Modifier = Modifier,
) {
    val coordenadasValidas = latitud != null && longitud != null &&
        latitud.isFinite() && longitud.isFinite() &&
        latitud in -90.0..90.0 && longitud in -180.0..180.0

    if (!coordenadasValidas) {
        MapaNoDisponible(
            modifier = modifier,
            mensaje = "Este reporte no tiene coordenadas registradas.",
        )
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember(latitud, longitud) {
        try {
            // osmdroid exige el user agent ANTES de crear el MapView; si no,
            // el servidor de teselas rechaza las peticiones.
            Configuration.getInstance().apply {
                if (userAgentValue.isNullOrBlank()) userAgentValue = context.packageName
            }

            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                setBuiltInZoomControls(false)
                controller.setZoom(16.0)
                val punto = GeoPoint(latitud!!, longitud!!)
                controller.setCenter(punto)

                val marcador = Marker(this).apply {
                    position = punto
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = ContextCompat.getDrawable(context, R.drawable.ic_marcador_rojo)
                    title = "Ubicación del reporte"
                }
                overlays.add(marcador)
                onResume()
            }
        } catch (e: Throwable) {
            // osmdroid no debe tumbar la pantalla de detalle.
            null
        }
    }

    if (mapView == null) {
        MapaNoDisponible(
            modifier = modifier,
            mensaje = "No se pudo cargar el mapa en este dispositivo.",
        )
        return
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                mapView.onPause()
                mapView.onDetach()
            }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
    )
}

@Composable
private fun MapaNoDisponible(modifier: Modifier, mensaje: String) {
    Box(
        modifier = modifier
            .background(SentirFondo, RoundedCornerShape(12.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOff,
                contentDescription = null,
                tint = SentirTextoSecundario,
            )
            Text(
                text = mensaje,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = SentirTextoSecundario,
                textAlign = TextAlign.Center,
            )
        }
    }
}
