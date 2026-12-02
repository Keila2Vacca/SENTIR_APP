package co.edu.ufpso.sentir.data.repository

import co.edu.ufpso.sentir.data.model.CambioEstado
import co.edu.ufpso.sentir.data.model.CambioSeveridad
import co.edu.ufpso.sentir.data.model.NuevaObservacion
import co.edu.ufpso.sentir.data.model.Observacion
import co.edu.ufpso.sentir.data.model.SolicitudDetalle
import co.edu.ufpso.sentir.data.network.AsistenciaApi
import co.edu.ufpso.sentir.data.network.SentirError
import co.edu.ufpso.sentir.data.network.safeApiCall
import co.edu.ufpso.sentir.domain.repository.ReporteRepository

class ReporteRepositoryImpl(
    private val api: AsistenciaApi,
) : ReporteRepository {

    override suspend fun detalle(id: String): Result<SolicitudDetalle> {
        val respuesta = safeApiCall { api.detalle(id) }
        return respuesta.fold(
            onSuccess = { Result.success(it) },
            onFailure = { error ->
                val mapeado = if (error is SentirError.Http) {
                    when (error.status) {
                        404 -> SentirError.Validacion("El reporte ya no existe")
                        503 -> SentirError.Red()
                        else -> error
                    }
                } else {
                    error
                }
                Result.failure(mapeado)
            },
        )
    }

    override suspend fun tomar(id: String): Result<SolicitudDetalle> =
        cambioEstado(id, CambioEstado(estado = "en_atencion"))

    override suspend fun atender(id: String): Result<SolicitudDetalle> =
        cambioEstado(id, CambioEstado(estado = "atendido"))

    override suspend fun descartar(id: String, motivo: String): Result<SolicitudDetalle> =
        cambioEstado(id, CambioEstado(estado = "descartado", motivo = motivo.trim()))

    private suspend fun cambioEstado(
        id: String,
        cambio: CambioEstado,
    ): Result<SolicitudDetalle> = safeApiCall { api.cambiarEstado(id, cambio) }

    override suspend fun cambiarSeveridad(
        id: String,
        severidad: String,
    ): Result<SolicitudDetalle> = safeApiCall {
        api.cambiarSeveridad(id, CambioSeveridad(severidad))
    }

    override suspend fun observar(id: String, texto: String): Result<Observacion> =
        safeApiCall { api.observar(id, NuevaObservacion(texto.trim())) }
}
