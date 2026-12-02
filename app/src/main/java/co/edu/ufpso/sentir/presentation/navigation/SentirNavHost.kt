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
import co.edu.ufpso.sentir.domain.model.BandejaTab
import co.edu.ufpso.sentir.presentation.apoyo.ApoyoViewModel
import co.edu.ufpso.sentir.presentation.apoyo.ApoyoScreen
import co.edu.ufpso.sentir.presentation.bandeja.BandejaScreen
import co.edu.ufpso.sentir.presentation.bandeja.BandejaViewModel
import co.edu.ufpso.sentir.presentation.common.SeccionTopLevel
import co.edu.ufpso.sentir.presentation.detalle.DetalleReporteScreen
import co.edu.ufpso.sentir.presentation.detalle.DetalleReporteViewModel
import co.edu.ufpso.sentir.presentation.inventario.InventarioScreen
import co.edu.ufpso.sentir.presentation.inventario.InventarioViewModel
import co.edu.ufpso.sentir.presentation.login.LoginScreen
import co.edu.ufpso.sentir.presentation.login.LoginViewModel
import co.edu.ufpso.sentir.presentation.persona.PersonaAfectadaScreen
import co.edu.ufpso.sentir.presentation.persona.PersonaAfectadaViewModel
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
    val destinoNotificacion by container.notificationTarget.collectAsStateWithLifecycle()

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

    // Cualquier 401 borra la sesión; este evento garantiza el regreso al login.
    LaunchedEffect(Unit) {
        container.sessionManager.sessionExpired.collect {
            backStack.clear()
            backStack.add(RutaLogin)
        }
    }

    // Una notificación push abre el detalle o la pantalla de apoyo con los
    // datos que trae; el resto se consulta por HTTPS al abrir la pantalla.
    LaunchedEffect(destinoNotificacion, sesion) {
        val destino = destinoNotificacion ?: return@LaunchedEffect
        val actual = sesion ?: return@LaunchedEffect
        // El rol ya se validó al iniciar sesión; se usa para evitar navegar
        // antes de que la sesión esté disponible.
        if (actual.token.isBlank()) return@LaunchedEffect

        backStack.clear()
        backStack.add(RutaBandeja)
        when {
            destino.solicitudId != null -> backStack.add(RutaDetalle(destino.solicitudId))
            destino.apoyoId != null -> backStack.add(RutaApoyo)
        }
        container.consumirNotificacion()
    }

    fun irABandeja() {
        backStack.clear()
        backStack.add(RutaBandeja)
    }

    fun irATopLevel(destino: RutaSentir) {
        backStack.clear()
        if (destino != RutaBandeja) backStack.add(RutaBandeja)
        backStack.add(destino)
    }

    fun irASeccion(seccion: SeccionTopLevel) {
        when (seccion) {
            SeccionTopLevel.BANDEJA -> irABandeja()
            SeccionTopLevel.APOYO -> irATopLevel(RutaApoyo)
            SeccionTopLevel.HISTORIAL -> irATopLevel(RutaHistorial)
            SeccionTopLevel.INVENTARIO -> irATopLevel(RutaInventario)
        }
    }

    fun volver() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun cerrarSesion() {
        scope.launch { container.sessionManager.cerrarSesion() }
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
                    factory = container.bandejaViewModelFactory(BandejaTab.NUEVAS),
                )
                BandejaScreen(
                    viewModel = viewModel,
                    seccionActiva = SeccionTopLevel.BANDEJA,
                    onSeleccionarSeccion = ::irASeccion,
                    onCambiarTab = viewModel::cambiarTab,
                    onAbrirDetalle = { id -> backStack.add(RutaDetalle(id)) },
                    onCerrarSesion = ::cerrarSesion,
                )
            }

            entry<RutaHistorial> {
                val viewModel = viewModel<BandejaViewModel>(
                    factory = container.bandejaViewModelFactory(BandejaTab.ARCHIVADAS),
                )
                BandejaScreen(
                    viewModel = viewModel,
                    seccionActiva = SeccionTopLevel.HISTORIAL,
                    onSeleccionarSeccion = ::irASeccion,
                    onCambiarTab = viewModel::cambiarTab,
                    onAbrirDetalle = { id -> backStack.add(RutaDetalle(id)) },
                    onCerrarSesion = ::cerrarSesion,
                )
            }

            entry<RutaDetalle> { destino ->
                val viewModel = viewModel<DetalleReporteViewModel>(
                    factory = container.detalleViewModelFactory(destino.id),
                )
                DetalleReporteScreen(
                    viewModel = viewModel,
                    onVolver = { volver() },
                    onVerPersona = { idCiudadano, solicitudId, codigo, severidad, tipo, nombre, direccion ->
                        backStack.add(
                            RutaPersona(
                                idCiudadano = idCiudadano,
                                solicitudId = solicitudId,
                                codigo = codigo,
                                severidad = severidad,
                                tipoNombre = tipo,
                                nombreCiudadano = nombre,
                                direccion = direccion,
                            ),
                        )
                    },
                )
            }

            entry<RutaPersona> { destino ->
                val viewModel = viewModel<PersonaAfectadaViewModel>(
                    factory = container.personaViewModelFactory(
                        idCiudadano = destino.idCiudadano,
                        solicitudId = destino.solicitudId,
                    ),
                )
                PersonaAfectadaScreen(
                    viewModel = viewModel,
                    codigo = destino.codigo,
                    severidad = destino.severidad,
                    tipoNombre = destino.tipoNombre,
                    nombreCiudadano = destino.nombreCiudadano,
                    direccion = destino.direccion,
                    onVolver = { volver() },
                )
            }

            entry<RutaApoyo> {
                val viewModel = viewModel<ApoyoViewModel>(
                    factory = container.apoyoViewModelFactory,
                )
                ApoyoScreen(
                    viewModel = viewModel,
                    onSeleccionarSeccion = ::irASeccion,
                    onCerrarSesion = ::cerrarSesion,
                )
            }

            entry<RutaInventario> {
                val viewModel = viewModel<InventarioViewModel>(
                    factory = container.inventarioViewModelFactory,
                )
                InventarioScreen(
                    viewModel = viewModel,
                    onSeleccionarSeccion = ::irASeccion,
                    onCerrarSesion = ::cerrarSesion,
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
