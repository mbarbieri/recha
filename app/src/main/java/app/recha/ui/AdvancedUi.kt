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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.ChangedBarQuestion
import app.recha.exercise.ChordTypeQuestion
import app.recha.exercise.ChromaticQuestion
import app.recha.exercise.CompleteQuestion
import app.recha.exercise.NewKeyQuestion
import app.recha.exercise.TranscribeQuestion
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.music.Degree
import app.recha.text.tr

/** I tipi di accordo, uno per riga: i nomi sono lunghi. */
@Composable
internal fun ChordTypeContent(asking: Asking, question: ChordTypeQuestion, playing: Playing?, model: AppViewModel) {
    Title(tr("Che tipo di accordo è?", "What type of chord is it?"))
    Listen(tr("Ascolta l’accordo", "Hear the chord"), playing, model)
    if (asking.aidVisible && asking.feedback == null) AidText(tr("Dopo l’accordo senti le sue note una alla volta: sono tre o quattro?", "After the chord you’ll hear its notes one at a time: are there three or four?"))
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        question.choices.forEach { type ->
            val corner = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (question.choices.size > 3) 58.dp else 72.dp)
                    .clip(corner)
                    .background(if (type == asking.selection) Color(0xFFE3EAFD) else Color.White)
                    .border(3.dp, optionBorder(type, asking, Palette.line), corner)
                    .selectable(type == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(type) }
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) { Text(type.label, style = display(21.sp), textAlign = TextAlign.Center) }
        }
    }
}

/** Il giro con una casella vuota. Si accende l'accordo che suona, così si sa quando arriva quello mancante. */
@Composable
internal fun CompleteContent(asking: Asking, question: CompleteQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Quale accordo manca?", "Which chord is missing?"))
    Listen(tr("Tonalità e giro", "Key and progression"), playing, model)
    if (asking.aidVisible && !answered) AidText(tr("Dopo il giro senti solo il basso.", "After the progression you’ll hear just the bass."))
    Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        question.chords.forEachIndexed { i, chord ->
            val hidden = i == question.missing && !answered
            val lit = playing != null && playing.clip != Clip.SINGLE && playing.cue == i
            val corner = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(80.dp)
                    .clip(corner)
                    .background(if (hidden) Color.White else chord.harmony.root.color)
                    .border(if (lit) 5.dp else 3.dp, if (lit) Palette.ink else if (hidden) Palette.lineStrong else chord.harmony.root.color, corner)
                    .semantics(mergeDescendants = true) { contentDescription = tr("Accordo ${i + 1}: ${if (hidden) "da trovare" else chord.harmony.label}", "Chord ${i + 1}: ${if (hidden) "to find" else chord.harmony.label}") },
                contentAlignment = Alignment.Center,
            ) { Text(if (hidden) "?" else chord.harmony.label, style = display(30.sp), maxLines = 1) }
        }
    }
    HarmonyChoices(question.choices, asking, model)
}

/** Le note fuori scala, metà del colore del grado sotto e metà di quello sopra. */
@Composable
internal fun ChromaticContent(asking: Asking, question: ChromaticQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(if (question.line.size == 1) tr("Quale nota fuori scala è?", "Which note outside the scale is it?") else tr("Quale nota fuori scala c’era?", "Which note outside the scale was there?"))
    Listen(if (question.line.size == 1) tr("Tonalità e nota", "Key and note") else tr("Tonalità e melodia", "Key and melody"), playing, model)
    if (answered || asking.aidVisible) {
        Stairs(Degree.entries, playing?.cue, 170.dp, Modifier.padding(top = 18.dp), onTap = model::playStep)
        if (!answered) AidText(tr("Dopo senti il gradino sotto, la nota e il gradino sopra.", "Then you’ll hear the degree below, the note and the degree above."))
    }
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(if (question.choices.size > 3) 8.dp else 12.dp)) {
        question.choices.forEach { chromatic ->
            val corner = RoundedCornerShape(22.dp)
            val halves = Brush.horizontalGradient(
                0f to chromatic.lower.color, 0.5f to chromatic.lower.color, 0.5f to chromatic.upper.color, 1f to chromatic.upper.color,
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(92.dp)
                    .clip(corner)
                    .background(halves)
                    .border(4.dp, optionBorder(chromatic, asking, Color.Transparent), corner)
                    .selectable(chromatic == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(chromatic) },
                contentAlignment = Alignment.Center,
            ) { Text(chromatic.label, style = display(if (question.choices.size > 3) 28.sp else 34.sp), maxLines = 1) }
        }
    }
}

@Composable
internal fun NewKeyContent(asking: Asking, question: NewKeyQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Su quale grado è andata casa?", "Which degree did home move to?"))
    Listen(tr("Ascolta la musica", "Hear the music"), playing, model)
    Text(
        tr("Conta dalla casa dell’inizio.", "Count from the home at the start."), style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    if (answered || asking.aidVisible) {
        Stairs(Degree.entries, playing?.cue, 170.dp, Modifier.padding(top = 14.dp), onTap = model::playStep)
        if (!answered) AidText(tr("Dopo la musica si sale dalla casa vecchia fino a quella nuova.", "After the music, it climbs from the old home to the new one."))
    }
    DegreeChoices(question.choices, asking, model, if (question.choices.size > 3) 8.dp else 12.dp)
}

@Composable
internal fun ChangedBarContent(asking: Asking, question: ChangedBarQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Quale battuta cambia?", "Which bar changes?"))
    Listen(tr("Ascolta le due frasi", "Hear the two phrases"), playing, model)
    Text(
        tr("Una casella per battuta, in ordine. Si accendono in entrambe le frasi.", "One box per bar, in order. They light up in both phrases."),
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    // Dopo la risposta il confronto fa sentire una battuta sola, nota per nota: si accende il disegno, non le caselle.
    val single = playing?.clip == Clip.MINE || playing?.clip == Clip.RIGHT
    PositionChoices(question.first.size, tr("Battuta", "Bar"), playing?.cue?.takeIf { !single }, asking, model, numbered = true)
    if (answered) {
        NoteDrawing(question.notes, true, playing.takeIf { single }, split = question.changed.size)
    } else if (asking.aidVisible) {
        VersionButtons(model)
    }
}

@Composable
internal fun TranscribeContent(asking: Asking, question: TranscribeQuestion, playing: Playing?, model: AppViewModel) {
    Title(tr("Scrivi la melodia con i numeri", "Write the melody in numbers"))
    Listen(tr("Tonalità e melodia", "Key and melody"), playing, model)
    if (asking.aidVisible && asking.feedback == null) VersionButtons(model, listOf(tr("Prima metà", "First half"), tr("Seconda metà", "Second half")))
    DegreeSequence(asking, question, Degree.entries, Degree.entries, playing, model)
}
