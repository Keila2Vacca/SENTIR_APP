package co.edu.ufpso.sentir.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.ufpso.sentir.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val identificador: String = "",
    val contrasena: String = "",
    val mostrarContrasena: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null,
    val ingresoExitoso: Boolean = false,
)

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onIdentificadorChange(valor: String) {
        _uiState.update { it.copy(identificador = valor, error = null) }
    }

    fun onContrasenaChange(valor: String) {
        _uiState.update { it.copy(contrasena = valor, error = null) }
    }

    fun alternarVisibilidadContrasena() {
        _uiState.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }
    }

    fun descartarError() {
        _uiState.update { it.copy(error = null) }
    }

    fun ingresar() {
        val estado = _uiState.value
        if (estado.identificador.isBlank() || estado.contrasena.isBlank()) {
            _uiState.update { it.copy(error = "Ingresa tu correo institucional y tu contraseña") }
            return
        }
        if (estado.cargando) return

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            val resultado = authRepository.iniciarSesion(
                identificador = estado.identificador.trim(),
                contrasena = estado.contrasena,
            )
            resultado.fold(
                onSuccess = { _uiState.update { it.copy(cargando = false, ingresoExitoso = true) } },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            error = error.message ?: "No fue posible iniciar sesión",
                        )
                    }
                },
            )
        }
    }
}
