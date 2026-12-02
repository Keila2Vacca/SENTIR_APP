package co.edu.ufpso.sentir.data.repository

import co.edu.ufpso.sentir.data.model.RegistroDispositivo
import co.edu.ufpso.sentir.data.network.AlertasApi
import co.edu.ufpso.sentir.data.network.safeApiCall
import co.edu.ufpso.sentir.domain.repository.DispositivosRepository

class DispositivosRepositoryImpl(
    private val api: AlertasApi,
) : DispositivosRepository {
    override suspend fun registrar(tokenFcm: String): Result<Unit> =
        safeApiCall { api.registrarDispositivo(RegistroDispositivo(tokenFcm = tokenFcm)) }

    override suspend fun eliminar(tokenFcm: String): Result<Unit> =
        safeApiCall { api.eliminarDispositivo(tokenFcm) }
}
