package app.recia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.recia.audio.Clip
import app.recia.audio.Playing
import app.recia.exercise.Feedback
import app.recia.exercise.NumberQuestion
import app.recia.exercise.RebuildQuestion
import app.recia.exercise.Shape
import app.recia.exercise.ShapeQuestion
import app.recia.lesson.AppViewModel
import app.recia.lesson.Asking
import app.recia.lesson.Guided
import app.recia.lesson.LessonScreen
import app.recia.music.Degree
import app.recia.music.DegreeNames

private val names get() = DegreeNames.current

@Composable
fun Lesson(screen: LessonScreen, model: AppViewModel) {
    val playing by model.player.playing.collectAsStateWithLifecycle()
    var leaving by rememberSaveable { mutableStateOf(false) }
    BackHandler { leaving = true }
    val content = screen.content
    ScreenLayout(
        bottom = {
            val feedback = (content as? Asking)?.feedback
            if (feedback != null) {
                FeedbackPanel(feedback, playing, model)
            } else {
                Column(Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp)) {
                    if (content is Guided) PrimaryButton("Continua", model::next)
                }
            }
        },
    ) {
        // Ogni domanda riparte dall'inizio dello scorrimento.
        key(screen.number, content is Guided) {
            val scroll = rememberScrollState()
            // Sugli schermi piccoli il commento copre il disegno: lo si riporta in vista.
            LaunchedEffect((content as? Asking)?.feedback) {
                if (content is Asking && content.feedback != null) {
                    withFrameNanos {}
                    scroll.animateScrollTo(scroll.maxValue)
                }
            }
            Column(Modifier.statusBarsPadding().verticalScroll(scroll).padding(horizontal = 24.dp, vertical = 8.dp)) {
                TopBar(screen) { leaving = true }
                Text(
                    screen.phase, style = body(14.sp, Palette.blue, FontWeight.Bold),
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
                when (content) {
                    is Guided -> GuidedContent(content, playing, model)
                    is Asking -> when (val question = content.question) {
                        is ShapeQuestion -> ShapeContent(content, question, playing, model)
                        is NumberQuestion -> NumberContent(content, question, playing, model)
                        is RebuildQuestion -> RebuildContent(content, question, playing, model)
                    }
                }
                if (content is Asking && content.aidAvailable && !content.aidVisible && content.feedback == null) {
                    TextButton(model::showAid, Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Mostrami un aiuto", style = body(16.sp, Palette.blue, FontWeight.SemiBold))
                    }
                }
            }
        }
    }
    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            containerColor = Palette.background,
            title = { Text("Vuoi uscire?", style = display(24.sp)) },
            text = { Text("Le risposte date restano valide, ma la prossima volta riparti dalla prima domanda.", style = body()) },
            confirmButton = { TextButton(model::goHome) { Text("Esci", style = display(16.sp, Palette.blue)) } },
            dismissButton = { TextButton({ leaving = false }) { Text("Resta", style = display(16.sp, Palette.blue)) } },
        )
    }
}

@Composable
private fun TopBar(screen: LessonScreen, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClose) { Icon(Icons.close, "Esci", tint = Palette.muted) }
        Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Palette.line)) {
            Box(
                Modifier.fillMaxWidth(screen.number.toFloat() / screen.total).fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp)).background(Palette.yellow),
            )
        }
        Text("${screen.number} di ${screen.total}", style = body(14.sp, Palette.muted, FontWeight.SemiBold))
    }
}

@Composable
private fun Title(text: String, size: Int = 26) =
    Text(text, style = display(size.sp), modifier = Modifier.padding(bottom = 14.dp).semantics { heading() })

@Composable
private fun Listen(text: String, playing: Playing?, model: AppViewModel) {
    ListenButton(text, playing?.clip == Clip.QUESTION) { model.listen() }
    // Si ricontrolla ogni volta che parte o finisce un suono.
    val muted = remember(playing?.clip) { model.player.isMuted() }
    if (muted) {
        Text(
            "Il volume è a zero: alzalo per sentire le note.",
            style = body(15.sp, Palette.bad, FontWeight.SemiBold), modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun GuidedContent(guided: Guided, playing: Playing?, model: AppViewModel) {
    val list = guided.degrees.map(names::short)
    Title("Ascolta ${list.dropLast(1).joinToString(", ")} e ${list.last()}", 30)
    val explanation = if (Degree.THREE in guided.degrees) {
        "L’1 è casa, la nota di riposo. Il 3 sta a metà strada tra casa e il 5."
    } else {
        "L’1 è casa, la nota di riposo. Il 5 sta quattro passi più in alto."
    }
    Text("$explanation Tocca i gradini colorati: qui non devi rispondere.", style = body(17.sp, Palette.muted))
    Stairs(guided.degrees, playing?.cue, 270.dp, Modifier.padding(vertical = 24.dp), model::playDegree)
    Listen("Riascolta", playing, model)
    SecondaryButton("Sentili in un’altra tonalità", model::changeKey, Modifier.fillMaxWidth().padding(top = 12.dp))
}

/** Bordo di un'opzione: scelta, giusta o sbagliata. */
private fun optionBorder(option: Any, asking: Asking, idle: Color): Color = when {
    asking.feedback != null && option == asking.question.answer -> Palette.good
    asking.feedback != null && option == asking.selection -> Palette.bad
    asking.feedback == null && option == asking.selection -> Palette.ink
    else -> idle
}

private fun Shape.heights() = when (this) {
    Shape.UP -> listOf(0f, 0.5f, 1f)
    Shape.DOWN -> listOf(1f, 0.5f, 0f)
    Shape.UP_DOWN -> listOf(0f, 1f, 0.35f)
    Shape.DOWN_UP -> listOf(1f, 0f, 0.65f)
}

@Composable
private fun ShapeContent(asking: Asking, question: ShapeQuestion, playing: Playing?, model: AppViewModel) {
    Title("Che forma ha la melodia?")
    Listen("Ascolta le tre note", playing, model)
    val showLine = asking.aidVisible && asking.feedback == null
    if (showLine) {
        val low = question.notes.min()
        val span = question.notes.max() - low
        val cue = playing?.takeIf { it.clip == Clip.QUESTION }?.cue
        MelodyLine(
            question.notes.map { (it - low).toFloat() / span }, cue,
            Modifier.padding(top = 12.dp).fillMaxWidth().height(84.dp).clip(RoundedCornerShape(18.dp)).background(Palette.line)
                .padding(horizontal = 40.dp).semantics { contentDescription = "Il disegno segue le note che senti" },
            drawnUpTo = cue ?: -1,
        )
    }
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Shape.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { shape ->
                    // Nel confronto si accende il disegno della melodia che sta suonando.
                    val lit = when {
                        asking.feedback == null -> null
                        playing?.clip == Clip.MINE && shape == asking.selection -> playing.cue
                        playing?.clip != Clip.MINE && shape == question.answer -> playing?.cue
                        else -> null
                    }
                    val corner = RoundedCornerShape(22.dp)
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(corner)
                            .background(if (shape == asking.selection) Color(0xFFE3EAFD) else Color.White)
                            .border(3.dp, optionBorder(shape, asking, Palette.line), corner)
                            .selectable(shape == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) {
                                model.select(shape)
                            }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MelodyLine(shape.heights(), lit, Modifier.width(130.dp).height(if (showLine || asking.feedback != null) 72.dp else 92.dp))
                        Text(shape.label, style = body(16.sp, weight = FontWeight.SemiBold), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberContent(asking: Asking, question: NumberQuestion, playing: Playing?, model: AppViewModel) {
    Title("Che numero è l’ultima nota?")
    Listen("Tonalità e nota", playing, model)
    val answered = asking.feedback != null
    if (asking.aidVisible || answered) {
        Stairs(
            question.choices, playing?.cue, 190.dp, Modifier.padding(top = 18.dp),
            onTap = model::playDegree,
        )
    }
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        question.choices.forEach { degree ->
            val corner = RoundedCornerShape(22.dp)
            Row(
                Modifier
                    .weight(1f)
                    .height(84.dp)
                    .clip(corner)
                    .background(degree.color)
                    .border(4.dp, optionBorder(degree, asking, degree.color), corner)
                    .selectable(degree == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(degree) },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) { DegreeLabel(degree, 34) }
        }
    }
}

@Composable
private fun RebuildContent(asking: Asking, question: RebuildQuestion, playing: Playing?, model: AppViewModel) {
    val placed = (asking.selection as? List<*>).orEmpty().filterIsInstance<Degree>()
    Title("Rimetti in ordine le note")
    Listen("Tonalità e melodia", playing, model)
    val shown = if (asking.feedback != null && playing?.clip == Clip.RIGHT) question.answer else placed
    Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        question.answer.indices.forEach { i ->
            val degree = shown.getOrNull(i)
            val lit = playing != null && playing.clip != Clip.SINGLE && playing.cue == i && degree != null && asking.feedback != null
            val corner = RoundedCornerShape(22.dp)
            val border = when {
                lit -> Palette.ink
                asking.feedback != null && shown === placed -> if (degree == question.answer[i]) Palette.good else Palette.bad
                else -> degree?.color ?: Palette.lineStrong
            }
            Row(
                Modifier
                    .weight(1f)
                    .height(88.dp)
                    .clip(corner)
                    .background(degree?.color ?: Color.White)
                    .border(if (lit) 5.dp else 3.dp, border, corner)
                    .clickable(enabled = asking.feedback == null && placed.isNotEmpty(), role = Role.Button, onClick = model::removeTile)
                    .semantics { contentDescription = "Casella ${i + 1}: ${degree?.let(names::short) ?: "vuota"}" },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) { if (degree != null) Text(names.short(degree), style = display(38.sp)) }
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        question.choices.forEach { degree ->
            Row(
                Modifier
                    .size(92.dp, 84.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .raised(degree.color, degree.darkColor, 22.dp, 5.dp)
                    .clickable(role = Role.Button) { model.addTile(degree) },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) { DegreeLabel(degree, 34) }
        }
    }
    if (asking.feedback == null) {
        Text(
            "Ogni tessera suona quando la tocchi. Tocca una casella per togliere l’ultima nota.",
            style = body(15.sp, Palette.muted), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

@Composable
private fun FeedbackPanel(feedback: Feedback, playing: Playing?, model: AppViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp, 28.dp))
            .background(if (feedback.correct) Palette.goodBackground else Palette.badBackground)
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(feedback.title, style = display(22.sp, if (feedback.correct) Palette.good else Palette.bad))
            Text(feedback.text, style = body(), modifier = Modifier.padding(top = 4.dp))
        }
        if (!feedback.correct) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                fun edge(clip: Clip) = if (playing?.clip == clip) Palette.ink else Palette.badLine
                SecondaryButton("La tua", { model.listenMine() }, Modifier.weight(1f), Icons.sound, edge(Clip.MINE))
                SecondaryButton("Quella giusta", { model.listenRight() }, Modifier.weight(1f), Icons.sound, edge(Clip.RIGHT))
            }
            PrimaryButton("Continua", model::next)
        }
    }
}
