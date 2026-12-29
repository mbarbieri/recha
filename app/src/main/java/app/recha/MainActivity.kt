package app.recha

import android.graphics.Color
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.recha.audio.AndroidMicrophone
import app.recha.audio.AndroidPlayer
import app.recha.lesson.AndroidFiles
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Progress
import app.recha.ui.Palette
import app.recha.ui.RechaApp
import app.recha.ui.RechaTheme

class MainActivity : ComponentActivity() {
    private val model: AppViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application
                AppViewModel(Progress(AndroidStore(app)), microphone = AndroidMicrophone()) { scope -> AndroidPlayer(app, scope) }
            }
        }
    }

    internal lateinit var files: AndroidFiles
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_MUSIC
        files = AndroidFiles(this, model)
        setContent {
            RechaTheme { RechaApp(model, files) }
            // Le icone di sistema seguono il tema dell'app, che può essere diverso da quello del telefono.
            LaunchedEffect(Palette.dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { Palette.dark }
                enableEdgeToEdge(style, style)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        model.onVisible(true)
    }

    override fun onStop() {
        super.onStop()
        model.onVisible(false)
    }
}
