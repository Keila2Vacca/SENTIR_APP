package co.edu.ufpso.sentir.data.network

import co.edu.ufpso.sentir.data.model.CambioEstado
import co.edu.ufpso.sentir.data.model.CambioSeveridad
import co.edu.ufpso.sentir.data.model.Credenciales
import co.edu.ufpso.sentir.data.model.NuevaObservacion
import co.edu.ufpso.sentir.data.model.Observacion
import co.edu.ufpso.sentir.data.model.Pagina
import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.data.model.Sesion
import co.edu.ufpso.sentir.data.model.SolicitudDetalle
import co.edu.ufpso.sentir.data.model.TipoEmergencia
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface IdentidadApi {
    @POST("v1/sesiones")
    suspend fun iniciarSesion(@Body credenciales: Credenciales): Sesion
}

interface AsistenciaApi {
    @GET("v1/tipos-emergencia")
    suspend fun tipos(): List<TipoEmergencia>

    @GET("v1/solicitudes")
    suspend fun bandeja(
        @Query("estado") estado: String? = null,
        @Query("severidad") severidad: String? = null,
        @Query("pagina") pagina: Int = 1,
        @Query("limite") limite: Int = 50,
    ): Pagina<ResumenSolicitud>

    @GET("v1/solicitudes/{id}")
    suspend fun detalle(@Path("id") id: String): SolicitudDetalle

    @PATCH("v1/solicitudes/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") id: String,
        @Body cambio: CambioEstado,
    ): SolicitudDetalle

    @PATCH("v1/solicitudes/{id}/severidad")
    suspend fun cambiarSeveridad(
        @Path("id") id: String,
        @Body cambio: CambioSeveridad,
    ): SolicitudDetalle

    @POST("v1/solicitudes/{id}/observaciones")
    suspend fun observar(
        @Path("id") id: String,
        @Body observacion: NuevaObservacion,
    ): Observacion
}
