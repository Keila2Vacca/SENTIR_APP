package co.edu.ufpso.sentir.data.repository

import co.edu.ufpso.sentir.data.model.Aceptacion
import co.edu.ufpso.sentir.data.model.Apoyo
import co.edu.ufpso.sentir.data.model.Asignacion
import co.edu.ufpso.sentir.data.model.CambioApoyo
import co.edu.ufpso.sentir.data.model.CambioAsignacion
import co.edu.ufpso.sentir.data.model.Inventario
import co.edu.ufpso.sentir.data.model.ListaApoyos
import co.edu.ufpso.sentir.data.model.NuevaAsignacion
import co.edu.ufpso.sentir.data.model.NuevoApoyo
import co.edu.ufpso.sentir.data.model.Unidad
import co.edu.ufpso.sentir.data.network.RecursosApi
import co.edu.ufpso.sentir.data.network.SentirError
import co.edu.ufpso.sentir.data.network.safeApiCall
import co.edu.ufpso.sentir.domain.repository.RecursosRepository

class RecursosRepositoryImpl(
    private val api: RecursosApi,
) : RecursosRepository {

    override suspend fun inventario(): Result<Inventario> =
        map(safeApiCall { api.inventario() })

    override suspend fun unidades(categoria: String?): Result<List<Unidad>> {
        val respuesta = safeApiCall {
            api.unidades(categoria = categoria, pagina = 1, limite = 100)
        }
        return respuesta.fold(
            onSuccess = { Result.success(it.elementos) },
            onFailure = { Result.failure(mapError(it)) },
        )
    }

    override suspend fun asignar(
        solicitudId: String,
        unidadIds: List<String>,
    ): Result<Asignacion> = map(safeApiCall {
        api.asignar(NuevaAsignacion(solicitudId, unidadIds))
    })

    override suspend fun asignacionesActivas(solicitudId: String): Result<List<Asignacion>> {
        val respuesta = safeApiCall {
            api.asignaciones(solicitudId = solicitudId, estado = "activa")
        }
        return respuesta.fold(
            onSuccess = { Result.success(it.elementos) },
            onFailure = { Result.failure(mapError(it)) },
        )
    }

    override suspend fun finalizarAsignacion(id: String): Result<Asignacion> = map(safeApiCall {
        api.finalizar(id, CambioAsignacion(estado = "finalizada"))
    })

    /**
     * Las unidades no se liberan solas: al cerrar un reporte se finalizan sus
     * asignaciones activas. Un 409 ASIGNACION_FINALIZADA significa que ya estaba
     * liberada y se ignora. Se reintenta una vez por asignación.
     */
    override suspend fun liberarAsignaciones(solicitudId: String) {
        val activas = asignacionesActivas(solicitudId).getOrNull() ?: return
        activas.forEach { asignacion ->
            var finalizada = false
            repeat(2) {
                if (finalizada) return@repeat
                val resultado = finalizarAsignacion(asignacion.id)
                finalizada = resultado.isSuccess ||
                    (resultado.exceptionOrNull() as? SentirError.Http)?.codigo == "ASIGNACION_FINALIZADA"
            }
        }
    }

    override suspend fun pedirApoyo(apoyo: NuevoApoyo): Result<Apoyo> =
        map(safeApiCall { api.pedirApoyo(apoyo) })

    override suspend fun apoyos(): Result<ListaApoyos> = map(safeApiCall {
        api.apoyos(estado = "abierta", orden = "distancia")
    })

    override suspend fun sumarme(id: String, personas: Int): Result<Apoyo> = map(safeApiCall {
        api.sumarme(id, Aceptacion(personas = personas))
    })

    override suspend fun cancelarApoyo(id: String): Result<Apoyo> = map(safeApiCall {
        api.cancelarApoyo(id, CambioApoyo(estado = "cancelada"))
    })

    private fun <T> map(resultado: Result<T>): Result<T> = resultado.fold(
        onSuccess = { Result.success(it) },
        onFailure = { Result.failure(mapError(it)) },
    )

    private fun mapError(error: Throwable): Throwable = when (error) {
        is SentirError.Http -> when (error.status) {
            503 -> SentirError.Red()
            429 -> SentirError.Validacion("Demasiados intentos, espera unos minutos")
            else -> error
        }

        else -> error
    }
}
