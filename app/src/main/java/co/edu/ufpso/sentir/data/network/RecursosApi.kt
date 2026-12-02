package co.edu.ufpso.sentir.data.network

import co.edu.ufpso.sentir.data.model.Aceptacion
import co.edu.ufpso.sentir.data.model.Apoyo
import co.edu.ufpso.sentir.data.model.Asignacion
import co.edu.ufpso.sentir.data.model.CambioApoyo
import co.edu.ufpso.sentir.data.model.CambioAsignacion
import co.edu.ufpso.sentir.data.model.Inventario
import co.edu.ufpso.sentir.data.model.ListaApoyos
import co.edu.ufpso.sentir.data.model.NuevaAsignacion
import co.edu.ufpso.sentir.data.model.NuevoApoyo
import co.edu.ufpso.sentir.data.model.Pagina
import co.edu.ufpso.sentir.data.model.Unidad
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface RecursosApi {
    @GET("v1/inventario")
    suspend fun inventario(): Inventario

    @GET("v1/unidades")
    suspend fun unidades(
        @Query("categoria") categoria: String? = null,
        @Query("estado") estado: String? = null,
        @Query("especialidad") especialidad: String? = null,
        @Query("cerca_de") cercaDe: String? = null,
        @Query("pagina") pagina: Int = 1,
        @Query("limite") limite: Int = 100,
    ): Pagina<Unidad>

    @POST("v1/asignaciones")
    suspend fun asignar(@Body asignacion: NuevaAsignacion): Asignacion

    @GET("v1/asignaciones")
    suspend fun asignaciones(
        @Query("solicitud_id") solicitudId: String,
        @Query("estado") estado: String? = "activa",
    ): Pagina<Asignacion>

    @PATCH("v1/asignaciones/{id}")
    suspend fun finalizar(
        @Path("id") id: String,
        @Body cambio: CambioAsignacion,
    ): Asignacion

    @POST("v1/solicitudes-apoyo")
    suspend fun pedirApoyo(@Body apoyo: NuevoApoyo): Apoyo

    @GET("v1/solicitudes-apoyo")
    suspend fun apoyos(
        @Query("estado") estado: String = "abierta",
        @Query("orden") orden: String = "distancia",
        @Query("pagina") pagina: Int = 1,
        @Query("limite") limite: Int = 50,
    ): ListaApoyos

    @GET("v1/solicitudes-apoyo/{id}")
    suspend fun apoyo(@Path("id") id: String): Apoyo

    @POST("v1/solicitudes-apoyo/{id}/aceptaciones")
    suspend fun sumarme(
        @Path("id") id: String,
        @Body aceptacion: Aceptacion,
    ): Apoyo

    @PATCH("v1/solicitudes-apoyo/{id}")
    suspend fun cancelarApoyo(
        @Path("id") id: String,
        @Body cambio: CambioApoyo,
    ): Apoyo
}
