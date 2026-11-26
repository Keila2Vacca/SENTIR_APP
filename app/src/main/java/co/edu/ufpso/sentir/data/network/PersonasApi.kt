package co.edu.ufpso.sentir.data.network

import co.edu.ufpso.sentir.data.model.PerfilPersona
import retrofit2.http.GET
import retrofit2.http.Path

interface PersonasApi {
    @GET("v1/perfiles/{idCiudadano}")
    suspend fun personaAfectada(@Path("idCiudadano") idCiudadano: String): PerfilPersona
}
