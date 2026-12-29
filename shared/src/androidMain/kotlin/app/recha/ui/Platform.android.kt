package app.recha.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) = androidx.activity.compose.BackHandler(enabled, onBack)

@Composable
actual fun rememberMicrophoneRequest(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    return {
        val allowed = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (allowed) onResult(true) else permission.launch(Manifest.permission.RECORD_AUDIO)
    }
}

actual fun uptimeMillis() = SystemClock.uptimeMillis()

actual fun installHint(): String? = null

actual fun cannotSave() = false

@Composable
actual fun ModalDialog(
    onDismiss: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)?,
) = AlertDialog(onDismiss, confirmButton, dismissButton = dismissButton, title = title, text = text, containerColor = Palette.background)

actual fun Modifier.bottomInsetPadding() = navigationBarsPadding()
