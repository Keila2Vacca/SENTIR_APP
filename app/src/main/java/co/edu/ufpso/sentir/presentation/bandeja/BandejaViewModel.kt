package co.edu.ufpso.sentir.presentation.bandeja

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.data.model.StoredSession
import co.edu.ufpso.sentir.data.repository.SessionManager
import co.edu.ufpso.sentir.domain.model.BandejaTab
import co.edu.ufpso.sentir.domain.model.SeveridadFiltro
import co.edu.ufpso.sentir.domain.repository.BandejaRepository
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
    val cargando: Boolean = false,
    val refrescando: Boolean = false,
    val error: String? = null,
    val sesion: StoredSession? = null,
)

class BandejaViewModel(
    private val bandejaRepository: BandejaRepository,
    sessionManager: SessionManager,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BandejaUiState())

    val uiState: StateFlow<BandejaUiState> = combine(
        sessionManager.session,
        _uiState,
    ) { sesion, estado -> estado.copy(sesion = sesion) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BandejaUiState(),
        )

    init {
        // Carga inicial al entrar a la pantalla. No hay temporizadores ni polling.
        cargar()
    }

    fun cambiarTab(tab: BandejaTab) {
        if (_uiState.value.tab == tab) return
        _uiState.update { it.copy(tab = tab) }
        cargar()
    }

    fun cambiarSeveridad(severidad: SeveridadFiltro) {
        if (_uiState.value.severidad == severidad) return
        _uiState.update { it.copy(severidad = severidad) }
        cargar()
    }

    fun refrescar() = cargar(esRefresh = true)

    private fun cargar(esRefresh: Boolean = false) {
        val actual = _uiState.value
        if (actual.cargando || actual.refrescando) return

        viewModelScope.launch {
            _uiState.update {
                if (esRefresh) it.copy(refrescando = true, error = null)
                else it.copy(cargando = true, error = null)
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
}
