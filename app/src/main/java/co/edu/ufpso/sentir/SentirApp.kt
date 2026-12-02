package co.edu.ufpso.sentir

import android.app.Application
import co.edu.ufpso.sentir.di.AppContainer
import co.edu.ufpso.sentir.push.NotificationHelper
import org.osmdroid.config.Configuration

class SentirApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        // osmdroid guarda sus teselas en el almacenamiento propio de la app.
        // No requiere permisos de almacenamiento externo.
        Configuration.getInstance().apply {
            load(this@SentirApp, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = packageName
        }

        NotificationHelper.crearCanal(this)
        container = AppContainer(this)
    }
}
