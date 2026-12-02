package co.edu.ufpso.sentir.presentation.inventario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.ufpso.sentir.data.model.Inventario
import co.edu.ufpso.sentir.data.model.Unidad
import co.edu.ufpso.sentir.domain.repository.RecursosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InventarioUiState(
    val inventario: Inventario? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val expandidas: Set<String> = emptySet(),
    val unidades: Map<String, List<Unidad>> = emptyMap(),
    val cargandoCategoria: String? = null,
    val erroresCategoria: Map<String, String> = emptyMap(),
)

class InventarioViewModel(
    private val recursosRepository: RecursosRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(InventarioUiState())
    val uiState: StateFlow<InventarioUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            recursosRepository.inventario().fold(
                onSuccess = { inventario ->
                    _uiState.update {
                        it.copy(inventario = inventario, cargando = false, error = null)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            error = error.message ?: "No fue posible cargar el inventario",
                        )
                    }
                },
            )
        }
    }

    fun alternarCategoria(categoria: String) {
        val actual = _uiState.value
        val abrir = categoria !in actual.expandidas
        _uiState.update {
            it.copy(
                expandidas = if (abrir) it.expandidas + categoria else it.expandidas - categoria,
            )
        }
        if (abrir && categoria != PERSONAL && actual.unidades[categoria] == null) {
            cargarUnidades(categoria)
        }
    }

    private fun cargarUnidades(categoria: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    cargandoCategoria = categoria,
                    erroresCategoria = it.erroresCategoria - categoria,
                )
            }
            recursosRepository.unidades(categoria).fold(
                onSuccess = { unidades ->
                    _uiState.update {
                        it.copy(
                            unidades = it.unidades + (categoria to unidades),
                            cargandoCategoria = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargandoCategoria = null,
                            erroresCategoria = it.erroresCategoria + (
                                categoria to (error.message ?: "No se pudieron cargar las unidades")
                                ),
                        )
                    }
                },
            )
        }
    }

    companion object {
        const val PERSONAL = "personal"
    }
}
