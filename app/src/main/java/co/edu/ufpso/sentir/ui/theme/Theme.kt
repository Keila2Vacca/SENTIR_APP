package co.edu.ufpso.sentir.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = SentirAzulClaro,
    onPrimary = SentirAzulOscuro,
    primaryContainer = SentirAzulOscuro,
    onPrimaryContainer = Color.White,
    secondary = SentirVerde,
    onSecondary = Color.White,
    background = Color(0xFF121826),
    surface = Color(0xFF1B2434),
    onSurface = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = SentirAzul,
    onPrimary = Color.White,
    primaryContainer = SentirAzulClaro,
    onPrimaryContainer = SentirAzulOscuro,
    secondary = SentirVerde,
    onSecondary = Color.White,
    background = SentirFondo,
    surface = Color.White,
    onSurface = SentirTexto,
)

@Composable
fun SENTIR_APPTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
