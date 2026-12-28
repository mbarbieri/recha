package app.recha.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.recha.Bridge
import app.recha.audio.WebMicrophone
import app.recha.text.tr
import kotlinx.coroutines.launch

/** Le azioni «indietro» attive, dalla più esterna alla più interna. */
private val backActions = mutableListOf<() -> Unit>()

fun listenForBack() = Bridge.onBack {
    backActions.lastOrNull()?.invoke()
    if (backActions.isNotEmpty()) Bridge.holdBack()
}

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    val action by rememberUpdatedState(onBack)
    DisposableEffect(enabled) {
        val mine = { action() }
        if (enabled) {
            backActions += mine
            Bridge.holdBack()
        }
        onDispose { backActions -= mine }
    }
}

@Composable
actual fun rememberMicrophoneRequest(onResult: (Boolean) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val result by rememberUpdatedState(onResult)
    return {
        scope.launch {
            val allowed = WebMicrophone.open()
            Bridge.closeMicrophone()
            result(allowed)
        }
    }
}

@Composable
actual fun rememberFileExport(content: () -> String, onResult: (Boolean) -> Unit): (name: String) -> Unit {
    val result by rememberUpdatedState(onResult)
    return { name -> Bridge.saveFile(name, content()) { result(it) } }
}

@Composable
actual fun rememberFileImport(onText: (String?) -> Unit): () -> Unit {
    val result by rememberUpdatedState(onText)
    return { Bridge.openFile(MAX_FILE_BYTES) { result(it) } }
}

actual fun uptimeMillis() = Bridge.uptimeMillis().toLong()

actual fun installHint() = if (!Bridge.needsInstall()) null else tr(
    "Tocca Condividi in Safari, poi «Aggiungi alla schermata Home». Fallo prima di cominciare: i progressi fatti in Safari non passano da soli all’app, vanno esportati e importati.",
    "Tap Share in Safari, then “Add to Home Screen”. Do it before you start: progress made in Safari doesn’t move to the app by itself, you’d have to export and import it.",
)

actual fun Modifier.bottomInsetPadding() = padding(bottom = Bridge.bottomInset().dp)
