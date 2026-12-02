package co.edu.ufpso.sentir.presentation.apoyo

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.ufpso.sentir.data.model.Apoyo
import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.presentation.bandeja.BandejaFormat
import co.edu.ufpso.sentir.presentation.bandeja.SeveridadBadge
import co.edu.ufpso.sentir.presentation.common.EncabezadoSeccion
import co.edu.ufpso.sentir.presentation.common.SeccionTopLevel
import co.edu.ufpso.sentir.presentation.common.SentirBottomBar
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirAzulClaro
import co.edu.ufpso.sentir.ui.theme.SentirAzulOscuro
import co.edu.ufpso.sentir.ui.theme.SentirFondo
import co.edu.ufpso.sentir.ui.theme.SentirTexto
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario
import co.edu.ufpso.sentir.ui.theme.SentirVerde
import co.edu.ufpso.sentir.ui.theme.SeveridadCritico

private data class TipoApoyo(val codigo: String, val etiqueta: String, val icono: ImageVector)

private val tiposApoyo = listOf(
    TipoApoyo("rescate_busqueda", "Rescate y búsqueda", Icons.Filled.HealthAndSafety),
    TipoApoyo("atencion_medica", "Atención médica", Icons.Filled.MedicalServices),
    TipoApoyo("control_incendio", "Control de incendio", Icons.Filled.LocalFireDepartment),
    TipoApoyo("logistica_traslado", "Logística y traslado", Icons.Filled.LocalShipping),
)

private val prioridades = listOf("critico", "alto", "medio", "bajo")

@Composable
fun ApoyoScreen(
    viewModel: ApoyoViewModel,
    onSeleccionarSeccion: (SeccionTopLevel) -> Unit,
    onCerrarSesion: () -> Unit,
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(estado.mensajeExito) {
        estado.mensajeExito?.let { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
            viewModel.descartarMensajeExito()
        }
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

    Scaffold(
        bottomBar = {
            SentirBottomBar(
                seleccionada = SeccionTopLevel.APOYO,
                onSeleccionar = onSeleccionarSeccion,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SentirFondo,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            EncabezadoSeccion(
                titulo = "Apoyo entre compañeros",
                subtitulo = "Pide refuerzos o súmate a un operativo",
                onCerrarSesion = onCerrarSesion,
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    TarjetaFormulario(
                        estado = estado,
                        onSeleccionarEmergencia = viewModel::seleccionarEmergencia,
                        onAlternarTipo = viewModel::alternarTipo,
                        onCambiarPersonal = viewModel::cambiarPersonalAdicional,
                        onSeleccionarPrioridad = viewModel::seleccionarPrioridad,
                        onCambiarMensaje = viewModel::cambiarMensaje,
                        onEnviar = viewModel::enviarSolicitud,
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = SentirAzul,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pedidos de apoyo activos",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = SentirTexto,
                            )
                            estado.referencia?.let { referencia ->
                                Text(
                                    text = "Distancias desde ${referencia.codigo}",
                                    fontSize = 11.sp,
                                    color = SentirTextoSecundario,
                                )
                            }
                        }
                        Text(
                            text = "${estado.apoyos.size}",
                            fontWeight = FontWeight.Bold,
                            color = SentirAzul,
                            fontSize = 15.sp,
                        )
                    }
                }

                when {
                    estado.cargandoApoyos && estado.apoyos.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = SentirAzul)
                            }
                        }
                    }

                    estado.errorApoyos != null && estado.apoyos.isEmpty() -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = estado.errorApoyos.orEmpty(),
                                        fontSize = 13.sp,
                                        color = SentirTexto,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(onClick = viewModel::cargarApoyos) { Text("Reintentar") }
                                }
                            }
                        }
                    }

                    estado.apoyos.isEmpty() -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = "No hay pedidos de apoyo abiertos.",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = SentirTexto,
                                    )
                                    Text(
                                        text = "Cuando un compañero pida refuerzos aparecerá aquí.",
                                        fontSize = 12.sp,
                                        color = SentirTextoSecundario,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        items(items = estado.apoyos, key = { it.id }) { apoyo ->
                            TarjetaApoyo(
                                apoyo = apoyo,
                                personas = estado.personasPara(apoyo),
                                cargando = estado.accionApoyoId == apoyo.id,
                                esSolicitante = apoyo.solicitante?.id != null &&
                                    apoyo.solicitante.id == estado.operadorId,
                                onCambiarPersonas = { delta ->
                                    viewModel.cambiarPersonasApoyo(apoyo, delta)
                                },
                                onSumarme = { viewModel.sumarme(apoyo) },
                                onCancelar = { viewModel.cancelarApoyo(apoyo) },
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun TarjetaFormulario(
    estado: ApoyoUiState,
    onSeleccionarEmergencia: (String) -> Unit,
    onAlternarTipo: (String) -> Unit,
    onCambiarPersonal: (Int) -> Unit,
    onSeleccionarPrioridad: (String) -> Unit,
    onCambiarMensaje: (String) -> Unit,
    onEnviar: () -> Unit,
) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "PEDIR REFUERZOS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SentirTextoSecundario,
            )
            Spacer(modifier = Modifier.height(10.dp))

            when {
                estado.cargandoEmergencias -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = SentirAzul,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cargando tus emergencias en atención...",
                            fontSize = 12.sp,
                            color = SentirTextoSecundario,
                        )
                    }
                    return@Column
                }

                estado.errorEmergencias != null -> {
                    Text(
                        text = estado.errorEmergencias,
                        fontSize = 12.sp,
                        color = Color(0xFFC62828),
                    )
                    return@Column
                }

                estado.emergencias.isEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "No tienes reportes asignados.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SentirTexto,
                        )
                        Text(
                            text = "Ve a la Bandeja, abre un reporte Nuevo y pulsa " +
                                "\"Tomar reporte\" para poder solicitar apoyo.",
                            fontSize = 13.sp,
                            color = SentirTextoSecundario,
                        )
                    }
                    return@Column
                }
            }

            Text(
                text = "Emergencia a atender",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SentirTextoSecundario,
            )
            Spacer(modifier = Modifier.height(6.dp))
            SelectorEmergencia(
                emergencias = estado.emergencias,
                seleccionada = estado.emergenciaId,
                onSeleccionar = onSeleccionarEmergencia,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Tipo de apoyo que necesitas",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SentirTextoSecundario,
            )
            Spacer(modifier = Modifier.height(6.dp))
            tiposApoyo.chunked(2).forEach { fila ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    fila.forEach { tipo ->
                        TarjetaTipoApoyo(
                            tipo = tipo,
                            seleccionado = tipo.codigo in estado.tiposSeleccionados,
                            onClick = { onAlternarTipo(tipo.codigo) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal adicional",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SentirTextoSecundario,
                    )
                    Text(
                        text = "Cupos que necesitas cubrir",
                        fontSize = 11.sp,
                        color = SentirTextoSecundario,
                    )
                }
                Contador(
                    valor = estado.personalAdicional,
                    onMenos = { onCambiarPersonal(-1) },
                    onMas = { onCambiarPersonal(1) },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Prioridad",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SentirTextoSecundario,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                prioridades.forEach { prioridad ->
                    FilterChip(
                        selected = estado.prioridad == prioridad,
                        onClick = { onSeleccionarPrioridad(prioridad) },
                        label = {
                            Text(
                                text = BandejaFormat.severidadTexto(prioridad),
                                fontSize = 11.sp,
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = estado.mensaje,
                onValueChange = onCambiarMensaje,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Describe qué necesitas (opcional)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                supportingText = {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(text = "${estado.mensaje.length}/500", fontSize = 11.sp)
                    }
                },
            )

            estado.errorFormulario?.let { error ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = error, fontSize = 12.sp, color = Color(0xFFC62828))
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onEnviar,
                enabled = !estado.enviando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SentirAzul),
            ) {
                if (estado.enviando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (estado.enviando) "Enviando..." else "Enviar solicitud de apoyo",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun SelectorEmergencia(
    emergencias: List<ResumenSolicitud>,
    seleccionada: String?,
    onSeleccionar: (String) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    val actual = emergencias.firstOrNull { it.id == seleccionada } ?: emergencias.firstOrNull()

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SentirFondo, RoundedCornerShape(12.dp))
                .clickable { abierto = true }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(BandejaFormat.severidadColor(actual?.severidad.orEmpty()), CircleShape),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = actual?.let { "${it.codigo} · ${it.tipo.nombre}" } ?: "Selecciona una emergencia",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SentirTexto,
                )
                actual?.ubicacion?.direccion?.takeIf { it.isNotBlank() }?.let { direccion ->
                    Text(
                        text = direccion,
                        fontSize = 11.sp,
                        color = SentirTextoSecundario,
                        maxLines = 1,
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = "Abrir selector",
                tint = SentirAzul,
            )
        }

        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            emergencias.forEach { emergencia ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = "${emergencia.codigo} · ${emergencia.tipo.nombre}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = BandejaFormat.estadoTexto(emergencia.estado),
                                fontSize = 11.sp,
                                color = SentirTextoSecundario,
                            )
                        }
                    },
                    onClick = {
                        onSeleccionar(emergencia.id)
                        abierto = false
                    },
                )
            }
        }
    }
}

@Composable
private fun TarjetaTipoApoyo(
    tipo: TipoApoyo,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = if (seleccionado) SentirAzul else SentirTextoSecundario
    Column(
        modifier = modifier
            .background(
                if (seleccionado) SentirAzulClaro else SentirFondo,
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = tipo.icono,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tipo.etiqueta,
                fontSize = 11.sp,
                fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                color = if (seleccionado) SentirAzulOscuro else SentirTexto,
                lineHeight = 14.sp,
            )
        }
    }
}

@Composable
private fun Contador(
    valor: Int,
    onMenos: () -> Unit,
    onMas: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onMenos,
            enabled = valor > 1,
            modifier = Modifier
                .size(34.dp)
                .background(SentirFondo, CircleShape),
        ) {
            Icon(
                imageVector = Icons.Filled.Remove,
                contentDescription = "Quitar",
                tint = if (valor > 1) SentirAzul else SentirTextoSecundario,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = valor.toString(),
            modifier = Modifier.width(38.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = SentirAzulOscuro,
        )
        IconButton(
            onClick = onMas,
            enabled = valor < 100,
            modifier = Modifier
                .size(34.dp)
                .background(SentirAzulClaro, CircleShape),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Agregar",
                tint = SentirAzul,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TarjetaApoyo(
    apoyo: Apoyo,
    personas: Int,
    cargando: Boolean,
    esSolicitante: Boolean,
    onCambiarPersonas: (Int) -> Unit,
    onSumarme: () -> Unit,
    onCancelar: () -> Unit,
) {
    val color = BandejaFormat.severidadColor(apoyo.prioridad)
    val cubierta = apoyo.estado == "cubierta" || apoyo.faltan <= 0

    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = apoyo.codigoSolicitud,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = SentirTexto,
                    modifier = Modifier.weight(1f),
                )
                SeveridadBadge(severidad = apoyo.prioridad)
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                apoyo.ubicacion?.direccion?.takeIf { it.isNotBlank() }?.let { direccion ->
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = SeveridadCritico,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = direccion,
                        fontSize = 12.sp,
                        color = SentirTextoSecundario,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                    )
                }
                BandejaFormat.distanciaTexto(apoyo.distanciaKm)?.let { distancia ->
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = distancia,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SentirAzul,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = apoyo.tiposApoyo.joinToString(" · ") {
                    BandejaFormat.especialidadTexto(it)
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = SentirAzulOscuro,
            )

            if (apoyo.mensaje.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = apoyo.mensaje,
                    fontSize = 12.sp,
                    color = SentirTexto,
                    lineHeight = 17.sp,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (cubierta) {
                    "Cupos cubiertos"
                } else {
                    "Faltan ${apoyo.faltan} de ${apoyo.personalAdicional}"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (cubierta) SentirVerde else color,
            )
            Spacer(modifier = Modifier.height(5.dp))
            val progreso = if (apoyo.personalAdicional <= 0) {
                1f
            } else {
                (apoyo.personalAsignado.toFloat() / apoyo.personalAdicional.toFloat())
                    .coerceIn(0f, 1f)
            }
            LinearProgressIndicator(
                progress = { progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(SentirFondo, RoundedCornerShape(50)),
                color = if (cubierta) SentirVerde else color,
                trackColor = SentirFondo,
            )

            apoyo.solicitante?.let { solicitante ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Pide ${solicitante.nombreCompleto} · ${apoyo.aceptaciones.size} aceptación(es)",
                    fontSize = 10.sp,
                    color = SentirTextoSecundario,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(10.dp))

            when {
                apoyo.aceptadoPorMi -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.HealthAndSafety,
                            contentDescription = null,
                            tint = SentirVerde,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ya te sumaste a este pedido",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SentirVerde,
                        )
                    }
                }

                esSolicitante -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Tú pediste este apoyo",
                            fontSize = 12.sp,
                            color = SentirTextoSecundario,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onCancelar,
                            enabled = !cargando && apoyo.estado == "abierta",
                        ) {
                            Text(
                                text = "Cancelar",
                                fontSize = 12.sp,
                                color = SeveridadCritico,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                cubierta -> {
                    Text(
                        text = "Esta solicitud ya está cubierta en su totalidad.",
                        fontSize = 12.sp,
                        color = SentirTextoSecundario,
                    )
                }

                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "¿Con cuántas personas vas?",
                                fontSize = 11.sp,
                                color = SentirTextoSecundario,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Contador(
                                valor = personas,
                                onMenos = { onCambiarPersonas(-1) },
                                onMas = { onCambiarPersonas(1) },
                            )
                        }
                        Button(
                            onClick = onSumarme,
                            enabled = !cargando,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SentirAzul),
                        ) {
                            if (cargando) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(text = "Voy", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
