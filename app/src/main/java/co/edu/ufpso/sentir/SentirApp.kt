package co.edu.ufpso.sentir

import android.app.Application
import co.edu.ufpso.sentir.di.AppContainer

class SentirApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
