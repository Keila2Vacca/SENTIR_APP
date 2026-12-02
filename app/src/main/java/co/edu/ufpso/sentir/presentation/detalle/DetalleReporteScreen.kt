package co.edu.ufpso.sentir.presentation.detalle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.ufpso.sentir.data.model.HistorialEstado
import co.edu.ufpso.sentir.data.model.Observacion
import co.edu.ufpso.sentir.data.model.SolicitudDetalle
import co.edu.ufpso.sentir.data.model.UbicacionDetalle
import co.edu.ufpso.sentir.presentation.bandeja.BandejaFormat
import co.edu.ufpso.sentir.presentation.bandeja.SeveridadBadge
import co.edu.ufpso.sentir.presentation.common.MapaUbicacion
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirAzulClaro
import co.edu.ufpso.sentir.ui.theme.SentirAzulOscuro
import co.edu.ufpso.sentir.ui.theme.SentirFondo
import co.edu.ufpso.sentir.ui.theme.SentirTexto
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario
import co.edu.ufpso.sentir.ui.theme.SentirVerde

@Composable
fun DetalleReporteScreen(
    viewModel: DetalleReporteViewModel,
    onVolver: () -> Unit,
    onVerPersona: (
        idCiudadano: String,
        solicitudId: String,
        codigo: String,
        severidad: String,
        tipoNombre: String,
        nombreCiudadano: String,
        direccion: String?,
    ) -> Unit,
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(estado.mensajeExito) {
        estado.mensajeExito?.let { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
            viewModel.descartarMensajeExito()
        }
    }

    if (estado.dialogoDescarte) {
        DialogoDescarte(
            motivo = estado.motivoDescarte,
            onMotivoChange = viewModel::cambiarMotivoDescarte,
            onConfirmar = viewModel::confirmarDescarte,
            onCancelar = viewModel::cerrarDialogoDescarte,
        )
    }

    estado.errorAccion?.let { mensaje ->
        AlertDialog(
            onDismissRequest = viewModel::descartarErrorAccion,
            title = { Text(text = "No se pudo completar la acción", fontWeight = FontWeight.Bold) },
            text = { Text(text = mensaje) },
            confirmButton = {
                TextButton(onClick = viewModel::descartarErrorAccion) { Text(text = "Entendido") }
            },
        )
    }

    if (estado.dialogoSeveridad) {
        DialogoSeveridad(
            actual = estado.detalle?.severidad.orEmpty(),
            onSeleccionar = viewModel::cambiarSeveridad,
            onCancelar = viewModel::cerrarDialogoSeveridad,
        )
    }

    val detalle = estado.detalle

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SentirFondo,
        bottomBar = {
            if (detalle != null && (estado.puedeTomar || estado.puedeAtender)) {
                BarraAcciones(
                    puedeTomar = estado.puedeTomar,
                    puedeAtender = estado.puedeAtender,
                    cargando = estado.accionEnCurso,
                    onTomar = viewModel::tomar,
                    onAtender = viewModel::atender,
                    onDescartar = viewModel::abrirDialogoDescarte,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            EncabezadoDetalle(
                codigo = detalle?.codigo,
                severidad = detalle?.severidad,
                onVolver = onVolver,
            )

            when {
                estado.cargando && detalle == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SentirAzul)
                    }
                }

                estado.error != null && detalle == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = Color(0xFFC62828),
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No se pudo cargar el reporte",
                                color = SentirTexto,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            // En depuración este texto trae la causa real
                            // (HTTP y código, o el campo JSON que falló).
                            Text(
                                text = estado.error.orEmpty(),
                                color = SentirTextoSecundario,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                            TextButton(onClick = onVolver) { Text("Volver a la bandeja") }
                        }
                    }
                }

                detalle != null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item { TarjetaTipo(detalle, onCambiarSeveridad = viewModel::abrirDialogoSeveridad) }

                        if (detalle.estado == "en_atencion" && !estado.esResponsable &&
                            detalle.responsable != null
                        ) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4E5)),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = Color(0xFF8A4B00),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Este reporte está siendo atendido por ${detalle.responsable?.nombreCompleto.orEmpty()}.",
                                            fontSize = 13.sp,
                                            color = Color(0xFF8A4B00),
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            TarjetaPersona(
                                detalle = detalle,
                                onVerPersona = {
                                    detalle.ciudadano?.let { ciudadano ->
                                        onVerPersona(
                                            ciudadano.id,
                                            detalle.id,
                                            detalle.codigo,
                                            detalle.severidad,
                                            detalle.tipo.nombre,
                                            ciudadano.nombreCompleto,
                                            detalle.ubicacion?.direccion,
                                        )
                                    }
                                },
                            )
                        }

                        item { TarjetaUbicacion(detalle.ubicacion) }

                        if (detalle.descripcion.isNotBlank()) {
                            item { TarjetaDescripcion(detalle.descripcion) }
                        }

                        item { TarjetaInformacion(detalle) }

                        item { TarjetaHistorial(detalle.historial) }

                        item {
                            TarjetaObservaciones(
                                observaciones = detalle.observaciones,
                                texto = estado.observacionTexto,
                                enviando = estado.enviandoObservacion,
                                error = estado.errorObservacion,
                                onTextoChange = viewModel::cambiarObservacion,
                                onAgregar = viewModel::agregarObservacion,
                            )
                        }

                        item { Spacer(modifier = Modifier.height(8.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EncabezadoDetalle(
    codigo: String?,
    severidad: String?,
    onVolver: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SentirAzul)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onVolver) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Volver",
                tint = Color.White,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = codigo?.let { "#$it" } ?: "Detalle del reporte",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
            Text(
                text = "Detalle del reporte",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
            )
        }
        severidad?.let { SeveridadBadge(severidad = it) }
        Spacer(modifier = Modifier.width(8.dp))
    }
}

@Composable
private fun TarjetaTipo(detalle: SolicitudDetalle, onCambiarSeveridad: () -> Unit) {
    val color = BandejaFormat.severidadColor(detalle.severidad)
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = BandejaFormat.tipoIcon(detalle.tipo.codigo),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TIPO DE EMERGENCIA",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTextoSecundario,
                )
                Text(
                    text = detalle.tipo.nombre,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTexto,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = BandejaFormat.estadoTexto(detalle.estado),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SentirAzul,
                    )
                    if (detalle.diferida) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "· Diferida",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7C4A03),
                        )
                    }
                }
            }
            TextButton(onClick = onCambiarSeveridad) {
                Text(text = "Severidad", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TarjetaPersona(detalle: SolicitudDetalle, onVerPersona: () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = SentirAzul,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "PERSONA AFECTADA",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTextoSecundario,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = detalle.ciudadano?.nombreCompleto ?: "Sin persona registrada",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = SentirTexto,
            )
            if (detalle.ciudadano != null && !esReporteCerrado(detalle.estado)) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ver perfil de contacto y médico  >",
                    color = SentirAzul,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onVerPersona)
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

private fun esReporteCerrado(estado: String): Boolean =
    estado == "atendido" || estado == "descartado"

@Composable
private fun TarjetaUbicacion(ubicacion: UbicacionDetalle?) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = Color(0xFFC62828),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "UBICACIÓN EXACTA",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTextoSecundario,
                )
            }

            val latitud = ubicacion?.latitud
            val longitud = ubicacion?.longitud

            Spacer(modifier = Modifier.height(10.dp))
            MapaUbicacion(
                latitud = latitud,
                longitud = longitud,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = ubicacion?.direccion?.takeIf { it.isNotBlank() }
                    ?: if (latitud != null && longitud != null) {
                        "Dirección no registrada"
                    } else {
                        "Sin dirección registrada"
                    },
                fontSize = 14.sp,
                color = SentirTexto,
                fontWeight = FontWeight.Medium,
            )

            if (latitud != null && longitud != null) {
                Spacer(modifier = Modifier.height(4.dp))
                val precision = ubicacion?.precisionMetros?.let { kotlin.math.round(it).toInt() }
                Text(
                    text = buildString {
                        append(BandejaFormat.coordenadas(latitud, longitud).orEmpty())
                        if (precision != null) append("  ·  precisión ±$precision m")
                    },
                    fontSize = 12.sp,
                    color = SentirTextoSecundario,
                )
            }
        }
    }
}

@Composable
private fun TarjetaDescripcion(descripcion: String) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Description,
                    contentDescription = null,
                    tint = SentirAzul,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "DESCRIPCIÓN",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTextoSecundario,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = descripcion, fontSize = 14.sp, color = SentirTexto, lineHeight = 21.sp)
        }
    }
}

@Composable
private fun TarjetaInformacion(detalle: SolicitudDetalle) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = SentirAzul,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "INFORMACIÓN DEL REPORTE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTextoSecundario,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FilaInfo("Fecha del dispositivo", BandejaFormat.fechaHoraBogota(detalle.fechaHoraDispositivo))
            detalle.fechaHoraRecepcion?.let {
                FilaInfo("Recepción", BandejaFormat.fechaHoraBogota(it))
            }
            FilaInfo("Estado", BandejaFormat.estadoTexto(detalle.estado))
            FilaInfo("Severidad", BandejaFormat.severidadTexto(detalle.severidad))
            FilaInfo(
                "Responsable",
                detalle.responsable?.nombreCompleto ?: "Sin asignar",
            )
            if (detalle.diferida) {
                FilaInfo(
                    "Diferida",
                    "Llegó después de 5 minutos por falta de conexión del ciudadano",
                )
            }
        }
    }
}

@Composable
private fun FilaInfo(etiqueta: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(
            text = etiqueta,
            fontSize = 12.sp,
            color = SentirTextoSecundario,
            modifier = Modifier.width(132.dp),
        )
        Text(
            text = valor,
            fontSize = 13.sp,
            color = SentirTexto,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TarjetaHistorial(historial: List<HistorialEstado>) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = SentirAzul,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "HISTORIAL DE ESTADOS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTextoSecundario,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (historial.isEmpty()) {
                Text(text = "Sin movimientos registrados", fontSize = 13.sp, color = SentirTextoSecundario)
            } else {
                historial.forEachIndexed { indice, item ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(SentirAzul, CircleShape),
                            )
                            if (indice < historial.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(40.dp)
                                        .background(SentirAzulClaro),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.padding(bottom = 12.dp)) {
                            Text(
                                text = BandejaFormat.estadoTexto(item.estado),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = SentirTexto,
                            )
                            Text(
                                text = BandejaFormat.fechaHoraBogota(item.fecha),
                                fontSize = 11.sp,
                                color = SentirTextoSecundario,
                            )
                            item.operador?.let {
                                Text(
                                    text = "Por ${it.nombreCompleto}",
                                    fontSize = 11.sp,
                                    color = SentirTextoSecundario,
                                )
                            }
                            item.motivo?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    text = "Motivo: $it",
                                    fontSize = 11.sp,
                                    color = SentirTexto,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaObservaciones(
    observaciones: List<Observacion>,
    texto: String,
    enviando: Boolean,
    error: String?,
    onTextoChange: (String) -> Unit,
    onAgregar: () -> Unit,
) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = SentirAzul,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "OBSERVACIONES DEL OPERADOR",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTextoSecundario,
                )
            }

            if (observaciones.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Aún no hay observaciones.",
                    fontSize = 13.sp,
                    color = SentirTextoSecundario,
                )
            } else {
                observaciones.forEach { observacion ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SentirFondo, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                    ) {
                        Text(text = observacion.texto, fontSize = 13.sp, color = SentirTexto)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = buildString {
                                observacion.autor?.nombreCompleto?.let { append("$it · ") }
                                append(BandejaFormat.fechaHoraBogota(observacion.fecha))
                            },
                            fontSize = 10.sp,
                            color = SentirTextoSecundario,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = texto,
                onValueChange = onTextoChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(text = "Escribe una observación (máx. 500 caracteres)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                isError = error != null,
                supportingText = {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (error != null) {
                            Text(text = error, color = Color(0xFFC62828), fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(text = "${texto.length}/500", fontSize = 11.sp)
                    }
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onAgregar,
                enabled = !enviando && texto.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SentirAzul),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = if (enviando) "Guardando..." else "Agregar observación")
            }
        }
    }
}

@Composable
private fun BarraAcciones(
    puedeTomar: Boolean,
    puedeAtender: Boolean,
    cargando: Boolean,
    onTomar: () -> Unit,
    onAtender: () -> Unit,
    onDescartar: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(12.dp),
    ) {
        if (puedeTomar) {
            Button(
                onClick = onTomar,
                enabled = !cargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SentirAzul),
            ) {
                if (cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = "Tomar reporte", fontWeight = FontWeight.SemiBold)
            }
        }

        if (puedeAtender) {
            Button(
                onClick = onAtender,
                enabled = !cargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SentirVerde),
            ) {
                if (cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(text = "Marcar como atendido", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onDescartar,
            enabled = !cargando,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(text = "Descartar", color = Color(0xFFC62828))
        }
    }
}

@Composable
private fun DialogoDescarte(
    motivo: String,
    onMotivoChange: (String) -> Unit,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(text = "Descartar reporte", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Indica el motivo por el cual este reporte no será atendido.",
                    fontSize = 13.sp,
                    color = SentirTextoSecundario,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = motivo,
                    onValueChange = onMotivoChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Motivo del descarte") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(10.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirmar, enabled = motivo.isNotBlank()) {
                Text(text = "Descartar", color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text(text = "Cancelar") }
        },
    )
}

@Composable
private fun DialogoSeveridad(
    actual: String,
    onSeleccionar: (String) -> Unit,
    onCancelar: () -> Unit,
) {
    val opciones = listOf("critico", "alto", "medio", "bajo")
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(text = "Reclasificar severidad", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                opciones.forEach { severidad ->
                    val seleccionada = severidad == actual
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSeleccionar(severidad) }
                            .background(
                                if (seleccionada) SentirAzulClaro else Color.Transparent,
                                RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(BandejaFormat.severidadColor(severidad), CircleShape),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = BandejaFormat.severidadTexto(severidad),
                            fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Normal,
                            color = if (seleccionada) SentirAzulOscuro else SentirTexto,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCancelar) { Text(text = "Cerrar") }
        },
    )
}

private val iconoAviso: ImageVector = Icons.Filled.Warning
