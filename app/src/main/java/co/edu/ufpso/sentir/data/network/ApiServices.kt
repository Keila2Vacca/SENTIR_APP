package co.edu.ufpso.sentir.data.network

import co.edu.ufpso.sentir.data.model.Credenciales
import co.edu.ufpso.sentir.data.model.Pagina
import co.edu.ufpso.sentir.data.model.ResumenSolicitud
import co.edu.ufpso.sentir.data.model.Sesion
import co.edu.ufpso.sentir.data.model.TipoEmergencia
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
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

    // Destinos de la siguiente fase: el contrato ya está en AGENTS.md.
    // TODO(backend): implementar detalle, cambio de estado, severidad y observaciones.
}
