package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.SusChords
import app.recha.exercise.center
import app.recha.lesson.AppViewModel
import app.recha.lesson.Dots
import app.recha.lesson.Key
import app.recha.lesson.LessonScreen
import app.recha.lesson.Line
import app.recha.lesson.Picture
import app.recha.lesson.Reading
import app.recha.lesson.TheoryExample
import app.recha.lesson.THREE_KEYS
import app.recha.lesson.Topic
import app.recha.lesson.phase
import app.recha.music.Degree
import app.recha.music.Fretboard
import app.recha.music.TWELVE_BARS
import app.recha.music.scale
import app.recha.text.tr

/** Una lezione di teoria nel Percorso, sotto il nome del suo livello. */
@Composable
internal fun TheoryCard(topic: Topic, model: AppViewModel) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(shape).background(Palette.card).border(2.dp, Palette.line, shape)
            .clickable(role = Role.Button) { model.openTheory(topic) }.padding(16.dp, 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.book, null, Modifier.size(26.dp), tint = Palette.link)
        Column(Modifier.weight(1f)) {
            Text(topic.title.text, style = body(16.sp, weight = FontWeight.Bold))
            val size = topic.pages.size.let { if (it == 1) tr("1 pagina", "1 page") else tr("$it pagine", "$it pages") }
            Text(if (topic.explains.isEmpty()) tr("Teoria, $size", "Theory, $size") else tr("Spiegazione, $size", "Instructions, $size"), style = body(14.sp, Palette.muted))
        }
    }
}

/** La teoria dentro una lezione: poi vengono gli esempi e le domande. */
@Composable
internal fun TheoryLesson(reading: Reading, screen: LessonScreen, model: AppViewModel) {
    var leaving by rememberSaveable { mutableStateOf(false) }
    BackHandler { leaving = true }
    val last = if (reading.topic.explains.isEmpty()) tr("Agli esercizi", "To the exercises") else tr("Alle domande", "To the questions")
    Theory(reading, screen.phase, last, { leaving = true }, model::skipTheory, model)
    if (leaving) LeaveDialog(screen, model) { leaving = false }
}

/** La stessa lezione, riletta dal Percorso. */
@Composable
internal fun TheoryAgain(reading: Reading, model: AppViewModel) {
    BackHandler(onBack = model::goHome)
    Theory(reading, reading.topic.phase.text, tr("Fine", "Done"), model::goHome, null, model)
}

@Composable
private fun Theory(reading: Reading, phase: String, last: String, onClose: () -> Unit, onSkip: (() -> Unit)?, model: AppViewModel) {
    val playing by model.player.playing.collectAsStateWithLifecycle()
    ScreenLayout(
        bottom = {
            Column(Modifier.bottomInsetPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp)) {
                PrimaryButton(if (reading.next == null) last else tr("Avanti", "Next"), model::turnPage)
            }
        },
    ) {
        // Ogni pagina riparte dall'inizio dello scorrimento.
        key(reading.topic, reading.number) {
            Column(Modifier.statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp)) {
                PageBar(reading, onClose, onSkip)
                Text(phase, style = body(14.sp, Palette.link, FontWeight.Bold), modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
                Title(reading.page.title.text, 29)
                Text(highlighted(reading.page.text.text), style = body(18.sp, Palette.muted))
                Column(Modifier.padding(top = 26.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    PagePicture(reading, playing?.cue, model)
                    reading.example.note?.let { note ->
                        Text(
                            note.text, style = body(17.sp, Palette.muted), textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    if (reading.page.picture != Picture.COUNTED_STEPS) ExampleChoices(reading, playing, model)
                    reading.example.answer?.let { Answer(it.text) }
                }
            }
        }
    }
}

/** La risposta all'esempio, con l'aspetto che ha nell'esercizio quando è giusta. */
@Composable
private fun Answer(text: String) {
    val shape = RoundedCornerShape(22.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("La risposta è", "The answer is"), style = body(17.sp, Palette.muted))
        Box(
            Modifier.heightIn(min = 60.dp).clip(shape).background(Palette.card).border(3.dp, Palette.good, shape).padding(horizontal = 28.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Text(text, style = display(18.sp)) }
    }
}

@Composable
private fun PageBar(reading: Reading, onClose: () -> Unit, onSkip: (() -> Unit)?) {
    val count = reading.topic.pages.size
    val description = tr("Pagina ${reading.number + 1} di $count", "Page ${reading.number + 1} of $count")
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClose) { Icon(Icons.close, tr("Esci", "Leave"), tint = Palette.muted) }
        Row(Modifier.weight(1f).semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(count) { i -> Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(if (i <= reading.number) Palette.yellow else Palette.line)) }
        }
        if (onSkip != null) TextButton(onSkip) { Text(tr("Salta", "Skip"), style = body(16.sp, Palette.muted, FontWeight.SemiBold)) }
    }
}

/** Le parole tra asterischi risaltano. */
@Composable
private fun highlighted(text: String) = buildAnnotatedString {
    text.split('*').forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(color = Palette.ink, fontWeight = FontWeight.Bold)) { append(part) } else append(part)
    }
}

@Composable
private fun PagePicture(reading: Reading, cue: Int?, model: AppViewModel) {
    val example = reading.example
    when (reading.page.picture) {
        Picture.NONE -> {}
        Picture.STEPS -> Steps(example.steps, cue) { model.playTheoryNote(scale(it), it) }
        Picture.THREE_KEYS -> {
            Steps(example.steps, cue?.rem(8), 180.dp) { model.playTheoryNote(scale(it), it) }
            KeyChips(cue?.div(8))
        }
        Picture.COUNTED_STEPS -> {
            Text(
                example.label.text, style = display(23.sp), textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
            Steps(example.steps, cue, onTap = model::chooseExample)
        }
        Picture.KEYS -> Keyboard(example.keys, reading.page.examples.flatMap { it.keys }.maxOf { it.semitones }, cue) { model.playTheoryNote(it, it) }
        Picture.BEATS -> BeatRow(example.beats, numbered = true) { it == cue }
        Picture.BOARD -> TheoryBoard(example.dots!!, reading.page.examples.mapNotNull { it.dots }, cue, model)
        Picture.TWELVE_BARS -> TwelveBars(cue)
    }
}

/** Le tre tonalità in cui si sente l'esempio: si accende quella che suona. */
@Composable
private fun KeyChips(active: Int?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        THREE_KEYS.forEachIndexed { i, (name, _) ->
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier.clip(shape).background(Palette.card).border(3.dp, if (i == active) Palette.link else Palette.line, shape).padding(horizontal = 16.dp, vertical = 5.dp),
            ) { Text(name.text, style = body(16.sp, if (i == active) Palette.ink else Palette.muted, FontWeight.SemiBold), maxLines = 1) }
        }
    }
}

/** Tutta la scala, con i colori dei gradi di cui si parla. */
@Composable
private fun Steps(lit: List<Int>, cue: Int?, height: Dp = 230.dp, onTap: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        for (step in 0..7) {
            val degree = Degree.at(step)
            val on = step in lit
            val shape = RoundedCornerShape(10.dp, 10.dp, 5.dp, 5.dp)
            val label = tr("Ascolta il grado ${degree.step + 1}", "Listen to degree ${degree.step + 1}") + if (step == 7) tr(" in alto", " up high") else ""
            Column(
                Modifier.weight(1f).height(height * (0.36f + 0.64f * step / 7)).clip(shape).background(if (on) degree.color else Palette.line)
                    .border(4.dp, if (cue == step) Palette.ink else Color.Transparent, shape)
                    .clickable(role = Role.Button) { onTap(step) }.clearAndSetSemantics { contentDescription = label }.padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("${degree.step + 1}", style = display(22.sp, if (on) Palette.onTile else Palette.muted), maxLines = 1)
                if (on && degree == Degree.ONE) Icon(Icons.home, null, Modifier.size(18.dp), tint = Palette.onTile)
            }
        }
    }
}

private val WHITE_KEYS = listOf(0, 2, 4, 5, 7, 9, 11)

/** La tastiera da un do in su, almeno fino al si. [last] è il tasto più alto che serve alla pagina. */
@Composable
private fun Keyboard(keys: List<Key>, last: Int, cue: Int?, onTap: (Int) -> Unit) {
    val whites = (0..maxOf(11, last)).filter { it % 12 in WHITE_KEYS }
    BoxWithConstraints(Modifier.fillMaxWidth().height(180.dp)) {
        val width = maxWidth / whites.size
        @Composable
        fun PianoKey(semitones: Int, black: Boolean, modifier: Modifier) {
            val key = keys.firstOrNull { it.semitones == semitones }
            val shape = RoundedCornerShape(bottomStart = 9.dp, bottomEnd = 9.dp)
            val name = key?.label?.text
            Box(
                modifier.clip(shape).background(key?.degree?.color ?: if (black) KEY_BLACK else Color.White)
                    .border(if (cue == semitones) 4.dp else 1.5.dp, if (cue == semitones) KEY_CUE else if (black) KEY_BLACK else KEY_EDGE, shape)
                    .clickable(role = Role.Button) { onTap(semitones) }
                    .clearAndSetSemantics { contentDescription = if (name != null) tr("Ascolta: $name", "Listen: $name") else tr("Un altro tasto", "Another key") }
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.BottomCenter,
            ) { if (name != null) Text(name, style = display(if (black) 13.sp else 16.sp, Palette.onTile), maxLines = 1, softWrap = false) }
        }
        whites.forEachIndexed { i, semitones -> PianoKey(semitones, false, Modifier.offset(x = width * i).width(width - 2.dp).height(180.dp)) }
        // I tasti neri stanno sopra, a cavallo tra due bianchi.
        whites.dropLast(1).forEachIndexed { i, semitones ->
            if (whites[i + 1] - semitones == 2) PianoKey(semitones + 1, true, Modifier.offset(x = width * (i + 0.65f) - 1.dp).width(width * 0.7f).height(108.dp))
        }
    }
}

/** Solo le corde e i tasti che servono alla pagina; se un esempio sposta la mano, i tasti sono i suoi. */
@Composable
private fun TheoryBoard(dots: Dots, all: List<Dots>, cue: Int?, model: AppViewModel) {
    val shown = all.flatMap { it.positions }
    val frets = all.filter { it.home == dots.home }.flatMap { it.positions }.map { it.fret }
    Board(
        Fretboard(dots.home, dots.mode), cue, model.leftHanded, { it in dots.positions }, model::playTheoryString,
        strings = (shown.minOf { it.string }..shown.maxOf { it.string }).toList(), frets = (frets.min()..maxOf(frets.max(), frets.min() + 3)).toList(),
    ) { if (it in dots.positions) Mark.NUMBER else Mark.NOTHING }
}

/** Le 12 battute del blues, con i colori degli accordi. */
@Composable
private fun TwelveBars(cue: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TWELVE_BARS.withIndex().chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (i, chord) ->
                    val shape = RoundedCornerShape(16.dp)
                    val name = tr("Battuta ${i + 1}, accordo ${chord.roman}", "Bar ${i + 1}, ${chord.roman} chord")
                    Box(
                        Modifier.weight(1f).height(60.dp).clip(shape).background(chord.root.color).border(4.dp, if (cue == i + 1) Palette.ink else Color.Transparent, shape)
                            .clearAndSetSemantics { contentDescription = name },
                        contentAlignment = Alignment.Center,
                    ) { Text(chord.roman, style = display(22.sp, Palette.onTile), maxLines = 1) }
                }
            }
        }
    }
}

/** I tasti hanno i loro colori anche nel tema scuro. */
private val KEY_BLACK = Color(0xFF17233F)
private val KEY_EDGE = Color(0xFFC3CEE4)
private val KEY_CUE = Color(0xFF2F4FDB)

@Composable
private fun ExampleChoices(reading: Reading, playing: Playing?, model: AppViewModel) {
    val examples = reading.page.examples
    if (examples.size == 1) return Listen(examples.single().label.text, playing, model)
    val drawn = examples.any { it.drawn }
    val short = !drawn && examples.maxOf { it.label.text.length } <= (if (examples.size == 2) 16 else 11) && LocalDensity.current.fontScale <= 1.2f
    if (short) {
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            examples.forEachIndexed { i, example -> Choice(example, reading, i, null, Modifier.weight(1f), model, compact = true) }
        }
    } else {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            examples.forEachIndexed { i, example -> Choice(example, reading, i, playing?.cue.takeIf { i == reading.chosen && playing?.clip == Clip.QUESTION }, Modifier.fillMaxWidth(), model) }
        }
    }
}

@Composable
private fun Choice(example: TheoryExample, reading: Reading, i: Int, cue: Int?, modifier: Modifier, model: AppViewModel, compact: Boolean = false) {
    val shape = RoundedCornerShape(20.dp)
    val chosen = i == reading.chosen
    Column(
        modifier.heightIn(min = 56.dp).clip(shape).background(Palette.card).border(3.dp, if (chosen) Palette.yellowDark else Palette.line, shape)
            .selectable(chosen, role = Role.RadioButton) { model.chooseExample(i) }.padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Row(if (compact) Modifier.fillMaxWidth() else Modifier, horizontalArrangement = Arrangement.spacedBy(10.dp, if (compact) Alignment.CenterHorizontally else Alignment.Start), verticalAlignment = Alignment.CenterVertically) {
            if (!compact) Icon(Icons.sound, null, Modifier.size(22.dp), tint = Palette.link)
            Text(example.label.text, style = display(if (compact) 16.sp else 17.sp), textAlign = if (compact) TextAlign.Center else TextAlign.Start)
        }
        example.line?.let { line -> LineDrawing(line, reading.page.examples.mapNotNull { it.line }, cue, Modifier.fillMaxWidth().height(if (reading.page.examples.size > 2) 58.dp else 88.dp)) }
        example.rhythm?.let { RhythmDrawing(it, cue, Modifier.fillMaxWidth()) }
        example.cells?.let { CellRow(it.cells, cue, Modifier.fillMaxWidth(), it.bar) }
        if (example.chords.isNotEmpty()) ChordChips(example.chords, cue, Modifier.fillMaxWidth(), 52.dp, 22.sp)
        if (example.sus.size == 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            SusNotes(example.sus.single(), cue, Modifier.weight(1f), 48.dp, 20.sp)
            ChordDiagram(SusChords.open(example.sus.single()), model.leftHanded, marked = example.sus.single().center.color)
        }
        if (example.sus.size > 1) SusMoves(example.sus, cue, Modifier.fillMaxWidth())
        example.guitar?.let { GuitarShapesRow(it.key, it.chords, cue, model.leftHanded) }
    }
}

/** Le note come punti, tutte sulla stessa scala delle altre melodie della pagina. La riga tratteggiata è la nota di casa. */
@Composable
private fun LineDrawing(line: Line, all: List<Line>, cue: Int?, modifier: Modifier) {
    val low = all.minOf { it.notes.min() }
    val high = all.maxOf { it.notes.max() }
    Box(
        modifier.drawBehind {
            val margin = 12.dp.toPx()
            fun y(note: Int) = size.height - margin - (size.height - 2 * margin) * (note - low) / (high - low).coerceAtLeast(1)
            fun x(i: Int) = if (line.notes.size == 1 || line.together) size.width / 2 else margin + (size.width - 2 * margin) * i / line.notes.lastIndex
            line.home?.let { home ->
                drawLine(
                    Palette.yellowDark, Offset(0f, y(home)), Offset(size.width, y(home)), 2.dp.toPx(), StrokeCap.Round,
                    PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx())),
                )
            }
            val points = line.notes.mapIndexed { i, note -> Offset(x(i), y(note)) }
            points.zipWithNext { a, b -> drawLine(Palette.lineStrong, a, b, 3.dp.toPx(), StrokeCap.Round) }
            points.forEachIndexed { i, point ->
                val rest = line.home != null && i == points.lastIndex
                val radius = if (rest) 9.dp.toPx() else 6.dp.toPx()
                val home = rest && line.notes[i] == line.home
                drawCircle(if (home) Palette.yellow else if (rest) Palette.card else Palette.link, radius, point)
                if (rest) drawCircle(if (home) Palette.yellowDark else Palette.link, radius, point, style = Stroke(3.dp.toPx()))
                if (i == cue || line.together && cue != null) drawCircle(Palette.ink, radius + 2.dp.toPx(), point, style = Stroke(3.dp.toPx()))
            }
        },
    )
}
