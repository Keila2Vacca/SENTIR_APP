package co.edu.ufpso.sentir.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import co.edu.ufpso.sentir.BuildConfig
import co.edu.ufpso.sentir.data.network.AlertasApi
import co.edu.ufpso.sentir.data.network.AsistenciaApi
import co.edu.ufpso.sentir.data.network.IdentidadApi
import co.edu.ufpso.sentir.data.network.NetworkModule
import co.edu.ufpso.sentir.data.network.PersonasApi
import co.edu.ufpso.sentir.data.network.RecursosApi
import co.edu.ufpso.sentir.data.network.SecureSessionStore
import co.edu.ufpso.sentir.data.network.TokenHolder
import co.edu.ufpso.sentir.data.realtime.RealtimeClient
import co.edu.ufpso.sentir.data.repository.AuthRepositoryImpl
import co.edu.ufpso.sentir.data.repository.BandejaRepositoryImpl
import co.edu.ufpso.sentir.data.repository.DispositivosRepositoryImpl
import co.edu.ufpso.sentir.data.repository.PersonasRepositoryImpl
import co.edu.ufpso.sentir.data.repository.RecursosRepositoryImpl
import co.edu.ufpso.sentir.data.repository.ReporteRepositoryImpl
import co.edu.ufpso.sentir.data.repository.SessionManager
import co.edu.ufpso.sentir.domain.model.BandejaTab
import co.edu.ufpso.sentir.presentation.apoyo.ApoyoViewModel
import co.edu.ufpso.sentir.presentation.bandeja.BandejaViewModel
import co.edu.ufpso.sentir.presentation.detalle.DetalleReporteViewModel
import co.edu.ufpso.sentir.presentation.inventario.InventarioViewModel
import co.edu.ufpso.sentir.presentation.login.LoginViewModel
import co.edu.ufpso.sentir.presentation.persona.PersonaAfectadaViewModel
import co.edu.ufpso.sentir.push.NotificationTarget
import co.edu.ufpso.sentir.push.PushTokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val recursosApi: RecursosApi = NetworkModule
        .retrofit(BuildConfig.RECURSOS_URL, httpClient)
        .create(RecursosApi::class.java)

    private val alertasApi: AlertasApi = NetworkModule
        .retrofit(BuildConfig.ALERTAS_URL, httpClient)
        .create(AlertasApi::class.java)

    private val authRepository = AuthRepositoryImpl(identidadApi, sessionManager)
    private val bandejaRepository = BandejaRepositoryImpl(asistenciaApi)
    private val reporteRepository = ReporteRepositoryImpl(asistenciaApi)
    private val recursosRepository = RecursosRepositoryImpl(recursosApi)
    private val dispositivosRepository = DispositivosRepositoryImpl(alertasApi)

    val personasRepository = PersonasRepositoryImpl(personasApi)

    val realtimeClient = RealtimeClient(
        httpClient = httpClient,
        url = urlCanal(),
        scope = applicationScope,
    )

    val pushTokenManager = PushTokenManager(
        sessionManager = sessionManager,
        repository = dispositivosRepository,
        scope = applicationScope,
    )

    private val _notificationTarget = MutableStateFlow<NotificationTarget?>(null)
    val notificationTarget: StateFlow<NotificationTarget?> = _notificationTarget.asStateFlow()

    val loginViewModelFactory = viewModelFactory { LoginViewModel(authRepository) }

    fun bandejaViewModelFactory(tabInicial: BandejaTab = BandejaTab.NUEVAS): ViewModelProvider.Factory =
        viewModelFactory {
            BandejaViewModel(
                bandejaRepository = bandejaRepository,
                sessionManager = sessionManager,
                realtimeClient = realtimeClient,
                tabInicial = tabInicial,
            )
        }

    fun detalleViewModelFactory(id: String): ViewModelProvider.Factory = viewModelFactory {
        DetalleReporteViewModel(
            id = id,
            reporteRepository = reporteRepository,
            recursosRepository = recursosRepository,
            sessionManager = sessionManager,
            realtimeClient = realtimeClient,
        )
    }

    fun personaViewModelFactory(
        idCiudadano: String,
        solicitudId: String,
    ): ViewModelProvider.Factory = viewModelFactory {
        PersonaAfectadaViewModel(
            idCiudadano = idCiudadano,
            solicitudId = solicitudId,
            personasRepository = personasRepository,
            reporteRepository = reporteRepository,
        )
    }

    val inventarioViewModelFactory = viewModelFactory {
        InventarioViewModel(recursosRepository)
    }

    val apoyoViewModelFactory = viewModelFactory {
        ApoyoViewModel(
            bandejaRepository = bandejaRepository,
            reporteRepository = reporteRepository,
            recursosRepository = recursosRepository,
            sessionManager = sessionManager,
            realtimeClient = realtimeClient,
        )
    }

    fun publicarNotificacion(target: NotificationTarget) {
        _notificationTarget.value = target
    }

    fun consumirNotificacion() {
        _notificationTarget.value = null
    }

    init {
        applicationScope.launch { sessionManager.restore() }

        // El canal en tiempo real vive mientras haya sesión. Nunca consulta
        // con temporizador: solo reconecta con el backoff acordado.
        applicationScope.launch {
            sessionManager.session.collect { sesion ->
                if (sesion != null) {
                    realtimeClient.iniciar(sesion.token)
                } else {
                    realtimeClient.detener()
                }
            }
        }

        pushTokenManager.iniciar()
    }

    private fun urlCanal(): String {
        val base = BuildConfig.ALERTAS_URL.trimEnd('/')
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        return "$base/v1/canal"
    }

    private fun viewModelFactory(creator: () -> ViewModel): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return creator() as T
            }
        }
}
