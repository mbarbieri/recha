package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.Option
import app.recha.exercise.SusChords
import app.recha.exercise.SusQuestion
import app.recha.exercise.center
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.music.Degree
import app.recha.music.DegreeNames
import app.recha.music.Harmony
import app.recha.text.tr

/** Che effetto fa ogni accordo. */
private val Option.effect
    get() = when (this) {
        Option.SUS2 -> tr("suono aperto", "open sound")
        Option.SUS4 -> tr("suono teso", "tense sound")
        else -> tr("suono pieno", "full sound")
    }

/** Una casella; senza [fill] è vuota. */
private class Tile(val label: String, val fill: Brush?, val lit: Boolean, val asked: Boolean = false)

private fun Degree.tile(lit: Boolean) = Tile(DegreeNames.current.short(this), SolidColor(color), lit)

@Composable
private fun Tiles(tiles: List<Tile>, description: String, modifier: Modifier, height: Dp, size: TextUnit) {
    Row(modifier.clearAndSetSemantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tiles.forEach { tile ->
            val corner = RoundedCornerShape(height / 4)
            val edge = if (tile.lit) SolidColor(Palette.ink) else if (tile.asked) SolidColor(Palette.link) else tile.fill ?: SolidColor(Palette.lineStrong)
            Box(
                Modifier.weight(1f).height(height).clip(corner).background(tile.fill ?: SolidColor(Palette.card)).border(3.dp, edge, corner),
                contentAlignment = Alignment.Center,
            ) { Text(tile.label, style = display(size, if (tile.fill == null) Palette.muted else Palette.onTile), maxLines = 1, softWrap = false) }
        }
    }
}

/** Le note di un accordo: 1, quella che cambia e 5. */
@Composable
internal fun SusNotes(option: Option, cue: Int?, modifier: Modifier, height: Dp, size: TextUnit) {
    val degrees = listOf(Degree.ONE, option.center, Degree.FIVE)
    Tiles(degrees.mapIndexed { i, degree -> degree.tile(cue == i || cue == SusChords.ALL) }, degrees.joinToString(", ") { DegreeNames.current.short(it) }, modifier, height, size)
}

/** Accordi uno dopo l'altro, con il nome e il colore della nota che cambia. */
@Composable
internal fun SusMoves(options: List<Option>, cue: Int?, modifier: Modifier) =
    Tiles(options.mapIndexed { i, option -> Tile(option.label, SolidColor(option.center.color), i == cue) }, options.joinToString("–") { it.label }, modifier, 48.dp, 18.sp)

/** Le tre note dell'accordo, o le tre battute, con quella da trovare; sotto le risposte, ognuna con le sue note. */
@Composable
internal fun SusContent(asking: Asking, question: SusQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(if (Option.SUS2 in question.options) tr("Maggiore, sus2 o sus4?", "Major, sus2 or sus4?") else tr("Maggiore o sus4?", "Major or sus4?"))
    Listen(if (question.rhythm) tr("Tonalità e tre battute", "Key and three bars") else tr("Tonalità e accordo", "Key and chord"), playing, model)
    // Riascoltando la propria risposta si vede quella, altrimenti ciò che si è sentito davvero.
    val shown = if (!answered) null else if (playing?.clip == Clip.MINE) asking.selection as Option else question.answer
    val cue = playing?.takeIf { it.clip != Clip.SINGLE }?.cue
    val row = Modifier.padding(top = 14.dp).fillMaxWidth()
    if (question.rhythm) {
        val sus = shown?.takeIf { it != Option.MAJOR }?.label.orEmpty()
        val bars = listOf(Harmony.TONIC, question.middle, question.on)
        Tiles(
            bars.mapIndexed { i, harmony -> Tile(harmony.label + if (i == 2) sus else "", harmony.fill, i == cue, asked = i == 2) },
            tr("Tre battute", "Three bars") + ": " + bars.joinToString(", ") { it.label } + sus, row, 48.dp, 19.sp,
        )
    } else if (shown != null) SusNotes(shown, cue, row, 48.dp, 20.sp)
    else Tiles(
        listOf(Degree.ONE.tile(cue == 0 || cue == SusChords.ALL), Tile("?", null, cue == 1 || cue == SusChords.ALL), Degree.FIVE.tile(cue == 2 || cue == SusChords.ALL)),
        tr("Tre note: 1, quella da trovare e 5", "Three notes: 1, the one to find and 5"), row, 48.dp, 20.sp,
    )
    Column(Modifier.padding(top = 14.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        question.options.forEach { option ->
            val corner = RoundedCornerShape(20.dp)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 62.dp).clip(corner)
                    .background(if (option == asking.selection) Palette.selected else Palette.card)
                    .border(3.dp, optionBorder(option, asking, Palette.line), corner)
                    .selectable(option == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(option) }
                    .padding(start = 18.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(option.label, style = display(19.sp))
                    Text(option.effect, style = body(15.sp, Palette.muted))
                }
                SusNotes(option, null, Modifier.width(120.dp), 36.dp, 18.sp)
            }
        }
    }
    if (!answered) AidText(
        when {
            asking.aidVisible -> tr("Dopo senti l’accordo maggiore sulla stessa nota: è uguale, o cambia?", "Then you’ll hear the major chord on the same note: is it the same, or different?")
            question.level == 1 -> tr("L’ultima nota da sola è quella che cambia: 3 o 4?", "The last single note is the one that changes: 3 or 4?")
            question.level == 2 -> tr("Prova a cantare la nota al centro: scende, sale o sta bene lì?", "Try singing the note in the middle: does it want to go down, go up or stay?")
            else -> tr("Conta l’ultima battuta, quella con il bordo blu.", "It’s the last bar that counts, the one with the blue edge.")
        },
    )
}
