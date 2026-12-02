package co.edu.ufpso.sentir.data.network

import co.edu.ufpso.sentir.data.model.RegistroDispositivo
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.Path

interface AlertasApi {
    @POST("v1/dispositivos")
    suspend fun registrarDispositivo(@Body registro: RegistroDispositivo)

    @DELETE("v1/dispositivos/{tokenFcm}")
    suspend fun eliminarDispositivo(@Path("tokenFcm") tokenFcm: String)
}
