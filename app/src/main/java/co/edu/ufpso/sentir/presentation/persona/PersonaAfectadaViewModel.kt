package co.edu.ufpso.sentir.presentation.persona

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.ufpso.sentir.data.model.Observacion
import co.edu.ufpso.sentir.data.model.PerfilPersona
import co.edu.ufpso.sentir.data.repository.PersonasError
import co.edu.ufpso.sentir.data.repository.PersonasRepository
import co.edu.ufpso.sentir.domain.repository.ReporteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PersonaUiState(
    val perfil: PerfilPersona? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val noRegistrado: Boolean = false,
    val observaciones: List<Observacion> = emptyList(),
    val observacionTexto: String = "",
    val enviandoObservacion: Boolean = false,
    val errorObservacion: String? = null,
    val mensaje: String? = null,
)

class PersonaAfectadaViewModel(
    private val idCiudadano: String,
    private val solicitudId: String,
    private val personasRepository: PersonasRepository,
    private val reporteRepository: ReporteRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PersonaUiState())
    val uiState: StateFlow<PersonaUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(cargando = true, error = null, noRegistrado = false)
            }
            personasRepository.obtenerPerfil(idCiudadano).fold(
                onSuccess = { perfil ->
                    _uiState.update {
                        it.copy(perfil = perfil, cargando = false, error = null)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            perfil = null,
                            error = error.message ?: "No fue posible consultar el perfil",
                            noRegistrado = error is PersonasError.NoRegistrado,
                        )
                    }
                },
            )
        }
        // Las observaciones son del reporte en Asistencia, no del perfil de Personas.
        viewModelScope.launch {
            reporteRepository.detalle(solicitudId).onSuccess { detalle ->
                _uiState.update { it.copy(observaciones = detalle.observaciones) }
            }
        }
    }

    fun cambiarObservacion(valor: String) {
        _uiState.update {
            it.copy(observacionTexto = valor.take(500), errorObservacion = null)
        }
    }

    fun agregarObservacion() {
        val texto = _uiState.value.observacionTexto.trim()
        if (texto.isEmpty()) {
            _uiState.update { it.copy(errorObservacion = "Escribe una observación") }
            return
        }
        if (_uiState.value.enviandoObservacion) return

        viewModelScope.launch {
            _uiState.update { it.copy(enviandoObservacion = true, errorObservacion = null) }
            reporteRepository.observar(solicitudId, texto).fold(
                onSuccess = { nueva ->
                    _uiState.update {
                        it.copy(
                            observaciones = it.observaciones + nueva,
                            observacionTexto = "",
                            enviandoObservacion = false,
                            mensaje = "Observación agregada.",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            enviandoObservacion = false,
                            errorObservacion = error.message
                                ?: "No fue posible guardar la observación",
                        )
                    }
                },
            )
        }
    }

    fun descartarMensaje() {
        _uiState.update { it.copy(mensaje = null) }
    }
}
