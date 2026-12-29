package app.recha.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Il gesto o il tasto «indietro» del dispositivo. */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Chiede il microfono, se non è già consentito. [onResult] dice se l'app può usarlo. */
@Composable
expect fun rememberMicrophoneRequest(onResult: (Boolean) -> Unit): () -> Unit

/** Lo stesso orologio dei tocchi sullo schermo, in millisecondi. */
expect fun uptimeMillis(): Long

/** Come aggiungere Recha alla schermata Home, se è aperta in un browser che lo richiede. */
expect fun installHint(): String?

/** Vero se lo spazio del dispositivo non accetta i progressi: si perdono chiudendo l'app. */
expect fun cannotSave(): Boolean

/** Una finestra di dialogo sopra la schermata. */
@Composable
expect fun ModalDialog(
    onDismiss: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
)

/** Lascia libero in basso lo spazio dei comandi del sistema; lo sfondo messo prima arriva fino al bordo. */
expect fun Modifier.bottomInsetPadding(): Modifier
