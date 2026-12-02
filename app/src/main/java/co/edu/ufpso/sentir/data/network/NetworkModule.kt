package co.edu.ufpso.sentir.data.network

import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class TokenHolder {
    @Volatile
    private var token: String? = null

    fun set(value: String?) {
        token = value
    }

    fun current(): String? = token

    fun clear() {
        token = null
    }
}

/** Inyecta Authorization solo cuando hay token (el login no lo necesita). */
class AuthInterceptor(private val tokenHolder: TokenHolder) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenHolder.current()
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}

/** Cualquier 401 en una ruta protegida cierra la sesión y vuelve al login. */
class UnauthorizedInterceptor(private val onUnauthorized: () -> Unit) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val protegida = chain.request().header("Authorization") != null
        if (response.code == 401 && protegida) onUnauthorized()
        return response
    }
}

object NetworkModule {
    /**
     * Configuración tolerante a propósito: el backend de producción agrega
     * campos nuevos y a veces manda `null` en campos que la app espera con
     * valor por defecto. Sin esto, un solo campo así tumba la pantalla entera
     * con "Ocurrió un error inesperado".
     */
    val json: Json = Json {
        ignoreUnknownKeys = true // campos nuevos del backend se ignoran
        coerceInputValues = true // null en campo no anulable -> valor por defecto
        isLenient = true // tolera números entre comillas o formatos sueltos
        explicitNulls = false // no enviar "campo": null en los cuerpos
    }

    fun okHttpClient(
        tokenHolder: TokenHolder,
        onUnauthorized: () -> Unit,
        enableLogging: Boolean,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(tokenHolder))
        .addInterceptor(UnauthorizedInterceptor(onUnauthorized))
        .apply {
            if (enableLogging) {
                val logging = HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader("Authorization")
                }
                addInterceptor(logging)
            }
        }
        .build()

    fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl.trimEnd('/') + "/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }
}
