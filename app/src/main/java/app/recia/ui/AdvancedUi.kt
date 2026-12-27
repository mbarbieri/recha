package app.recia.ui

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
import app.recia.audio.Clip
import app.recia.audio.Playing
import app.recia.exercise.ChangedBarQuestion
import app.recia.exercise.ChordTypeQuestion
import app.recia.exercise.ChromaticQuestion
import app.recia.exercise.CompleteQuestion
import app.recia.exercise.NewKeyQuestion
import app.recia.exercise.TranscribeQuestion
import app.recia.lesson.AppViewModel
import app.recia.lesson.Asking
import app.recia.music.Degree

/** I tipi di accordo, uno per riga: i nomi sono lunghi. */
@Composable
internal fun ChordTypeContent(asking: Asking, question: ChordTypeQuestion, playing: Playing?, model: AppViewModel) {
    Title("Che tipo di accordo è?")
    Listen("Ascolta l’accordo", playing, model)
    if (asking.aidVisible && asking.feedback == null) AidText("Dopo l’accordo senti le sue note una alla volta: sono tre o quattro?")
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
    Title("Quale accordo manca?")
    Listen("Tonalità e giro", playing, model)
    if (asking.aidVisible && !answered) AidText("Dopo il giro senti solo il basso.")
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
                    .semantics(mergeDescendants = true) { contentDescription = "Accordo ${i + 1}: ${if (hidden) "da trovare" else chord.harmony.label}" },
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
    Title(if (question.line.size == 1) "Quale nota fuori scala è?" else "Quale nota fuori scala c’era?")
    Listen(if (question.line.size == 1) "Tonalità e nota" else "Tonalità e melodia", playing, model)
    if (answered || asking.aidVisible) {
        Stairs(Degree.entries, playing?.cue, 170.dp, Modifier.padding(top = 18.dp), onTap = model::playStep)
        if (!answered) AidText("Dopo senti il gradino sotto, la nota e il gradino sopra.")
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
    Title("Su quale grado è andata casa?")
    Listen("Ascolta la musica", playing, model)
    Text(
        "Conta dalla casa dell’inizio.", style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    if (answered || asking.aidVisible) {
        Stairs(Degree.entries, playing?.cue, 170.dp, Modifier.padding(top = 14.dp), onTap = model::playStep)
        if (!answered) AidText("Dopo la musica si sale dalla casa vecchia fino a quella nuova.")
    }
    DegreeChoices(question.choices, asking, model, if (question.choices.size > 3) 8.dp else 12.dp)
}

@Composable
internal fun ChangedBarContent(asking: Asking, question: ChangedBarQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title("Quale battuta cambia?")
    Listen("Ascolta le due frasi", playing, model)
    Text(
        "Una casella per battuta, in ordine. Si accendono in entrambe le frasi.",
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    // Dopo la risposta il confronto fa sentire una battuta sola, nota per nota: si accende il disegno, non le caselle.
    val single = playing?.clip == Clip.MINE || playing?.clip == Clip.RIGHT
    PositionChoices(question.first.size, "Battuta", playing?.cue?.takeIf { !single }, asking, model, numbered = true)
    if (answered) {
        NoteDrawing(question.notes, true, playing.takeIf { single }, split = question.changed.size)
    } else if (asking.aidVisible) {
        VersionButtons(model)
    }
}

@Composable
internal fun TranscribeContent(asking: Asking, question: TranscribeQuestion, playing: Playing?, model: AppViewModel) {
    Title("Scrivi la melodia con i numeri")
    Listen("Tonalità e melodia", playing, model)
    if (asking.aidVisible && asking.feedback == null) VersionButtons(model, listOf("Prima metà", "Seconda metà"))
    DegreeSequence(asking, question, Degree.entries, Degree.entries, playing, model)
}
