package co.edu.ufpso.sentir.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import co.edu.ufpso.sentir.BuildConfig
import co.edu.ufpso.sentir.data.network.AsistenciaApi
import co.edu.ufpso.sentir.data.network.IdentidadApi
import co.edu.ufpso.sentir.data.network.NetworkModule
import co.edu.ufpso.sentir.data.network.PersonasApi
import co.edu.ufpso.sentir.data.network.SecureSessionStore
import co.edu.ufpso.sentir.data.network.TokenHolder
import co.edu.ufpso.sentir.data.repository.AuthRepositoryImpl
import co.edu.ufpso.sentir.data.repository.BandejaRepositoryImpl
import co.edu.ufpso.sentir.data.repository.PersonasRepository
import co.edu.ufpso.sentir.data.repository.PersonasRepositoryImpl
import co.edu.ufpso.sentir.data.repository.SessionManager
import co.edu.ufpso.sentir.presentation.bandeja.BandejaViewModel
import co.edu.ufpso.sentir.presentation.login.LoginViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val tokenHolder = TokenHolder()
    private val secureSessionStore = SecureSessionStore(appContext)
    val sessionManager = SessionManager(secureSessionStore, tokenHolder)

    private val httpClient = NetworkModule.okHttpClient(
        tokenHolder = tokenHolder,
        onUnauthorized = { applicationScope.launch { sessionManager.onUnauthorized() } },
        enableLogging = BuildConfig.DEBUG,
    )

    private val identidadApi: IdentidadApi = NetworkModule
        .retrofit(BuildConfig.IDENTIDAD_URL, httpClient)
        .create(IdentidadApi::class.java)

    private val asistenciaApi: AsistenciaApi = NetworkModule
        .retrofit(BuildConfig.ASISTENCIA_URL, httpClient)
        .create(AsistenciaApi::class.java)

    private val personasApi: PersonasApi = NetworkModule
        .retrofit(BuildConfig.PERSONAS_URL, httpClient)
        .create(PersonasApi::class.java)

    private val authRepository = AuthRepositoryImpl(identidadApi, sessionManager)
    private val bandejaRepository = BandejaRepositoryImpl(asistenciaApi)
    val personasRepository: PersonasRepository = PersonasRepositoryImpl(personasApi)

    val loginViewModelFactory = viewModelFactory { LoginViewModel(authRepository) }
    val bandejaViewModelFactory = viewModelFactory { BandejaViewModel(bandejaRepository, sessionManager) }

    init {
        applicationScope.launch { sessionManager.restore() }
    }

    private fun viewModelFactory(creator: () -> ViewModel): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return creator() as T
            }
        }
}
