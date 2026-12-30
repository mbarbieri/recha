package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.ChordNoteQuestion
import app.recha.exercise.Option
import app.recha.exercise.asRole
import app.recha.exercise.members
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.music.Degree
import app.recha.music.DegreeNames
import app.recha.text.tr

private val TILE = 72.dp
private val GAP = 10.dp

/** L'accordo disegnato come le sue tre note, dalla quinta in alto alla fondamentale in basso: sono anche le risposte. Una nota estranea sta di fianco. */
@Composable
internal fun ChordNoteContent(asking: Asking, question: ChordNoteQuestion, playing: Playing?, model: AppViewModel) {
    val before = question.before
    val answered = asking.feedback != null
    Title(if (before == null) tr("Che nota è sull’accordo?", "Which note is over the chord?") else tr("E sul secondo accordo?", "And over the second chord?"))
    Listen(if (before == null) tr("Tonalità, accordo e nota", "Key, chord and note") else tr("Tonalità, accordi e nota", "Key, chords and note"), playing, model)
    val role = before?.let { ChordNoteQuestion.role(it.harmony, question.step).asRole }
    AidText(
        when {
            before != null -> tr("Sul primo accordo, il ${before.harmony.label}, la nota è $role. Poi l’accordo cambia e la nota resta.", "Over the first chord, the ${before.harmony.label}, the note is $role. Then the chord changes and the note stays.")
            asking.aidVisible && !answered -> tr("La nota è la più acuta, alla chitarra elettrica. Dopo senti le note dell’accordo una alla volta: qual era?", "The note is the highest one, on the electric guitar. Then you’ll hear the notes of the chord one at a time: which one was it?")
            else -> tr("La nota è la più acuta, alla chitarra elettrica.", "The note is the highest one, on the electric guitar.") +
                if (Option.FOREIGN in question.options) tr(" «Estranea» vuol dire che non fa parte dell’accordo.", " “Outside” means it isn’t part of the chord.") else ""
        },
    )
    // Il cue è la posizione della risposta nell'elenco dell'esercizio.
    val cue = playing?.takeIf { it.clip != Clip.QUESTION || asking.aidVisible }?.cue
    Row(Modifier.padding(top = 18.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(GAP)) {
        Column(Modifier.weight(1.7f), verticalArrangement = Arrangement.spacedBy(GAP)) {
            listOf(Option.FIFTH, Option.THIRD, Option.ROOT).forEach { option ->
                val i = question.options.indexOf(option)
                NoteTile(option, question.chord.harmony.members[i].takeIf { answered }, asking, cue == i, TILE, Modifier.fillMaxWidth(), model)
            }
        }
        if (Option.FOREIGN in question.options) {
            val i = question.options.indexOf(Option.FOREIGN)
            NoteTile(Option.FOREIGN, question.degree.takeIf { answered && question.answer == Option.FOREIGN }, asking, cue == i, TILE * 3 + GAP * 2, Modifier.weight(1f), model)
        }
    }
}

/** Una risposta. Dopo averla data mostra il numero della sua nota, e quella giusta prende il colore del grado. */
@Composable
private fun NoteTile(option: Option, degree: Degree?, asking: Asking, lit: Boolean, height: Dp, modifier: Modifier, model: AppViewModel) {
    val shape = RoundedCornerShape(20.dp)
    val filled = degree != null && option == asking.question.answer
    val foreign = option == Option.FOREIGN
    val idle = if (lit) Palette.ink else Palette.line
    val edge = if (filled) tileOptionBorder(option, asking) else optionBorder(option, asking, idle)
    val dashed = foreign && edge == Palette.line
    Box(
        modifier.height(height).clip(shape)
            .background(if (filled) degree!!.color else if (option == asking.selection) Palette.selected else Palette.card)
            .then(
                if (dashed) Modifier.drawBehind {
                    val width = 3.dp.toPx()
                    drawRoundRect(
                        Palette.lineStrong, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), CornerRadius(20.dp.toPx()),
                        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
                    )
                } else if (filled) Modifier.tileBorder(4.dp, if (lit) Palette.onTile else edge, shape) else Modifier.border(3.dp, if (lit) Palette.ink else edge, shape),
            )
            .selectable(option == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(option) }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val color = if (filled) Palette.onTile else Palette.ink
        // Una parola sola in poco spazio: se non ci sta si rimpicciolisce, invece di spezzarsi.
        @Composable
        fun Name(modifier: Modifier = Modifier) = BasicText(option.label, modifier, style = display(20.sp, color), maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(11.sp, 20.sp, 1.sp))
        if (foreign) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (degree != null) Text(DegreeNames.current.short(degree), style = display(32.sp, color))
            Name()
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            if (degree != null) Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(degree.color), contentAlignment = Alignment.Center) {
                Text(DegreeNames.current.short(degree), style = display(24.sp, Palette.onTile), maxLines = 1)
            }
            Name(Modifier.weight(1f, fill = false))
        }
    }
}
