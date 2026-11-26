package co.edu.ufpso.sentir.data.repository

import co.edu.ufpso.sentir.data.model.Credenciales
import co.edu.ufpso.sentir.data.model.StoredSession
import co.edu.ufpso.sentir.data.network.IdentidadApi
import co.edu.ufpso.sentir.data.network.SIN_CONEXION
import co.edu.ufpso.sentir.data.network.SentirError
import co.edu.ufpso.sentir.data.network.safeApiCall
import co.edu.ufpso.sentir.domain.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow

class AuthRepositoryImpl(
    private val api: IdentidadApi,
    private val sessionManager: SessionManager,
) : AuthRepository {
    override val session: StateFlow<StoredSession?> = sessionManager.session

    override suspend fun iniciarSesion(
        identificador: String,
        contrasena: String,
    ): Result<Unit> {
        val respuesta = safeApiCall { api.iniciarSesion(Credenciales(identificador, contrasena)) }
        return respuesta.fold(
            onSuccess = { sesion ->
                when {
                    sesion.usuario.rol != "operador" -> Result.failure(
                        SentirError.Validacion("Esta app es solo para operadores del equipo de emergencia"),
                    )

                    !sesion.usuario.activo -> Result.failure(SentirError.Validacion("Cuenta desactivada"))

                    else -> {
                        sessionManager.save(StoredSession(sesion.token, sesion.usuario))
                        Result.success(Unit)
                    }
                }
            },
            onFailure = { error -> Result.failure(mapError(error)) },
        )
    }

    private fun mapError(error: Throwable): Throwable {
        if (error is SentirError.Http) {
            return when {
                error.codigo == "CREDENCIALES_INVALIDAS" ->
                    SentirError.Validacion("Correo o contraseña incorrectos")

                error.codigo == "USUARIO_INACTIVO" ->
                    SentirError.Validacion("Cuenta desactivada")

                error.status == 429 ->
                    SentirError.Validacion("Demasiados intentos, espera unos minutos")

                error.status == 503 ->
                    SentirError.Red(SIN_CONEXION)

                else -> SentirError.Validacion(error.msg)
            }
        }
        return error
    }
}
