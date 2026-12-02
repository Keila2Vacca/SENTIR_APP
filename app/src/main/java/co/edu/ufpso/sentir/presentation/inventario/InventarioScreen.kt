package co.edu.ufpso.sentir.presentation.inventario

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.ufpso.sentir.data.model.CategoriaInventario
import co.edu.ufpso.sentir.data.model.Inventario
import co.edu.ufpso.sentir.data.model.PersonalInventario
import co.edu.ufpso.sentir.data.model.PorEstado
import co.edu.ufpso.sentir.data.model.Unidad
import co.edu.ufpso.sentir.presentation.bandeja.BandejaFormat
import co.edu.ufpso.sentir.presentation.common.EncabezadoSeccion
import co.edu.ufpso.sentir.presentation.common.SeccionTopLevel
import co.edu.ufpso.sentir.presentation.common.SentirBottomBar
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirAzulClaro
import co.edu.ufpso.sentir.ui.theme.SentirFondo
import co.edu.ufpso.sentir.ui.theme.SentirTexto
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario
import co.edu.ufpso.sentir.ui.theme.SentirVerde
import co.edu.ufpso.sentir.ui.theme.SeveridadCritico
import co.edu.ufpso.sentir.ui.theme.SeveridadMedio

@Composable
fun InventarioScreen(
    viewModel: InventarioViewModel,
    onSeleccionarSeccion: (SeccionTopLevel) -> Unit,
    onCerrarSesion: () -> Unit,
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            SentirBottomBar(
                seleccionada = SeccionTopLevel.INVENTARIO,
                onSeleccionar = onSeleccionarSeccion,
            )
        },
        containerColor = SentirFondo,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            EncabezadoSeccion(
                titulo = "Inventario de recursos",
                subtitulo = "Estado operativo del equipo",
                onCerrarSesion = onCerrarSesion,
            )

            when {
                estado.cargando && estado.inventario == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SentirAzul)
                    }
                }

                estado.error != null && estado.inventario == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Text(
                                text = estado.error.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = SentirTexto,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = viewModel::cargar) { Text("Reintentar") }
                        }
                    }
                }

                estado.inventario != null -> {
                    val inventario = estado.inventario
                    if (inventario != null) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item { ResumenInventario(inventario) }
                            item { BarraSegmentada(inventario.porEstado) }

                            items(
                                items = inventario.porCategoria,
                                key = { it.categoria },
                            ) { categoria ->
                                AcordeonCategoria(
                                    datos = categoria,
                                    expandida = categoria.categoria in estado.expandidas,
                                    unidades = estado.unidades[categoria.categoria],
                                    cargando = estado.cargandoCategoria == categoria.categoria,
                                    error = estado.erroresCategoria[categoria.categoria],
                                    onToggle = { viewModel.alternarCategoria(categoria.categoria) },
                                )
                            }

                            item {
                                AcordeonPersonal(
                                    personal = inventario.personal,
                                    expandida = InventarioViewModel.PERSONAL in estado.expandidas,
                                    onToggle = { viewModel.alternarCategoria(InventarioViewModel.PERSONAL) },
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
private fun ResumenInventario(inventario: Inventario) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = SentirAzul)) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "UNIDADES REGISTRADAS",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = inventario.totalUnidades.toString(),
                    color = Color.White,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${inventario.porcentajeOperativo}% operativo",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContadorResumen("Operativas", inventario.operativas, SentirVerde, Modifier.weight(1f))
                ContadorResumen(
                    "Mantenimiento",
                    inventario.porEstado.mantenimiento,
                    SeveridadMedio,
                    Modifier.weight(1f),
                )
                ContadorResumen(
                    "Fuera de servicio",
                    inventario.porEstado.fueraServicio,
                    SeveridadCritico,
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ContadorResumen(
    etiqueta: String,
    valor: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = valor.toString(),
            color = color,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = etiqueta,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 9.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun BarraSegmentada(porEstado: PorEstado) {
    val segmentos = listOf(
        porEstado.disponible to SentirVerde,
        porEstado.ocupada to SentirAzul,
        porEstado.mantenimiento to SeveridadMedio,
        porEstado.fueraServicio to SeveridadCritico,
    )
    val total = segmentos.sumOf { it.first }

    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "DISTRIBUCIÓN POR ESTADO",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SentirTextoSecundario,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(50)),
            ) {
                if (total == 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFE0E4EA)),
                    )
                } else {
                    segmentos.forEach { (cantidad, color) ->
                        if (cantidad > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(cantidad.toFloat())
                                    .fillMaxHeight()
                                    .background(color),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Leyenda("Disponible", porEstado.disponible, SentirVerde)
                Leyenda("Ocupada", porEstado.ocupada, SentirAzul)
                Leyenda("Mant.", porEstado.mantenimiento, SeveridadMedio)
                Leyenda("Fuera", porEstado.fueraServicio, SeveridadCritico)
            }
        }
    }
}

@Composable
private fun RowScope.Leyenda(etiqueta: String, valor: Int, color: Color) {
    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Column {
            Text(text = valor.toString(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SentirTexto)
            Text(text = etiqueta, fontSize = 9.sp, color = SentirTextoSecundario, maxLines = 1)
        }
    }
}

@Composable
private fun AcordeonCategoria(
    datos: CategoriaInventario,
    expandida: Boolean,
    unidades: List<Unidad>?,
    cargando: Boolean,
    error: String?,
    onToggle: () -> Unit,
) {
    val color = colorCategoria(datos.categoria)
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(color.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = iconoCategoria(datos.categoria),
                        contentDescription = null,
                        tint = color,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = BandejaFormat.categoriaTexto(datos.categoria),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = SentirTexto,
                    )
                    Text(
                        text = "${datos.total} unidades · ${datos.disponible} disponibles",
                        fontSize = 11.sp,
                        color = SentirTextoSecundario,
                    )
                }
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (expandida) Icons.Filled.Remove else Icons.Filled.Add,
                        contentDescription = if (expandida) "Contraer" else "Expandir",
                        tint = SentirAzul,
                    )
                }
            }

            if (expandida) {
                HorizontalDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipEstado("Disponible", datos.disponible, SentirVerde)
                        ChipEstado("Ocupada", datos.ocupada, SentirAzul)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipEstado("Mantenimiento", datos.mantenimiento, SeveridadMedio)
                        ChipEstado("Fuera de servicio", datos.fueraServicio, SeveridadCritico)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    when {
                        cargando -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = SentirAzul,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Cargando unidades...",
                                    fontSize = 12.sp,
                                    color = SentirTextoSecundario,
                                )
                            }
                        }

                        error != null -> {
                            Text(text = error, fontSize = 12.sp, color = Color(0xFFC62828))
                        }

                        unidades.isNullOrEmpty() -> {
                            Text(
                                text = "Sin unidades registradas en esta categoría.",
                                fontSize = 12.sp,
                                color = SentirTextoSecundario,
                            )
                        }

                        else -> {
                            unidades.forEachIndexed { indice, unidad ->
                                if (indice > 0) Spacer(modifier = Modifier.height(8.dp))
                                UnidadItem(unidad)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipEstado(etiqueta: String, valor: Int, color: Color) {
    Row(
        modifier = Modifier
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, CircleShape),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = "$etiqueta $valor",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
private fun UnidadItem(unidad: Unidad) {
    val color = BandejaFormat.unidadEstadoColor(unidad.estado)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SentirFondo, RoundedCornerShape(10.dp))
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = unidad.nombre,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = SentirTexto,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = BandejaFormat.unidadEstadoTexto(unidad.estado),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        val detalles = buildList {
            if (unidad.personal > 0) add("${unidad.personal} personas")
            unidad.especialidades.forEach { add(BandejaFormat.especialidadTexto(it)) }
        }
        if (detalles.isNotEmpty()) {
            Text(
                text = detalles.joinToString(" · "),
                fontSize = 11.sp,
                color = SentirTextoSecundario,
            )
        }
        unidad.base?.direccion?.takeIf { it.isNotBlank() }?.let { direccion ->
            Text(
                text = direccion,
                fontSize = 10.sp,
                color = SentirTextoSecundario,
            )
        }
    }
}

@Composable
private fun AcordeonPersonal(
    personal: PersonalInventario,
    expandida: Boolean,
    onToggle: () -> Unit,
) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(SentirAzulClaro, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = SentirAzul,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal operativo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = SentirTexto,
                    )
                    Text(
                        text = "${personal.total} personas · ${personal.disponible} disponibles",
                        fontSize = 11.sp,
                        color = SentirTextoSecundario,
                    )
                }
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (expandida) Icons.Filled.Remove else Icons.Filled.Add,
                        contentDescription = if (expandida) "Contraer" else "Expandir",
                        tint = SentirAzul,
                    )
                }
            }

            if (expandida) {
                HorizontalDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipEstado("Disponibles", personal.disponible, SentirVerde)
                        ChipEstado(
                            "No disponibles",
                            (personal.total - personal.disponible).coerceAtLeast(0),
                            SeveridadCritico,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "El personal se cuenta en personas y es independiente de las unidades.",
                        fontSize = 11.sp,
                        color = SentirTextoSecundario,
                    )
                }
            }
        }
    }
}

private fun iconoCategoria(categoria: String): ImageVector = when (categoria) {
    "vehiculo_socorro" -> Icons.Filled.DirectionsCar
    "brigada" -> Icons.Filled.Groups
    "equipo_tactico" -> Icons.Filled.Build
    "equipamiento_rescate" -> Icons.Filled.Handyman
    else -> Icons.Filled.Build
}

private fun colorCategoria(categoria: String): Color = when (categoria) {
    "vehiculo_socorro" -> SentirAzul
    "brigada" -> SentirVerde
    "equipo_tactico" -> SeveridadMedio
    "equipamiento_rescate" -> SeveridadCritico
    else -> SentirAzul
}
