package app.recha.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

@Composable
actual fun rememberFileExport(content: () -> String, onResult: (Boolean) -> Unit): (name: String) -> Unit {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val result by rememberUpdatedState(onResult)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { file ->
        if (file != null) {
            val text = content()
            scope.launch {
                result(withContext(Dispatchers.IO) { runCatching { resolver.openOutputStream(file, "wt")!!.use { it.write(text.encodeToByteArray()) } }.isSuccess })
            }
        }
    }
    return { name -> if (runCatching { picker.launch(name) }.isFailure) result(false) }
}

/** Si può scegliere qualsiasi file: chi lo ha ricevuto da un'altra app può averlo con un tipo diverso. */
@Composable
actual fun rememberFileImport(onText: (String?) -> Unit): () -> Unit {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val result by rememberUpdatedState(onText)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file ->
        if (file != null) scope.launch { result(withContext(Dispatchers.IO) { runCatching { resolver.openInputStream(file)!!.use(::readText) }.getOrNull() }) }
    }
    return { if (runCatching { picker.launch(arrayOf("*/*")) }.isFailure) result(null) }
}

private fun readText(input: InputStream): String? {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) return bytes.toByteArray().decodeToString()
        bytes.write(buffer, 0, count)
        if (bytes.size() > MAX_FILE_BYTES) return null
    }
}

actual fun uptimeMillis() = SystemClock.uptimeMillis()

actual fun installHint(): String? = null

@Composable
actual fun ModalDialog(
    onDismiss: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)?,
) = AlertDialog(onDismiss, confirmButton, dismissButton = dismissButton, title = title, text = text, containerColor = Palette.background)

actual fun Modifier.bottomInsetPadding() = navigationBarsPadding()
