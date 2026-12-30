package app.recha.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.GuitarChordQuestion
import app.recha.exercise.GuitarLoopQuestion
import app.recha.exercise.PowerChordQuestion
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.music.BluesNote
import app.recha.music.GuitarChord
import app.recha.music.GuitarKey
import app.recha.music.Harmony
import app.recha.text.tr

/** Dove mettere le dita: la corda più grave a sinistra, il capotasto fisso in alto e quattro tasti. Per i mancini è allo specchio. Con [marked] la corda più sottile risalta con quel colore. */
@Composable
internal fun ChordDiagram(chord: GuitarChord, leftHanded: Boolean, modifier: Modifier = Modifier, marked: Color? = null) {
    Canvas(modifier.width(82.dp).height(84.dp)) {
        val side = 9.dp.toPx()
        val top = 17.dp.toPx()
        val string = (size.width - 2 * side) / 5
        val fret = (size.height - top - 2.dp.toPx()) / 4
        fun x(i: Int) = side + string * if (leftHanded) 5 - i else i
        fun y(at: Int) = top + fret * (at - 0.5f)
        for (i in 0..4) drawLine(Palette.lineStrong, Offset(side, top + fret * i), Offset(size.width - side, top + fret * i), 1.5.dp.toPx())
        for (i in 0..5) drawLine(Palette.lineStrong, Offset(x(i), top), Offset(x(i), size.height - 2.dp.toPx()), 1.5.dp.toPx())
        drawLine(Palette.ink, Offset(side, top), Offset(size.width - side, top), 4.dp.toPx(), StrokeCap.Round)
        val dot = 5.6.dp.toPx()
        chord.barre?.let { barre ->
            val at = y(chord.frets[barre.first]!!)
            drawLine(Palette.ink, Offset(x(barre.first), at), Offset(x(barre.last), at), 2 * dot, StrokeCap.Round)
        }
        val mark = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
        val above = 7.dp.toPx()
        chord.frets.forEachIndexed { i, at ->
            when (at) {
                null -> 3.dp.toPx().let { r ->
                    drawLine(Palette.muted, Offset(x(i) - r, above - r), Offset(x(i) + r, above + r), mark.width, mark.cap)
                    drawLine(Palette.muted, Offset(x(i) + r, above - r), Offset(x(i) - r, above + r), mark.width, mark.cap)
                }
                0 -> drawCircle(Palette.ink, 3.4.dp.toPx(), Offset(x(i), above), style = mark)
                else -> drawCircle(Palette.ink, dot, Offset(x(i), y(at)))
            }
        }
        if (marked != null) {
            val at = chord.frets.last() ?: 0
            val center = Offset(x(5), if (at == 0) above else y(at))
            drawCircle(marked, if (at == 0) 4.6.dp.toPx() else dot, center)
            drawCircle(Palette.ink, if (at == 0) 4.6.dp.toPx() else dot, center, style = mark)
        }
    }
}

/** Il numero dell'accordo, con il colore del grado. */
@Composable
private fun Numeral(harmony: Harmony) = Box(
    Modifier.clip(RoundedCornerShape(8.dp)).background(harmony.fill).padding(horizontal = if (harmony.label.length > 3) 4.dp else 7.dp, vertical = 2.dp), contentAlignment = Alignment.Center,
) { Text(harmony.label, style = display(if (harmony.label.length > 3) 12.sp else 14.sp, Palette.onTile), maxLines = 1, softWrap = false) }

/** Accordi in fila, ognuno con il suo numero, il nome e il disegno delle dita. [active] è quello che suona. */
@Composable
internal fun GuitarShapesRow(key: GuitarKey, chords: List<Harmony>, active: Int?, leftHanded: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        chords.forEachIndexed { i, harmony ->
            val chord = key.chord(harmony)
            val corner = RoundedCornerShape(14.dp)
            Column(
                Modifier.weight(1f).clip(corner).border(3.dp, if (i == active) Palette.yellowDark else Color.Transparent, corner)
                    .semantics(mergeDescendants = true) { contentDescription = "${chord.name}, ${harmony.label}" }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(chord.label, style = display(17.sp), maxLines = 1, softWrap = false)
                    Numeral(harmony)
                }
                ChordDiagram(chord, leftHanded)
            }
        }
    }
}

/** Gli accordi tra cui scegliere, tre per riga, con il disegno delle dita. Con [numerals] si legge anche il numero. */
@Composable
private fun ChordGrid(key: GuitarKey, chords: List<Harmony>, numerals: Boolean, leftHanded: Boolean, modifier: @Composable (Harmony, RoundedCornerShape) -> Modifier) {
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        chords.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { harmony ->
                    val chord = key.chord(harmony)
                    val corner = RoundedCornerShape(20.dp)
                    Column(
                        modifier(harmony, corner).weight(1f).semantics(mergeDescendants = true) { contentDescription = chord.name + if (numerals) ", ${harmony.label}" else "" }.padding(vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(chord.label, style = display(18.sp), maxLines = 1, softWrap = false)
                            if (numerals) Numeral(harmony)
                        }
                        ChordDiagram(chord, leftHanded)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun GuitarChordContent(asking: Asking, question: GuitarChordQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    val key = question.key
    Title(tr("Quale accordo suoni?", "Which chord do you play?"))
    Listen(tr("Tonalità e accordo", "Key and chord"), playing, model)
    AidText(tr("Siamo in ${key.label()}: il I è ${key.chord(Harmony.TONIC).name}.", "We’re in ${key.label()}: the I is ${key.chord(Harmony.TONIC).name}."))
    ChordGrid(key, question.choices, asking.aidVisible || answered, asking.leftHanded) { harmony, corner ->
        Modifier.clip(corner).background(Palette.card).border(3.dp, optionBorder(harmony, asking, Palette.line), corner)
            .selectable(harmony == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(harmony) }
    }
}

@Composable
internal fun GuitarLoopContent(asking: Asking, question: GuitarLoopQuestion, playing: Playing?, model: AppViewModel) {
    val placed = (asking.selection as? List<*>).orEmpty().filterIsInstance<Harmony>()
    val answered = asking.feedback != null
    val key = question.key
    Title(tr("Quali accordi suoni?", "Which chords do you play?"))
    Listen(tr("Ascolta la chitarra", "Hear the guitar"), playing, model)
    AidText(
        if (question.capo == 0) tr("Siamo in ${key.label()}: il I è ${key.chord(Harmony.TONIC).name}.", "We’re in ${key.label()}: the I is ${key.chord(Harmony.TONIC).name}.")
        else tr("Capotasto al ${question.capo}, forme di ${key.label()}. Si sente in ${key.label(question.capo)}.", "Capo ${question.capo}, ${key.label()} shapes. It sounds in ${key.label(question.capo)}."),
    )
    val comparing = answered && playing?.clip == Clip.RIGHT
    val shown = if (comparing) question.answer else placed
    val active = playing?.takeIf { it.clip != Clip.SINGLE }?.cue
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        question.answer.forEachIndexed { i, right ->
            val chord = shown.getOrNull(i)
            val edge = if (!answered || comparing) null else if (chord == right) Palette.goodOnTile else Palette.badOnTile
            ChordSlot(
                chord, i == active, edge, tr("Accordo ${i + 1}", "Chord ${i + 1}"), Modifier.weight(1f), height = 60.dp, size = 24.sp, label = chord?.let { key.chord(it).label },
                onClick = if (!answered && placed.isNotEmpty()) model::removeTile else null,
            )
        }
    }
    ChordGrid(key, Harmony.MAJOR_KEY, asking.aidVisible || answered, asking.leftHanded) { harmony, corner ->
        Modifier.clip(corner).raised(Palette.card, Palette.lineStrong, 20.dp, 5.dp).clickable(role = Role.Button) { model.addTile(harmony) }
    }
    if (!answered) Hint(tr("Tocca il giro per togliere l’ultimo.", "Tap the loop to remove the last one."))
}

@Composable
internal fun PowerChordContent(asking: Asking, question: PowerChordQuestion, playing: Playing?, model: AppViewModel) {
    val placed = (asking.selection as? List<*>).orEmpty().filterIsInstance<Int>()
    val answered = asking.feedback != null
    Title(tr("Dov’è la fondamentale di ogni power chord?", "Where’s the root of each power chord?"))
    Listen(tr("Ascolta la chitarra", "Hear the guitar"), playing, model)
    val comparing = answered && playing?.clip != Clip.MINE
    val shown = if (answered && playing?.clip == Clip.RIGHT) question.answer else placed
    val active = playing?.takeIf { it.clip != Clip.SINGLE }?.cue
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        question.answer.forEachIndexed { i, right ->
            val root = shown.getOrNull(i)
            val note = root?.let(BluesNote::at)
            val corner = RoundedCornerShape(18.dp)
            val edge = when {
                i == active -> Palette.ink
                answered && shown === placed -> if (root == right) Palette.goodOnTile else Palette.badOnTile
                note != null -> Color.Transparent
                i == placed.size -> Palette.link
                else -> Palette.lineStrong
            }
            Box(
                Modifier.weight(1f).height(60.dp).clip(corner).then(if (note != null) Modifier.background(note.brush) else Modifier.background(Palette.card)).tileBorder(3.dp, edge, corner)
                    .clickable(!answered && placed.size > question.given.size, role = Role.Button, onClick = model::removeTile)
                    .semantics { contentDescription = tr("Accordo ${i + 1}: ${note?.label ?: "vuoto"}", "Chord ${i + 1}: ${note?.label ?: "empty"}") },
                contentAlignment = Alignment.Center,
            ) { if (note != null) Text(note.label, style = display(24.sp, Palette.onTile)) }
        }
    }
    // La fondamentale che suona si accende solo dopo la risposta: prima direbbe dove toccare.
    val lit = active?.takeIf { answered }?.let { (if (comparing) question.answer else placed).getOrNull(it) }
    val board = question.board
    Board(
        board, null, asking.leftHanded, { answered || question.canTouch(it) }, model::touch, strings = PowerChordQuestion.STRINGS, frets = question.frets.toList(), stringHeight = 64.dp,
        lit = { board.semitones(it) == lit },
    ) { position ->
        val root = board.semitones(position)
        if (root in question.numbered || answered && (root in question.answer || root in placed)) Mark.NUMBER else Mark.NOTHING
    }
    if (!answered) Hint(tr("Sono le due corde più gravi. Il primo accordo è già dato, sull’1.", "These are the two lowest strings. The first chord is given, on the 1."))
}

/** Un accordo nuovo alla chitarra: il disegno, il nome e il suo numero. Toccandolo si ascolta. */
@Composable
internal fun GuitarCard(key: GuitarKey, harmony: Harmony, leftHanded: Boolean, lit: Boolean, onClick: () -> Unit) {
    val corner = RoundedCornerShape(22.dp)
    val chord = key.chord(harmony)
    Row(
        Modifier.fillMaxWidth().clip(corner).background(Palette.card).border(3.dp, if (lit) Palette.yellowDark else Palette.line, corner)
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp, 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        ChordDiagram(chord, leftHanded)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(chord.name, style = display(20.sp))
            Numeral(harmony)
        }
        Icon(Icons.sound, null, Modifier.size(24.dp), tint = Palette.link)
    }
}
