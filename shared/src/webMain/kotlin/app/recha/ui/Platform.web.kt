package app.recha.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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

actual fun uptimeMillis() = Bridge.uptimeMillis().toLong()

actual fun installHint() = if (!Bridge.needsInstall()) null else tr(
    "Tocca Condividi in Safari e scegli «Aggiungi alla schermata Home»: Recha si apre come un’app e funziona anche senza rete. Fallo prima di cominciare: i progressi fatti qui in Safari non passano all’app.",
    "Tap Share in Safari and choose “Add to Home Screen”: Recha opens like an app and works offline too. Do it before you start: progress you make here in Safari doesn’t carry over to the app.",
)
