package app.recha.ui

import androidx.compose.runtime.Composable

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
