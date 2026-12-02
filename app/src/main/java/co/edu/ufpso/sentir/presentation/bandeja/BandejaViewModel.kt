package co.edu.ufpso.sentir.presentation.bandeja

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.data.model.StoredSession
import co.edu.ufpso.sentir.data.realtime.EventoRealtime
import co.edu.ufpso.sentir.data.realtime.RealtimeClient
import co.edu.ufpso.sentir.data.repository.SessionManager
import co.edu.ufpso.sentir.domain.model.BandejaTab
import co.edu.ufpso.sentir.domain.model.SeveridadFiltro
import co.edu.ufpso.sentir.domain.repository.BandejaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BandejaUiState(
    val tab: BandejaTab = BandejaTab.NUEVAS,
    val severidad: SeveridadFiltro = SeveridadFiltro.TODOS,
    val reportes: List<ResumenSolicitud> = emptyList(),
    val pendientes: List<ResumenSolicitud> = emptyList(),
    val cargando: Boolean = false,
    val refrescando: Boolean = false,
    val error: String? = null,
    val sesion: StoredSession? = null,
)

class BandejaViewModel(
    private val bandejaRepository: BandejaRepository,
    sessionManager: SessionManager,
    private val realtimeClient: RealtimeClient,
    tabInicial: BandejaTab = BandejaTab.NUEVAS,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BandejaUiState(tab = tabInicial))
    private var cargaJob: Job? = null

    val uiState: StateFlow<BandejaUiState> = combine(
        sessionManager.session,
        _uiState,
    ) { sesion, estado -> estado.copy(sesion = sesion) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BandejaUiState(tab = tabInicial),
        )

    init {
        // Carga inicial al abrir la pantalla. Sin temporizadores ni polling.
        cargar()
        cargarPendientes()
        observarRealtime()
    }

    private fun observarRealtime() {
        viewModelScope.launch {
            realtimeClient.eventos.collect { evento ->
                when (evento) {
                    is EventoRealtime.Autenticado -> {
                        cargar(silencioso = true)
                        cargarPendientes()
                    }

                    is EventoRealtime.Evento -> when (evento.nombre) {
                        "solicitud.creada",
                        "solicitud.estado_cambiado",
                        "solicitud.severidad_cambiada",
                        -> {
                            cargar(silencioso = true)
                            cargarPendientes()
                        }
                    }

                    else -> Unit
                }
            }
        }
    }

    fun cambiarTab(tab: BandejaTab) {
        if (_uiState.value.tab == tab) return
        _uiState.update { it.copy(tab = tab, reportes = emptyList()) }
        cargar()
    }

    fun cambiarSeveridad(severidad: SeveridadFiltro) {
        if (_uiState.value.severidad == severidad) return
        _uiState.update { it.copy(severidad = severidad) }
        cargar(silencioso = true)
    }

    fun refrescar() {
        cargar(esRefresh = true)
        cargarPendientes()
    }

    private fun cargar(silencioso: Boolean = false, esRefresh: Boolean = false) {
        cargaJob?.cancel()
        val actual = _uiState.value

        cargaJob = viewModelScope.launch {
            _uiState.update {
                when {
                    esRefresh -> it.copy(refrescando = true, error = null)
                    silencioso -> it.copy(error = null)
                    else -> it.copy(cargando = true, error = null)
                }
            }

            val resultado = bandejaRepository.cargar(actual.tab, actual.severidad)
            resultado.fold(
                onSuccess = { reportes ->
                    // El backend ya entrega el orden; no reordenamos localmente.
                    _uiState.update {
                        it.copy(
                            reportes = reportes,
                            cargando = false,
                            refrescando = false,
                            error = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            refrescando = false,
                            error = error.message ?: "No fue posible cargar los reportes",
                        )
                    }
                },
            )
        }
    }

    private fun cargarPendientes() {
        viewModelScope.launch {
            bandejaRepository.pendientes().onSuccess { nuevos ->
                _uiState.update { it.copy(pendientes = nuevos) }
            }
        }
    }
}
