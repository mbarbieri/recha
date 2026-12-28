package app.recha.lesson

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Va creato in onCreate, sempre: se il sistema ha chiuso l'app durante la scelta, la risposta arriva alla nuova Activity
 * solo se ritrova le stesse chiavi. Android ha già creato il file, che altrimenti resterebbe vuoto.
 */
class AndroidFiles(private val activity: ComponentActivity, private val model: AppViewModel, registry: ActivityResultRegistry = activity.activityResultRegistry) : Files {
    private val resolver = activity.contentResolver

    private val creator = registry.register("esporta", activity, ActivityResultContracts.CreateDocument("text/plain")) { file ->
        if (file != null) {
            val text = model.backup().text
            activity.lifecycleScope.launch { model.onExported(withContext(Dispatchers.IO) { resolver.save(file, text) }) }
        }
    }

    private val opener = registry.register("importa", activity, ActivityResultContracts.OpenDocument()) { file ->
        if (file != null) activity.lifecycleScope.launch {
            model.onFileRead(withContext(Dispatchers.IO) { runCatching { resolver.openInputStream(file)!!.use(::readText) }.getOrNull() })
        }
    }

    override fun export(name: String) {
        if (runCatching { creator.launch(name) }.isFailure) model.onExported(false)
    }

    /** Si può scegliere qualsiasi file: chi lo ha ricevuto da un'altra app può averlo con un tipo diverso. */
    override fun import() {
        if (runCatching { opener.launch(arrayOf("*/*")) }.isFailure) model.onFileRead(null)
    }
}

/** Scrive e rilegge: «esportato» si dice solo se nel file c'è tutto. Non tutte le app che ospitano file accettano «wt». */
private fun ContentResolver.save(file: Uri, text: String): Boolean {
    val saved = listOf("wt", "w").any { mode ->
        runCatching {
            openOutputStream(file, mode)!!.use { it.write(text.encodeToByteArray()) }
            openInputStream(file)!!.use(::readText) == text
        }.getOrDefault(false)
    }
    // Meglio nessun file che uno vuoto o a metà.
    if (!saved) runCatching { DocumentsContract.deleteDocument(this, file) }
    return saved
}

private fun readText(input: InputStream): String? {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) return bytes.toByteArray().decodeToString()
        bytes.write(buffer, 0, count)
        if (bytes.size() > Files.MAX_BYTES) return null
    }
}
