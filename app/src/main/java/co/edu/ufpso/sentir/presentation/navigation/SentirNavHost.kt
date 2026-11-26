package co.edu.ufpso.sentir.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import co.edu.ufpso.sentir.di.AppContainer
import co.edu.ufpso.sentir.presentation.bandeja.BandejaScreen
import co.edu.ufpso.sentir.presentation.bandeja.BandejaViewModel
import co.edu.ufpso.sentir.presentation.bandeja.DestinoBandeja
import co.edu.ufpso.sentir.presentation.common.PlaceholderScreen
import co.edu.ufpso.sentir.presentation.login.LoginScreen
import co.edu.ufpso.sentir.presentation.login.LoginViewModel
import co.edu.ufpso.sentir.ui.theme.SentirAzul
import co.edu.ufpso.sentir.ui.theme.SentirFondo
import co.edu.ufpso.sentir.ui.theme.SentirTextoSecundario
import kotlinx.coroutines.launch

@Composable
fun SentirNavHost(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val backStack = rememberNavBackStack(RutaCargando)
    val sesionRestaurada by container.sessionManager.restored.collectAsStateWithLifecycle()
    val sesion by container.sessionManager.session.collectAsStateWithLifecycle()

    // Restauración de sesión: solo al iniciar, sin consultas periódicas.
    LaunchedEffect(sesionRestaurada, sesion) {
        if (!sesionRestaurada) return@LaunchedEffect
        when {
            sesion == null -> {
                backStack.clear()
                backStack.add(RutaLogin)
            }

            backStack.lastOrNull() == RutaCargando || backStack.lastOrNull() == RutaLogin -> {
                backStack.clear()
                backStack.add(RutaBandeja)
            }
        }
    }

    // Cualquier 401 Borra la sesión; este evento garantiza el regreso al login.
    LaunchedEffect(Unit) {
        container.sessionManager.sessionExpired.collect {
            backStack.clear()
            backStack.add(RutaLogin)
        }
    }

    fun irABandeja() {
        backStack.clear()
        backStack.add(RutaBandeja)
    }

    fun irATopLevel(destino: RutaSentir) {
        backStack.clear()
        backStack.add(RutaBandeja)
        backStack.add(destino)
    }

    fun volver() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { volver() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<RutaCargando> {
                PantallaCargando()
            }

            entry<RutaLogin> {
                val viewModel = viewModel<LoginViewModel>(
                    factory = container.loginViewModelFactory,
                )
                LoginScreen(
                    viewModel = viewModel,
                    onLoginSuccess = { irABandeja() },
                )
            }

            entry<RutaBandeja> {
                val viewModel = viewModel<BandejaViewModel>(
                    factory = container.bandejaViewModelFactory,
                )
                BandejaScreen(
                    viewModel = viewModel,
                    onAbrirDetalle = { id -> backStack.add(RutaDetalle(id)) },
                    onIrA = { destino ->
                        val ruta = when (destino) {
                            DestinoBandeja.APOYO -> RutaApoyo
                            DestinoBandeja.HISTORIAL -> RutaHistorial
                            DestinoBandeja.PERFIL -> RutaPerfil
                        }
                        irATopLevel(ruta)
                    },
                    onCerrarSesion = {
                        scope.launch { container.sessionManager.cerrarSesion() }
                    },
                )
            }

            entry<RutaDetalle> { destino ->
                PlaceholderScreen(
                    titulo = "Detalle del reporte",
                    detalle = "Reporte ${destino.id}.\nLa gestión del reporte estará disponible cuando se publique la siguiente fase.",
                    onVolver = { volver() },
                )
            }

            entry<RutaApoyo> {
                PlaceholderScreen(
                    titulo = "Apoyo entre compañeros",
                    detalle = "Coordinación de unidades y solicitudes de apoyo.",
                    onVolver = { volver() },
                )
            }

            entry<RutaHistorial> {
                PlaceholderScreen(
                    titulo = "Historial",
                    detalle = "Consulta de reportes atendidos y descartados.",
                    onVolver = { volver() },
                )
            }

            entry<RutaPerfil> {
                PlaceholderScreen(
                    titulo = "Perfil del operador",
                    detalle = "Datos de la cuenta institucional y preferencias del operador.",
                    onVolver = { volver() },
                )
            }
        },
    )
}

@Composable
private fun PantallaCargando() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SentirFondo),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            CircularProgressIndicator(color = SentirAzul)
            Text(
                text = "Preparando el panel SENTIR...",
                style = MaterialTheme.typography.bodyMedium,
                color = SentirTextoSecundario,
                textAlign = TextAlign.Center,
            )
        }
    }
}
