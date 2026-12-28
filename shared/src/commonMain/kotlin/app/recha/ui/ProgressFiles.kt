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
import app.recha.lesson.Files
import app.recha.lesson.Summary
import app.recha.text.currentDay
import app.recha.text.tr

/** Esportare, importare e azzerare: in fondo alle Impostazioni. */
@Composable
fun ProgressFiles(model: AppViewModel, files: Files) {
    var resetting by remember { mutableStateOf(false) }
    InfoCard(
        Icons.export, tr("Esporta", "Export"),
        when (model.exported) {
            null -> tr("Crea un file da conservare o da importare su un altro dispositivo.", "Creates a file to keep, or to import on another device.")
            true -> tr("File esportato.", "File exported.")
            false -> tr("Il file non è stato salvato. Riprova.", "The file was not saved. Try again.")
        },
    ) { files.export(tr("recha-progressi-${currentDay()}.txt", "recha-progress-${currentDay()}.txt")) }
    InfoCard(
        Icons.import, tr("Importa", "Import"),
        tr("Riprende i progressi da un file, anche tra Android e browser.", "Brings back progress from a file, between Android and browser too."), files::import,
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

/** Dopo la scelta del file: la conferma prima di sostituire i progressi, o il motivo per cui non si può. */
@Composable
fun ImportDialogs(model: AppViewModel) {
    model.found?.let { backup ->
        ConfirmDialog(
            tr("Sostituire i progressi?", "Replace your progress?"),
            tr(
                (if (model.moving) "Al vecchio indirizzo" else "Nel file") + ": ${describe(backup.summary)}.\n\nQui, ora: ${describe(model.summary())}. Quelli di ora vengono cancellati e non si può annullare.",
                (if (model.moving) "At the old address" else "In the file") + ": ${describe(backup.summary)}.\n\nHere, now: ${describe(model.summary())}. What’s here now will be deleted, and this can’t be undone.",
            ),
            tr("Sostituisci", "Replace"), Palette.blue, model::closeImport,
        ) { model.import(backup) }
    }
    if (model.refused) {
        ModalDialog(
            onDismiss = model::closeImport,
            title = {
                Text(
                    if (model.moving) tr("I progressi non sono arrivati", "Your progress didn’t arrive") else tr("Il file non si può importare", "This file can’t be imported"),
                    style = display(24.sp),
                )
            },
            text = {
                Text(
                    if (model.moving) tr(
                        "Quelli del vecchio indirizzo sono ancora lì, intatti, ma qui non si leggono. Qui non è cambiato niente.",
                        "Your progress is still safe at the old address, but it can’t be read here. Nothing has changed here.",
                    ) else tr(
                        "Non è un file di progressi di Recha, è incompleto oppure viene da una versione più recente dell’app. Qui non è cambiato niente.",
                        "It isn’t a Recha progress file, it’s incomplete, or it comes from a newer version of the app. Nothing has changed here.",
                    ),
                    style = body(),
                )
            },
            confirmButton = { TextButton(model::closeImport) { Text(tr("Chiudi", "Close"), style = display(16.sp, Palette.blue)) } },
        )
    }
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
