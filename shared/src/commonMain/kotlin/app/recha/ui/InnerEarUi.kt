package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.ContinueQuestion
import app.recha.exercise.InTuneQuestion
import app.recha.exercise.Option
import app.recha.exercise.SingDegreeQuestion
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.music.Degree
import app.recha.music.DegreeNames
import app.recha.text.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Una spiegazione che cambia mentre si ascolta. Occupa sempre lo spazio di [longest], così ciò che sta sotto non si sposta. */
@Composable
private fun SteadyText(longest: String, text: String) = Box(Modifier.padding(top = 14.dp)) {
    Text(longest, style = body(16.sp, Color.Transparent), modifier = Modifier.clearAndSetSemantics {})
    Text(text, style = body(16.sp, Palette.muted))
}

/** Una riga del disegno della voce, a [semitones] dalla nota di casa. */
internal class VoiceLine(val semitones: Double, val label: String?, val color: Color, val target: Boolean, val above: Boolean = true)

/** La voce mentre si canta, con le altezze tra [from] e [to] semitoni dalla nota di casa. */
@Composable
internal fun VoiceDrawing(asking: Asking, model: AppViewModel, from: Double, to: Double, description: String, lines: List<VoiceLine>) {
    val voice = model.voice
    val height = 200.dp
    fun fraction(semitones: Double) = ((to - semitones) / (to - from)).toFloat()
    Box(
        Modifier.padding(top = 14.dp).fillMaxWidth().height(height).clip(RoundedCornerShape(22.dp)).background(Palette.card)
            .border(3.dp, if (voice.listening && asking.feedback == null) Palette.link else Palette.line, RoundedCornerShape(22.dp))
            .semantics { contentDescription = description }
            .drawBehind {
                fun y(semitones: Double) = fraction(semitones) * size.height
                // La fascia chiara è la tolleranza di mezzo semitono.
                lines.filter { it.target }.forEach { drawRect(it.color.copy(alpha = 0.3f), Offset(0f, y(it.semitones + 0.5)), Size(size.width, y(it.semitones - 0.5) - y(it.semitones + 0.5))) }
                lines.forEach { drawLine(it.color, Offset(0f, y(it.semitones)), Offset(size.width, y(it.semitones)), 3.dp.toPx()) }
                val step = size.width / AppViewModel.VOICE_TRACE
                voice.heights.forEachIndexed { i, semitones ->
                    if (semitones != null) drawCircle(Palette.link, 3.5.dp.toPx(), Offset(i * step, y(semitones)))
                }
            },
    ) {
        lines.forEach { line ->
            if (line.label != null) Text(
                line.label, style = display(17.sp),
                modifier = Modifier.offset(12.dp, height * fraction(line.semitones) + if (line.above) (-26).dp else 4.dp).clearAndSetSemantics {},
            )
        }
    }
}

/** Sotto il disegno: come accendere il microfono, se non si può usare, e come passare oltre. */
@Composable
internal fun SingingChoices(asking: Asking, model: AppViewModel) {
    if (asking.feedback != null) return
    val ask = rememberMicrophoneRequest { model.listen() }
    if (model.voice.denied) {
        Text(
            tr("Non riesco a usare il microfono. Se l’hai negato, puoi consentirlo dalle impostazioni del browser.", "I can’t use the microphone. If you denied it, you can allow it in your browser’s settings."),
            style = body(15.sp, Palette.bad, FontWeight.SemiBold), modifier = Modifier.padding(top = 10.dp),
        )
        SecondaryButton(tr("Accendi il microfono", "Turn on the microphone"), ask, Modifier.fillMaxWidth().padding(top = 10.dp), Icons.microphone)
    }
    TextButton(model::skip, Modifier.fillMaxWidth()) {
        Text(if (model.mixed) tr("Ora non posso cantare", "I can’t sing right now") else tr("Salta", "Skip"), style = body(16.sp, Palette.link, FontWeight.SemiBold))
    }
}

@Composable
internal fun SingDegreeContent(asking: Asking, question: SingDegreeQuestion, playing: Playing?, model: AppViewModel) {
    val names = DegreeNames.current
    val answered = asking.feedback != null
    Title(tr("Canta ${names.withArticle(question.answer)}", "Sing ${names.withArticle(question.answer)}"))
    Listen(tr("Ascolta la tonalità", "Hear the key"), playing, model)
    val idle = tr("Gli accordi ti dicono dov’è l’1. Immagina la nota, poi cantala nell’ottava che preferisci.", "The chords tell you where the 1 is. Imagine the note, then sing it in whichever octave you like.")
    SteadyText(
        idle,
        when {
            answered -> tr("La riga gialla è l’1, i punti sono la tua voce.", "The yellow line is the 1, the dots are your voice.")
            model.voice.listening -> tr("Ora tocca a te: canta la nota e tienila.", "Now it’s your turn: sing the note and hold it.")
            else -> idle
        },
    )
    val target = SingDegreeQuestion.fold(question.answer.semitones.toDouble())
    // Le due scritte non si toccano nemmeno quando il 7 sta appena sotto l'1.
    VoiceDrawing(
        asking, model, SingDegreeQuestion.LOWEST - 0.5, SingDegreeQuestion.LOWEST + 12.5, tr("Altezza della voce rispetto alla nota di casa", "Height of your voice compared to home"),
        listOfNotNull(
            VoiceLine(target, names.short(question.answer), question.answer.color, target = true, above = target > 0).takeIf { question.shown || answered },
            VoiceLine(0.0, names.short(Degree.ONE), Palette.yellow, target = false, above = target < 0),
        ),
    )
    SingingChoices(asking, model)
}

/** Un accordatore che si muove solo dopo la risposta. */
@Composable
internal fun Tuner(question: InTuneQuestion, answered: Boolean, playing: Playing?) {
    // Riascoltando le due note la lancetta segue quella che suona.
    val cents = if (playing?.clip == Clip.RIGHT && question.answer != Option.TUNED) 0 else question.cents
    val number = (if (cents > 0) "+" else if (cents < 0) "−" else "") + abs(cents)
    val description = if (answered) tr("Accordatore: $number centesimi", "Tuner: $number cents") else tr("L’accordatore si muove dopo la risposta", "The tuner moves after your answer")
    Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(132.dp).clearAndSetSemantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().fillMaxHeight().drawBehind {
                val pivot = Offset(size.width / 2, size.height - 14.dp.toPx())
                val radius = minOf(size.height - 28.dp.toPx(), size.width / 2 - 14.dp.toPx())
                fun at(degrees: Float, distance: Float) = ((degrees - 90) * PI / 180).let { pivot + Offset((distance * cos(it)).toFloat(), (distance * sin(it)).toFloat()) }
                fun arc(from: Float, to: Float, color: Color) = drawArc(
                    color, from - 90, to - from, false, pivot - Offset(radius, radius), Size(radius * 2, radius * 2), style = Stroke(16.dp.toPx(), cap = StrokeCap.Round),
                )
                arc(-62f, 62f, Palette.line)
                arc(-5f, 5f, Palette.mint)
                for (mark in listOf(-55f, -27.5f, 27.5f, 55f)) drawLine(Palette.lineStrong, at(mark, radius - 14.dp.toPx()), at(mark, radius - 21.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                if (answered) drawLine(Palette.ink, pivot, at(cents * 1.1f, radius - 4.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
                drawCircle(Palette.ink, 10.dp.toPx(), pivot)
            },
        )
        if (answered) Text(number, style = display(24.sp), modifier = Modifier.align(Alignment.BottomCenter).offset(if (cents < 0) 48.dp else (-48).dp, (-2).dp))
        else Text("?", style = display(40.sp, Palette.muted), modifier = Modifier.offset(y = 10.dp))
    }
}

/** La melodia a colonne, alte quanto le note: quelle da immaginare sono tratteggiate. Si accendono a tempo, anche nel silenzio. */
@Composable
internal fun ImaginedMelody(question: ContinueQuestion, answered: Boolean, playing: Playing?) {
    val cue = playing?.cue
    var reached by remember(question) { mutableIntStateOf(-1) }
    LaunchedEffect(playing) { if (playing != null) reached = cue ?: -1 }
    val idle = tr("Senti tre note. Poi la melodia tace: immagina le note tratteggiate, finché arriva l’ultima.", "You’ll hear three notes. Then the melody goes silent: imagine the dashed notes until the last one plays.")
    if (!answered) SteadyText(
        idle,
        when {
            reached == question.steps.lastIndex -> tr("Ecco la fine. È quella giusta?", "Here’s the ending. Is it the right one?")
            reached in question.imagined -> tr("Ora continua tu, nella testa…", "Now carry on yourself, in your head…")
            else -> idle
        },
    )
    // Dopo un errore l'ultima colonna è quella che si sta riascoltando.
    val heard = answered && playing?.clip == Clip.MINE
    val steps = if (heard) question.steps.dropLast(1) + question.end else question.steps
    val named = question.numbered || answered
    val description = if (named) tr("La melodia: ", "The melody: ") + steps.joinToString(", ") { DegreeNames.current.short(Degree.at(it)) } else tr("Il disegno della melodia, senza numeri", "The melody drawn without numbers")
    Row(
        Modifier.padding(top = 14.dp).fillMaxWidth().height(if (answered) 130.dp else 170.dp).clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom,
    ) {
        steps.forEachIndexed { i, step ->
            val degree = Degree.at(step)
            val silent = i in question.imagined
            val shape = RoundedCornerShape(12.dp)
            val color = if (named) degree.color else Palette.lineStrong
            Box(
                Modifier.weight(1f).fillMaxHeight(0.3f + 0.7f * step / 7)
                    .then(
                        if (silent) Modifier.drawBehind {
                            val width = 3.dp.toPx()
                            drawRoundRect(
                                color, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), CornerRadius(12.dp.toPx()),
                                style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
                            )
                        } else Modifier.clip(shape).background(color),
                    )
                    .border(4.dp, if (cue == i) Palette.ink else Color.Transparent, shape)
                    .padding(top = 6.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                if (named) Text(DegreeNames.current.short(degree), style = display(21.sp, if (silent) Palette.ink else Palette.onTile), maxLines = 1)
                else if (i == steps.lastIndex) Text("?", style = display(21.sp), maxLines = 1)
            }
        }
    }
}
