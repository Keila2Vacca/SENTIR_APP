package co.edu.ufpso.sentir.data.repository

import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.data.network.AsistenciaApi
import co.edu.ufpso.sentir.data.network.SentirError
import co.edu.ufpso.sentir.data.network.safeApiCall
import co.edu.ufpso.sentir.domain.model.BandejaTab
import co.edu.ufpso.sentir.domain.model.SeveridadFiltro
import co.edu.ufpso.sentir.domain.repository.BandejaRepository

class BandejaRepositoryImpl(
    private val api: AsistenciaApi,
) : BandejaRepository {
    override suspend fun cargar(
        tab: BandejaTab,
        severidad: SeveridadFiltro,
    ): Result<List<ResumenSolicitud>> {
        val respuesta = safeApiCall {
            api.bandeja(
                estado = tab.estado,
                severidad = severidad.valor,
                pagina = 1,
                limite = 100,
            )
        }
        return respuesta.fold(
            onSuccess = { pagina -> Result.success(pagina.elementos) },
            onFailure = { error -> Result.failure(mapError(error)) },
        )
    }

    override suspend fun pendientes(): Result<List<ResumenSolicitud>> {
        val respuesta = safeApiCall {
            api.bandeja(estado = "pendiente", pagina = 1, limite = 100)
        }
        return respuesta.fold(
            onSuccess = { pagina -> Result.success(pagina.elementos) },
            onFailure = { error -> Result.failure(mapError(error)) },
        )
    }

    override suspend fun enAtencion(): Result<List<ResumenSolicitud>> {
        val respuesta = safeApiCall {
            api.bandeja(estado = "en_atencion", pagina = 1, limite = 100)
        }
        return respuesta.fold(
            onSuccess = { pagina -> Result.success(pagina.elementos) },
            onFailure = { error -> Result.failure(mapError(error)) },
        )
    }

    private fun mapError(error: Throwable): Throwable = when (error) {
        is SentirError.Http -> when (error.status) {
            503 -> SentirError.Red()
            429 -> SentirError.Validacion("Demasiados intentos, espera unos minutos")
            else -> error
        }

        else -> error
    }
}
