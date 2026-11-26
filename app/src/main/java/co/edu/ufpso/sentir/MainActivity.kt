package co.edu.ufpso.sentir

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import co.edu.ufpso.sentir.presentation.navigation.SentirNavHost
import co.edu.ufpso.sentir.ui.theme.SENTIR_APPTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SentirApp).container
        setContent {
            SENTIR_APPTheme {
                SentirNavHost(container = container)
            }
        }
    }
}
