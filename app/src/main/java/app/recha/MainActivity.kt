package app.recha

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.recha.lesson.AppViewModel
import app.recha.ui.RechaApp
import app.recha.ui.RechaTheme

class MainActivity : ComponentActivity() {
    private val model: AppViewModel by viewModels { AppViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_MUSIC
        setContent { RechaTheme { RechaApp(model) } }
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
