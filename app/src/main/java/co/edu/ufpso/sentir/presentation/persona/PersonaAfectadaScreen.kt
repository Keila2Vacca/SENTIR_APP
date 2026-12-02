package co.edu.ufpso.sentir.presentation.persona

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.ufpso.sentir.data.model.ContactoEmergencia
import co.edu.ufpso.sentir.data.model.Observacion
import co.edu.ufpso.sentir.data.model.PerfilPersona
import co.edu.ufpso.sentir.presentation.bandeja.BandejaFormat
import co.edu.ufpso.sentir.presentation.bandeja.SeveridadBadge
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirAzulClaro
import co.edu.ufpso.sentir.ui.theme.SentirAzulOscuro
import co.edu.ufpso.sentir.ui.theme.SentirFondo
import co.edu.ufpso.sentir.ui.theme.SentirTexto
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario
import co.edu.ufpso.sentir.ui.theme.SentirVerde
import kotlinx.coroutines.launch

@Composable
fun PersonaAfectadaScreen(
    viewModel: PersonaAfectadaViewModel,
    codigo: String,
    severidad: String,
    tipoNombre: String,
    nombreCiudadano: String,
    direccion: String?,
    onVolver: () -> Unit,
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.descartarMensaje()
        }
    }

    fun copiar(telefono: String) {
        clipboard.setText(AnnotatedString(telefono))
        scope.launch { snackbarHostState.showSnackbar("Teléfono copiado: $telefono") }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = SentirFondo,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            EncabezadoPersona(
                codigo = codigo,
                severidad = severidad,
                tipoNombre = tipoNombre,
                onVolver = onVolver,
            )

            when {
                estado.cargando -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SentirAzul)
                    }
                }

                estado.perfil == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = Color(0xFFC62828),
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = nombreCiudadano,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = SentirTexto,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = estado.error.orEmpty(),
                                fontSize = 14.sp,
                                color = SentirTextoSecundario,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            if (!estado.noRegistrado) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                            }
                        }
                    }
                }

                else -> {
                    val perfil = estado.perfil
                    if (perfil != null) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item { TarjetaIdentidad(perfil) }
                            item {
                                TarjetaContacto(
                                    perfil = perfil,
                                    direccion = direccion,
                                    onCopiar = ::copiar,
                                )
                            }
                            item { TarjetaPerfilMedico(perfil) }
                            item {
                                TarjetaObservaciones(
                                    observaciones = estado.observaciones,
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
}

@Composable
private fun EncabezadoPersona(
    codigo: String,
    severidad: String,
    tipoNombre: String,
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
                text = "#$codigo",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
            Text(
                text = tipoNombre,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
            )
        }
        SeveridadBadge(severidad = severidad)
        Spacer(modifier = Modifier.width(8.dp))
    }
}

@Composable
private fun TarjetaIdentidad(perfil: PerfilPersona) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(SentirAzulClaro, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = perfil.nombreCompleto.take(1).uppercase(),
                    color = SentirAzulOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = perfil.nombreCompleto,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTexto,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${perfil.edad} años · ${perfil.tipoDocumento} ${perfil.numeroDocumento}",
                    fontSize = 12.sp,
                    color = SentirTextoSecundario,
                )
            }
        }
    }
}

@Composable
private fun TarjetaContacto(
    perfil: PerfilPersona,
    direccion: String?,
    onCopiar: (String) -> Unit,
) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            TituloSeccion(Icons.Filled.Phone, "INFORMACIÓN DE CONTACTO")

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Teléfono",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SentirTextoSecundario,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = perfil.telefono,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SentirTexto,
                    modifier = Modifier.weight(1f),
                )
                BotonCopiar(onClick = { onCopiar(perfil.telefono) })
            }

            if (!direccion.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Dirección",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SentirTextoSecundario,
                )
                Text(text = direccion, fontSize = 14.sp, color = SentirTexto)
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "CONTACTOS DE EMERGENCIA",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SentirTextoSecundario,
            )

            if (perfil.contactosEmergencia.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Sin registros", fontSize = 13.sp, color = SentirTextoSecundario)
            } else {
                perfil.contactosEmergencia.forEach { contacto ->
                    ContactoEmergenciaCard(contacto = contacto, onCopiar = onCopiar)
                }
            }
        }
    }
}

@Composable
private fun ContactoEmergenciaCard(
    contacto: ContactoEmergencia,
    onCopiar: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .background(SentirFondo, RoundedCornerShape(10.dp))
            .padding(10.dp),
    ) {
        Text(
            text = contacto.nombreCompleto,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = SentirTexto,
        )
        Text(
            text = contacto.parentesco,
            fontSize = 11.sp,
            color = SentirTextoSecundario,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = contacto.telefono,
                fontSize = 13.sp,
                color = SentirTexto,
                modifier = Modifier.weight(1f),
            )
            BotonCopiar(onClick = { onCopiar(contacto.telefono) })
        }
    }
}

@Composable
private fun BotonCopiar(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = "COPIAR", fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TarjetaPerfilMedico(perfil: PerfilPersona) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            TituloSeccion(Icons.Filled.MedicalServices, "PERFIL MÉDICO RELEVANTE")

            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color(0xFFFDE7E7), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bloodtype,
                        contentDescription = null,
                        tint = Color(0xFFC62828),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Tipo de sangre",
                        fontSize = 11.sp,
                        color = SentirTextoSecundario,
                    )
                    Text(
                        text = if (perfil.tipoSangre.equals("desconocido", true)) {
                            "No registrado"
                        } else {
                            perfil.tipoSangre
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SentirTexto,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            ListaMedica("Alergias", perfil.alergias, Color(0xFFC62828))
            Spacer(modifier = Modifier.height(10.dp))
            ListaMedica("Condiciones crónicas", perfil.condicionesCronicas, Color(0xFFEF6C00))
            Spacer(modifier = Modifier.height(10.dp))
            ListaMedica("Medicamentos actuales", perfil.medicamentos, SentirVerde)
        }
    }
}

@Composable
private fun ListaMedica(titulo: String, valores: List<String>, color: Color) {
    Column {
        Text(
            text = titulo,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = SentirTextoSecundario,
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (valores.isEmpty()) {
            Text(text = "Sin registros", fontSize = 13.sp, color = SentirTextoSecundario)
        } else {
            valores.chunked(2).forEach { fila ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    fila.forEach { valor ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .background(color.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(color, RoundedCornerShape(50)),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = valor, fontSize = 12.sp, color = SentirTexto)
                        }
                    }
                    if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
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
            TituloSeccion(Icons.Filled.Description, "OBSERVACIÓN DEL OPERADOR")

            if (observaciones.isNotEmpty()) {
                observaciones.takeLast(3).forEach { observacion ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SentirFondo, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                    ) {
                        Text(text = observacion.texto, fontSize = 12.sp, color = SentirTexto)
                        Text(
                            text = BandejaFormat.fechaHoraBogota(observacion.fecha),
                            fontSize = 10.sp,
                            color = SentirTextoSecundario,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = texto,
                onValueChange = onTextoChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Agregar observación (máx. 500)") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(10.dp),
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
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onAgregar,
                enabled = !enviando && texto.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SentirAzul),
            ) {
                Text(text = if (enviando) "Guardando..." else "Agregar observación")
            }
        }
    }
}

@Composable
private fun TituloSeccion(icono: androidx.compose.ui.graphics.vector.ImageVector, titulo: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = SentirAzul,
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = titulo,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = SentirTextoSecundario,
        )
    }
}
