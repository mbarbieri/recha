package app.recha.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.recha.exercise.Exercise
import app.recha.lesson.AppViewModel
import app.recha.lesson.Daily
import app.recha.lesson.DayState
import app.recha.lesson.HomeScreen
import app.recha.lesson.Ladder
import app.recha.lesson.Skill
import app.recha.lesson.Theme
import app.recha.lesson.ThemeProgress
import app.recha.lesson.Topic
import app.recha.resources.Res
import app.recha.resources.fennec
import app.recha.text.label
import app.recha.text.midSentence
import app.recha.text.tr
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

private val Exercise.icon
    get() = when (this) {
        Exercise.SAME -> Icons.equal
        Exercise.DIRECTION -> Icons.up
        Exercise.SHAPE -> Icons.shape
        Exercise.MEMORY -> Icons.question
        Exercise.MELODY -> Icons.notes
        Exercise.ON_BEAT -> Icons.metronome
        Exercise.TAP -> Icons.tap
        Exercise.RESOLVED -> Icons.home
        Exercise.FIND_HOME -> Icons.search
        Exercise.HOME_OR_NOT -> Icons.note
        Exercise.NUMBER -> Icons.numbers
        Exercise.REBUILD -> Icons.tiles
        Exercise.SING -> Icons.microphone
        Exercise.STEP -> Icons.leap
        Exercise.DEGREES -> Icons.stairs
        Exercise.RHYTHM -> Icons.eighths
        Exercise.DEGREE_MELODY -> Icons.notes
        Exercise.COMPOSE -> Icons.tiles
        Exercise.TAP_RHYTHM -> Icons.tap
        Exercise.PULL -> Icons.upDown
        Exercise.SCALE_DEGREES -> Icons.scale
        Exercise.CHANGED -> Icons.notEqual
        Exercise.MISSING -> Icons.gap
        Exercise.SCALE_MELODY -> Icons.tiles
        Exercise.WIDER -> Icons.width
        Exercise.INTERVALS_UP -> Icons.up
        Exercise.INTERVALS_DOWN -> Icons.down
        Exercise.INTERVALS_IN_KEY -> Icons.stairs
        Exercise.FIND_INTERVAL -> Icons.search
        Exercise.INTERVALS_TOGETHER -> Icons.together
        Exercise.CHORD_QUALITY -> Icons.sun
        Exercise.TOP_VOICE -> Icons.topVoice
        Exercise.BASS_VOICE -> Icons.bassVoice
        Exercise.CHORDS -> Icons.chord
        Exercise.CHORD_NOTE -> Icons.overChord
        Exercise.BASS_LINE -> Icons.tiles
        Exercise.PROGRESSION -> Icons.tiles
        Exercise.MODE -> Icons.moon
        Exercise.MINOR_DEGREES -> Icons.stairs
        Exercise.MINOR_MELODY -> Icons.tiles
        Exercise.CHORD_TYPES -> Icons.chord
        Exercise.INVERSIONS -> Icons.bassThird
        Exercise.COLOR_CHORDS -> Icons.numbers
        Exercise.ENDING -> Icons.finalBar
        Exercise.MINOR_CHORDS -> Icons.moon
        Exercise.COMPLETE -> Icons.gap
        Exercise.OUTSIDE -> Icons.outside
        Exercise.CHROMATIC -> Icons.sharp
        Exercise.KEY_CHANGE -> Icons.home
        Exercise.NEW_KEY -> Icons.move
        Exercise.CHANGED_BAR -> Icons.notEqual
        Exercise.TRANSCRIBE -> Icons.write
        Exercise.BLUES_SEVENTH -> Icons.seventh
        Exercise.BLUES_CHORDS -> Icons.chord
        Exercise.TWELVE_BARS -> Icons.bars12
        Exercise.SUS -> Icons.sus
        Exercise.FIND_NOTE -> Icons.fretboard
        Exercise.BLUE_NOTE -> Icons.blue
        Exercise.PENTATONIC -> Icons.scale
        Exercise.BENDING -> Icons.bend
        Exercise.LICK -> Icons.guitar
        Exercise.BLUES_SCALES -> Icons.scale
        Exercise.MAJOR_NOTE -> Icons.fretboard
        Exercise.MAJOR_LICK -> Icons.guitar
        Exercise.MODE_COLOR -> Icons.notEqual
        Exercise.MODES -> Icons.moon
        Exercise.MODE_NOTE -> Icons.fretboard
        Exercise.MORE_COLORS -> Icons.sharp
        Exercise.ALL_MODES -> Icons.scale
        Exercise.MODE_PHRASE -> Icons.guitar
        Exercise.METER -> Icons.metronome
        Exercise.LENGTH -> Icons.width
        Exercise.RESTS -> Icons.tiles
        Exercise.SPLIT -> Icons.three
        Exercise.GROUPS -> Icons.eighths
        Exercise.TAP_GROUPS -> Icons.tap
        Exercise.OFFBEAT -> Icons.offClick
        Exercise.SYNCOPATIONS -> Icons.syncopation
        Exercise.BUILD_SYNCOPATION -> Icons.tiles
        Exercise.COMPOUND -> Icons.sixEight
        Exercise.BUILD_METERS -> Icons.tiles
        Exercise.TAP_METERS -> Icons.tap
        Exercise.LOOP -> Icons.loop
        Exercise.LOOP_START -> Icons.target
        Exercise.WRITE_LOOP -> Icons.write
        Exercise.THIRD_CHORD -> Icons.chord
        Exercise.FLAT_SEVEN_CHORD -> Icons.home
        Exercise.MISSING_CHORD -> Icons.gap
        Exercise.MINOR_OR_DOMINANT -> Icons.seventh
        Exercise.DOMINANT_PULL -> Icons.move
        Exercise.WRITE_DOMINANTS -> Icons.write
        Exercise.GUITAR_CHORD -> Icons.guitar
        Exercise.WRITE_GUITAR_LOOP -> Icons.write
        Exercise.POWER_CHORDS -> Icons.target
        Exercise.IN_TUNE -> Icons.gauge
        Exercise.SING_DEGREE -> Icons.microphone
        Exercise.CONTINUE -> Icons.notes
    }

@Composable
fun PathTab(screen: HomeScreen, model: AppViewModel, scroll: ScrollState) {
    var chosen by rememberSaveable { mutableStateOf<Exercise?>(null) }
    val streak = screen.streak.takeIf { it > 0 }
    LaunchedEffect(Unit) { model.onPlaced() }
    if (screen.daily != null) DailySection(screen.daily, streak, model, scroll)
    Exercise.stages.forEachIndexed { i, name ->
        Section(scroll, tr("Livello ${i + 1} di 8", "Level ${i + 1} of 8"), name, STAGE_ICONS[i], streak.takeIf { i == 0 && screen.daily == null }) {
            if (screen.testStage == i + 1) {
                InfoCard(Icons.target, tr("Sai già queste cose?", "Know this already?"), tr("Fai il test: 12 domande per saltare il livello ${i + 1}.", "Take the test: 12 questions to skip level ${i + 1}."), model::startTest)
            }
            TheoryCards(i + 1, model)
            StagePath(screen.skills.filter { it.exercise.stage == i + 1 }, screen) { chosen = it }
        }
    }
    RhythmSection(screen, model, scroll) { chosen = it }
    InnerEarSection(screen, model, scroll) { chosen = it }
    GuitarSection(screen, model, scroll) { chosen = it }
    LoopsSection(screen, model, scroll) { chosen = it }
    if (screen.daily == null) TrialSection(model, scroll)
    Text(
        tr("La ${if (screen.daily == null) "lezione" else "sessione"} di oggi sceglie da sola che cosa fare. Se vuoi, tocca un esercizio per provarlo da solo.", "Today’s ${if (screen.daily == null) "lesson" else "session"} picks what to do for you. If you like, tap an exercise to try it on its own."),
        style = body(15.sp, Palette.muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
    )
    chosen?.let { exercise ->
        LevelDialog(screen.skills.first { it.exercise == exercise }, { chosen = null }) { level ->
            chosen = null
            model.startPractice(exercise, level)
        }
    }
}

/** Una parte del Percorso. Il suo riquadro resta in alto mentre la si scorre, finché quello della parte dopo non lo spinge via. */
@Composable
private fun Section(scroll: ScrollState, label: String, name: String, icon: ImageVector, streak: Int?, content: @Composable ColumnScope.() -> Unit) {
    var top by remember { mutableIntStateOf(0) }
    var height by remember { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxWidth().onPlaced {
            top = it.positionInParent().y.roundToInt()
            height = it.size.height
        },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StageHeader(
            label, name, icon, streak,
            Modifier.zIndex(1f)
                .graphicsLayer {
                    // Con i caratteri molto grandi coprirebbe troppo schermo: allora scorre con il resto.
                    val fits = size.height <= scroll.viewportSize / 3f
                    translationY = if (fits) (scroll.value - top).toFloat().coerceIn(0f, (height - size.height).coerceAtLeast(0f)) else 0f
                }
                // Lo sfondo della pagina nasconde ciò che passa dietro gli angoli e nello spazio sopra.
                // Sale un po' più del necessario: con densità non intere l'arrotondamento lascerebbe scoperta una riga.
                .drawBehind { drawRect(Palette.background, Offset(0f, -2 * PATH_TOP.toPx()), Size(size.width, size.height + 2 * PATH_TOP.toPx())) }
                // Senza, un tocco sul riquadro aprirebbe l'esercizio che gli passa sotto.
                .pointerInput(Unit) {},
        )
        content()
    }
}

/** Lo spazio sopra il Percorso. */
val PATH_TOP = 4.dp

@Composable
private fun StageHeader(label: String, name: String, icon: ImageVector, streak: Int?, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.band).padding(16.dp, 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Palette.yellow),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(30.dp), tint = Palette.onTile) }
        Column(Modifier.weight(1f)) {
            Text(label, style = body(14.sp, Color(0xFFC9D3EA)))
            Text(name, style = display(24.sp, Color.White), modifier = Modifier.semantics { heading() })
        }
        if (streak != null) {
            Icon(Icons.flame, null, Modifier.size(24.dp), tint = Palette.yellow)
            Text(days(streak), style = body(16.sp, Palette.yellow, FontWeight.Bold))
        }
    }
}

private val STAGE_ICONS = listOf(Icons.sound, Icons.home, Icons.stairs, Icons.scale, Icons.interval, Icons.chord, Icons.moon, Icons.notes)

private val Theme.icon
    get() = when (this) {
        Theme.INTERVALS -> Icons.interval
        Theme.DEGREES -> Icons.stairs
        Theme.MELODY -> Icons.notes
        Theme.CHORDS -> Icons.chord
        Theme.BASS -> Icons.bassVoice
        Theme.MODE -> Icons.moon
        Theme.KEY -> Icons.home
        Theme.RHYTHM -> Icons.eighths
    }

/** In cima al Percorso, quando è finito. */
@Composable
private fun DailySection(daily: Daily, streak: Int?, model: AppViewModel, scroll: ScrollState) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val (theme, chosen) = daily.week
    Section(scroll, tr("Ogni giorno", "Every day"), tr("Sessione quotidiana", "Daily session"), Icons.sun, streak) {
        InfoCard(
            theme.icon, tr("Tema della settimana: ${theme.label.midSentence()}", "Theme of the week: ${theme.label.midSentence()}"),
            (if (chosen) tr("L’hai scelto tu.", "You chose it.") else tr("Suggerito dai tuoi punti deboli.", "Suggested by your weak spots.")) + tr(" Tocca per cambiarlo.", " Tap to change it."),
        ) { choosing = true }
    }
    if (choosing) {
        ChoiceDialog(
            tr("Tema della settimana", "Theme of the week"), tr("Quattro domande al giorno, fino a domenica.", "Four questions a day, until Sunday."),
            Theme.entries.map { it.label }, selected = theme.ordinal, { choosing = false },
        ) {
            choosing = false
            model.chooseTheme(Theme.entries[it])
        }
    }
}

private val RHYTHM_STAGES get() = listOf(14 to tr("Note lunghe e pause", "Long notes and rests"), 15 to tr("Dentro il battito", "Inside the beat"), 16 to tr("Le sincopi", "Syncopation"), 17 to tr("3/4 e 6/8", "3/4 and 6/8"))

/** Il percorso facoltativo di ritmo, con le stesse regole di quello per chitarra. */
@Composable
private fun RhythmSection(screen: HomeScreen, model: AppViewModel, scroll: ScrollState, onChoose: (Exercise) -> Unit) {
    Section(scroll, tr("Percorso ritmo, facoltativo", "Rhythm path, optional"), tr("Durate, gruppi e sincopi", "Lengths, groups, syncopation"), Icons.eighths, null) {
        ExtraPath(screen, model, screen.rhythm.on, screen.rhythm.available, 3, RHYTHM_STAGES, onChoose)
    }
}

private val INNER_EAR_STAGES get() = listOf(22 to tr("Intonazione e voce", "Tuning and voice"), 23 to tr("Melodie immaginate", "Imagined melodies"))

/** Il percorso facoltativo dell'orecchio interiore, con le stesse regole. */
@Composable
private fun InnerEarSection(screen: HomeScreen, model: AppViewModel, scroll: ScrollState, onChoose: (Exercise) -> Unit) {
    Section(scroll, tr("Orecchio interiore, facoltativo", "Inner ear, optional"), tr("Sentire nella testa", "Hearing in your head"), Icons.ear, null) {
        ExtraPath(screen, model, screen.innerEar.on, screen.innerEar.available, 3, INNER_EAR_STAGES, onChoose)
    }
}

private val GUITAR_STAGES get() = listOf(9 to tr("Accordi e giro blues", "Chords and the 12 bars"), 10 to tr("Blues, le note", "Blues, the notes"), 11 to tr("Blues, la scala maggiore", "Blues, the major scale"), 12 to tr("Modi, dorico e misolidio", "Modes, Dorian and Mixolydian"), 13 to tr("Modi, frigio, lidio e locrio", "Modes, Phrygian, Lydian and Locrian"))

/** Il percorso facoltativo per chi suona la chitarra. Gli esercizi si provano sempre; nelle lezioni entrano solo se lo si accende nelle Impostazioni. */
@Composable
private fun GuitarSection(screen: HomeScreen, model: AppViewModel, scroll: ScrollState, onChoose: (Exercise) -> Unit) {
    val guitar = screen.guitar
    Section(scroll, tr("Percorso chitarra, facoltativo", "Guitar path, optional"), tr("Blues e modi", "Blues and modes"), Icons.guitar, null) {
        ExtraPath(screen, model, guitar.on, guitar.available, 6, GUITAR_STAGES, onChoose)
    }
}

private val LOOP_STAGES get() = listOf(18 to tr("I giri più comuni", "The most common loops"), 19 to tr("Gli accordi iii e ♭VII", "The iii and ♭VII chords"), 20 to tr("Le dominanti secondarie", "Secondary dominants"), 21 to tr("Alla chitarra", "On the guitar"))

/** Il percorso facoltativo dei giri di accordi delle canzoni, con le stesse regole. */
@Composable
private fun LoopsSection(screen: HomeScreen, model: AppViewModel, scroll: ScrollState, onChoose: (Exercise) -> Unit) {
    Section(scroll, tr("Giri di accordi, facoltativo", "Chord loops, optional"), tr("I giri delle canzoni", "The loops behind songs"), Icons.loop, null) {
        ExtraPath(screen, model, screen.loops.on, screen.loops.available, 7, LOOP_STAGES, onChoose)
    }
}

/** Le tappe di un percorso facoltativo, che si può accendere quando il livello [after] è completo. */
@Composable
private fun ExtraPath(screen: HomeScreen, model: AppViewModel, on: Boolean, available: Boolean, after: Int, stages: List<Pair<Int, String>>, onChoose: (Exercise) -> Unit) {
    if (!on) {
        Text(
            if (available) tr("Per averlo anche nelle lezioni, accendilo nelle Impostazioni.", "To have it in your lessons too, turn it on in Settings.")
            else tr("Quando il livello $after è completo puoi aggiungerlo alle lezioni, dalle Impostazioni. Intanto prova gli esercizi.", "When level $after is complete you can add it to your lessons from Settings. Meanwhile, try the exercises."),
            style = body(15.sp, Palette.muted),
        )
    }
    stages.forEachIndexed { i, (stage, name) ->
        Text(tr("Tappa ${i + 1}: ${name.replaceFirstChar { it.lowercase() }}", "Part ${i + 1}: ${name.replaceFirstChar { it.lowercase() }}"), style = display(20.sp), modifier = Modifier.semantics { heading() })
        if (on && stage == 21 && !screen.guitar.on) {
            Text(tr("Entra nelle lezioni se accendi anche il percorso chitarra.", "It joins your lessons if you turn on the guitar path too."), style = body(15.sp, Palette.muted))
        }
        if (on && stage == 23 && screen.skills.any { it.exercise.stage == stage && it.ahead }) {
            Text(tr("Usa tutta la scala: entra nelle lezioni dopo il livello 4.", "It uses the whole scale: it joins your lessons after level 4."), style = body(15.sp, Palette.muted))
        }
        TheoryCards(stage, model)
        StagePath(screen.skills.filter { it.exercise.stage == stage }, screen, onChoose)
    }
}

/** Le lezioni di teoria di un livello o di una tappa. */
@Composable
private fun TheoryCards(stage: Int, model: AppViewModel) {
    val topics = Topic.entries.filter { it.stage == stage }
    if (topics.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { topics.forEach { TheoryCard(it, model) } }
}

/** In fondo al Percorso, finché non è finito: la sessione si può provare senza conseguenze. */
@Composable
private fun TrialSection(model: AppViewModel, scroll: ScrollState) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    Section(scroll, tr("Dopo il livello 8", "After level 8"), tr("Sessione quotidiana", "Daily session"), Icons.sun, null) {
        InfoCard(Icons.sun, tr("Prova la sessione", "Try the session"), tr("È quella che arriva a percorso finito. I tuoi progressi non cambiano.", "It’s the one you get when you finish the path. Your progress won’t change.")) { choosing = true }
    }
    if (choosing) {
        ChoiceDialog(
            tr("Prova la sessione", "Try the session"), tr("Dodici domande da tutti i livelli. La difficoltà poi si regola da sola: da dove parti?", "Twelve questions from all levels. The difficulty then adjusts by itself: where do you want to start?"),
            Ladder.STEPS.mapIndexed { i, name -> "${i + 1}. $name" }, selected = 0, { choosing = false },
        ) {
            choosing = false
            model.startTrial(it + 1)
        }
    }
}

/** Un elenco in cui un tocco basta per scegliere. */
@Composable
private fun ChoiceDialog(title: String, text: String, choices: List<String>, selected: Int, onDismiss: () -> Unit, onChoose: (Int) -> Unit) {
    ModalDialog(
        onDismiss = onDismiss,
        title = { Text(title, style = display(24.sp)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text, style = body(16.sp, Palette.muted))
                choices.forEachIndexed { i, name ->
                    SecondaryButton(name, { onChoose(i) }, Modifier.fillMaxWidth(), edge = if (selected == i) Palette.link else Palette.line)
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(tr("Annulla", "Cancel"), style = display(16.sp, Palette.link)) } },
    )
}

/** Posizione orizzontale delle tappe, come nei mock-up. */
private val ZIGZAG = listOf(0.3f, 0.66f, 0.46f)
private val NODE = 60.dp

@Composable
private fun StagePath(skills: List<Skill>, screen: HomeScreen, onChoose: (Exercise) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth
        // Con i caratteri grandi servono righe più alte.
        val rowHeight = 86.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.8f)
        Column(
            Modifier.drawBehind {
                // Le righe hanno tutte la stessa altezza, anche con caratteri grandi.
                val row = size.height / skills.size
                fun center(i: Int) = Offset(size.width * ZIGZAG[i % 3], row * (i + 0.5f))
                for (i in 0 until skills.lastIndex) {
                    val done = skills[i].acquired
                    if (done) {
                        drawLine(Palette.yellow, center(i), center(i + 1), 8.dp.toPx(), StrokeCap.Round)
                    } else {
                        // Puntini disegnati uno a uno: prima di Android 9 una linea tratteggiata appare continua.
                        val way = center(i + 1) - center(i)
                        val dots = (way.getDistance() / 18.dp.toPx()).toInt()
                        for (n in 0..dots) drawCircle(Palette.lineStrong, 4.dp.toPx(), center(i) + way * (n.toFloat() / dots))
                    }
                }
            },
        ) {
            skills.forEachIndexed { i, skill ->
                val focus = skill.exercise == screen.focus
                val requester = remember { BringIntoViewRequester() }
                if (skill.exercise == screen.place) {
                    val row = with(LocalDensity.current) { rowHeight.toPx() }
                    // Con un po' di spazio attorno: sopra c'è il riquadro fermo del livello, sotto si vede anche l'esercizio dopo.
                    LaunchedEffect(Unit) { requester.bringIntoView(Rect(0f, -1.5f * row, 1f, 2 * row)) }
                }
                val x = width * ZIGZAG[i % 3]
                val labelRight = i % 3 != 1
                Row(
                    Modifier.fillMaxWidth().height(rowHeight).bringIntoViewRequester(requester)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button) { onChoose(skill.exercise) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (labelRight) {
                        Spacer(Modifier.width(x - NODE / 2))
                        Node(skill, focus)
                        NodeLabel(skill, screen, focus, TextAlign.Start, Modifier.weight(1f).padding(start = 12.dp))
                    } else {
                        NodeLabel(skill, screen, focus, TextAlign.End, Modifier.width(x - NODE / 2).padding(end = 12.dp))
                        Node(skill, focus)
                    }
                }
            }
        }
    }
}

@Composable
private fun Node(skill: Skill, focus: Boolean) {
    val (color, edge) = when {
        skill.acquired -> Palette.yellow to Palette.yellowDark
        focus -> Palette.blue to Palette.blueDark
        else -> Palette.card to Palette.lineStrong
    }
    Box(
        Modifier.size(NODE).clip(CircleShape).raised(color, edge, NODE / 2, 5.dp)
            .border(2.dp, if (color == Palette.card) Palette.lineStrong else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (skill.acquired) Icons.check else skill.exercise.icon, null, Modifier.size(28.dp),
            tint = when {
                skill.acquired -> Palette.onTile
                focus -> Color.White
                skill.introduced -> Palette.link
                else -> Palette.muted
            },
        )
    }
}

@Composable
private fun NodeLabel(skill: Skill, screen: HomeScreen, focus: Boolean, align: TextAlign, modifier: Modifier) {
    val exercise = skill.exercise
    // Imparata e ancora da cominciare si capiscono dall'icona: lì lo stato lo sentono solo i lettori di schermo.
    val later = !skill.acquired && !focus && !exercise.optional && !skill.introduced
    val learned = skill.acquired && (exercise.optional || skill.due!! > screen.today)
    val status = when {
        skill.acquired -> if (learned) tr("Imparata", "Acquired") else tr("Da ripassare", "Due for review")
        focus -> if (skill.introduced) tr("Oggi: ${exercise.levels[skill.level - 1].midSentence()}", "Today: ${exercise.levels[skill.level - 1].midSentence()}") else tr("Oggi, per la prima volta", "Today, for the first time")
        exercise.optional -> tr("Facoltativo", "Optional")
        skill.introduced -> tr("Difficoltà ${skill.level} di ${exercise.levels.size}", "Stage ${skill.level} of ${exercise.levels.size}")
        else -> tr("Dopo", "Later")
    }
    Column(modifier) {
        val iconOnly = learned || later
        Text(
            exercise.title, style = body(16.sp, weight = FontWeight.Bold), textAlign = align, maxLines = 2,
            modifier = Modifier.fillMaxWidth().then(if (iconOnly) Modifier.semantics { contentDescription = "${exercise.title}, $status" } else Modifier),
        )
        if (!iconOnly) Text(
            status, style = body(14.sp, if (focus) Palette.link else Palette.muted, if (focus) FontWeight.SemiBold else FontWeight.Normal),
            textAlign = align, modifier = Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LevelDialog(skill: Skill, onDismiss: () -> Unit, onStart: (Int) -> Unit) {
    val exercise = skill.exercise
    var level by rememberSaveable { mutableStateOf(1) }
    var refused by rememberSaveable { mutableStateOf(false) }
    val requestMicrophone = rememberMicrophoneRequest { granted ->
        if (granted) onStart(level) else refused = true
    }
    fun start(chosen: Int) {
        level = chosen
        if (exercise.singing) requestMicrophone() else onStart(chosen)
    }
    val text = when {
        refused && !exercise.optional -> tr("Senza il microfono l’app non può sentirti. Puoi consentirlo dalle impostazioni del telefono, oppure spegnere «Cantare» in quelle di Recha: questo esercizio non entrerà più nelle lezioni.", "Without the microphone the app can’t hear you. You can allow it in your phone’s settings, or turn off “Singing” in Recha’s: this exercise won’t come up in your lessons any more.")
        refused -> tr("Senza il microfono l’app non può sentirti. Puoi consentirlo dalle impostazioni del telefono, oppure lasciar perdere: questo esercizio è facoltativo.", "Without the microphone the app can’t hear you. You can allow it in your phone’s settings, or just leave it: this exercise is optional.")
        exercise.singing -> tr("Cinque domande. Serve il microfono: la voce resta sul telefono e non viene registrata. Da quale difficoltà parti?", "Five questions. This needs the microphone: your voice stays on the phone and isn’t recorded. Which stage do you want to start from?")
        exercise == Exercise.TAP -> tr("Cinque domande. Da quale difficoltà parti?", "Five questions. Which stage do you want to start from?")
        else -> tr("Dieci domande. Da quale difficoltà parti?", "Ten questions. Which stage do you want to start from?")
    }
    ModalDialog(
        onDismiss = onDismiss,
        title = { Text(exercise.title, style = display(24.sp)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text, style = body(16.sp, Palette.muted))
                if (skill.ahead) {
                    Text(
                        tr("È oltre il tuo livello. Provalo quando vuoi: lezioni e punti non cambiano.", "This is beyond your level. Try it whenever you like: your lessons and points won’t change."),
                        style = body(16.sp, Palette.muted),
                    )
                }
                exercise.levels.forEachIndexed { i, name ->
                    SecondaryButton(
                        "${i + 1}. $name", { start(i + 1) }, Modifier.fillMaxWidth(),
                        edge = if (skill.level == i + 1) Palette.link else Palette.line,
                    )
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(tr("Annulla", "Cancel"), style = display(16.sp, Palette.link)) } },
    )
}

@Composable
fun PageTitle(text: String) = Text(text, style = display(30.sp), modifier = Modifier.semantics { heading() })

@Composable
internal fun Card(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Palette.card).border(2.dp, Palette.line, shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
fun ChallengeButton(screen: HomeScreen, model: AppViewModel) {
    val done = screen.challengeToday
    when {
        done != null -> PrimaryButton(tr("Fatta, a domani", "Done, see you tomorrow"), {}, enabled = false)
        screen.skills.none { it.introduced && !it.exercise.optional } -> PrimaryButton(tr("Prima fai una lezione", "Do a lesson first"), {}, enabled = false)
        else -> PrimaryButton(tr("Inizia la sfida", "Start the challenge"), model::startChallenge)
    }
}

@Composable
fun ChallengeTab(screen: HomeScreen) {
    PageTitle(tr("Sfida del giorno", "Daily challenge"))
    Text(
        tr(
            "Una prova breve, per i giorni con poco tempo: cinque domande su ciò che hai già incontrato, una volta al giorno. ",
            "A short test for days when you’re pressed for time: five questions on what you’ve already met, once a day. ",
        ) + if (screen.daily == null) {
            tr("Per imparare cose nuove c’è la lezione di oggi, nel Percorso.", "To learn new things there’s today’s lesson, on the Path tab.")
        } else {
            tr("Per un esercizio più completo c’è la sessione di oggi, nel Percorso.", "For fuller practice there’s today’s session, on the Path tab.")
        },
        style = body(17.sp, Palette.muted),
    )
    Card {
        Text(tr("Risposte giuste, ultimi 7 giorni", "Correct answers, last 7 days"), style = body(16.sp, weight = FontWeight.Bold))
        Row(Modifier.fillMaxWidth()) {
            screen.challenges.forEachIndexed { i, (day, right) ->
                ChallengeColumn(day, right, i == 6, screen.week[i].second, Modifier.weight(1f))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(Res.drawable.fennec), null, Modifier.size(120.dp))
        Text(
            when {
                screen.challengeToday != null -> tr("Oggi ${screen.challengeToday} su 5. La prossima sfida arriva domani.", "Today ${screen.challengeToday} out of 5. The next challenge comes tomorrow.")
                screen.practisedToday -> tr("Oggi ti sei già esercitato: la serie è a posto. La sfida è in più.", "You’ve already practiced today: your streak is safe. The challenge is a bonus.")
                else -> tr("Per tenere la serie basta la sfida oppure la lezione. Non servono tutte e due.", "The challenge or the lesson is enough to keep your streak. You don’t need both.")
            },
            style = body(16.sp, Palette.muted),
        )
    }
}

@Composable
private fun ChallengeColumn(day: LocalDate, right: Int?, isToday: Boolean, state: DayState, modifier: Modifier) {
    val name = if (isToday) tr("oggi", "today") else day.dayOfWeek.label.take(3)
    val missing = when {
        isToday -> null
        state == DayState.PRACTISED -> tr("lezione", "lesson")
        state == DayState.REST -> tr("riposo", "rest")
        else -> null
    }
    val description = "$name: " + (right?.let { tr("$it su 5", "$it out of 5") } ?: missing ?: tr("nessuna sfida", "no challenge"))
    Column(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.height(144.dp), contentAlignment = Alignment.BottomCenter) {
            if (right == null && !isToday) {
                Text(missing ?: "–", style = body(13.sp, Palette.muted), modifier = if (missing != null) Modifier.vertical() else Modifier, maxLines = 1)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 5 downTo 1) Dot(right != null && i <= right, dashed = right == null)
                }
            }
        }
        Text(
            name, style = body(13.sp, if (isToday) Palette.link else Palette.muted, if (isToday) FontWeight.Bold else FontWeight.Normal),
            maxLines = 1, softWrap = false,
        )
    }
}

/** Testo che si legge dal basso verso l'alto. */
private fun Modifier.vertical() = layout { measurable, constraints ->
    val text = measurable.measure(Constraints(maxWidth = constraints.maxHeight))
    layout(text.height, text.width) {
        text.placeWithLayer((text.height - text.width) / 2, (text.width - text.height) / 2) { rotationZ = -90f }
    }
}

@Composable
private fun Dot(filled: Boolean, dashed: Boolean) {
    Box(
        Modifier.size(24.dp).drawBehind {
            val line = 2.dp.toPx()
            val radius = size.minDimension / 2 - line / 2
            if (filled) drawCircle(Palette.yellow, radius)
            drawCircle(
                if (filled) Palette.yellowDark else if (dashed) Palette.link else Palette.lineStrong, radius,
                style = Stroke(line, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null),
            )
        },
    )
}

@Composable
fun ProgressTab(screen: HomeScreen, model: AppViewModel) {
    var credits by rememberSaveable { mutableStateOf(false) }
    PageTitle(tr("Progressi", "Progress"))
    RatingCard(screen.rating, model::openRating)
    RatingChartCard(screen)
    Card {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.flame, null, Modifier.size(24.dp), tint = Palette.yellowDark)
            Text(
                when (screen.streak) {
                    0 -> tr("La serie parte oggi", "Your streak starts today")
                    1 -> tr("1 giorno di esercizio", "1 day of practice")
                    else -> tr("${screen.streak} giorni di fila", "${screen.streak} days in a row")
                },
                style = display(21.sp),
            )
        }
        Row(Modifier.fillMaxWidth()) {
            screen.week.forEachIndexed { i, (day, state) -> WeekDay(day, state, i == 6, Modifier.weight(1f)) }
        }
        val rest = screen.week.lastOrNull { it.second == DayState.REST }?.first
        Text(
            when {
                screen.canRepair -> tr("Ieri hai riposato. Se ti eserciti oggi la serie resta intatta.", "You rested yesterday. If you practice today your streak stays intact.")
                rest != null -> tr("${rest.dayOfWeek.label.replaceFirstChar { it.uppercase() }} hai riposato e la serie è rimasta intatta.", "You rested on ${rest.dayOfWeek.label} and your streak stayed intact.")
                else -> tr("Un giorno di riposo a settimana non interrompe la serie.", "One rest day a week doesn’t break your streak.")
            },
            style = body(15.sp, Palette.muted),
        )
        if (screen.stats.days > 0) PracticeNumbers(screen.stats)
    }
    DegreesCard(screen.stats)
    screen.daily?.let { daily ->
        Card {
            Text(tr("I temi della sessione", "Session themes"), style = display(21.sp))
            daily.themes.forEach { (theme, progress) -> ThemeRow(theme, progress) }
            Text(
                tr("Tre risposte giuste di fila rendono un tema più difficile, un errore più facile. Il confronto è solo con te stesso.", "Three correct answers in a row make a theme harder, a mistake makes it easier. You only compete with yourself."),
                style = body(14.sp, Palette.muted),
            )
        }
    }
    Card {
        Text(tr("Le tue abilità", "Your skills"), style = display(21.sp))
        val known = screen.skills.filter { it.introduced && screen.isOn(it.exercise.track) }
        if (known.isEmpty()) {
            Text(tr("Qui vedrai come vanno gli esercizi, dopo la prima lezione.", "After your first lesson you’ll see here how the exercises are going."), style = body(15.sp, Palette.muted))
        } else {
            known.forEach { SkillRow(it, screen.today) }
            Text(
                tr("Alla difficoltà massima, con 17 risposte giuste su 20 in almeno due giorni, un’abilità è imparata. Poi torna solo nei ripassi.", "At the last stage, with 17 correct answers out of 20 over at least two days, a skill is acquired. After that it only comes back in reviews."),
                style = body(14.sp, Palette.muted),
            )
        }
    }
    TextButton({ credits = true }, Modifier.fillMaxWidth()) {
        Text(tr("Crediti", "Credits"), style = body(14.sp, Palette.muted, FontWeight.SemiBold))
    }
    if (credits) Credits { credits = false }
}

@Composable
internal fun WeekDay(day: LocalDate, state: DayState, isToday: Boolean, modifier: Modifier) {
    val name = day.dayOfWeek.label
    val description = "$name: " + when (state) {
        DayState.PRACTISED -> tr("esercizio fatto", "practiced")
        DayState.REST -> tr("riposo", "rest")
        DayState.EMPTY -> if (isToday) tr("da fare", "to do") else tr("niente", "nothing")
    }
    Column(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(36.dp).drawBehind {
                val line = 2.dp.toPx()
                when (state) {
                    DayState.PRACTISED -> drawCircle(Palette.yellow)
                    DayState.REST -> drawCircle(Palette.selected)
                    DayState.EMPTY -> drawCircle(
                        if (isToday) Palette.link else Palette.line, size.minDimension / 2 - line / 2,
                        style = Stroke(line, pathEffect = if (isToday) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())) else null),
                    )
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                DayState.PRACTISED -> Icon(Icons.check, null, Modifier.size(20.dp), tint = Palette.onTile)
                DayState.REST -> Icon(Icons.moon, null, Modifier.size(18.dp), tint = Palette.ink)
                DayState.EMPTY -> {}
            }
        }
        Text(name.take(1).uppercase(), style = body(13.sp, Palette.muted, FontWeight.SemiBold))
    }
}

@Composable
private fun ThemeRow(theme: Theme, progress: ThemeProgress) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(theme.label, style = body(16.sp, weight = FontWeight.Bold), modifier = Modifier.weight(1f))
            Text(tr("difficoltà ${progress.step} di ${Ladder.STEPS.size}", "stage ${progress.step} of ${Ladder.STEPS.size}"), style = body(14.sp, weight = FontWeight.SemiBold))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (step in 1..Ladder.STEPS.size) {
                Box(
                    Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp))
                        .background(if (step <= progress.step) Palette.yellow else Palette.line),
                )
            }
        }
        val before = progress.before?.let { if (it == progress.step) tr(" · come quattro settimane fa", " · same as four weeks ago") else tr(" · quattro settimane fa: $it", " · four weeks ago: $it") }
        Text(Ladder.STEPS[progress.step - 1] + before.orEmpty(), style = body(14.sp, Palette.muted))
    }
}

@Composable
private fun SkillRow(skill: Skill, today: LocalDate) {
    val exercise = skill.exercise
    val atLast = skill.level >= exercise.required
    val status = when {
        exercise.optional -> tr("facoltativo", "optional")
        skill.due != null -> when (val left = today.daysUntil(skill.due)) {
            in Int.MIN_VALUE..0 -> tr("ripasso oggi", "review today")
            1 -> tr("ripasso domani", "review tomorrow")
            else -> tr("ripasso tra $left giorni", "review in $left days")
        }
        else -> tr("in corso", "in progress")
    }
    val amount = if (skill.fromTest) tr("dal test", "from the test") else if (atLast) tr("${skill.mastery} su 20", "${skill.mastery} out of 20") else tr("difficoltà ${skill.level} di ${exercise.levels.size}", "stage ${skill.level} of ${exercise.levels.size}")
    val fraction = if (skill.fromTest) 1f else if (atLast) skill.mastery / 20f else (skill.level - 1f) / exercise.required
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(exercise.title, style = body(16.sp, weight = FontWeight.Bold), modifier = Modifier.weight(1f))
            Text(status, style = body(14.sp, Palette.muted))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(Palette.line)) {
                Box(
                    Modifier.fillMaxWidth(fraction.coerceIn(0.03f, 1f)).fillMaxHeight().clip(RoundedCornerShape(6.dp))
                        .background(if (skill.acquired) Palette.yellow else Palette.blue),
                )
            }
            Text(amount, style = body(14.sp, weight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun Credits(onClose: () -> Unit) {
    ModalDialog(
        onDismiss = onClose,
        title = { Text(tr("Crediti", "Credits"), style = display(24.sp)) },
        text = {
            Text(
                tr("Suoni di pianoforte: Salamander Grand Piano V3 di Alexander Holm, licenza CC BY 3.0 ", "Piano sounds: Salamander Grand Piano V3 by Alexander Holm, CC BY 3.0 license ") +
                    tr("(creativecommons.org/licenses/by/3.0). Le registrazioni sono state accorciate, accordate e portate allo stesso volume.\n\n", "(creativecommons.org/licenses/by/3.0). The recordings were shortened, tuned and brought to the same volume.\n\n") +
                    tr("Chitarra classica, vibrafono e clarinetto: FluidR3 di Frank Wen, licenza MIT.\n\n", "Classical guitar, vibraphone and clarinet: FluidR3 by Frank Wen, MIT license.\n\n") +
                    tr("Chitarra elettrica: Electric Guitar FSBS di FreePats, pubblico dominio (CC0).\n\n", "Electric guitar: Electric Guitar FSBS by FreePats, public domain (CC0).\n\n") +
                    tr("Caratteri: Fredoka, Figtree e, per il segno di pausa, Noto Music, SIL Open Font License 1.1.", "Fonts: Fredoka, Figtree and, for the rest sign, Noto Music, SIL Open Font License 1.1."),
                style = body(16.sp),
            )
        },
        confirmButton = { TextButton(onClose) { Text(tr("Chiudi", "Close"), style = display(16.sp, Palette.link)) } },
    )
}
