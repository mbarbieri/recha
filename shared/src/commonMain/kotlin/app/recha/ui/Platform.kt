package app.recha.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Il gesto o il tasto «indietro» del dispositivo. */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Chiede il microfono, se non è già consentito. [onResult] dice se l'app può usarlo. */
@Composable
expect fun rememberMicrophoneRequest(onResult: (Boolean) -> Unit): () -> Unit

/** Salva un file di testo dove sceglie chi usa l'app. [onResult] dice se è andata bene; se si rinuncia non arriva niente. */
@Composable
expect fun rememberFileExport(content: () -> String, onResult: (Boolean) -> Unit): (name: String) -> Unit

/** Fa scegliere un file e ne legge il testo, o null se non si può leggere. Se si rinuncia non arriva niente. */
@Composable
expect fun rememberFileImport(onText: (String?) -> Unit): () -> Unit

/** Un file di progressi è molto più piccolo: oltre questa misura non si legge nemmeno. */
const val MAX_FILE_BYTES = 1_000_000

/** Lo stesso orologio dei tocchi sullo schermo, in millisecondi. */
expect fun uptimeMillis(): Long

/** Come aggiungere Recha alla schermata Home, se è aperta in un browser che lo richiede. */
expect fun installHint(): String?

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
