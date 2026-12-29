package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.BluesChordQuestion
import app.recha.exercise.BoardHelp
import app.recha.exercise.Exercise
import app.recha.exercise.FindNoteQuestion
import app.recha.exercise.LickQuestion
import app.recha.exercise.TwelveBarQuestion
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.lesson.GuidedBoard
import app.recha.music.BluesChord
import app.recha.music.BluesNote
import app.recha.music.Fretboard
import app.recha.music.Position
import app.recha.music.TWELVE_BARS
import app.recha.text.joined
import app.recha.text.midSentence
import app.recha.text.tr


/**
 * Il colore del grado. Le note alterate sono metà del grado sotto e metà di quello sopra, come nel livello 8.
 * Le altre hanno un colore pieno: su Android 8 una sfumatura tra due colori uguali mostra una riga.
 */
internal val BluesNote.brush
    get() = if (!altered) SolidColor(lower.color) else Brush.horizontalGradient(0f to lower.color, 0.5f to lower.color, 0.5f to upper.color, 1f to upper.color)

/** Come appare un punto della tastiera. */
internal enum class Mark { NOTHING, DOT, NUMBER, START, RIGHT, WRONG }

private val STRING_NAMES get() = listOf(tr("mi cantino", "high E"), tr("si", "B"), tr("sol", "G"), tr("re", "D"), tr("la", "A"), tr("mi basso", "low E"))
private val STRING_WIDTHS = listOf(1f, 1.5f, 2f, 2.5f, 3.5f, 4f)

/**
 * Quattro tasti (cinque per i modi e la scala blues maggiore) per sei corde, con la più sottile in alto come nelle intavolature. Ogni punto è alto almeno 48 dp.
 * I power chord usano solo le due corde gravi e altri [frets]. [active] è il punto che suona, [enabled] dice quali si possono toccare.
 */
@Composable
internal fun Board(
    board: Fretboard, active: Int?, leftHanded: Boolean, enabled: (Position) -> Boolean, onTap: (Position) -> Unit,
    strings: List<Int> = STRING_NAMES.indices.toList(), frets: List<Int> = board.frets.toList(), stringHeight: Dp = 48.dp, lit: (Position) -> Boolean = { it.cue == active },
    mark: (Position) -> Mark,
) {
    val shownFrets = if (leftHanded) frets.reversed() else frets
    Column(Modifier.padding(top = 18.dp).fillMaxWidth()) {
        Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF22315A)).padding(vertical = 6.dp)) {
            for (string in strings) Row {
                shownFrets.forEachIndexed { i, fret ->
                    val position = Position(string, fret)
                    val lit = lit(position)
                    val shown = mark(position)
                    val name = tr("Corda ${STRING_NAMES[string]}, tasto $fret", "${STRING_NAMES[string]} string, fret $fret") + if (shown > Mark.DOT || lit) ", ${board.note(position).label}" else ""
                    Box(
                        Modifier
                            .weight(1f)
                            .height(stringHeight)
                            .drawBehind {
                                if (lit) drawRect(Color.White.copy(alpha = 0.22f))
                                val middle = size.height / 2
                                drawLine(Color(0xFFB9C5E2), Offset(0f, middle), Offset(size.width, middle), STRING_WIDTHS[string].dp.toPx())
                                if (i < shownFrets.lastIndex) drawLine(Color(0xFF7F8FB8), Offset(size.width, 0f), Offset(size.width, size.height), 3.dp.toPx())
                            }
                            .clickable(enabled(position), role = Role.Button) { onTap(position) }
                            .semantics { contentDescription = name },
                        contentAlignment = Alignment.Center,
                    ) { BoardDot(board.note(position), shown, lit) }
                }
            }
        }
        Row(Modifier.padding(top = 4.dp)) {
            shownFrets.forEach { Text("$it", style = body(13.sp, Palette.muted, FontWeight.SemiBold), textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun BoardDot(note: BluesNote, mark: Mark, lit: Boolean) {
    if (mark == Mark.DOT && !lit) Box(Modifier.size(26.dp).clip(CircleShape).background(Palette.lineStrong))
    if (mark <= Mark.DOT && !lit) return
    val ringed = lit || mark == Mark.START || mark == Mark.RIGHT
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(note.brush).border(4.dp, if (ringed) Color.White else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(note.label, style = display(18.sp, Palette.onTile), maxLines = 1, softWrap = false) }
        if (mark == Mark.RIGHT || mark == Mark.WRONG) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(4.dp, (-2).dp).size(20.dp).clip(CircleShape)
                    .background(if (mark == Mark.RIGHT) Palette.goodBadge else Palette.badBadge).border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(if (mark == Mark.RIGHT) Icons.check else Icons.close, null, Modifier.size(14.dp), tint = Color.White) }
        }
    }
}

private val LICKS = listOf(Exercise.LICK, Exercise.MAJOR_LICK)

/** Il punto acceso: durante la domanda no, perché direbbe la risposta. */
private fun litPoint(playing: Playing?) = playing?.takeIf { it.clip != Clip.QUESTION }?.cue

@Composable
internal fun GuidedBoardContent(guided: GuidedBoard, playing: Playing?, model: AppViewModel) {
    val mode = guided.board.mode
    val list = guided.notes.map { it.withArticle }
    Title(if (mode != null) tr("Il modo ${mode.label.midSentence()}", "The ${mode.label.midSentence()} mode") else if (guided.exercise in LICKS) tr("Le note di un lick", "The notes of a lick") else tr("Ascolta le note sulla tastiera", "Listen to the notes on the fretboard"), 30)
    val text = when {
        mode != null -> tr("${mode.description} La nota di fondo è sempre l’1.", "${mode.description} The drone is always the 1.")
        guided.exercise == Exercise.MAJOR_LICK -> tr("In questi lick la blue note è il ♭3, che sale sempre al 3. Ne sentirai uno e lo ripeterai qui, una nota alla volta.", "In these licks the blue note is the ♭3, which always rises to the 3. You’ll hear one and repeat it here, one note at a time.")
        guided.exercise == Exercise.LICK -> tr("Un lick è una breve frase. Ne sentirai uno e lo ripeterai qui, una nota alla volta.", "A lick is a short phrase. You’ll hear one and repeat it here, one note at a time.")
        else -> tr("Qui ci sono ${list.joined()}. L’1 è la nota di casa, e il disegno resta uguale anche quando la mano si sposta.", "Here are ${list.joined()}. The 1 is home, and the pattern stays the same even when your hand moves.")
    }
    Text(tr("$text Tocca i punti per sentirli: non devi rispondere.", "$text Tap the dots to hear them: you don’t have to answer."), style = body(17.sp, Palette.muted))
    val marked = guided.board.positions(guided.notes, guided.strings)
    Board(guided.board, playing?.cue, guided.leftHanded, { it in marked }, model::touch) { if (it in marked) Mark.NUMBER else Mark.NOTHING }
    Column(Modifier.padding(top = 18.dp)) { Listen(tr("Riascolta", "Listen again"), playing, model) }
}

@Composable
internal fun FindNoteContent(asking: Asking, question: FindNoteQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    val board = question.board
    val scale = board.positions(board.scale)
    val marked = question.marked
    val mode = board.mode
    Title(tr("Dov’è l’ultima nota?", "Where’s the last note?"))
    Listen(if (mode == null) tr("Tonalità e nota", "Key and note") else tr("Scala e nota", "Scale and note"), playing, model)
    if (mode != null) AidText(tr("Modo ${mode.label.midSentence()}: prima senti la scala, poi la nota.", "${mode.label} mode: first you hear the scale, then the note."))
    Board(board, litPoint(playing), asking.leftHanded, { answered || marked == null || it in marked }, model::touch) { position ->
        when {
            answered && position == question.target -> Mark.RIGHT
            answered && position == asking.selection -> if (asking.feedback!!.correct) Mark.NUMBER else Mark.WRONG
            answered && position in scale -> Mark.NUMBER
            answered -> Mark.NOTHING
            board.note(position) == BluesNote.ONE && position.string < question.strings -> Mark.NUMBER
            marked == null || position !in marked -> Mark.NOTHING
            question.help == BoardHelp.NUMBERS -> Mark.NUMBER
            else -> Mark.DOT
        }
    }
    if (!answered && marked == null) Hint(tr("Vale in ogni ottava. Il numero 1 è la nota di casa.", "Any octave counts. Number 1 is home."))
}

@Composable
internal fun Hint(text: String) =
    Text(text, style = body(15.sp, Palette.muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))

@Composable
internal fun LickContent(asking: Asking, question: LickQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    val board = question.board
    val placed = (asking.selection as? List<*>).orEmpty().filterIsInstance<Position>()
    val right = question.positions
    val shown = if (answered && playing?.clip == Clip.RIGHT) right else placed
    // Nei modi la stessa nota sta in due punti: conta l'altezza.
    fun isRight(i: Int) = placed[i].midi == right[i].midi
    val firstWrong = if (answered) right.indices.firstOrNull { !isRight(it) } else null
    val mode = board.mode
    Title(if (mode == null) tr("Ripeti il lick", "Repeat the lick") else tr("Ripeti la frase", "Repeat the phrase"))
    Listen(if (mode == null) tr("Tonalità e lick", "Key and lick") else tr("Scala e frase", "Scale and phrase"), playing, model)
    if (mode != null) AidText(tr("Modo ${mode.label.midSentence()}: prima senti la scala, poi la frase.", "${mode.label} mode: first you hear the scale, then the phrase."))
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        right.indices.forEach { i ->
            val note = shown.getOrNull(i)?.let(board::note)
            val corner = RoundedCornerShape(18.dp)
            val edge = when {
                answered && shown === placed -> if (isRight(i)) Palette.goodOnTile else Palette.badOnTile
                note != null -> Color.Transparent
                i == placed.size -> Palette.link
                else -> Palette.lineStrong
            }
            Box(
                Modifier.weight(1f).height(56.dp).clip(corner)
                    .then(if (note != null) Modifier.background(note.brush) else Modifier.background(Palette.card))
                    .tileBorder(3.dp, edge, corner)
                    .clickable(!answered && placed.size > question.given.size, role = Role.Button, onClick = model::removeTile)
                    .semantics { contentDescription = tr("Nota ${i + 1}: ${note?.label ?: "vuota"}", "Note ${i + 1}: ${note?.label ?: "empty"}") },
                contentAlignment = Alignment.Center,
            ) { if (note != null) Text(note.label, style = display(24.sp, Palette.onTile)) }
        }
    }
    Board(board, litPoint(playing), asking.leftHanded, { answered || it in question.marked }, model::touch) { position ->
        when {
            firstWrong != null && position == right[firstWrong] -> Mark.RIGHT
            firstWrong != null && position == placed[firstWrong] -> Mark.WRONG
            !answered && placed.size == 1 && position == right.first() -> Mark.START
            position !in question.marked -> Mark.NOTHING
            answered || question.help == BoardHelp.NUMBERS || board.note(position) == BluesNote.ONE -> Mark.NUMBER
            else -> Mark.DOT
        }
    }
    if (!answered) Hint(tr("La prima nota è già data. Tocca una casella per togliere l’ultima.", "The first note is given. Tap a box to remove the last one."))
}

@Composable
internal fun BluesChordContent(asking: Asking, question: BluesChordQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(if (question.shuffle) tr("Su quale accordo è il ritmo?", "Which chord is the rhythm on?") else tr("Quale accordo è l’ultimo?", "Which chord is the last one?"))
    Listen(if (question.shuffle) tr("Tonalità e ritmo", "Key and rhythm") else tr("Tonalità e accordo", "Key and chord"), playing, model)
    if (asking.aidVisible && !answered) AidText(tr("Dopo l’accordo senti solo il suo basso.", "After the chord you’ll hear just its bass."))
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        question.choices.forEach { chord ->
            val corner = RoundedCornerShape(22.dp)
            Box(
                Modifier.weight(1f).height(92.dp).clip(corner).background(chord.root.color)
                    .tileBorder(4.dp, tileOptionBorder(chord, asking), corner)
                    .selectable(chord == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(chord) },
                contentAlignment = Alignment.Center,
            ) { Text(chord.label, style = display(32.sp, Palette.onTile), maxLines = 1) }
        }
    }
    if (answered) Stairs(BluesChord.entries.map { it.root }, playing?.cue, 150.dp, Modifier.padding(top = 18.dp))
}

/** Le 12 caselle del giro. Quando si sceglie la riga, si può toccare in qualunque suo punto. */
@Composable
internal fun TwelveBarContent(asking: Asking, question: TwelveBarQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(if (question.rows) tr("Quale riga del giro è?", "Which row of the 12 bars is it?") else tr("In quale battuta si ferma?", "Which bar does it stop on?"))
    Listen(if (question.rows) tr("Tonalità e quattro battute", "Key and four bars") else tr("Ascolta il giro", "Hear the 12 bars"), playing, model)
    if (!question.rows) {
        AidText(if (question.from == 1) tr("Parte dalla prima battuta e si ferma all’inizio di un’altra. Toccala.", "It starts at the first bar and stops at the beginning of another one. Tap that bar.") else tr("Parte dalla battuta con la freccia e si ferma all’inizio di un’altra. Toccala.", "It starts at the bar with the arrow and stops at the beginning of another one. Tap that bar."))
    } else if (asking.aidVisible && !answered) {
        // Gli accordi si leggono mentre suonano, senza dire in quale riga si è.
        val bar = playing?.takeIf { it.clip == Clip.QUESTION }?.cue
        AidText(if (bar == null) tr("Mentre ascolti, qui leggi l’accordo che suona.", "While you listen, the chord being played shows here.") else tr("Adesso suona: ${TWELVE_BARS[bar - 1].roman}", "Now playing: ${TWELVE_BARS[bar - 1].roman}"))
    }
    val lit = playing?.cue?.takeIf { answered }
    fun answerOf(bar: Int) = if (question.rows) (bar + 3) / 4 else bar
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..12).chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { bar ->
                    val chord = TWELVE_BARS[bar - 1]
                    val corner = RoundedCornerShape(20.dp)
                    val edge = if (lit == bar) Palette.ink else tileOptionBorder(answerOf(bar), asking)
                    val start = !question.rows && bar == question.from
                    Box(
                        Modifier.weight(1f).height(76.dp).clip(corner).background(chord.root.color).tileBorder(4.dp, edge, corner)
                            .selectable(answerOf(bar) == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(answerOf(bar)) }
                            .semantics { contentDescription = tr("Battuta $bar, accordo ${chord.roman}", "Bar $bar, ${chord.roman} chord") + if (start) tr(", partenza", ", start") else "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(chord.roman, style = display(24.sp, Palette.onTile), maxLines = 1)
                            Text("$bar", style = body(13.sp, Palette.onTile, FontWeight.SemiBold))
                        }
                        if (start) {
                            Box(
                                Modifier.align(Alignment.TopStart).padding(6.dp).size(20.dp).clip(CircleShape).background(Palette.onTile),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.play, tr("Partenza", "Start"), Modifier.size(14.dp), tint = Color.White) }
                        }
                    }
                }
            }
        }
    }
}
