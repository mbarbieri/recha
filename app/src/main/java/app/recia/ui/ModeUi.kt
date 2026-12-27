package app.recia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recia.audio.Clip
import app.recia.audio.Playing
import app.recia.exercise.GuitarModeQuestion
import app.recia.lesson.AppViewModel
import app.recia.lesson.Asking
import app.recia.music.GuitarMode
import app.recia.text.midSentence
import app.recia.text.tr

/** Si sceglie un modo, o la nota che lo distingue. Dopo la risposta il modo si vede sulla tastiera e si può suonare. */
@Composable
internal fun GuitarModeContent(asking: Asking, question: GuitarModeQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(if (question.byNote) tr("Quale nota hai sentito?", "Which note did you hear?") else tr("Che modo è?", "Which mode is it?"))
    Listen(tr("Nota di fondo e melodia", "Drone and melody"), playing, model)
    if (asking.aidVisible && !answered) AidText(tr("Alla fine senti da sola la nota che decide, poi quella stabile più vicina.", "At the end you’ll hear the deciding note on its own, then the nearest stable one."))
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        question.choices.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { ModeTile(it, asking, question, Modifier.weight(1f), model) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    if (answered) {
        // Mentre si riascolta la propria risposta si vede il suo modo.
        val shown = asking.selection.takeIf { playing?.clip == Clip.MINE } as? GuitarMode ?: question.answer
        val board = question.board(shown)
        val scale = board.positions(shown.notes)
        AidText(tr("${shown.label}: tocca le note per suonarle.", "${shown.label}: tap the notes to play them."))
        Board(board, playing?.cue, asking.leftHanded, { true }, model::touch) { if (it in scale) Mark.NUMBER else Mark.NOTHING }
    }
}

@Composable
private fun ModeTile(mode: GuitarMode, asking: Asking, question: GuitarModeQuestion, modifier: Modifier, model: AppViewModel) {
    val corner = RoundedCornerShape(22.dp)
    val note = question.note(mode)
    Column(
        modifier.heightIn(min = if (question.byNote) 100.dp else 76.dp).clip(corner)
            .then(if (question.byNote) Modifier.background(note.brush) else Modifier.background(Color.White))
            .border(4.dp, optionBorder(mode, asking, if (question.byNote) Color.Transparent else Palette.line), corner)
            .selectable(mode == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(mode) }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(if (question.byNote) note.label else mode.label, style = display(if (question.byNote) 34.sp else 21.sp), maxLines = 1)
        val small = if (question.byNote) mode.label.midSentence() else tr("con ", "with ") + mode.signature { it.label }
        Text(small, style = body(15.sp, if (question.byNote) Palette.ink else Palette.muted, FontWeight.SemiBold), maxLines = 1)
    }
}
