package co.edu.ufpso.sentir.presentation.bandeja

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.ufpso.sentir.domain.model.BandejaTab
import co.edu.ufpso.sentir.domain.model.SeveridadFiltro
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirAzulClaro
import co.edu.ufpso.sentir.ui.theme.SentirAzulOscuro
import co.edu.ufpso.sentir.ui.theme.SentirFondo
import co.edu.ufpso.sentir.ui.theme.SentirTexto
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario
import co.edu.ufpso.sentir.ui.theme.SentirVerde

enum class DestinoBandeja { APOYO, HISTORIAL, PERFIL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BandejaScreen(
    viewModel: BandejaViewModel,
    onAbrirDetalle: (String) -> Unit,
    onIrA: (DestinoBandeja) -> Unit,
    onCerrarSesion: () -> Unit,
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val nombreOperador = estado.sesion?.usuario?.nombreCompleto ?: "Operador SENTIR"

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 4.dp) {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(imageVector = Icons.Filled.List, contentDescription = null) },
                    label = { Text(text = "Bandeja") },
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { onIrA(DestinoBandeja.APOYO) },
                    icon = { Icon(imageVector = Icons.Filled.Help, contentDescription = null) },
                    label = { Text(text = "Apoyo") },
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { onIrA(DestinoBandeja.HISTORIAL) },
                    icon = { Icon(imageVector = Icons.Filled.History, contentDescription = null) },
                    label = { Text(text = "Historial") },
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { onIrA(DestinoBandeja.PERFIL) },
                    icon = { Icon(imageVector = Icons.Filled.Person, contentDescription = null) },
                    label = { Text(text = "Perfil") },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SentirFondo),
        ) {
            EncabezadoOperador(nombreOperador, onCerrarSesion)

            TabRow(selectedTabIndex = estado.tab.ordinal) {
                BandejaTab.entries.forEach { tab ->
                    Tab(
                        selected = estado.tab == tab,
                        onClick = { viewModel.cambiarTab(tab) },
                        text = {
                            Text(
                                text = if (tab == BandejaTab.NUEVAS) "Reportes nuevos" else "Atendidos / Archivados",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                    )
                }
            }

            ChipsSeveridad(estado.severidad, viewModel::cambiarSeveridad)

            PullToRefreshBox(
                isRefreshing = estado.refrescando,
                onRefresh = viewModel::refrescar,
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    estado.cargando && estado.reportes.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SentirAzul)
                        }
                    }

                    estado.error != null && estado.reportes.isEmpty() -> {
                        EstadoError(mensaje = estado.error.orEmpty(), onReintentar = viewModel::refrescar)
                    }

                    estado.reportes.isEmpty() -> {
                        EstadoVacio()
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 16.dp,
                                vertical = 12.dp,
                            ),
                        ) {
                            if (estado.error != null) {
                                item {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4E5)),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = estado.error.orEmpty(),
                                                color = Color(0xFF8A4B00),
                                                fontSize = 12.sp,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(onClick = viewModel::refrescar) {
                                                Text(text = "Reintentar", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            items(items = estado.reportes, key = { it.id }) { reporte ->
                                ReporteCard(reporte = reporte, onClick = { onAbrirDetalle(reporte.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EncabezadoOperador(
    nombreOperador: String,
    onCerrarSesion: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SentirAzul)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "S", color = SentirAzul, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "SENTIR", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(text = "PANEL DEL OPERADOR", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
            }
            BadgedBox(
                badge = { Badge(containerColor = Color(0xFFFF5252)) { Text(text = "3") } },
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = "Notificaciones",
                    tint = Color.White,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(onClick = onCerrarSesion) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Cerrar sesión",
                    tint = Color.White,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(SentirAzulClaro, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = nombreOperador.take(1).uppercase(),
                        color = SentirAzulOscuro,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nombreOperador,
                        fontWeight = FontWeight.Bold,
                        color = SentirTexto,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = "Operadora / Operador - Equipo de Emergencia",
                        color = SentirTextoSecundario,
                        fontSize = 11.sp,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(SentirVerde, CircleShape),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(text = "En línea", color = SentirVerde, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ChipsSeveridad(
    seleccionada: SeveridadFiltro,
    onSeleccionar: (SeveridadFiltro) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SeveridadFiltro.entries.forEach { filtro ->
            FilterChip(
                selected = seleccionada == filtro,
                onClick = { onSeleccionar(filtro) },
                label = {
                    Text(
                        text = if (filtro == SeveridadFiltro.TODOS) "Todos" else BandejaFormat.severidadTexto(filtro.valor.orEmpty()),
                        fontSize = 12.sp,
                    )
                },
            )
        }
    }
}

@Composable
private fun EstadoVacio() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.List,
                contentDescription = null,
                tint = SentirTextoSecundario,
                modifier = Modifier.size(42.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Sin reportes en esta vista",
                style = MaterialTheme.typography.titleMedium,
                color = SentirTexto,
            )
            Text(
                text = "Desliza hacia abajo para actualizar",
                fontSize = 12.sp,
                color = SentirTextoSecundario,
            )
        }
    }
}

@Composable
private fun EstadoError(mensaje: String, onReintentar: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyLarge,
                color = SentirTexto,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onReintentar) { Text(text = "Reintentar") }
        }
    }
}
