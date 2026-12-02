package co.edu.ufpso.sentir.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirAzulClaro
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario

/** Secciones de la barra inferior, en el orden institucional. */
enum class SeccionTopLevel(val etiqueta: String) {
    BANDEJA("Bandeja"),
    APOYO("Apoyo"),
    HISTORIAL("Historial"),
    INVENTARIO("Inventario"),
}

@Composable
fun SentirBottomBar(
    seleccionada: SeccionTopLevel,
    onSeleccionar: (SeccionTopLevel) -> Unit,
) {
    NavigationBar(containerColor = Color.White, tonalElevation = 6.dp) {
        NavigationBarItem(
            selected = seleccionada == SeccionTopLevel.BANDEJA,
            onClick = { onSeleccionar(SeccionTopLevel.BANDEJA) },
            icon = { Icon(imageVector = Icons.AutoMirrored.Filled.List, contentDescription = null) },
            label = { Text(text = SeccionTopLevel.BANDEJA.etiqueta) },
            colors = coloresBarra(),
        )
        NavigationBarItem(
            selected = seleccionada == SeccionTopLevel.APOYO,
            onClick = { onSeleccionar(SeccionTopLevel.APOYO) },
            icon = { Icon(imageVector = Icons.Filled.Groups, contentDescription = null) },
            label = { Text(text = SeccionTopLevel.APOYO.etiqueta) },
            colors = coloresBarra(),
        )
        NavigationBarItem(
            selected = seleccionada == SeccionTopLevel.HISTORIAL,
            onClick = { onSeleccionar(SeccionTopLevel.HISTORIAL) },
            icon = { Icon(imageVector = Icons.Filled.History, contentDescription = null) },
            label = { Text(text = SeccionTopLevel.HISTORIAL.etiqueta) },
            colors = coloresBarra(),
        )
        NavigationBarItem(
            selected = seleccionada == SeccionTopLevel.INVENTARIO,
            onClick = { onSeleccionar(SeccionTopLevel.INVENTARIO) },
            icon = { Icon(imageVector = Icons.Filled.Inventory2, contentDescription = null) },
            label = { Text(text = SeccionTopLevel.INVENTARIO.etiqueta) },
            colors = coloresBarra(),
        )
    }
}

@Composable
private fun coloresBarra() = NavigationBarItemDefaults.colors(
    selectedIconColor = SentirAzul,
    selectedTextColor = SentirAzul,
    indicatorColor = SentirAzulClaro,
    unselectedIconColor = SentirTextoSecundario,
    unselectedTextColor = SentirTextoSecundario,
)

/** Encabezado azul usado por las pantallas de Apoyo e Inventario. */
@Composable
fun EncabezadoSeccion(
    titulo: String,
    subtitulo: String,
    onCerrarSesion: () -> Unit,
    acciones: @Composable RowScope.() -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SentirAzul),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "S",
                    color = SentirAzul,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Text(
                    text = subtitulo,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                )
            }
            acciones()
            IconButton(onClick = onCerrarSesion) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Cerrar sesión",
                    tint = Color.White,
                )
            }
        }
    }
}
