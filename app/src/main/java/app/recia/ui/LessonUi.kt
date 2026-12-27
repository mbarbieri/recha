package app.recia.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.recia.audio.Clip
import app.recia.audio.Playing
import app.recia.exercise.BeatQuestion
import app.recia.exercise.BendingQuestion
import app.recia.exercise.BlueNoteQuestion
import app.recia.exercise.BluesChordQuestion
import app.recia.exercise.ChangedBarQuestion
import app.recia.exercise.ChangedQuestion
import app.recia.exercise.ChordQualityQuestion
import app.recia.exercise.ChordQuestion
import app.recia.exercise.ChordTypeQuestion
import app.recia.exercise.ChromaticQuestion
import app.recia.exercise.CompleteQuestion
import app.recia.exercise.ComposeQuestion
import app.recia.exercise.DirectionQuestion
import app.recia.exercise.Exercise
import app.recia.exercise.Feedback
import app.recia.exercise.FindHomeQuestion
import app.recia.exercise.FindIntervalQuestion
import app.recia.exercise.FindNoteQuestion
import app.recia.exercise.HomeOrNotQuestion
import app.recia.exercise.GuitarModeQuestion
import app.recia.exercise.IntervalQuestion
import app.recia.exercise.InversionQuestion
import app.recia.exercise.IsolatedIntervalQuestion
import app.recia.exercise.KeyChangeQuestion
import app.recia.exercise.KeyIntervalQuestion
import app.recia.exercise.LickQuestion
import app.recia.exercise.MelodyQuestion
import app.recia.exercise.MemoryQuestion
import app.recia.exercise.MissingQuestion
import app.recia.exercise.ModeQuestion
import app.recia.exercise.NewKeyQuestion
import app.recia.exercise.NumberQuestion
import app.recia.exercise.Option
import app.recia.exercise.OptionQuestion
import app.recia.exercise.OutsideQuestion
import app.recia.exercise.PentatonicQuestion
import app.recia.exercise.ProgressionQuestion
import app.recia.exercise.PullQuestion
import app.recia.exercise.RebuildQuestion
import app.recia.exercise.ResolvedQuestion
import app.recia.exercise.RhythmQuestion
import app.recia.exercise.SameQuestion
import app.recia.exercise.SeventhQuestion
import app.recia.exercise.Shape
import app.recia.exercise.ShapeQuestion
import app.recia.exercise.SingQuestion
import app.recia.exercise.StepQuestion
import app.recia.exercise.TapQuestion
import app.recia.exercise.TapRhythmQuestion
import app.recia.exercise.TileQuestion
import app.recia.exercise.TranscribeQuestion
import app.recia.exercise.TwelveBarQuestion
import app.recia.exercise.VoiceQuestion
import app.recia.exercise.WiderQuestion
import app.recia.lesson.AppViewModel
import app.recia.lesson.Asking
import app.recia.lesson.Examples
import app.recia.lesson.Guided
import app.recia.lesson.GuidedBoard
import app.recia.lesson.LessonScreen
import app.recia.music.Bar
import app.recia.music.Degree
import app.recia.music.DegreeNames
import app.recia.music.Figure
import app.recia.music.Harmony
import app.recia.music.Interval
import app.recia.music.Mode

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
                    if (content !is Asking) PrimaryButton("Continua", model::next)
                }
            }
        },
    ) {
        // Ogni domanda riparte dall'inizio dello scorrimento.
        key(screen.number, content !is Asking) {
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
                    is GuidedBoard -> GuidedBoardContent(content, playing, model)
                    is Examples -> ExamplesContent(content, playing, model)
                    is Asking -> when (val question = content.question) {
                        is OptionQuestion -> OptionContent(content, question, playing, model)
                        is TapQuestion -> TapContent(content, playing, model)
                        is FindHomeQuestion -> FindHomeContent(content, question, playing, model)
                        is SingQuestion -> SingContent(content, playing, model)
                        is ShapeQuestion -> ShapeContent(content, question, playing, model)
                        is NumberQuestion -> NumberContent(content, question, playing, model)
                        is RebuildQuestion -> RebuildContent(content, question, playing, model)
                        is RhythmQuestion -> RhythmContent(content, question, playing, model)
                        is ComposeQuestion -> ComposeContent(content, question, playing, model)
                        is TapRhythmQuestion -> TapRhythmContent(content, question, playing, model)
                        is ChangedQuestion -> ChangedContent(content, question, playing, model)
                        is MissingQuestion -> MissingContent(content, question, playing, model)
                        is IntervalQuestion -> IntervalContent(content, question, playing, model)
                        is FindIntervalQuestion -> FindIntervalContent(content, question, playing, model)
                        is ChordQuestion -> ChordContent(content, question, playing, model)
                        is ProgressionQuestion -> ProgressionContent(content, question, playing, model)
                        is ChordTypeQuestion -> ChordTypeContent(content, question, playing, model)
                        is CompleteQuestion -> CompleteContent(content, question, playing, model)
                        is ChromaticQuestion -> ChromaticContent(content, question, playing, model)
                        is NewKeyQuestion -> NewKeyContent(content, question, playing, model)
                        is ChangedBarQuestion -> ChangedBarContent(content, question, playing, model)
                        is TranscribeQuestion -> TranscribeContent(content, question, playing, model)
                        is BluesChordQuestion -> BluesChordContent(content, question, playing, model)
                        is TwelveBarQuestion -> TwelveBarContent(content, question, playing, model)
                        is FindNoteQuestion -> FindNoteContent(content, question, playing, model)
                        is GuitarModeQuestion -> GuitarModeContent(content, question, playing, model)
                        is LickQuestion -> LickContent(content, question, playing, model)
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
            text = { Text(screen.leavingNote, style = body()) },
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
internal fun Title(text: String, size: Int = 26) =
    Text(text, style = display(size.sp), modifier = Modifier.padding(bottom = 14.dp).semantics { heading() })

@Composable
internal fun Listen(text: String, playing: Playing?, model: AppViewModel) {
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
    Title(if (guided.degrees == Degree.entries) "Ascolta tutta la scala" + (if (guided.mode == Mode.MINOR) " minore" else "") else "Ascolta ${list.dropLast(1).joinToString(", ")} e ${list.last()}", 30)
    val one = names.withArticle(Degree.ONE).replaceFirstChar { it.uppercase() }
    fun name(degree: Degree) = names.withArticle(degree)
    val explanation = "$one è casa, la nota di riposo. " + when {
        guided.mode == Mode.MINOR && Degree.THREE !in guided.degrees -> "In minore anche ${name(Degree.SIX)} e ${name(Degree.SEVEN)} sono mezzo tono più bassi."
        guided.mode == Mode.MINOR && guided.degrees.size == 3 -> "In minore i numeri non cambiano, ma ${name(Degree.THREE)} è mezzo tono più basso: è lui a rendere scura la scala."
        guided.degrees == Degree.entries -> "La scala sale di un passo alla volta e dopo ${name(Degree.SEVEN)} ritrova casa, più in alto."
        Degree.SEVEN in guided.degrees -> "La novità è ${name(Degree.SEVEN)}: sta appena sotto la casa più alta e tende a salirci."
        Degree.SIX in guided.degrees -> "La novità è ${name(Degree.SIX)}: sta un passo sopra ${name(Degree.FIVE)} e tende a tornarci."
        guided.degrees == Degree.FIRST_FIVE -> "Tra un numero e il successivo c’è sempre un passo."
        Degree.FOUR in guided.degrees -> "La novità è ${name(Degree.FOUR)}: sta appena sopra ${name(Degree.THREE)} e tende a scendere lì."
        Degree.TWO in guided.degrees -> "La novità è ${name(Degree.TWO)}: sta un passo sopra casa e tende a tornarci."
        Degree.THREE in guided.degrees -> "${name(Degree.THREE).replaceFirstChar { it.uppercase() }} sta a metà strada tra casa e ${name(Degree.FIVE)}."
        else -> "${name(Degree.FIVE).replaceFirstChar { it.uppercase() }} sta quattro passi più in alto."
    }
    Text("$explanation Tocca i gradini colorati: qui non devi rispondere.", style = body(17.sp, Palette.muted))
    Stairs(guided.degrees, playing?.cue, 270.dp, Modifier.padding(vertical = 24.dp), model::playStep)
    Listen("Riascolta", playing, model)
    SecondaryButton("Sentili in un’altra tonalità", model::changeKey, Modifier.fillMaxWidth().padding(top = 12.dp))
}

private val Examples.explanation
    get() = when (exercise) {
        Exercise.SAME -> "Due note possono essere identiche, oppure una può essere più alta dell’altra."
        Exercise.DIRECTION -> "Se la seconda nota è più acuta il suono sale, se è più grave scende."
        Exercise.SHAPE -> "Tre note disegnano una forma: conta solo se il suono sale o scende."
        Exercise.MEMORY -> "Senti una breve melodia, poi una nota da sola. A volte era nella melodia, a volte no."
        Exercise.MELODY -> "Senti due brevi melodie. Sono identiche, oppure cambia una nota."
        Exercise.ON_BEAT -> "Un clic accompagna la musica. A tempo cade insieme alla pulsazione, fuori tempo arriva prima o dopo."
        Exercise.TAP -> "La pulsazione è il battito regolare che fa muovere il piede. Nel primo esempio la segna il clic."
        Exercise.RESOLVED -> "Casa è la nota su cui la melodia si riposa. Se si ferma altrove resta sospesa, come una frase a metà."
        Exercise.FIND_HOME -> "Ogni melodia ha una nota di riposo, la sua casa. Ascolta la melodia, poi la nota."
        Exercise.HOME_OR_NOT -> "Gli accordi fanno sentire dov’è casa. L’ultima nota può essere casa, oppure volerci arrivare."
        Exercise.SING -> "Prima ascolta dove si riposa una melodia. Poi sentirai melodie sospese e canterai tu la nota di casa."
        // Hanno il loro ascolto guidato, con i gradini della scala.
        Exercise.NUMBER, Exercise.REBUILD, Exercise.DEGREES, Exercise.DEGREE_MELODY,
        Exercise.SCALE_DEGREES, Exercise.MISSING, Exercise.SCALE_MELODY,
        -> ""
        Exercise.PULL -> "Alcune note non sono di riposo e tendono verso quella accanto. Dopo ogni nota senti dove si ferma."
        Exercise.CHANGED -> "Senti due volte la stessa melodia, ma la seconda volta una nota è diversa. Conta in che punto si trova."
        Exercise.WIDER -> "Un intervallo è la distanza tra due note. Più le note sono lontane, più l’intervallo è ampio."
        Exercise.INTERVALS_UP -> "Ogni intervallo ha un nome. Una canzone che contiene quel salto aiuta a ricordarlo."
        Exercise.INTERVALS_DOWN -> "Gli stessi intervalli, ma dalla nota alta a quella bassa. In discesa cambiano anche le canzoni."
        Exercise.INTERVALS_IN_KEY -> "Il nome dice quanti gradini si contano, compresi i due estremi: dall’1 al 5 è una quinta."
        Exercise.FIND_INTERVAL -> "Senti tre coppie che partono dalla stessa nota. Una sola contiene l’intervallo che cerchi: ripassa come suonano."
        Exercise.INTERVALS_TOGETHER -> "Le due note suonano insieme. Dopo ogni coppia le senti anche una alla volta."
        Exercise.CHORD_QUALITY -> "Un accordo sono più note insieme. Il maggiore suona più luminoso, il minore più scuro: cambia solo la nota in mezzo."
        Exercise.TOP_VOICE -> "Quando un accordo segue l’altro, la nota più alta disegna una melodia. Dopo gli accordi la senti da sola."
        Exercise.BASS_VOICE -> "Il basso è la nota più grave, quella che regge l’accordo. Dopo gli accordi lo senti da solo."
        Exercise.CHORDS -> "Ogni accordo prende il numero dal grado su cui sta il basso, scritto in cifre romane. Il I è riposo, il V vuole tornarci" +
            if (items.size > 2) ", il IV se ne allontana." else "."
        Exercise.MODE -> "Una tonalità può essere maggiore, più luminosa, o minore, più scura. La casa resta la stessa: cambia soprattutto il 3."
        Exercise.MINOR_DEGREES -> ""
        Exercise.CHORD_TYPES -> "A un accordo si può aggiungere una quarta nota, la settima, che ne cambia il colore. Senti le note una alla volta e poi insieme."
        Exercise.INVERSIONS -> "Al basso non c’è sempre la base, la nota che dà il nome all’accordo. Se c’è la terza o la quinta, è un rivolto."
        Exercise.COLOR_CHORDS -> "Le cifre minuscole indicano accordi minori. " +
            (if (items.size > 3) "Il ii prepara il V, il vi somiglia a casa." else if (items.first().first.startsWith("ii")) "Il ii somiglia al IV e di solito prepara il V." else "Il vi somiglia al I, ma è più scuro.")
        Exercise.COMPLETE -> "Questi giri si trovano in moltissime canzoni. Nelle domande manca un accordo: segui il basso per trovarlo." +
            if (items.first().first.startsWith("i–")) " In minore casa è i, e VI e VII sono maggiori." else ""
        Exercise.OUTSIDE -> "La musica vera a volte tocca note che non stanno nella scala. Dopo la nota senti tutta la scala: c’era o no?"
        Exercise.CHROMATIC -> "Tra due gradini a volte c’è una nota in più. ♭ vuol dire mezzo tono più bassa del numero, ♯ mezzo tono più alta."
        Exercise.KEY_CHANGE -> "A metà strada la musica può trovare una casa nuova. Alla fine senti la casa dell’inizio e poi quella d’arrivo."
        Exercise.NEW_KEY -> "Quando casa si sposta, la nota nuova era già un gradino della scala. Dopo la musica sali dalla casa vecchia fino alla nuova."
        Exercise.CHANGED_BAR -> "Una frase è divisa in battute da quattro battiti. La seconda volta cambia una nota: conta in quale battuta."
        Exercise.TRANSCRIBE -> "Ora scrivi melodie celebri con i numeri. Il ritmo non conta e un numero vale in ogni ottava."
        Exercise.BLUES_SEVENTH -> "Nel blues quasi tutti gli accordi sono di settima: a 1, 3 e 5 si aggiunge il ♭7, che li rende più ruvidi."
        Exercise.BLUES_CHORDS -> "Il blues usa tre accordi, tutti di settima. Si riconoscono dal basso: dopo ogni accordo lo senti da solo."
        Exercise.TWELVE_BARS -> "Il blues più comune dura 12 battute, in tre righe da quattro. Ascoltandole in fila senti il giro intero."
        // Hanno la loro tastiera da toccare.
        Exercise.FIND_NOTE, Exercise.LICK, Exercise.MODE_NOTE, Exercise.MODE_PHRASE -> ""
        Exercise.BLUE_NOTE -> "Tra il 4 e il 5 c’è una nota in più, il ♭5: è la blue note, che graffia e vuole subito muoversi."
        Exercise.PENTATONIC -> "Due scale di cinque note, sopra lo stesso accordo. La differenza più chiara è la terza: bassa nella minore, alta nella maggiore."
        Exercise.BENDING -> "Tirando la corda la nota sale. Dal 4, mezzo tono arriva al ♭5 e un tono al 5."
        Exercise.MODE_COLOR -> "Sotto suona sempre la stessa nota di fondo, che è casa. Cambia una nota sola, e con lei il colore di tutta la scala."
        Exercise.MODES -> "Un modo è una scala con un colore suo, sopra la nota di fondo. " +
            if (items.size > 2) "Maggiore e misolidio hanno la terza alta, dorico e minore bassa." else "Dorico e misolidio differiscono solo per la terza: bassa nel dorico, alta nel misolidio."
        Exercise.MORE_COLORS -> "Altre note che cambiano il colore di una scala. Senti quanto sono vicine a casa o al 5."
        Exercise.ALL_MODES -> "Il lidio è il più luminoso, il frigio uno dei più scuri." + (if (items.size > 4) " Il locrio non trova riposo: gli manca il 5." else "") + " Cerca la nota che li distingue."
        Exercise.BASS_LINE -> "Se segui il basso, sai già quali accordi stai sentendo. Prima senti gli accordi, poi solo la nota più grave."
        Exercise.PROGRESSION -> "Un giro è una fila di accordi. Questi tre reggono moltissime canzoni: segui il basso per riconoscerli."
        Exercise.STEP -> "Un passo porta al gradino accanto della scala. Un salto ne scavalca almeno uno."
        Exercise.RHYTHM, Exercise.COMPOSE, Exercise.TAP_RHYTHM ->
            "Quattro clic danno il tempo, poi arrivano le note. Una semiminima dura un battito; due crome si dividono un battito."
    }

@Composable
private fun ExamplesContent(examples: Examples, playing: Playing?, model: AppViewModel) {
    Title(examples.exercise.title, 30)
    Text("${examples.explanation} Qui non devi rispondere.", style = body(17.sp, Palette.muted))
    Column(Modifier.padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (examples.exercise in setOf(Exercise.RHYTHM, Exercise.COMPOSE, Exercise.TAP_RHYTHM)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(Figure.QUARTER to "Semiminima", Figure.EIGHTHS to "Due crome").forEach { (figure, name) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FigureDrawing(figure, Modifier.fillMaxWidth().height(56.dp))
                        Text(name, style = body(15.sp, Palette.muted, FontWeight.SemiBold))
                    }
                }
            }
        }
        examples.items.forEachIndexed { i, (name, _) ->
            val lit = playing?.cue == i
            SecondaryButton(
                name, { model.playExample(i) }, Modifier.fillMaxWidth().heightIn(min = 64.dp), Icons.sound,
                edge = if (lit) Palette.ink else Palette.line,
            )
        }
    }
    Listen("Riascolta tutto", playing, model)
}

private class Wording(val title: String, val listen: String)

private val Exercise.wording
    get() = when (this) {
        Exercise.SAME -> Wording("Le due note sono uguali?", "Ascolta le due note")
        Exercise.DIRECTION -> Wording("La seconda nota sale o scende?", "Ascolta le due note")
        Exercise.MEMORY -> Wording("L’ultima nota c’era nella melodia?", "Melodia e nota")
        Exercise.MELODY -> Wording("Le due melodie sono uguali?", "Ascolta le due melodie")
        Exercise.ON_BEAT -> Wording("Il clic va a tempo?", "Musica e clic")
        Exercise.RESOLVED -> Wording("La melodia è tornata a casa?", "Ascolta la melodia")
        Exercise.HOME_OR_NOT -> Wording("L’ultima nota è casa?", "Tonalità e nota")
        Exercise.STEP -> Wording("Tra le due note c’è un passo o un salto?", "Tonalità e due note")
        Exercise.PULL -> Wording("L’ultima nota vuole salire o scendere?", "Tonalità e nota")
        Exercise.WIDER -> Wording("Quale intervallo è più ampio?", "Ascolta i due intervalli")
        Exercise.CHORD_QUALITY -> Wording("L’accordo è maggiore o minore?", "Ascolta l’accordo")
        Exercise.TOP_VOICE -> Wording("La voce più alta sale, resta o scende?", "Ascolta i due accordi")
        Exercise.BASS_VOICE -> Wording("Il basso sale, resta o scende?", "Ascolta i due accordi")
        Exercise.MODE -> Wording("La tonalità è maggiore o minore?", "Ascolta la musica")
        Exercise.INVERSIONS -> Wording("Quale nota dell’accordo sta al basso?", "Ascolta l’accordo")
        Exercise.OUTSIDE -> Wording("C’è una nota fuori dalla scala?", "Tonalità e note")
        Exercise.KEY_CHANGE -> Wording("Alla fine la casa è la stessa?", "Ascolta la musica")
        Exercise.BLUES_SEVENTH -> Wording("L’accordo è maggiore o di settima?", "Ascolta l’accordo")
        Exercise.BLUE_NOTE -> Wording("Nella frase c’è la blue note?", "Accordo e frase")
        Exercise.PENTATONIC -> Wording("La pentatonica è minore o maggiore?", "Accordo e frase")
        Exercise.BENDING -> Wording("Quanto sale la nota tirata?", "Ascolta il bending")
        else -> Wording(title, "Ascolta")
    }

private val Option.icon
    get() = when (this) {
        Option.UP -> Icons.up
        Option.DOWN -> Icons.down
        Option.RESOLVED, Option.HOME -> Icons.home
        Option.SAME, Option.SAME_MELODY -> Icons.equal
        Option.DIFFERENT, Option.DIFFERENT_MELODY -> Icons.notEqual
        Option.YES, Option.ON_TIME -> Icons.check
        Option.NO, Option.OFF_TIME -> Icons.close
        Option.SUSPENDED, Option.NOT_HOME -> Icons.away
        Option.STEP -> Icons.step
        Option.LEAP -> Icons.leap
        Option.FIRST, Option.SECOND -> Icons.interval
        Option.MAJOR -> Icons.sun
        Option.MINOR -> Icons.moon
        Option.STILL -> Icons.still
        Option.ROOT -> Icons.bassRoot
        Option.THIRD -> Icons.bassThird
        Option.FIFTH -> Icons.bassFifth
        Option.INSIDE -> Icons.scale
        Option.OUTSIDE -> Icons.outside
        Option.SAME_KEY -> Icons.home
        Option.NEW_KEY -> Icons.move
        Option.SEVENTH -> Icons.seventh
        Option.BLUE -> Icons.blue
        Option.NOT_BLUE -> Icons.close
        Option.HALF_STEP -> Icons.halfBend
        Option.WHOLE_STEP -> Icons.bend
    }

@Composable
private fun OptionContent(asking: Asking, question: OptionQuestion, playing: Playing?, model: AppViewModel) {
    val wording = question.exercise.wording
    Title(wording.title)
    Listen(wording.listen, playing, model)
    val answered = asking.feedback != null
    if (asking.aidVisible) OptionAid(question, answered, playing, model)
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        question.options.forEach { option ->
            val corner = RoundedCornerShape(22.dp)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 112.dp)
                    .clip(corner)
                    .background(if (option == asking.selection) Color(0xFFE3EAFD) else Color.White)
                    .border(3.dp, optionBorder(option, asking, Palette.line), corner)
                    .selectable(option == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(option) }
                    .padding(horizontal = if (question.options.size > 2) 4.dp else 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                Icon(option.icon, null, Modifier.size(32.dp), tint = Palette.blue)
                Text(option.label, style = display(if (question.options.size > 2) 19.sp else 21.sp), textAlign = TextAlign.Center)
            }
        }
    }
    // Sotto le risposte, così non si spostano mentre le si tocca.
    if (answered && !asking.aidVisible) OptionAid(question, true, playing, model)
}

/** Ciò che aiuta a vedere quello che si sente. Dopo la risposta compare sempre. */
@Composable
private fun OptionAid(question: OptionQuestion, answered: Boolean, playing: Playing?, model: AppViewModel) {
    when (question) {
        is SameQuestion -> NoteDrawing(listOf(question.first, question.second), answered, playing, connected = false)
        is DirectionQuestion -> NoteDrawing(listOf(question.first, question.second), answered, playing)
        is MemoryQuestion -> NoteDrawing(question.notes + question.probe, answered, playing, connected = false)
        is MelodyQuestion -> if (answered) {
            NoteDrawing(question.first + question.second, true, playing, split = question.first.size)
        } else {
            VersionButtons(model)
        }
        is BeatQuestion -> if (!answered) Pulse(playing, 64.dp, Modifier.padding(top = 18.dp))
        is ResolvedQuestion -> if (!answered) AidText("Dopo la melodia senti la nota di casa: è la stessa su cui si era fermata?")
        is WiderQuestion -> NoteDrawing(question.notes, answered, playing, split = 2)
        is StepQuestion -> NoteDrawing(listOf(question.note(question.first), question.note(question.second)), answered, playing)
        is PullQuestion -> if (!answered) AidText("Dopo la nota senti il passo che la porta a fermarsi: va in su o in giù?")
        is ChordQualityQuestion ->
            if (answered) NoteDrawing(question.notes, true, playing, connected = false)
            else AidText("Dopo l’accordo senti solo la prima nota e la terza: più lontane è maggiore, più vicine è minore.")
        is VoiceQuestion -> NoteDrawing(question.notes, answered, playing)
        is ModeQuestion -> if (!answered) AidText("Dopo la musica senti l’1 e il 3: più lontani è maggiore, più vicini è minore.")
        is InversionQuestion -> if (!answered) AidText("Dopo senti lo stesso accordo con la base al basso: il basso è rimasto lì, o è sceso?")
        is OutsideQuestion ->
            if (answered) { if (question.notes.size > 1) NoteDrawing(question.notes, true, playing) } else AidText("Dopo la nota senti tutta la scala: la ritrovi?")
        is KeyChangeQuestion -> if (!answered) AidText("Dopo la musica senti la casa dell’inizio e poi quella della fine: sono la stessa nota?")
        is SeventhQuestion -> if (!answered) AidText("Dopo l’accordo senti l’1 e il ♭7: il ♭7 c’era già?")
        is BlueNoteQuestion -> if (!answered) AidText("Dopo senti la frase senza blue note: è uguale a prima?")
        is PentatonicQuestion -> if (!answered) AidText("Dopo la frase senti solo l’1 e la terza: più vicini è minore, più lontani è maggiore.")
        is BendingQuestion -> if (!answered) AidText("Dopo senti la nota di partenza e quella d’arrivo.")
        is HomeOrNotQuestion -> if (!answered) AidText("Dopo la nota senti la strada fino a casa. Se era già casa, si ripete soltanto.")
    }
}

@Composable
internal fun AidText(text: String) =
    Text(text, style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp))

/** Le note alla loro altezza. Prima della risposta compaiono man mano che si sentono. [split] le divide in due melodie. */
@Composable
internal fun NoteDrawing(notes: List<Int>, complete: Boolean, playing: Playing?, connected: Boolean = true, split: Int = notes.size) {
    val cue = playing?.cue
    var reached by remember(notes) { mutableIntStateOf(-1) }
    LaunchedEffect(cue) { if (cue != null) reached = maxOf(reached, cue) }
    // Anche una differenza minima resta visibile, ma non sembra un salto enorme.
    val span = maxOf(notes.max() - notes.min(), 5)
    val middle = (notes.max() + notes.min()) / 2f
    val heights = notes.map { 0.5f + (it - middle) / span }
    val last = if (complete) notes.lastIndex else reached
    Row(
        Modifier.padding(top = 14.dp).fillMaxWidth().height(96.dp).clip(RoundedCornerShape(18.dp)).background(Palette.line)
            .padding(horizontal = 20.dp).semantics { contentDescription = "Le note alla loro altezza" },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        heights.chunked(split).forEachIndexed { i, part ->
            val from = i * split
            MelodyLine(
                part, cue?.minus(from)?.takeIf { it in part.indices }, Modifier.weight(1f).fillMaxHeight(),
                drawnUpTo = last - from, connected = connected,
            )
        }
    }
}

/** Luce che si accende a ogni battito della musica. */
@Composable
private fun Pulse(playing: Playing?, size: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
    val on = playing?.cue != null
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size).clip(CircleShape).background(if (on) Palette.yellow else Palette.line)
                .border(4.dp, if (on) Palette.yellowDark else Palette.lineStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

@Composable
private fun TapContent(asking: Asking, playing: Playing?, model: AppViewModel) {
    val taps = (asking.selection as? List<*>)?.size ?: 0
    val listening = playing?.clip == Clip.QUESTION
    Title("Batti il tempo con la musica")
    Listen("Ricomincia la musica", playing, model)
    val answered = asking.feedback != null
    TapArea(if (answered) 180.dp else 320.dp, "Batti qui a ogni pulsazione", model) {
        // Senza aiuto il cerchio resta fermo.
        Pulse(playing.takeIf { asking.aidVisible || answered }, 150.dp) {
            Text(if (taps == 0) "Batti qui" else "$taps", style = display(if (taps == 0) 24.sp else 44.sp))
        }
    }
    if (!answered) {
        TapHint(
            if (listening || taps == 0) "Ascolta, poi tocca a ogni pulsazione per ${TapQuestion.TAPS} volte." else "La musica è finita. Tocca per ricominciare.",
            model,
        )
    }
}

@Composable
private fun TapHint(text: String, model: AppViewModel) {
    Text(
        text, style = body(15.sp, Palette.muted), textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
    )
    TextButton(model::skipTapping, Modifier.fillMaxWidth()) {
        Text("Non posso battere il tempo", style = body(15.sp, Palette.muted, FontWeight.SemiBold))
    }
}

/** Riquadro da toccare a tempo. */
@Composable
private fun TapArea(height: Dp, description: String, model: AppViewModel, content: @Composable () -> Unit) {
    Box(
        Modifier
            .padding(top = 18.dp)
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White)
            .border(3.dp, Palette.line, RoundedCornerShape(28.dp))
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
                onClick { model.tap(SystemClock.uptimeMillis()); true }
            }
            .pointerInput(model) {
                // Conta l'istante in cui il dito tocca, non quello in cui si alza.
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    model.tap(down.uptimeMillis)
                }
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun TapRhythmContent(asking: Asking, question: TapRhythmQuestion, playing: Playing?, model: AppViewModel) {
    val taps = (asking.selection as? List<*>)?.size ?: 0
    val listening = playing != null && playing.cue != Bar.OVER
    val answered = asking.feedback != null
    Title("Ascolta il ritmo, poi ripetilo")
    Listen("Riascolta il ritmo", playing, model)
    if (asking.aidVisible || answered) {
        RhythmCard { RhythmDrawing(question.answer, playing?.takeIf { it.clip != Clip.MINE }?.cue) }
    }
    TapArea(if (answered) 120.dp else 240.dp, "Batti qui il ritmo", model) {
        val ready = !listening && !answered
        Box(
            Modifier.size(if (answered) 90.dp else 150.dp).clip(CircleShape).background(if (ready) Palette.yellow else Palette.line)
                .border(4.dp, if (ready) Palette.yellowDark else Palette.lineStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (taps > 0) "$taps" else if (listening) "Ascolta" else "Batti qui",
                style = display(if (taps > 0) 40.sp else 22.sp),
            )
        }
    }
    if (!answered) TapHint("Quattro clic, poi il ritmo. Quando finisce, batti ogni nota che hai sentito.", model)
}

@Composable
private fun RhythmCard(content: @Composable () -> Unit) {
    val corner = RoundedCornerShape(22.dp)
    Box(Modifier.padding(top = 14.dp).fillMaxWidth().clip(corner).background(Color.White).border(3.dp, Palette.line, corner).padding(8.dp)) { content() }
}

@Composable
private fun RhythmContent(asking: Asking, question: RhythmQuestion, playing: Playing?, model: AppViewModel) {
    Title("Quale ritmo hai sentito?")
    Listen("Ascolta il ritmo", playing, model)
    val answered = asking.feedback != null
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        question.choices.forEach { rhythm ->
            // Come aiuto si accende il battito che suona in tutti i disegni; nel confronto solo nel ritmo che si sente.
            val lit = when {
                !answered -> asking.aidVisible
                playing?.clip == Clip.MINE -> rhythm == asking.selection
                else -> rhythm == question.answer
            }
            val corner = RoundedCornerShape(22.dp)
            RhythmDrawing(
                rhythm, playing?.cue?.takeIf { lit },
                Modifier
                    .fillMaxWidth()
                    .clip(corner)
                    .background(if (rhythm == asking.selection) Color(0xFFE3EAFD) else Color.White)
                    .border(3.dp, optionBorder(rhythm, asking, Palette.line), corner)
                    .selectable(rhythm == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(rhythm) }
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun ComposeContent(asking: Asking, question: ComposeQuestion, playing: Playing?, model: AppViewModel) {
    val placed = (asking.selection as? List<*>).orEmpty().filterIsInstance<Figure>()
    val answered = asking.feedback != null
    Title("Componi il ritmo che senti")
    Listen("Ascolta il ritmo", playing, model)
    val comparing = answered && playing?.clip == Clip.RIGHT
    val shown = if (comparing) question.answer else placed
    Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        question.answer.indices.forEach { i ->
            val figure = shown.getOrNull(i)
            val lit = playing != null && playing.clip != Clip.SINGLE && playing.cue == i && (asking.aidVisible || answered)
            val border = when {
                lit -> Palette.yellowDark
                answered && !comparing -> if (figure == question.answer[i]) Palette.good else Palette.bad
                else -> Palette.lineStrong
            }
            val name = when (figure) { null -> "vuoto"; Figure.QUARTER -> "una nota"; Figure.EIGHTHS -> "due note" }
            val corner = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(88.dp)
                    .clip(corner)
                    .background(if (lit) Palette.yellow else Color.White)
                    .border(3.dp, border, corner)
                    .clickable(enabled = !answered && placed.isNotEmpty(), role = Role.Button, onClick = model::removeTile)
                    .semantics { contentDescription = "Battito ${i + 1}: $name" }
                    .padding(8.dp, 16.dp),
            ) { if (figure != null) FigureDrawing(figure, Modifier.fillMaxWidth().fillMaxHeight()) }
        }
    }
    Row(Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(Figure.QUARTER to "Una nota", Figure.EIGHTHS to "Due note").forEach { (figure, name) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .raised(Color.White, Palette.lineStrong, 22.dp, 5.dp)
                    .clickable(role = Role.Button) { model.addTile(figure) }
                    .padding(top = 14.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FigureDrawing(figure, Modifier.fillMaxWidth().height(52.dp))
                Text(name, style = display(17.sp))
            }
        }
    }
    if (!answered) {
        Text(
            "Una tessera per ogni battito. Tocca una casella per togliere l’ultima.",
            style = body(15.sp, Palette.muted), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

@Composable
private fun FindHomeContent(asking: Asking, question: FindHomeQuestion, playing: Playing?, model: AppViewModel) {
    Title("Quale nota è casa?")
    Listen("Melodia e tre note", playing, model)
    Text(
        if (asking.aidVisible && asking.feedback == null) "In sottofondo senti sempre la nota di casa: quale delle tre è la stessa?"
        else "Dopo la melodia le tre note si accendono una alla volta.",
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    ThreeChoices(listOf("Prima", "Seconda", "Terza"), asking, playing, Icons.home, model)
}

/** Tre suoni in fila, da scegliere per posizione. Si accende quello che suona; dopo la risposta quello giusto mostra [rightIcon]. */
@Composable
private fun ThreeChoices(labels: List<String>, asking: Asking, playing: Playing?, rightIcon: ImageVector, model: AppViewModel) {
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        labels.forEachIndexed { i, label ->
            val corner = RoundedCornerShape(22.dp)
            val lit = playing?.cue == i
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 120.dp)
                    .clip(corner)
                    .background(if (lit) Palette.yellow else Color.White)
                    .border(3.dp, optionBorder(i, asking, if (lit) Palette.yellowDark else Palette.line), corner)
                    .selectable(i == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(i) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                val right = asking.feedback != null && i == asking.question.answer
                Icon(if (right) rightIcon else Icons.note, null, Modifier.size(32.dp), tint = if (lit) Palette.ink else Palette.blue)
                Text(label, style = display(17.sp), textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SingContent(asking: Asking, playing: Playing?, model: AppViewModel) {
    val voice = model.voice
    Title("Canta la nota di casa")
    Listen("Ascolta la melodia", playing, model)
    Text(
        when {
            asking.feedback != null -> "La linea gialla è casa, quella blu è la tua voce."
            voice.listening -> "Ora tocca a te: canta casa e tieni la nota, nell’ottava che preferisci."
            else -> "La melodia resta sospesa. Quando finisce, canta la nota su cui si riposerebbe."
        },
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    Box(
        Modifier.padding(top = 14.dp).fillMaxWidth().height(200.dp).clip(RoundedCornerShape(22.dp)).background(Color.White)
            .border(3.dp, if (voice.listening && asking.feedback == null) Palette.blue else Palette.line, RoundedCornerShape(22.dp))
            .semantics { contentDescription = "Altezza della voce rispetto a casa" }
            .drawBehind {
                fun y(semitones: Double) = (size.height / 2 - semitones / 7 * size.height / 2).toFloat()
                // La fascia chiara è la tolleranza di mezzo semitono.
                drawRect(Color(0xFFFFF0D2), Offset(0f, y(0.5)), Size(size.width, y(-0.5) - y(0.5)))
                drawLine(Palette.yellow, Offset(0f, y(0.0)), Offset(size.width, y(0.0)), 3.dp.toPx())
                val step = size.width / 130
                voice.distances.forEachIndexed { i, distance ->
                    if (distance != null) drawCircle(Palette.blue, 3.5.dp.toPx(), Offset(i * step, y(distance)))
                }
            },
    )
    if (asking.feedback == null) {
        TextButton(model::skip, Modifier.fillMaxWidth()) { Text("Salta", style = body(16.sp, Palette.blue, FontWeight.SemiBold)) }
    }
}

/** Bordo di un'opzione: scelta, giusta o sbagliata. */
internal fun optionBorder(option: Any, asking: Asking, idle: Color): Color = when {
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
            onTap = model::playStep,
        )
    }
    val many = question.choices.size > 3
    DegreeChoices(question.choices, asking, model, if (many) 8.dp else 12.dp)
}

/** I gradi come risposte: un tocco basta. */
@Composable
internal fun DegreeChoices(choices: List<Degree>, asking: Asking, model: AppViewModel, spacing: Dp) {
    val many = choices.size > 3
    DegreeRows(choices, spacing, Modifier.padding(top = 18.dp)) { degree ->
        val corner = RoundedCornerShape(22.dp)
        Row(
            Modifier
                .weight(1f)
                .height(if (choices.size > 5) 72.dp else 84.dp)
                .clip(corner)
                .background(degree.color)
                .border(4.dp, optionBorder(degree, asking, degree.color), corner)
                .selectable(degree == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(degree) },
            horizontalArrangement = Arrangement.spacedBy(if (many) 2.dp else 6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) { DegreeLabel(degree, if (many) 25 else 34) }
    }
}

@Composable
private fun MissingContent(asking: Asking, question: MissingQuestion, playing: Playing?, model: AppViewModel) {
    Title("Quale nota manca nella scala?")
    Listen("Tonalità e scala", playing, model)
    if (asking.aidVisible || asking.feedback != null) {
        Stairs(Degree.entries, playing?.cue, 190.dp, Modifier.padding(top = 18.dp), onTap = model::playStep)
    }
    DegreeChoices(question.choices, asking, model, 8.dp)
}

@Composable
private fun ChangedContent(asking: Asking, question: ChangedQuestion, playing: Playing?, model: AppViewModel) {
    Title("Quale nota cambia?")
    Listen("Ascolta le due melodie", playing, model)
    val answered = asking.feedback != null
    Text(
        "Una casella per nota, in ordine. Si accendono in entrambe le melodie.",
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    PositionChoices(question.first.size, "Nota", playing?.cue, asking, model)
    if (answered) {
        NoteDrawing(question.notes, true, playing, split = question.first.size)
    } else if (asking.aidVisible) {
        VersionButtons(model)
    }
}

/** Caselle da scegliere per posizione, una per ogni [name]. Si accendono sia la prima sia la seconda volta che si sente la melodia. */
@Composable
internal fun PositionChoices(count: Int, name: String, cue: Int?, asking: Asking, model: AppViewModel, numbered: Boolean = false) {
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) { i ->
            val corner = RoundedCornerShape(22.dp)
            val lit = cue != null && cue % count == i
            Box(
                Modifier
                    .weight(1f)
                    .height(96.dp)
                    .clip(corner)
                    .background(if (lit) Palette.yellow else Color.White)
                    .border(3.dp, optionBorder(i, asking, if (lit) Palette.yellowDark else Palette.line), corner)
                    .selectable(i == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(i) }
                    .semantics { contentDescription = "$name ${i + 1}" },
                contentAlignment = Alignment.Center,
            ) {
                if (numbered) Text("${i + 1}", style = display(34.sp))
                else Icon(Icons.note, null, Modifier.size(34.dp), tint = if (lit) Palette.ink else Palette.blue)
            }
        }
    }
}

@Composable
private fun IntervalContent(asking: Asking, question: IntervalQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title("Che intervallo è?")
    Listen(
        when (question) {
            is KeyIntervalQuestion -> "Tonalità e due note"
            is IsolatedIntervalQuestion -> if (question.together) "Ascolta le note insieme" else "Ascolta le due note"
        },
        playing, model,
    )
    if (question is KeyIntervalQuestion && (answered || asking.aidVisible)) {
        Stairs(Degree.entries, playing?.cue, 170.dp, Modifier.padding(top = 18.dp), onTap = model::playStep)
    }
    IntervalChoices(question.choices, asking, model)
    if (question is IsolatedIntervalQuestion) {
        if (answered) {
            NoteDrawing(question.notes, true, playing, connected = !question.together)
        } else if (asking.aidVisible && question.together) {
            AidText("Dopo le due note insieme le senti anche una alla volta.")
        } else if (asking.aidVisible) {
            AidText("Confronta con gli intervalli che conosci, dalla stessa nota:")
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                question.choices.forEach { interval ->
                    SecondaryButton(
                        "${interval.label}: ${interval.hint(question.up)}", { model.playReference(interval) }, Modifier.fillMaxWidth(), Icons.sound,
                    )
                }
            }
        }
    }
}

/** I nomi degli intervalli, tre per riga: un tocco basta. */
@Composable
private fun IntervalChoices(choices: List<Interval>, asking: Asking, model: AppViewModel) {
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { interval ->
                    val corner = RoundedCornerShape(22.dp)
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp)
                            .clip(corner)
                            .background(if (interval == asking.selection) Color(0xFFE3EAFD) else Color.White)
                            .border(3.dp, optionBorder(interval, asking, Palette.line), corner)
                            .selectable(interval == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(interval) }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // «Terza» grande e «minore» sotto: il numero si legge prima.
                        val words = interval.label.split(" ")
                        Text(words.first(), style = display(18.sp), maxLines = 1)
                        if (words.size > 1) Text(words.last(), style = body(14.sp, Palette.muted, FontWeight.SemiBold), maxLines = 1)
                    }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun FindIntervalContent(asking: Asking, question: FindIntervalQuestion, playing: Playing?, model: AppViewModel) {
    val direction = if (question.up) "in salita" else "in discesa"
    Title("Quale coppia è ${question.target.indefinite} $direction?")
    Listen("Ascolta le tre coppie", playing, model)
    Text(
        "Partono tutte dalla stessa nota e si accendono una alla volta.",
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    ThreeChoices(List(3) { "Coppia ${it + 1}" }, asking, playing, Icons.check, model)
    if (asking.aidVisible && asking.feedback == null) {
        SecondaryButton(
            "Riascolta ${question.target.definite}, da un’altra nota", { model.playReference(question.target) },
            Modifier.fillMaxWidth().padding(top = 14.dp), Icons.sound,
        )
    }
}

/** Per riascoltare una melodia alla volta. */
@Composable
internal fun VersionButtons(model: AppViewModel, labels: List<String> = listOf("Solo la prima", "Solo la seconda")) {
    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        labels.forEachIndexed { i, text ->
            SecondaryButton(text, { model.playVersion(i) }, Modifier.weight(1f), Icons.sound)
        }
    }
}

@Composable
private fun RebuildContent(asking: Asking, question: RebuildQuestion, playing: Playing?, model: AppViewModel) {
    Title(if (question.exercise == Exercise.REBUILD) "Rimetti in ordine le note" else "Quali note hai sentito?")
    Listen("Tonalità e melodia", playing, model)
    DegreeSequence(asking, question, question.choices, question.choices, playing, model)
}

@Composable
private fun ProgressionContent(asking: Asking, question: ProgressionQuestion, playing: Playing?, model: AppViewModel) {
    Title(if (question.bassOnly) "Quali note fa il basso?" else "Quali accordi hai sentito?")
    Listen("Tonalità e accordi", playing, model)
    if (asking.aidVisible && asking.feedback == null) AidText("Dopo gli accordi senti solo il basso.")
    DegreeSequence(asking, question, Harmony.MAIN, Harmony.MAIN.map { it.root }, playing, model, roman = !question.bassOnly)
}

/**
 * Le caselle da riempire e le tessere [tiles], ognuna con il colore del suo grado in [degrees].
 * Con [roman] le tessere sono accordi e ne mostrano il numero romano.
 */
@Composable
internal fun DegreeSequence(
    asking: Asking, question: TileQuestion, tiles: List<Any>, degrees: List<Degree>, playing: Playing?, model: AppViewModel, roman: Boolean = false,
) {
    fun degree(tile: Any?) = degrees[tiles.indexOf(tile)]
    fun name(degree: Degree) = if (roman) Harmony.MAIN.first { it.root == degree }.label else names.short(degree)
    val answer = question.answer.map(::degree)
    val placed = (asking.selection as? List<*>).orEmpty().map(::degree)
    val shown = if (asking.feedback != null && playing?.clip == Clip.RIGHT) answer else placed
    // Una melodia lunga va a capo, così le caselle restano leggibili.
    val perRow = if (answer.size > 5) (answer.size + 1) / 2 else answer.size
    val height = if (answer.size > 5) 64.dp else 88.dp
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        answer.indices.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { i ->
                    val degree = shown.getOrNull(i)
                    val lit = playing != null && playing.clip != Clip.SINGLE && playing.cue == i && degree != null && asking.feedback != null
                    val corner = RoundedCornerShape(22.dp)
                    val border = when {
                        lit -> Palette.ink
                        asking.feedback != null && shown === placed -> if (degree == answer[i]) Palette.good else Palette.bad
                        else -> degree?.color ?: Palette.lineStrong
                    }
                    Row(
                        Modifier
                            .weight(1f)
                            .height(height)
                            .clip(corner)
                            .background(degree?.color ?: Color.White)
                            .border(if (lit) 5.dp else 3.dp, border, corner)
                            .clickable(enabled = asking.feedback == null && placed.isNotEmpty(), role = Role.Button, onClick = model::removeTile)
                            .semantics { contentDescription = "Casella ${i + 1}: ${degree?.let(::name) ?: "vuota"}" },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) { if (degree != null) Text(name(degree), style = display(if (answer.size > 5) 30.sp else 38.sp)) }
                }
                repeat(perRow - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
    val many = degrees.size > 3
    DegreeRows(degrees, if (many) 8.dp else 16.dp, Modifier.padding(top = 28.dp)) { degree ->
        Row(
            Modifier
                .then(if (many) Modifier.weight(1f) else Modifier.width(92.dp))
                .height(if (degrees.size > 5) 72.dp else 84.dp)
                .clip(RoundedCornerShape(22.dp))
                .raised(degree.color, degree.darkColor, 22.dp, 5.dp)
                .clickable(role = Role.Button) { model.addTile(tiles[degrees.indexOf(degree)]) },
            horizontalArrangement = Arrangement.spacedBy(if (many) 2.dp else 6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) { if (roman) Text(name(degree), style = display(34.sp)) else DegreeLabel(degree, if (many) 25 else 34) }
    }
    if (asking.feedback == null) {
        Text(
            "Ogni tessera suona quando la tocchi. Tocca una casella per togliere l’ultima.",
            style = body(15.sp, Palette.muted), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

/** Gli accordi come risposte: il numero romano e, sotto, la nota del basso. */
@Composable
private fun ChordContent(asking: Asking, question: ChordQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title("Quale accordo è l’ultimo?")
    Listen("Tonalità e accordo", playing, model)
    if (asking.aidVisible || answered) {
        Stairs(question.choices.map { it.root }, playing?.cue, 170.dp, Modifier.padding(top = 18.dp), onTap = model::playStep)
        if (!answered) AidText("Dopo l’accordo senti il suo basso da solo: su quale gradino sta?")
    }
    HarmonyChoices(question.choices, asking, model)
}

/** Gli accordi come risposte: un tocco basta. Quando sono cinque resta solo il numero romano. */
@Composable
internal fun HarmonyChoices(choices: List<Harmony>, asking: Asking, model: AppViewModel) {
    val many = choices.size > 3
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(if (many) 8.dp else 12.dp)) {
        choices.forEach { harmony ->
            val corner = RoundedCornerShape(22.dp)
            val color = harmony.root.color
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 104.dp)
                    .clip(corner)
                    .background(color)
                    .border(4.dp, optionBorder(harmony, asking, color), corner)
                    .selectable(harmony == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(harmony) }
                    .padding(if (many) 2.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(harmony.label, style = display(if (many) 28.sp else 36.sp), maxLines = 1)
                if (!many) Text("basso ${names.short(harmony.root)}", style = body(14.sp, weight = FontWeight.SemiBold), maxLines = 1)
            }
        }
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
                SecondaryButton(feedback.mineLabel, { model.listenMine() }, Modifier.weight(1f), Icons.sound, edge(Clip.MINE))
                SecondaryButton(feedback.rightLabel, { model.listenRight() }, Modifier.weight(1f), Icons.sound, edge(Clip.RIGHT))
            }
            PrimaryButton("Continua", model::next)
        }
    }
}
