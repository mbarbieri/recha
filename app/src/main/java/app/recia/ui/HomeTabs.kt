package app.recia.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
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
import app.recia.R
import app.recia.exercise.Exercise
import app.recia.lesson.AppViewModel
import app.recia.lesson.DayState
import app.recia.lesson.HomeScreen
import app.recia.lesson.Skill
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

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
        Exercise.BASS_LINE -> Icons.tiles
        Exercise.PROGRESSION -> Icons.tiles
        Exercise.MODE -> Icons.moon
        Exercise.MINOR_DEGREES -> Icons.stairs
        Exercise.CHORD_TYPES -> Icons.chord
        Exercise.INVERSIONS -> Icons.bassThird
        Exercise.COLOR_CHORDS -> Icons.numbers
        Exercise.COMPLETE -> Icons.gap
        Exercise.OUTSIDE -> Icons.outside
        Exercise.CHROMATIC -> Icons.sharp
        Exercise.KEY_CHANGE -> Icons.home
        Exercise.NEW_KEY -> Icons.move
        Exercise.CHANGED_BAR -> Icons.notEqual
        Exercise.TRANSCRIBE -> Icons.write
    }

@Composable
fun PathTab(screen: HomeScreen, model: AppViewModel) {
    var chosen by rememberSaveable { mutableStateOf<Exercise?>(null) }
    Exercise.stages.forEachIndexed { i, name ->
        StageHeader(i + 1, name, screen.streak.takeIf { i == 0 && it > 0 })
        if (screen.testStage == i + 1) {
            InfoCard(Icons.target, "Sai già queste cose?", "Fai il test: 12 domande per saltare il livello ${i + 1}.", model::startTest)
        }
        StagePath(screen.skills.filter { it.exercise.stage == i + 1 }, screen) { chosen = it }
    }
    Text(
        "La lezione di oggi sceglie da sola che cosa fare. Se vuoi, tocca un esercizio per provarlo da solo.",
        style = body(15.sp, Palette.muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
    )
    chosen?.let { exercise ->
        LevelDialog(screen.skills.first { it.exercise == exercise }, { chosen = null }) { level ->
            chosen = null
            model.startPractice(exercise, level)
        }
    }
}

@Composable
private fun StageHeader(number: Int, name: String, streak: Int?) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.ink).padding(16.dp, 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Palette.yellow),
            contentAlignment = Alignment.Center,
        ) { Icon(listOf(Icons.sound, Icons.home, Icons.stairs, Icons.scale, Icons.interval, Icons.chord, Icons.moon, Icons.notes)[number - 1], null, Modifier.size(30.dp), tint = Palette.ink) }
        Column(Modifier.weight(1f)) {
            Text("Livello $number di 8", style = body(14.sp, Color(0xFFC9D3EA)))
            Text(name, style = display(24.sp, Color.White), modifier = Modifier.semantics { heading() })
        }
        if (streak != null) {
            Icon(Icons.flame, null, Modifier.size(24.dp), tint = Palette.yellow)
            Text(days(streak), style = body(16.sp, Palette.yellow, FontWeight.Bold))
        }
    }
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
                if (focus) LaunchedEffect(Unit) { requester.bringIntoView() }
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
        else -> Color.White to Palette.lineStrong
    }
    Box(
        Modifier.size(NODE).clip(CircleShape).raised(color, edge, NODE / 2, 5.dp)
            .border(2.dp, if (color == Color.White) Palette.lineStrong else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (skill.acquired) Icons.check else skill.exercise.icon, null, Modifier.size(28.dp),
            tint = when {
                skill.acquired -> Palette.ink
                focus -> Color.White
                skill.introduced -> Palette.blue
                else -> Palette.muted
            },
        )
    }
}

@Composable
private fun NodeLabel(skill: Skill, screen: HomeScreen, focus: Boolean, align: TextAlign, modifier: Modifier) {
    val exercise = skill.exercise
    val status = when {
        skill.acquired -> if (exercise.optional || skill.due!! > screen.today) "Acquisita" else "Da ripassare"
        focus -> if (skill.introduced) "Oggi: ${exercise.levels[skill.level - 1].lowercase()}" else "Oggi, per la prima volta"
        exercise.optional -> "Facoltativo"
        skill.introduced -> "Gradino ${skill.level} di ${exercise.levels.size}"
        else -> "Dopo"
    }
    Column(modifier) {
        Text(exercise.title, style = body(16.sp, weight = FontWeight.Bold), textAlign = align, modifier = Modifier.fillMaxWidth(), maxLines = 2)
        Text(
            status, style = body(14.sp, if (focus) Palette.blue else Palette.muted, if (focus) FontWeight.SemiBold else FontWeight.Normal),
            textAlign = align, modifier = Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LevelDialog(skill: Skill, onDismiss: () -> Unit, onStart: (Int) -> Unit) {
    val exercise = skill.exercise
    val context = LocalContext.current
    var level by rememberSaveable { mutableStateOf(1) }
    var refused by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onStart(level) else refused = true
    }
    fun start(chosen: Int) {
        level = chosen
        val allowed = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (exercise != Exercise.SING || allowed) onStart(chosen) else permission.launch(Manifest.permission.RECORD_AUDIO)
    }
    val text = when {
        refused -> "Senza il microfono l’app non può sentirti. Puoi consentirlo dalle impostazioni di Android, oppure lasciar perdere: questo esercizio è facoltativo."
        exercise == Exercise.SING -> "Cinque domande. Serve il microfono: la voce resta sul telefono e non viene registrata. Da quale gradino parti?"
        exercise == Exercise.TAP -> "Cinque domande. Da quale gradino parti?"
        else -> "Dieci domande. Da quale gradino parti?"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.background,
        title = { Text(exercise.title, style = display(24.sp)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text, style = body(16.sp, Palette.muted))
                exercise.levels.forEachIndexed { i, name ->
                    SecondaryButton(
                        "${i + 1}. $name", { start(i + 1) }, Modifier.fillMaxWidth(),
                        edge = if (skill.level == i + 1) Palette.blue else Palette.line,
                    )
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Annulla", style = display(16.sp, Palette.blue)) } },
    )
}

@Composable
private fun PageTitle(text: String) = Text(text, style = display(30.sp), modifier = Modifier.semantics { heading() })

@Composable
private fun Card(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Color.White).border(2.dp, Palette.line, shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
fun ChallengeButton(screen: HomeScreen, model: AppViewModel) {
    val done = screen.challengeToday
    when {
        done != null -> PrimaryButton("Fatta, a domani", {}, enabled = false)
        screen.skills.none { it.introduced && !it.exercise.optional } -> PrimaryButton("Prima fai una lezione", {}, enabled = false)
        else -> PrimaryButton("Inizia la sfida", model::startChallenge)
    }
}

@Composable
fun ChallengeTab(screen: HomeScreen) {
    PageTitle("Sfida del giorno")
    Text("Cinque domande miste su ciò che hai già incontrato. Ti confronti solo con te stesso.", style = body(17.sp, Palette.muted))
    Card {
        Text("Risposte giuste, ultimi 7 giorni", style = body(16.sp, weight = FontWeight.Bold))
        Row(Modifier.fillMaxWidth()) {
            screen.challenges.forEachIndexed { i, (day, right) ->
                ChallengeColumn(day, right, i == 6, screen.week[i].second, Modifier.weight(1f))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.fennec), null, Modifier.size(120.dp))
        Text(
            when {
                screen.challengeToday != null -> "Oggi ${screen.challengeToday} su 5. La prossima sfida arriva domani."
                screen.practisedToday -> "Oggi ti sei già esercitato: la serie è a posto. La sfida è in più."
                else -> "Per tenere la serie basta la sfida oppure la lezione. Non servono tutte e due."
            },
            style = body(16.sp, Palette.muted),
        )
    }
}

@Composable
private fun ChallengeColumn(day: LocalDate, right: Int?, isToday: Boolean, state: DayState, modifier: Modifier) {
    val name = if (isToday) "oggi" else day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ITALIAN)
    val missing = when {
        isToday -> null
        state == DayState.PRACTISED -> "lezione"
        state == DayState.REST -> "riposo"
        else -> null
    }
    val description = "$name: " + (right?.let { "$it su 5" } ?: missing ?: "nessuna sfida")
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
            name, style = body(13.sp, if (isToday) Palette.blue else Palette.muted, if (isToday) FontWeight.Bold else FontWeight.Normal),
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
                if (filled) Palette.yellowDark else if (dashed) Palette.blue else Palette.lineStrong, radius,
                style = Stroke(line, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null),
            )
        },
    )
}

@Composable
fun ProgressTab(screen: HomeScreen) {
    var credits by rememberSaveable { mutableStateOf(false) }
    PageTitle("Progressi")
    Card {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.flame, null, Modifier.size(24.dp), tint = Palette.yellowDark)
            Text(
                when (screen.streak) {
                    0 -> "La serie parte oggi"
                    1 -> "1 giorno di esercizio"
                    else -> "${screen.streak} giorni di fila"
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
                screen.canRepair -> "Ieri hai riposato. Se ti eserciti oggi la serie resta intatta."
                rest != null -> "${rest.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ITALIAN).replaceFirstChar { it.uppercase() }} hai riposato e la serie è rimasta intatta."
                else -> "Un giorno di riposo a settimana non interrompe la serie."
            },
            style = body(15.sp, Palette.muted),
        )
    }
    Card {
        Text("Le tue abilità", style = display(21.sp))
        val known = screen.skills.filter { it.introduced }
        if (known.isEmpty()) {
            Text("Qui vedrai come vanno gli esercizi, dopo la prima lezione.", style = body(15.sp, Palette.muted))
        } else {
            known.forEach { SkillRow(it, screen.today) }
            Text(
                "All’ultimo gradino, con 17 risposte giuste su 20 in almeno due giorni, un’abilità è acquisita. Poi torna solo nei ripassi.",
                style = body(14.sp, Palette.muted),
            )
        }
    }
    TextButton({ credits = true }, Modifier.fillMaxWidth()) {
        Text("Crediti", style = body(14.sp, Palette.muted, FontWeight.SemiBold))
    }
    if (credits) Credits { credits = false }
}

@Composable
private fun WeekDay(day: LocalDate, state: DayState, isToday: Boolean, modifier: Modifier) {
    val name = day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ITALIAN)
    val description = "$name: " + when (state) {
        DayState.PRACTISED -> "esercizio fatto"
        DayState.REST -> "riposo"
        DayState.EMPTY -> if (isToday) "da fare" else "niente"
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
                    DayState.REST -> drawCircle(Color(0xFFE3EAFD))
                    DayState.EMPTY -> drawCircle(
                        if (isToday) Palette.blue else Palette.line, size.minDimension / 2 - line / 2,
                        style = Stroke(line, pathEffect = if (isToday) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())) else null),
                    )
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                DayState.PRACTISED -> Icon(Icons.check, null, Modifier.size(20.dp), tint = Palette.ink)
                DayState.REST -> Icon(Icons.moon, null, Modifier.size(18.dp), tint = Palette.ink)
                DayState.EMPTY -> {}
            }
        }
        Text(name.take(1).uppercase(), style = body(13.sp, Palette.muted, FontWeight.SemiBold))
    }
}

@Composable
private fun SkillRow(skill: Skill, today: LocalDate) {
    val exercise = skill.exercise
    val atLast = skill.level >= exercise.required
    val status = when {
        exercise.optional -> "facoltativo"
        skill.due != null -> when (val left = ChronoUnit.DAYS.between(today, skill.due)) {
            in Long.MIN_VALUE..0L -> "ripasso oggi"
            1L -> "ripasso domani"
            else -> "ripasso tra $left giorni"
        }
        else -> "in corso"
    }
    val amount = if (skill.fromTest) "dal test" else if (atLast) "${skill.mastery} su 20" else "gradino ${skill.level} di ${exercise.required}"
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
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Palette.background,
        title = { Text("Crediti", style = display(24.sp)) },
        text = {
            Text(
                "Suoni di pianoforte: Salamander Grand Piano V3 di Alexander Holm, licenza CC BY 3.0 " +
                    "(creativecommons.org/licenses/by/3.0). Le registrazioni sono state accorciate, accordate e portate allo stesso volume.\n\n" +
                    "Caratteri: Fredoka e Figtree, SIL Open Font License 1.1.",
                style = body(16.sp),
            )
        },
        confirmButton = { TextButton(onClose) { Text("Chiudi", style = display(16.sp, Palette.blue)) } },
    )
}
