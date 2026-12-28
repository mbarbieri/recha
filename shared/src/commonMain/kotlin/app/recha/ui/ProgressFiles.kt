package app.recha.ui

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import app.recha.lesson.AppViewModel
import app.recha.lesson.Backup
import app.recha.lesson.Summary
import app.recha.text.currentDay
import app.recha.text.tr

/** Esportare, importare e azzerare: in fondo alle Impostazioni. */
@Composable
fun ProgressFiles(model: AppViewModel) {
    var exported by remember { mutableStateOf<Boolean?>(null) }
    var resetting by remember { mutableStateOf(false) }
    val export = rememberFileExport({ model.backup().text }) { exported = it }
    val import = rememberProgressImport(model)
    InfoCard(
        Icons.export, tr("Esporta", "Export"),
        when (exported) {
            null -> tr("Crea un file da conservare o da importare su un altro dispositivo.", "Creates a file to keep, or to import on another device.")
            true -> tr("File esportato.", "File exported.")
            false -> tr("Il file non è stato salvato. Riprova.", "The file was not saved. Try again.")
        },
    ) { export(tr("recha-progressi-${currentDay()}.txt", "recha-progress-${currentDay()}.txt")) }
    InfoCard(
        Icons.import, tr("Importa", "Import"),
        tr("Riprende i progressi da un file, anche tra Android e browser.", "Brings back progress from a file, between Android and browser too."), import,
    )
    InfoCard(Icons.bin, tr("Azzera tutto", "Reset everything"), tr("Cancella i progressi e ricomincia da capo.", "Deletes your progress and starts over.")) { resetting = true }
    if (resetting) {
        ConfirmDialog(
            tr("Azzerare tutto?", "Reset everything?"),
            tr(
                "Cancelli ${describe(model.summary())}, insieme alle scelte sui percorsi facoltativi. Non si può annullare: se vuoi conservarli, prima esportali.",
                "You’ll delete ${describe(model.summary())}, along with your optional path choices. This can’t be undone: if you want to keep them, export them first.",
            ),
            tr("Azzera", "Reset"), Palette.bad, { resetting = false }, model::reset,
        )
    }
}

/** Fa scegliere il file e, se ci sono già dei progressi, chiede conferma prima di sostituirli. */
@Composable
fun rememberProgressImport(model: AppViewModel): () -> Unit {
    var found by remember { mutableStateOf<Backup?>(null) }
    var refused by remember { mutableStateOf(false) }
    val open = rememberFileImport { text ->
        val backup = text?.let(Backup::parse)
        when {
            backup == null -> refused = true
            model.hasProgress() -> found = backup
            else -> model.import(backup)
        }
    }
    found?.let { backup ->
        ConfirmDialog(
            tr("Sostituire i progressi?", "Replace your progress?"),
            tr(
                "Nel file: ${describe(backup.summary)}.\n\nQui, ora: ${describe(model.summary())}. Quelli di ora vengono cancellati e non si può annullare.",
                "In the file: ${describe(backup.summary)}.\n\nHere, now: ${describe(model.summary())}. What’s here now will be deleted, and this can’t be undone.",
            ),
            tr("Sostituisci", "Replace"), Palette.blue, { found = null },
        ) {
            found = null
            model.import(backup)
        }
    }
    if (refused) {
        ModalDialog(
            onDismiss = { refused = false },
            title = { Text(tr("Il file non si può importare", "This file can’t be imported"), style = display(24.sp)) },
            text = {
                Text(
                    tr(
                        "Non è un file di progressi di Recha, è incompleto oppure viene da una versione più recente dell’app. Qui non è cambiato niente.",
                        "It isn’t a Recha progress file, it’s incomplete, or it comes from a newer version of the app. Nothing has changed here.",
                    ),
                    style = body(),
                )
            },
            confirmButton = { TextButton({ refused = false }) { Text(tr("Chiudi", "Close"), style = display(16.sp, Palette.blue)) } },
        )
    }
    return open
}

@Composable
private fun ConfirmDialog(title: String, text: String, action: String, color: Color, onDismiss: () -> Unit, onConfirm: () -> Unit) = ModalDialog(
    onDismiss = onDismiss,
    title = { Text(title, style = display(24.sp)) },
    text = { Text(text, style = body()) },
    confirmButton = { TextButton(onConfirm) { Text(action, style = display(16.sp, color)) } },
    dismissButton = { TextButton(onDismiss) { Text(tr("Annulla", "Cancel"), style = display(16.sp, Palette.blue)) } },
)

private fun describe(summary: Summary): String {
    val practice = tr("${days(summary.days)} di esercizio", "${days(summary.days)} of practice")
    if (summary.acquired == 0) return practice
    val skills = if (summary.acquired == 1) tr("1 abilità imparata", "1 skill acquired") else tr("${summary.acquired} abilità imparate", "${summary.acquired} skills acquired")
    return tr("$practice e $skills", "$practice and $skills")
}
