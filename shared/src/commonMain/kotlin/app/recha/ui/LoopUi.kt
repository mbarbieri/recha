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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.ArrivalQuestion
import app.recha.exercise.DominantQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.LoopQuestion
import app.recha.exercise.LoopStartQuestion
import app.recha.exercise.MissingChordQuestion
import app.recha.exercise.NewChordQuestion
import app.recha.exercise.WriteLoopQuestion
import app.recha.exercise.cap
import app.recha.exercise.effect
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.music.Degree
import app.recha.music.Harmony
import app.recha.music.label
import app.recha.text.tr

/** Gli accordi di un giro, ognuno con il colore del suo grado. [active] è quello che suona. */
@Composable
internal fun ChordChips(chords: List<Harmony>, active: Int?, modifier: Modifier, height: Dp, size: TextUnit) =
    Chips(chords.map { it.label to it.fill }, active, modifier, height, size)

@Composable
private fun Chips(chips: List<Pair<String, Brush>>, active: Int?, modifier: Modifier, height: Dp, size: TextUnit) {
    Row(modifier.clearAndSetSemantics { contentDescription = chips.joinToString("–") { it.first } }, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        chips.forEachIndexed { i, (label, fill) ->
            val corner = RoundedCornerShape(height / 4)
            Box(
                Modifier.weight(1f).height(height).clip(corner).background(fill)
                    .border(3.dp, if (i == active) SolidColor(Palette.ink) else fill, corner),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = display(if (chips.size > 2) fitted(label, size) else size, Palette.onTile), maxLines = 1, softWrap = false) }
        }
    }
}

/** «V7/vi» è lungo: si scrive più piccolo. */
private fun fitted(label: String, size: TextUnit) = if (label.length > 3) size * 0.68f else size
internal fun Harmony.fitted(size: TextUnit) = fitted(label, size)

/** A che punto è il giro: una riga per ogni accordo. */
@Composable
private fun LoopPosition(count: Int, active: Int?) {
    Row(Modifier.padding(top = 14.dp).fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        repeat(count) { i ->
            Box(Modifier.width(44.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (i == active) Palette.yellow else Palette.lineStrong))
        }
    }
}

@Composable
internal fun LoopContent(asking: Asking, question: LoopQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Quale giro senti?", "Which loop do you hear?"))
    Listen(tr("Tonalità e giro", "Key and loop"), playing, model)
    LoopPosition(question.answer.size, playing?.takeIf { it.clip == Clip.QUESTION }?.cue)
    if (asking.aidVisible && !answered) AidText(tr("Il basso è più forte: seguilo, dice quale accordo suona.", "The bass is louder: follow it, it tells you which chord is playing."))
    Column(Modifier.padding(top = 20.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        question.choices.forEach { loop ->
            val corner = RoundedCornerShape(22.dp)
            ChordChips(
                loop, null,
                Modifier.fillMaxWidth().clip(corner)
                    .background(if (loop == asking.selection) Palette.selected else Palette.card)
                    .border(3.dp, optionBorder(loop, asking, Palette.line), corner)
                    .selectable(loop == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(loop) }
                    .padding(12.dp),
                height = 56.dp, size = 26.sp,
            )
        }
    }
}

@Composable
internal fun LoopStartContent(asking: Asking, question: LoopStartQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Da quale accordo parte il giro?", "Which chord does the loop start from?"))
    Listen(tr("Tonalità e giro", "Key and loop"), playing, model)
    val active = playing?.takeIf { it.clip != Clip.SINGLE }?.cue
    // Nel confronto si vede il giro che si sente.
    val shown = if (playing?.clip == Clip.MINE && asking.selection is Harmony) question.starting(asking.selection) else question.loop
    Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        shown.forEachIndexed { i, chord ->
            val lit = i == active
            // Come aiuto, il I si scopre solo mentre passa.
            val visible = answered || asking.aidVisible && lit && chord == Harmony.TONIC
            ChordSlot(chord.takeIf { visible }, lit, null, tr("Accordo ${i + 1}", "Chord ${i + 1}"), Modifier.weight(1f), hidden = "?")
        }
    }
    AidText(
        if (asking.aidVisible && !answered) tr("Il I si accende quando passa. Conta quanti accordi arrivano prima.", "The I lights up when it goes by. Count how many chords come before it.")
        else tr("L’ordine è sempre I, V, vi, IV, e poi si ricomincia.", "The order is always I, V, vi, IV, then around again."),
    )
    HarmonyChoices(question.choices, asking, model)
}

/** Una casella del giro: vuota, da indovinare o con il suo accordo. */
@Composable
internal fun ChordSlot(chord: Harmony?, lit: Boolean, edge: Color?, name: String, modifier: Modifier, hidden: String = "", height: Dp = 72.dp, size: TextUnit = 28.sp, label: String? = chord?.label, onClick: (() -> Unit)? = null) {
    val corner = RoundedCornerShape(18.dp)
    val fill = chord?.fill ?: SolidColor(Palette.card)
    Box(
        modifier.height(height).clip(corner).background(fill)
            .tileBorder(if (lit) 5.dp else 3.dp, if (lit) Palette.ink else edge ?: if (chord == null) Palette.lineStrong else Color.Transparent, corner)
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
            .semantics(mergeDescendants = true) { contentDescription = "$name: ${label ?: if (hidden == "") tr("vuoto", "empty") else tr("da trovare", "to find")}" },
        contentAlignment = Alignment.Center,
    ) { Text(label ?: hidden, style = display(fitted(label ?: hidden, size), if (chord == null) Palette.muted else Palette.onTile), maxLines = 1, softWrap = false) }
}

@Composable
internal fun WriteLoopContent(asking: Asking, question: WriteLoopQuestion, playing: Playing?, model: AppViewModel) {
    val placed = (asking.selection as? List<*>).orEmpty().filterIsInstance<Harmony>()
    val answered = asking.feedback != null
    val given = question.given.size
    Title(if (given > 0) tr("Scrivi le ultime quattro battute", "Write the last four bars") else tr("Quali accordi senti?", "Which chords do you hear?"))
    Listen(tr("Tonalità e giro", "Key and loop"), playing, model)
    if (asking.aidVisible && !answered) AidText(tr("Dopo il giro senti solo il basso.", "After the loop you’ll hear just the bass."))
    val comparing = answered && playing?.clip == Clip.RIGHT
    val shown = if (comparing) question.answer else placed
    val active = playing?.takeIf { it.clip != Clip.SINGLE }?.cue
    // Quattro battute per riga. Una battuta con due accordi è divisa a metà.
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        var next = 0
        question.chart.bars.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { bar ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        bar.forEach { _ ->
                            val i = next++
                            val chord = shown.getOrNull(i)
                            val edge = if (!answered || comparing || i < given) null else if (chord == question.answer[i]) Palette.goodOnTile else Palette.badOnTile
                            // Il posto della dominante, finché è vuoto.
                            val marked = i == question.marked && chord == null
                            ChordSlot(
                                chord, i == active, if (marked) Palette.yellowDark else edge,
                                if (marked) tr("Dominante", "Dominant") else tr("Accordo ${i + 1}", "Chord ${i + 1}"), Modifier.weight(1f), size = if (bar.size == 2) 20.sp else 28.sp, hidden = if (marked) "7" else "",
                                onClick = if (!answered && i >= given && placed.size > given) model::removeTile else null,
                            )
                        }
                    }
                }
            }
        }
    }
    Column(Modifier.padding(top = 26.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        question.tiles.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { chord ->
                    Box(
                        Modifier.weight(1f).height(if (question.tiles.size > 1) 68.dp else 80.dp).clip(RoundedCornerShape(22.dp))
                            .raised(chord.root.color, chord.root.darkColor, 22.dp, 5.dp).clickable(role = Role.Button) { model.addTile(chord) },
                        contentAlignment = Alignment.Center,
                    ) { Text(chord.label, style = display(chord.fitted(30.sp), Palette.onTile), maxLines = 1, softWrap = false) }
                }
            }
        }
    }
    if (!answered) {
        Text(
            (if (question.chart.bars.any { it.size == 2 }) tr("La battuta divisa ha due accordi. ", "The split bar has two chords. ") else "") +
                (if (question.marked != null) tr("La casella con il 7 è una dominante. ", "The box with the 7 is a dominant. ") else "") +
                tr("Tocca il giro per togliere l’ultimo.", "Tap the loop to remove the last one."),
            style = body(15.sp, Palette.muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

/** Il iii, il ♭VII e gli accordi a cui somigliano: la nota del basso si vede come aiuto e dopo la risposta. */
@Composable
internal fun NewChordContent(asking: Asking, question: NewChordQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    val flat = question.exercise == Exercise.FLAT_SEVEN_CHORD
    Title(tr("Quale accordo è l’ultimo?", "Which chord is the last one?"))
    Listen(tr("Tonalità e accordo", "Key and chord"), playing, model)
    if (asking.aidVisible || answered) {
        // Si vede anche l'1, a cui salgono il V e il ♭VII; dopo la risposta il 7, la nota che distingue il iii dal I.
        val degrees = question.choices.map { it.root } + listOfNotNull(if (flat) Degree.ONE else Degree.SEVEN.takeIf { answered })
        Stairs(degrees, playing?.cue, 170.dp, Modifier.padding(top = 18.dp), flatSeven = flat, onTap = model::playStep)
        if (!answered) AidText(tr("Dopo l’accordo senti il suo basso da solo: su quale grado sta?", "After the chord you’ll hear its bass on its own: which degree is it on?"))
    }
    // Con il 3 al basso anche nel I, la nota del basso non basta più a riconoscere l'accordo.
    HarmonyChoices(question.choices, asking, model, bass = !question.inversions)
}

@Composable
internal fun MissingChordContent(asking: Asking, question: MissingChordQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Quale accordo manca?", "Which chord is missing?"))
    Listen(tr("Tonalità e giro", "Key and loop"), playing, model)
    if (asking.aidVisible && !answered) AidText(tr("Dopo il giro senti solo il basso.", "After the loop you’ll hear just the bass."))
    val active = playing?.takeIf { it.clip != Clip.SINGLE }?.cue
    // Nel confronto si vede il giro che si sente.
    val shown = if (playing?.clip == Clip.MINE && asking.selection is Harmony) question.with(asking.selection) else question.loop
    Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        shown.forEachIndexed { i, chord ->
            ChordSlot(chord.takeIf { answered || i != question.missing }, i == active, null, tr("Accordo ${i + 1}", "Chord ${i + 1}"), Modifier.weight(1f), hidden = "?")
        }
    }
    HarmonyChoices(question.choices, asking, model)
}

/** Un accordo di settima, minore o dominante: la fondamentale è la stessa. */
@Composable
internal fun DominantContent(asking: Asking, question: DominantQuestion, playing: Playing?, model: AppViewModel) {
    Title(tr("L’accordo è minore o dominante?", "Is the chord minor or dominant?"))
    Listen(tr("Tonalità e accordo", "Key and chord"), playing, model)
    if (asking.aidVisible && asking.feedback == null) {
        AidText(tr("Dopo l’accordo senti la sua fondamentale e la terza: nella dominante la terza è più alta.", "After the chord you’ll hear its root and its third: in the dominant the third is higher."))
    }
    HarmonyChoices(question.choices, asking, model)
}

/** Il giro che si ferma sulla dominante. L'accordo d'arrivo si vede dopo la risposta. */
@Composable
internal fun ArrivalContent(asking: Asking, question: ArrivalQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Verso quale accordo tira l’ultimo?", "Which chord does the last one pull toward?"))
    Listen(tr("Tonalità e giro", "Key and loop"), playing, model)
    if (asking.aidVisible && !answered) AidText(tr("Dopo una pausa senti l’accordo d’arrivo.", "After a pause you’ll hear the chord where it arrives."))
    val active = playing?.takeIf { it.clip != Clip.SINGLE }?.cue
    val arrival = if (playing?.clip == Clip.MINE && asking.selection is Harmony) asking.selection else question.answer
    Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        (question.before + question.dominant + arrival).forEachIndexed { i, chord ->
            // «V7/?»: si sa che è una dominante, non di quale accordo.
            val hidden = if (i == question.position) "7" else "?"
            ChordSlot(chord.takeIf { answered || i < question.position }, i == active, null, tr("Accordo ${i + 1}", "Chord ${i + 1}"), Modifier.weight(1f), hidden = hidden)
        }
    }
    HarmonyChoices(question.choices, asking, model)
}

/** Un accordo nuovo: il numero, il suo nome e che cosa ha di particolare. Toccandolo si ascolta. */
@Composable
internal fun ChordCard(chord: Harmony, name: String, lit: Boolean, onClick: () -> Unit) {
    val corner = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 100.dp).clip(corner).background(Palette.card)
            .border(3.dp, if (lit) Palette.yellowDark else Palette.line, corner)
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(76.dp).height(64.dp).clip(RoundedCornerShape(16.dp)).background(chord.fill).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            Text(chord.label, style = display(chord.fitted(28.sp), Palette.onTile), maxLines = 1, softWrap = false)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, style = display(19.sp))
            Text(tr("${chord.effect.cap()}.", "It ${chord.effect}."), style = body(16.sp, Palette.muted))
        }
        Icon(Icons.sound, null, Modifier.size(24.dp), tint = Palette.link)
    }
}

/** Un giro da riascoltare, con i suoi accordi accanto al nome. */
@Composable
internal fun ChordsButton(label: String, chips: List<Pair<String, Brush>>, active: Int?, edge: Color, onClick: () -> Unit) {
    val corner = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(corner).background(Palette.card).border(2.dp, edge, corner)
            .clickable(role = Role.Button, onClick = onClick).padding(12.dp, 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.sound, null, Modifier.size(22.dp), tint = Palette.link)
        Text(label, style = display(16.sp), modifier = Modifier.width(56.dp), maxLines = 1)
        Chips(chips, active, Modifier.weight(1f), height = 32.dp, size = 16.sp)
    }
}
