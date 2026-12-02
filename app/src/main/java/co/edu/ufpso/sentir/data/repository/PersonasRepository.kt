package co.edu.ufpso.sentir.data.repository

import co.edu.ufpso.sentir.data.model.PerfilPersona
import co.edu.ufpso.sentir.data.network.PersonasApi
import co.edu.ufpso.sentir.data.network.SentirError
import co.edu.ufpso.sentir.data.network.safeApiCall

sealed class PersonasError(mensaje: String) : Exception(mensaje) {
    class SolicitudCerrada :
        PersonasError("El reporte ya está cerrado; el perfil ya no está disponible")

    class NoRegistrado : PersonasError("Esta persona no registró perfil médico")

    class ServicioNoDisponible :
        PersonasError("No se pudo verificar el reporte; intenta de nuevo")
}

interface PersonasRepository {
    suspend fun obtenerPerfil(idCiudadano: String): Result<PerfilPersona>
}

class PersonasRepositoryImpl(
    private val api: PersonasApi,
) : PersonasRepository {
    override suspend fun obtenerPerfil(idCiudadano: String): Result<PerfilPersona> {
        val respuesta = safeApiCall { api.personaAfectada(idCiudadano) }
        return respuesta.fold(
            onSuccess = { perfil -> Result.success(perfil) },
            onFailure = { error -> Result.failure(mapError(error)) },
        )
    }

    private fun mapError(error: Throwable): Throwable {
        if (error !is SentirError.Http) return error
        return when {
            // 401 global: el interceptor ya borra el token y devuelve al login.
            error.status == 401 -> error

            error.status == 403 && error.codigo == "SIN_SOLICITUD_ACTIVA" ->
                PersonasError.SolicitudCerrada()

            error.status == 404 && error.codigo == "PERFIL_NO_REGISTRADO" ->
                PersonasError.NoRegistrado()

            error.status == 503 || error.codigo == "SERVICIO_NO_DISPONIBLE" ->
                PersonasError.ServicioNoDisponible()

            else -> error
        }
    }
}
