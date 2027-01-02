package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.alpha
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
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.ArrivalQuestion
import app.recha.exercise.BeatQuestion
import app.recha.exercise.BendingQuestion
import app.recha.exercise.BlueNoteQuestion
import app.recha.exercise.BluesChordQuestion
import app.recha.exercise.BluesScaleQuestion
import app.recha.exercise.BuildMetersQuestion
import app.recha.exercise.CellsQuestion
import app.recha.exercise.ChangedBarQuestion
import app.recha.exercise.ChangedQuestion
import app.recha.exercise.ChordQualityQuestion
import app.recha.exercise.ChordNoteQuestion
import app.recha.exercise.ChordQuestion
import app.recha.exercise.ChordTypeQuestion
import app.recha.exercise.ChromaticQuestion
import app.recha.exercise.CompleteQuestion
import app.recha.exercise.EndingQuestion
import app.recha.exercise.ComposeQuestion
import app.recha.exercise.CompoundQuestion
import app.recha.exercise.DirectionQuestion
import app.recha.exercise.DominantQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.Feedback
import app.recha.exercise.FindHomeQuestion
import app.recha.exercise.FindIntervalQuestion
import app.recha.exercise.FindNoteQuestion
import app.recha.exercise.GroupQuestion
import app.recha.exercise.GuitarChordQuestion
import app.recha.exercise.GuitarLoopQuestion
import app.recha.exercise.GuitarModeQuestion
import app.recha.exercise.HomeOrNotQuestion
import app.recha.exercise.IntervalQuestion
import app.recha.exercise.InversionQuestion
import app.recha.exercise.IsolatedIntervalQuestion
import app.recha.exercise.KeyChangeQuestion
import app.recha.exercise.KeyIntervalQuestion
import app.recha.exercise.LengthQuestion
import app.recha.exercise.LickQuestion
import app.recha.exercise.LoopQuestion
import app.recha.exercise.LoopStartQuestion
import app.recha.exercise.MelodyQuestion
import app.recha.exercise.MemoryQuestion
import app.recha.exercise.MeterQuestion
import app.recha.exercise.MissingChordQuestion
import app.recha.exercise.MissingQuestion
import app.recha.exercise.ModeQuestion
import app.recha.exercise.NewChordQuestion
import app.recha.exercise.NewKeyQuestion
import app.recha.exercise.NumberQuestion
import app.recha.exercise.OffbeatQuestion
import app.recha.exercise.Option
import app.recha.exercise.OptionQuestion
import app.recha.exercise.OutsideQuestion
import app.recha.exercise.PentatonicQuestion
import app.recha.exercise.PowerChordQuestion
import app.recha.exercise.ProgressionQuestion
import app.recha.exercise.PullQuestion
import app.recha.exercise.RebuildQuestion
import app.recha.exercise.RepeatQuestion
import app.recha.exercise.ResolvedQuestion
import app.recha.exercise.RhythmQuestion
import app.recha.exercise.SameQuestion
import app.recha.exercise.SeventhQuestion
import app.recha.exercise.SusQuestion
import app.recha.exercise.Shape
import app.recha.exercise.ShapeQuestion
import app.recha.exercise.ContinueQuestion
import app.recha.exercise.InTuneQuestion
import app.recha.exercise.SingDegreeQuestion
import app.recha.exercise.SingQuestion
import app.recha.exercise.StepQuestion
import app.recha.exercise.Strip
import app.recha.exercise.SyncopationQuestion
import app.recha.exercise.TapGroupsQuestion
import app.recha.exercise.TapMetersQuestion
import app.recha.exercise.TapQuestion
import app.recha.exercise.TapRhythmQuestion
import app.recha.exercise.TileQuestion
import app.recha.exercise.TranscribeQuestion
import app.recha.exercise.TwelveBarQuestion
import app.recha.exercise.VoiceQuestion
import app.recha.exercise.WiderQuestion
import app.recha.exercise.WriteLoopQuestion
import app.recha.exercise.cap
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.lesson.Examples
import app.recha.lesson.Guided
import app.recha.lesson.GuidedBoard
import app.recha.lesson.LessonScreen
import app.recha.lesson.Reading
import app.recha.music.Bar
import app.recha.music.Cell
import app.recha.music.Degree
import app.recha.music.DegreeNames
import app.recha.music.Figure
import app.recha.music.Harmony
import app.recha.music.Interval
import app.recha.music.Meter
import app.recha.music.Mode
import app.recha.music.beats
import app.recha.text.Language
import app.recha.text.joined
import app.recha.text.midSentence
import app.recha.text.tr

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
                Column(Modifier.bottomInsetPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp)) {
                    if (content !is Asking) PrimaryButton(tr("Continua", "Continue"), model::next)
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
                    screen.phase, style = body(14.sp, Palette.link, FontWeight.Bold),
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
                when (content) {
                    is Reading -> error("La teoria ha la sua schermata")
                    is Guided -> GuidedContent(content, playing, model)
                    is GuidedBoard -> GuidedBoardContent(content, playing, model)
                    is Examples -> ExamplesContent(content, playing, model)
                    is Asking -> when (val question = content.question) {
                        is ChordNoteQuestion -> ChordNoteContent(content, question, playing, model)
                        is EndingQuestion -> EndingContent(content, question, playing, model)
                        is SusQuestion -> SusContent(content, question, playing, model)
                        is OptionQuestion -> OptionContent(content, question, playing, model)
                        is TapQuestion -> TapContent(content, playing, model)
                        is FindHomeQuestion -> FindHomeContent(content, question, playing, model)
                        is SingQuestion -> SingContent(content, playing, model)
                        is SingDegreeQuestion -> SingDegreeContent(content, question, playing, model)
                        is ShapeQuestion -> ShapeContent(content, question, playing, model)
                        is NumberQuestion -> NumberContent(content, question, playing, model)
                        is RebuildQuestion -> RebuildContent(content, question, playing, model)
                        is RhythmQuestion -> RhythmContent(content, question, playing, model)
                        is ComposeQuestion -> ComposeContent(content, question, playing, model)
                        is RepeatQuestion -> TapRhythmContent(content, question, playing, model)
                        is LengthQuestion -> LengthContent(content, question, playing, model)
                        is CellsQuestion -> RestsContent(content, question, playing, model)
                        is SyncopationQuestion -> SyncopationContent(content, question, playing, model)
                        is GroupQuestion -> GroupContent(content, question, playing, model)
                        is ChangedQuestion -> ChangedContent(content, question, playing, model)
                        is MissingQuestion -> MissingContent(content, question, playing, model)
                        is IntervalQuestion -> IntervalContent(content, question, playing, model)
                        is FindIntervalQuestion -> FindIntervalContent(content, question, playing, model)
                        is ChordQuestion -> ChordContent(content, question, playing, model)
                        is ProgressionQuestion -> ProgressionContent(content, question, playing, model)
                        is ChordTypeQuestion -> ChordTypeContent(content, question, playing, model)
                        is CompleteQuestion -> CompleteContent(content, question, playing, model)
                        is LoopQuestion -> LoopContent(content, question, playing, model)
                        is LoopStartQuestion -> LoopStartContent(content, question, playing, model)
                        is WriteLoopQuestion -> WriteLoopContent(content, question, playing, model)
                        is NewChordQuestion -> NewChordContent(content, question, playing, model)
                        is GuitarChordQuestion -> GuitarChordContent(content, question, playing, model)
                        is GuitarLoopQuestion -> GuitarLoopContent(content, question, playing, model)
                        is PowerChordQuestion -> PowerChordContent(content, question, playing, model)
                        is DominantQuestion -> DominantContent(content, question, playing, model)
                        is ArrivalQuestion -> ArrivalContent(content, question, playing, model)
                        is MissingChordQuestion -> MissingChordContent(content, question, playing, model)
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
                        Text(tr("Mostrami un aiuto", "Give me a hint"), style = body(16.sp, Palette.link, FontWeight.SemiBold))
                    }
                }
            }
        }
    }
    if (leaving) LeaveDialog(screen, model) { leaving = false }
}

@Composable
internal fun LeaveDialog(screen: LessonScreen, model: AppViewModel, onStay: () -> Unit) = ModalDialog(
    onDismiss = onStay,
    title = { Text(tr("Vuoi uscire?", "Do you want to leave?"), style = display(24.sp)) },
    text = { Text(screen.leavingNote, style = body()) },
    confirmButton = { TextButton(model::goHome) { Text(tr("Esci", "Leave"), style = display(16.sp, Palette.link)) } },
    dismissButton = { TextButton(onStay) { Text(tr("Resta", "Stay"), style = display(16.sp, Palette.link)) } },
)

@Composable
private fun TopBar(screen: LessonScreen, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClose) { Icon(Icons.close, tr("Esci", "Leave"), tint = Palette.muted) }
        Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Palette.line)) {
            Box(
                Modifier.fillMaxWidth(screen.number.toFloat() / screen.total).fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp)).background(Palette.yellow),
            )
        }
        Text(tr("${screen.number} di ${screen.total}", "${screen.number} of ${screen.total}"), style = body(14.sp, Palette.muted, FontWeight.SemiBold))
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
            tr("Il volume è a zero: alzalo per sentire le note.", "The volume is at zero: turn it up to hear the notes."),
            style = body(15.sp, Palette.bad, FontWeight.SemiBold), modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun GuidedContent(guided: Guided, playing: Playing?, model: AppViewModel) {
    val names = guided.mode.names
    val list = guided.degrees.map(names::short)
    Title(if (guided.degrees == Degree.entries) tr("Ascolta tutta la scala", "Listen to the whole ") + (if (guided.mode == Mode.MINOR) tr(" minore", "minor ") else "") else tr("Ascolta ${list.joined()}", "Listen to ${list.joined()}"), 30)
    val one = names.withArticle(Degree.ONE).replaceFirstChar { it.uppercase() }
    fun name(degree: Degree) = names.withArticle(degree)
    val explanation = tr("$one è la nota di casa, quella di riposo. ", "$one is home, the note of rest. ") + when {
        guided.mode == Mode.MINOR && Degree.THREE !in guided.degrees -> tr("In minore scendono di mezzo tono anche il 6 e il 7, che diventano ♭6 e ♭7.", "In minor the 6 and the 7 go down a half step too, and become ♭6 and ♭7.")
        guided.mode == Mode.MINOR && guided.degrees.size == 3 -> tr("In minore il 3 scende di mezzo tono e diventa ♭3: è lui a rendere scura la scala. Il segno ♭ si legge «bemolle».", "In minor the 3 goes down a half step and becomes ♭3: that’s what makes the scale dark. The ♭ sign is read “flat”.")
        guided.degrees == Degree.entries -> tr("La scala sale di un passo alla volta e dopo ${name(Degree.SEVEN)} ritrova ${name(Degree.ONE)}, più in alto.", "The scale goes up one step at a time and after ${name(Degree.SEVEN)} it finds home again, higher up.")
        Degree.SEVEN in guided.degrees -> tr("La novità è ${name(Degree.SEVEN)}: sta appena sotto ${name(Degree.ONE)} più in alto e tende a salirci.", "What’s new is ${name(Degree.SEVEN)}: it sits just below the higher home and tends to rise to it.")
        Degree.SIX in guided.degrees -> tr("La novità è ${name(Degree.SIX)}: sta un passo sopra ${name(Degree.FIVE)} e tende a tornarci.", "What’s new is ${name(Degree.SIX)}: it sits one step above ${name(Degree.FIVE)} and tends to fall back to it.")
        guided.degrees == Degree.FIRST_FIVE -> tr("Tra un numero e il successivo c’è sempre un passo.", "Between one number and the next there’s always one step.")
        Degree.FOUR in guided.degrees -> tr("La novità è ${name(Degree.FOUR)}: sta appena sopra ${name(Degree.THREE)} e tende a scendere lì.", "What’s new is ${name(Degree.FOUR)}: it sits just above ${name(Degree.THREE)} and tends to fall to it.")
        Degree.TWO in guided.degrees -> tr("La novità è ${name(Degree.TWO)}: sta un passo sopra ${name(Degree.ONE)} e tende a tornarci.", "What’s new is ${name(Degree.TWO)}: it sits one step above home and tends to fall back to it.")
        Degree.THREE in guided.degrees -> tr("${name(Degree.THREE).replaceFirstChar { it.uppercase() }} sta a metà strada tra ${name(Degree.ONE)} e ${name(Degree.FIVE)}.", "${name(Degree.THREE).replaceFirstChar { it.uppercase() }} sits halfway between home and ${name(Degree.FIVE)}.")
        else -> tr("${name(Degree.FIVE).replaceFirstChar { it.uppercase() }} sta quattro passi più in alto.", "${name(Degree.FIVE).replaceFirstChar { it.uppercase() }} sits four steps higher.")
    }
    Text(tr("$explanation Tocca i numeri colorati: qui non devi rispondere.", "$explanation Tap the colored steps: you don’t have to answer here."), style = body(17.sp, Palette.muted))
    Stairs(guided.degrees, playing?.cue, 270.dp, Modifier.padding(vertical = 24.dp), model::playStep, mode = guided.mode)
    Listen(tr("Riascolta", "Listen again"), playing, model)
    SecondaryButton(tr("Sentili in un’altra tonalità", "Hear them in another key"), model::changeKey, Modifier.fillMaxWidth().padding(top = 12.dp))
}

private val Examples.explanation
    get() = when (exercise) {
        Exercise.SAME -> tr("Due note possono essere identiche, oppure una può essere più alta dell’altra.", "Two notes can be identical, or one can be higher than the other.")
        Exercise.DIRECTION -> tr("Se la seconda nota è più acuta il suono sale, se è più grave scende.", "If the second note is higher the sound goes up, if it’s lower it goes down.")
        Exercise.SHAPE -> tr("Tre note disegnano una forma: conta solo se il suono sale o scende.", "Three notes draw a shape: all that matters is whether the sound goes up or down.")
        Exercise.MEMORY -> tr("Senti una breve melodia, poi una nota da sola. A volte era nella melodia, a volte no.", "You’ll hear a short melody, then a single note. Sometimes it was in the melody, sometimes not.")
        Exercise.MELODY -> tr("Senti due brevi melodie. Sono identiche, oppure cambia una nota.", "You’ll hear two short melodies. They’re identical, or one note changes.")
        Exercise.ON_BEAT -> tr("Un clic accompagna la musica. Nel primo esempio va a tempo, nel secondo no.", "A click goes along with the music. In the first example it’s on the beat, in the second it isn’t.")
        Exercise.TAP -> tr("La pulsazione è il battito regolare che fa muovere il piede. Nel primo esempio la segna il clic.", "The pulse is the regular beat that makes your foot move. In the first example the click marks it.")
        Exercise.RESOLVED -> tr("La prima melodia finisce sulla tonica. La seconda si ferma altrove e resta sospesa, come una frase a metà.", "The first melody ends at home. The second stops somewhere else and is left hanging, like half a sentence.")
        Exercise.FIND_HOME -> tr("Ascolta una melodia, poi la sua nota di casa.", "Listen to a melody, then to its home note.")
        Exercise.HOME_OR_NOT -> tr("Gli accordi fanno sentire qual è la nota di casa. L’ultima nota può essere quella, oppure volerci arrivare.", "The chords let you hear where home is. The last note can be home, or want to get there.")
        Exercise.SING -> tr("Prima ascolta dove si riposa una melodia. Poi sentirai melodie sospese e canterai tu la nota di casa.", "First listen to where a melody rests. Then you’ll hear melodies left hanging and sing the home note yourself.")
        // Hanno il loro ascolto guidato, con i gradini della scala.
        Exercise.SING_DEGREE, Exercise.NUMBER, Exercise.REBUILD, Exercise.DEGREES, Exercise.DEGREE_MELODY,
        Exercise.SCALE_DEGREES, Exercise.MISSING, Exercise.SCALE_MELODY,
        -> ""
        Exercise.PULL -> tr("Dopo ogni nota senti dove si ferma: su quella sopra o su quella sotto.", "After each note you’ll hear where it settles: on the one above or the one below.")
        Exercise.CHANGED -> tr("Senti due volte la stessa melodia, ma la seconda volta una nota è diversa. Conta in che punto si trova.", "You’ll hear the same melody twice, but the second time one note is different. Count where it is.")
        Exercise.WIDER -> tr("Tre intervalli dalla stessa nota, dal più stretto al più ampio.", "Three intervals from the same note, from the narrowest to the widest.")
        Exercise.INTERVALS_UP -> tr("Ogni intervallo ha un nome. Una canzone che contiene quel salto aiuta a ricordarlo.", "Every interval has a name. A song that contains that leap helps you remember it.")
        Exercise.INTERVALS_DOWN -> tr("Gli stessi intervalli, ma dalla nota alta a quella bassa. In discesa cambiano anche le canzoni.", "The same intervals, but from the high note to the low one. Going down, the songs change too.")
        Exercise.INTERVALS_IN_KEY -> tr("Il nome dice quanti gradi si contano, compresi i due estremi: dall’1 al 5 è una quinta.", "The name tells you how many degrees you count, including both ends: from 1 to 5 is a fifth.")
        Exercise.FIND_INTERVAL -> tr("Senti tre coppie che partono dalla stessa nota. Una sola contiene l’intervallo che cerchi: ripassa come suonano.", "You’ll hear three pairs that start from the same note. Only one contains the interval you’re looking for: refresh how they sound.")
        Exercise.INTERVALS_TOGETHER -> tr("Le due note suonano insieme. Dopo ogni coppia le senti anche una alla volta.", "The two notes play together. After each pair you’ll also hear them one at a time.")
        Exercise.CHORD_QUALITY -> tr("Due accordi dalla stessa fondamentale: cambia solo la terza, la nota in mezzo.", "Two chords on the same root: only the third changes, the note in the middle.")
        Exercise.TOP_VOICE -> tr("Quando un accordo segue l’altro, la nota più alta disegna una melodia. Dopo gli accordi la senti da sola.", "When one chord follows another, the highest notes draw a melody. After the chords you’ll hear it on its own.")
        Exercise.BASS_VOICE -> tr("Il basso è la nota più grave, quella che regge l’accordo. Dopo gli accordi lo senti da solo.", "The bass is the lowest note, the one that holds up the chord. After the chords you’ll hear it on its own.")
        Exercise.CHORDS -> tr("Qui al basso c’è sempre la fondamentale: è lei a dirti che accordo è.", "Here the root is always in the bass: it tells you which chord it is.") +
            if (items.size > 2) tr(" La novità è il IV, che si allontana dal I.", " What’s new is the IV, which moves away from the I.") else ""
        Exercise.CHORD_NOTE -> if (items.size == 4 && items.last().first.contains("V")) tr("Sempre l’1, su quattro accordi diversi: la nota è identica, ma cambia ruolo.", "Always the 1, over four different chords: the note is identical, but its role changes.")
        else tr("Lo stesso accordo al pianoforte, ogni volta con un’altra nota sopra: è la più acuta, alla chitarra elettrica.", "The same chord on the piano, each time with another note over it: the highest one, on the electric guitar.") +
            if (items.size == 4) tr(" L’ultima è estranea: non fa parte dell’accordo.", " The last one is outside: it isn’t part of the chord.") else ""
        Exercise.MODE -> tr("La stessa musica, prima in maggiore e poi in minore. Cambia soprattutto il 3, che diventa ♭3.", "The same music, first in major and then in minor. What changes most is the 3, which becomes ♭3.")
        Exercise.MINOR_DEGREES, Exercise.MINOR_MELODY -> ""
        Exercise.CHORD_TYPES -> tr("Dalla stessa fondamentale, senti le note una alla volta e poi insieme.", "From the same root, you’ll hear the notes one at a time and then together.")
        Exercise.INVERSIONS -> tr("Lo stesso accordo, ogni volta con un’altra sua nota al basso.", "The same chord, each time with another of its notes in the bass.")
        Exercise.COLOR_CHORDS -> tr("Le cifre minuscole indicano accordi minori. ", "Lowercase numerals mean minor chords. ") +
            (if (items.size > 3) tr("Il ii prepara il V, il vi somiglia al I.", "The ii leads to the V, the vi resembles home.") else if (items.first().first.startsWith("ii")) tr("Il ii somiglia al IV e di solito prepara il V.", "The ii resembles the IV and usually leads to the V.") else tr("Il vi somiglia al I, ma è più scuro.", "The vi resembles the I, but it’s darker."))
        Exercise.ENDING -> tr("Le frasi si somigliano finché non arriva l’ultimo passo: ascolta quello.", "The phrases sound alike until the last move: that’s what to listen to.") + when (items.size) {
            2 -> tr(" La prima si chiude sul I, la seconda si ferma sul V.", " The first closes on the I, the second stops on the V.")
            3 -> tr(" La novità è l’ultima: dopo il V arriva il vi al posto del I.", " The last one is new: after the V comes the vi instead of the I.")
            else -> tr(" La novità è la plagale, che arriva al I dal IV.", " The plagal one is new: it reaches the I from the IV.")
        }
        Exercise.MINOR_CHORDS -> if (items.size > 3) tr("Il i e il iv sono minori, gli altri tre sono maggiori.", "The i and the iv are minor, the other three are major.")
        else if (items.first().first.startsWith("iv")) tr("Il iv è minore e si allontana da casa. Il ♭VII è maggiore e sta un tono sotto l’1.", "The iv is minor and moves away from home. The ♭VII is major and sits a whole step below the 1.")
        else tr("In minore l’accordo di casa è i, minore. Il V è lo stesso che conosci, il ♭VI è maggiore e porta un po’ di luce.", "In minor, home is i, a minor chord. The V is the one you know, the ♭VI is major and brings in some light.")
        Exercise.COMPLETE -> tr("Questi giri si trovano in moltissime canzoni. Nelle domande manca un accordo: segui il basso per trovarlo.", "You’ll find these progressions in countless songs. In the questions one chord is missing: follow the bass to find it.") +
            if (items.first().first.startsWith("i–")) tr(" In minore l’accordo di casa è i, e ♭VI e ♭VII sono maggiori.", " In minor, home is i, and ♭VI and ♭VII are major.") else ""
        Exercise.LOOP -> tr("Tre giri che hai già sentito molte volte, nella stessa tonalità.", "Three loops you’ve heard many times, in the same key.")
        Exercise.LOOP_START -> tr("Lo stesso giro può partire da accordi diversi: l’ordine resta uguale, ma cambia l’effetto. Senti quando arriva il I, l’accordo di riposo.", "The same loop can start from different chords: the order stays the same, but the effect changes. Listen for when the I, the chord of rest, arrives.")
        Exercise.WRITE_LOOP -> tr("Ora scrivi tu il giro, un accordo alla volta. Il basso dice quasi sempre qual è.", "Now you write the loop, one chord at a time. The bass almost always tells you which one it is.")
        Exercise.THIRD_CHORD -> if (items.size > 3) tr("Il I può avere il 3 al basso, come il iii. Li distingue una nota sola: l’1 nel I, il 7 nel iii.", "The I can have the 3 in the bass, like the iii. Only one note sets them apart: the 1 in the I, the 7 in the iii.")
        else tr("Dopo ogni accordo senti il suo basso, che ti aiuta a distinguerli.", "After each chord you’ll hear its bass, which helps you tell them apart.")
        Exercise.FLAT_SEVEN_CHORD -> tr("Il V e il ♭VII riportano tutti e due al I. Nel V il 7 sale all’1 di mezzo tono; nel ♭VII il ♭7 sale di un tono, più morbido.", "The V and the ♭VII both lead back to the I. In the V, the 7 rises to the 1 by a half step; in the ♭VII, the ♭7 rises by a whole step, more softly.")
        Exercise.MISSING_CHORD -> tr("Nelle domande manca un accordo del giro: segui il basso per trovarlo.", "In the questions one chord of the loop is missing: follow the bass to find it.")
        Exercise.MINOR_OR_DOMINANT -> if (items.first().first == "ii7") tr("La stessa fondamentale con due terze diverse. Dopo l’accordo senti la terza da sola.", "The same root with two different thirds. After the chord you’ll hear the third on its own.")
        else tr("Le due fondamentali sono uguali. Nella dominante la terza è mezzo tono più alta, fuori dalla scala.", "The two roots are the same. In the dominant the third is a half step higher, outside the scale.")
        Exercise.DOMINANT_PULL -> tr("Una dominante tira verso l’accordo scritto dopo la barra, come il V tira verso il I. Nelle canzoni a volte va altrove: qui conta dove tira.", "A dominant pulls toward the chord written after the slash, the way the V pulls toward the I. In songs it sometimes goes elsewhere: here what counts is where it pulls.")
        Exercise.WRITE_DOMINANTS -> if (items.first().first.startsWith("V7/ii–V7/V")) tr("Una dominante può tirare verso un’altra dominante: V7/ii ha per basso il 6, V7/V il 2, poi arriva il V.", "A dominant can pull toward another dominant: V7/ii has the 6 in the bass, V7/V has the 2, then the V arrives.")
        else tr("Ora scrivi il giro, con una dominante al suo interno. Senti dove una nota esce dalla scala.", "Now write the loop, with a dominant inside it. Listen for where a note leaves the scale.")
        Exercise.GUITAR_CHORD -> guitar!!.key.let { key ->
            if (guitar.chords.size > 3) tr("Siamo in ${key.label()}: ecco i cinque accordi che conosci.", "We’re in ${key.label()}: here are the five chords you know.")
            else tr("Siamo in ${key.label()}. Questi tre accordi hanno una nota fuori dalla scala: il ♭VII e due dominanti.", "We’re in ${key.label()}. These three chords have a note outside the scale: the ♭VII and two dominants.")
        }
        Exercise.WRITE_GUITAR_LOOP -> when (items.first().first) {
            tr("Senza capotasto", "Without a capo") -> tr("Il capotasto alza tutte le corde. Le dita fanno le stesse forme e i numeri non cambiano: cambia solo la tonalità che si sente.", "A capo raises all the strings. Your fingers make the same shapes and the numbers don’t change: only the key you hear does.")
            else -> if (items.size > 1) tr("Un giro suonato con la chitarra. Siamo in sol: senti il numero, poi pensa all’accordo.", "A loop played on the guitar. We’re in G: hear the number, then think of the chord.")
            else tr("Lo stesso giro con un ritmo di pennate. L’accordo cambia sempre all’inizio della battuta.", "The same loop with a strumming pattern. The chord always changes at the start of the bar.")
        }
        Exercise.POWER_CHORDS -> when (items.size) {
            3 -> tr("Segui la nota più grave: ti dice dove si sposta l’accordo.", "Follow the lowest note: it tells you where the chord moves.")
            2 -> tr("Nel rock le fondamentali sono spesso anche il ♭3 e il ♭7, che sta appena sotto l’1.", "In rock the roots are often the ♭3 and the ♭7 too, which sits just below the 1.")
            else -> tr("Il ♭6 sta mezzo tono sopra il 5 e dà un colore scuro. Sulla tastiera ora resta scritto solo l’1.", "The ♭6 is a half step above the 5 and has a dark color. From now on only the 1 is written on the fretboard.")
        }
        Exercise.OUTSIDE -> tr("La musica vera a volte tocca note che non stanno nella scala. Dopo la nota senti tutta la scala: c’era o no?", "Real music sometimes touches notes that aren’t in the scale. After the note you’ll hear the whole scale: was it there or not?")
        Exercise.CHROMATIC -> tr("Tra due gradi a volte c’è una nota in più. ♭ vuol dire mezzo tono più bassa del numero, ♯ mezzo tono più alta.", "Between two degrees there’s sometimes an extra note. ♭ means a half step lower than the number, ♯ a half step higher.")
        Exercise.KEY_CHANGE -> tr("Dopo la musica senti la tonica dell’inizio e poi quella d’arrivo.", "After the music you’ll hear the home it started from, then the one it reached.")
        Exercise.NEW_KEY -> tr("Quando cambia la tonalità, la nuova tonica era già un grado della scala. Dopo la musica sali dalla vecchia tonica fino alla nuova.", "When home moves, the new note was already a degree of the scale. After the music you’ll climb from the old home to the new one.")
        Exercise.CHANGED_BAR -> tr("Una frase è divisa in battute da quattro battiti. La seconda volta cambia una nota: conta in quale battuta.", "A phrase is divided into bars of four beats. The second time one note changes: count which bar it’s in.")
        Exercise.TRANSCRIBE -> tr("Ora scrivi melodie celebri con i numeri, in maggiore o in minore. Il ritmo non conta e un numero vale in ogni ottava.", "Now you’ll write famous melodies in numbers, in major or in minor. The rhythm doesn’t matter, and a number counts in any octave.")
        Exercise.BLUES_SEVENTH -> tr("Dalla stessa nota, prima l’accordo maggiore e poi quello di settima.", "From the same note, first the major chord and then the seventh.")
        Exercise.BLUES_CHORDS -> tr("Il blues usa tre accordi, tutti di settima. Si riconoscono dal basso: dopo ogni accordo lo senti da solo.", "The blues uses three chords, all seventh chords. You can tell them by the bass: after each chord you’ll hear it on its own.")
        Exercise.TWELVE_BARS -> tr("Ascolta le tre righe in fila e senti il giro intero.", "Listen to the three rows in order and you’ll hear the whole form.")
        Exercise.SUS -> tr("Sempre sulla stessa fondamentale: cambia solo la nota tra l’1 e il 5.", "Always on the same root: only the note between the 1 and the 5 changes.") +
            if (items.size == 2) tr(" Nel sus4 il 4 prende il posto del 3.", " In the sus4, the 4 takes the place of the 3.") else tr(" Il 2 è aperto, il 3 è pieno, il 4 è teso.", " The 2 is open, the 3 is full, the 4 is tense.")
        Exercise.IN_TUNE -> tr("Senti la stessa nota tre volte: un po’ sotto, nel punto giusto e un po’ sopra. ", "You’ll hear the same note three times: a little low, right on pitch and a little high. ") +
            tr("Più la differenza è piccola, più conviene pensare agli accordi di prima.", "The smaller the difference, the more it helps to think back to the chords.")
        Exercise.CONTINUE -> tr("Nel primo esempio la melodia tace e poi arriva l’ultima nota: in mezzo la porti avanti tu. Nel secondo la senti tutta.", "In the first example the melody goes silent, then the last note plays: in between, you carry it on. In the second you’ll hear all of it.")
        // Hanno la loro tastiera da toccare.
        Exercise.FIND_NOTE, Exercise.LICK, Exercise.MAJOR_NOTE, Exercise.MAJOR_LICK, Exercise.MODE_NOTE, Exercise.MODE_PHRASE -> ""
        Exercise.BLUE_NOTE -> tr("La stessa frase, prima senza la blue note e poi con il ♭5.", "The same phrase, first without the blue note and then with the ♭5.")
        Exercise.PENTATONIC -> tr("Due scale di cinque note, sopra lo stesso accordo. La differenza più chiara è la terza: bassa nella minore, alta nella maggiore.", "Two five-note scales over the same chord. The clearest difference is the third: low in minor, high in major.")
        Exercise.BLUES_SCALES -> tr("Il ♭3 c’è in tutte e due. Nella maggiore ha accanto il 3 e il suono è più dolce, nella minore il 3 non c’è mai.", "Both have the ♭3. In major the 3 sits next to it and the sound is sweeter, in minor the 3 is never there.")
        Exercise.BENDING -> tr("Tirando la corda la nota sale. Dal 4, mezzo tono arriva al ♭5 e un tono al 5.", "Bending the string raises the note. From the 4, a half step reaches the ♭5 and a whole step the 5.")
        Exercise.MODE_COLOR -> tr("Sopra la stessa nota di fondo cambia una nota sola.", "Over the same drone, just one note changes.")
        Exercise.MODES -> tr("Un modo è una scala con un colore suo, sopra la nota di fondo. ", "A mode is a scale with its own color, over the drone. ") +
            if (items.size > 2) tr("Maggiore e misolidio hanno la terza alta, dorico e minore bassa.", "Major and Mixolydian have a high third, Dorian and minor a low one.") else tr("Dorico e misolidio differiscono solo per la terza: bassa nel dorico, alta nel misolidio.", "Dorian and Mixolydian differ only in the third: low in Dorian, high in Mixolydian.")
        Exercise.MORE_COLORS -> tr("Altre note che cambiano il colore di una scala. Senti quanto sono vicine all’1 o al 5.", "More notes that change the color of a scale. Listen to how close they are to home or to the 5.")
        Exercise.ALL_MODES -> tr("Il lidio è il più luminoso, il frigio uno dei più scuri.", "Lydian is the brightest, Phrygian one of the darkest.") + (if (items.size > 4) tr(" Il locrio non trova riposo: gli manca il 5.", " Locrian never comes to rest: it has no 5.") else "") + tr(" Cerca la nota che li distingue.", " Look for the note that tells them apart.")
        Exercise.BASS_LINE -> tr("Se segui il basso, sai già quali accordi stai sentendo. Prima senti gli accordi, poi solo la nota più grave.", "If you follow the bass, you already know which chords you’re hearing. First you’ll hear the chords, then just the lowest note.")
        Exercise.PROGRESSION -> tr("Un giro è una fila di accordi. Questi tre reggono moltissime canzoni: segui il basso per riconoscerli.", "A progression is a series of chords. These three hold up countless songs: follow the bass to recognize them.")
        Exercise.STEP -> tr("Un passo porta al grado accanto della scala. Un salto ne scavalca almeno uno.", "A step goes to the next degree of the scale. A leap skips over at least one.")
        Exercise.RHYTHM, Exercise.COMPOSE, Exercise.TAP_RHYTHM ->
            tr("Quattro clic danno il tempo, poi arrivano le note.", "Four clicks set the tempo, then the notes come.")
        Exercise.METER -> tr("Il clic più forte segna l’1. Conta quanti battiti passano prima che torni.", "The louder click marks the 1. Count how many beats go by before it comes back.")
        Exercise.LENGTH -> tr("La nota comincia su un clic: conta i clic finché smette.", "The note starts on a click: count the clicks until it stops.")
        Exercise.RESTS -> when (cells.last()) {
            Cell.REST -> tr("Anche il silenzio si conta e si scrive.", "Silence is counted and written too.")
            Cell.DOTTED -> tr("Una nota può finire anche a metà di un battito.", "A note can also end halfway through a beat.")
            else -> tr("Una tessera è larga quanto dura: la minima occupa due caselle.", "A tile is as wide as it lasts: a half note takes up two boxes.")
        }
        Exercise.SPLIT -> tr("Senti quante note passano tra un clic e l’altro.", "Listen for how many notes go by between one click and the next.")
        Exercise.GROUPS -> when (cells.last()) {
            Cell.DOTTED_EIGHTH -> tr("Una nota lunga e una brevissima: il ritmo saltella.", "One long note and one very short: the rhythm skips along.")
            Cell.SIXTEENTHS_EIGHTH -> tr("Le stesse note possono stare in un altro ordine: qui le più veloci vengono prima.", "The same notes can come in another order: here the fastest ones come first.")
            else -> tr("Un battito può mescolare note lunghe e corte. Senti dove stanno le più veloci.", "A beat can mix longer and shorter notes. Listen for where the fastest ones are.")
        }
        Exercise.COMPOUND -> tr("Conta i colpi del basso: tre per battuta in 3/4, due in 6/8.", "Count the bass strokes: three per bar in 3/4, two in 6/8.")
        Exercise.BUILD_METERS -> when {
            cells.isNotEmpty() -> tr("In 6/8 ogni battuta ha due battiti, e ogni battito tre crome.", "In 6/8 each bar has two beats, and each beat three eighth notes.")
            items.first().first == "In 3/4" -> tr("Ora il ritmo sta dentro una melodia, in un tempo o nell’altro.", "Now the rhythm sits inside a melody, in one meter or the other.")
            else -> tr("In 3/4 la battuta ha tre battiti, e il primo clic è più forte.", "In 3/4 the bar has three beats, and the first click is louder.")
        }
        Exercise.TAP_METERS -> tr("Una battuta di clic, poi il ritmo da ripetere. In 6/8 senti anche le crome, più piano.", "One bar of clicks, then the rhythm to repeat. In 6/8 you’ll hear the eighth notes too, more softly.")
        Exercise.OFFBEAT -> tr("Ascolta se le note cadono insieme al clic o a metà strada.", "Listen for whether the notes land on the click or halfway between clicks.")
        Exercise.SYNCOPATIONS -> when (cells.lastOrNull()) {
            Cell.SYNCOPATION -> tr("Quando una nota parte in levare e continua sul battito, il ritmo sembra spostarsi in avanti.", "When a note starts off the beat and carries over the next one, the rhythm seems to shift forward.")
            Cell.TIED -> tr("La sincope può stare anche a metà della battuta. Lì si scrive con un arco.", "Syncopation can also sit in the middle of the bar. There it’s written with a tie.")
            else -> tr("La stessa sincope può stare in punti diversi della battuta. Senti quale clic resta senza una nota sua.", "The same syncopation can sit in different spots of the bar. Listen for the click that gets no note of its own.")
        }
        Exercise.BUILD_SYNCOPATION -> tr("La sincope occupa due battiti, come la minima. Ora la metti in fila con le altre figure.", "The syncopation takes up two beats, like a half note. Now you’ll line it up with the other notes.")
        Exercise.TAP_GROUPS -> tr("Ascolta una battuta, poi ripetila battendo sullo schermo. Contano le distanze tra un tocco e l’altro, non la velocità.", "Listen to a bar, then repeat it by tapping the screen. What counts is the spacing between taps, not the speed.")
    }

@Composable
private fun ExamplesContent(examples: Examples, playing: Playing?, model: AppViewModel) {
    Title(examples.exercise.title, 30)
    Text(tr("${examples.explanation} Qui non devi rispondere.", "${examples.explanation} You don’t have to answer here."), style = body(17.sp, Palette.muted))
    Column(Modifier.padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (examples.exercise in setOf(Exercise.RHYTHM, Exercise.COMPOSE, Exercise.TAP_RHYTHM)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(Figure.QUARTER to tr("Semiminima", "Quarter note"), Figure.EIGHTHS to tr("Due crome", "Two eighth notes")).forEach { (figure, name) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FigureDrawing(figure, Modifier.fillMaxWidth().height(56.dp))
                        Text(name, style = body(15.sp, Palette.muted, FontWeight.SemiBold))
                    }
                }
            }
        }
        examples.items.forEachIndexed { i, (name, _) ->
            val lit = playing?.cue == i
            val cell = examples.cells.getOrNull(i)
            if (cell != null) return@forEachIndexed CellCard(cell, lit) { model.playExample(i) }
            examples.guitar?.let { guitar -> return@forEachIndexed GuitarCard(guitar.key, guitar.chords[i], guitar.leftHanded, lit) { model.playExample(i) } }
            examples.chords.getOrNull(i)?.let { return@forEachIndexed ChordCard(it, name, lit) { model.playExample(i) } }
            SecondaryButton(
                name, { model.playExample(i) }, Modifier.fillMaxWidth().heightIn(min = 64.dp), Icons.sound,
                edge = if (lit) Palette.ink else Palette.line,
            )
        }
    }
    Listen(tr("Riascolta tutto", "Hear them all again"), playing, model)
}

/** Una figura nuova: il disegno, il nome vero e che cosa vuol dire. Toccandola si ascolta. */
@Composable
private fun CellCard(cell: Cell, lit: Boolean, onClick: () -> Unit) {
    val corner = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 100.dp).clip(corner).background(Palette.card)
            .border(3.dp, if (lit) Palette.yellowDark else Palette.line, corner)
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        CellDrawing(cell, Modifier.width(76.dp).height(56.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(cell.label, style = display(19.sp))
            Text(cell.explanation, style = body(16.sp, Palette.muted))
        }
        Icon(Icons.sound, null, Modifier.size(24.dp), tint = Palette.link)
    }
}

private class Wording(val title: String, val listen: String)

private val Exercise.wording
    get() = when (this) {
        Exercise.SAME -> Wording(tr("Le due note sono uguali?", "Are the two notes the same?"), tr("Ascolta le due note", "Hear the two notes"))
        Exercise.DIRECTION -> Wording(tr("La seconda nota sale o scende?", "Does the second note go up or down?"), tr("Ascolta le due note", "Hear the two notes"))
        Exercise.MEMORY -> Wording(tr("L’ultima nota c’era nella melodia?", "Was the last note in the melody?"), tr("Melodia e nota", "Melody and note"))
        Exercise.MELODY -> Wording(tr("Le due melodie sono uguali?", "Are the two melodies the same?"), tr("Ascolta le due melodie", "Hear the two melodies"))
        Exercise.ON_BEAT -> Wording(tr("Il clic va a tempo?", "Is the click on the beat?"), tr("Musica e clic", "Music and click"))
        Exercise.RESOLVED -> Wording(tr("La melodia è tornata a casa?", "Did the melody come home?"), tr("Ascolta la melodia", "Hear the melody"))
        Exercise.HOME_OR_NOT -> Wording(tr("L’ultima nota è quella di casa?", "Is the last note home?"), tr("Tonalità e nota", "Key and note"))
        Exercise.STEP -> Wording(tr("Tra le due note c’è un passo o un salto?", "Is it a step or a leap between the two notes?"), tr("Tonalità e due note", "Key and two notes"))
        Exercise.PULL -> Wording(tr("L’ultima nota vuole salire o scendere?", "Does the last note want to go up or down?"), tr("Tonalità e nota", "Key and note"))
        Exercise.WIDER -> Wording(tr("Quale intervallo è più ampio?", "Which interval is wider?"), tr("Ascolta i due intervalli", "Hear the two intervals"))
        Exercise.CHORD_QUALITY -> Wording(tr("L’accordo è maggiore o minore?", "Is the chord major or minor?"), tr("Ascolta l’accordo", "Hear the chord"))
        Exercise.TOP_VOICE -> Wording(tr("La voce più acuta sale, resta o scende?", "Does the top voice go up, stay or go down?"), tr("Ascolta i due accordi", "Hear the two chords"))
        Exercise.BASS_VOICE -> Wording(tr("Il basso sale, resta o scende?", "Does the bass go up, stay or go down?"), tr("Ascolta i due accordi", "Hear the two chords"))
        Exercise.CHORD_NOTE -> Wording(tr("Che nota è sull’accordo?", "Which note is over the chord?"), tr("Tonalità, accordo e nota", "Key, chord and note"))
        Exercise.MODE -> Wording(tr("La tonalità è maggiore o minore?", "Is the key major or minor?"), tr("Ascolta la musica", "Hear the music"))
        Exercise.INVERSIONS -> Wording(tr("Quale nota dell’accordo sta al basso?", "Which note of the chord is in the bass?"), tr("Ascolta l’accordo", "Hear the chord"))
        Exercise.ENDING -> Wording(tr("Come finisce?", "How does it end?"), tr("Tonalità e quattro accordi", "Key and four chords"))
        Exercise.SUS -> Wording(tr("Maggiore, sus2 o sus4?", "Major, sus2 or sus4?"), tr("Tonalità e accordo", "Key and chord"))
        Exercise.OUTSIDE -> Wording(tr("C’è una nota fuori dalla scala?", "Is there a note outside the scale?"), tr("Tonalità e note", "Key and notes"))
        Exercise.KEY_CHANGE -> Wording(tr("Alla fine la tonalità è la stessa?", "Is home the same at the end?"), tr("Ascolta la musica", "Hear the music"))
        Exercise.BLUES_SEVENTH -> Wording(tr("L’accordo è maggiore o di settima?", "Is the chord major or a seventh?"), tr("Ascolta l’accordo", "Hear the chord"))
        Exercise.BLUE_NOTE -> Wording(tr("Nella frase c’è la blue note?", "Is the blue note in the phrase?"), tr("Accordo e frase", "Chord and phrase"))
        Exercise.PENTATONIC -> Wording(tr("La pentatonica è minore o maggiore?", "Is the pentatonic minor or major?"), tr("Accordo e frase", "Chord and phrase"))
        Exercise.BLUES_SCALES -> Wording(tr("La scala blues è minore o maggiore?", "Is the blues scale minor or major?"), tr("Accordo e frase", "Chord and phrase"))
        Exercise.BENDING -> Wording(tr("Di quanto sale la nota tirata?", "How far up does the bent note go?"), tr("Ascolta il bending", "Hear the bend"))
        Exercise.METER -> Wording(tr("In quanto si conta questa musica?", "What do you count this music in?"), tr("Ascolta la musica", "Hear the music"))
        Exercise.COMPOUND -> Wording(tr("La musica è in 3/4 o in 6/8?", "Is the music in 3/4 or 6/8?"), tr("Ascolta la musica", "Hear the music"))
        Exercise.OFFBEAT -> Wording(tr("Le note sono sul battito o in levare?", "Are the notes on or off the beat?"), tr("Ascolta le note", "Hear the notes"))
        Exercise.IN_TUNE -> Wording(tr("L’ultima nota è intonata?", "Is the last note in tune?"), tr("Tonalità e nota", "Key and note"))
        Exercise.CONTINUE -> Wording(tr("È la fine giusta?", "Is it the right ending?"), tr("Tonalità e melodia", "Key and melody"))
        else -> Wording(title, tr("Ascolta", "Listen"))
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
        Option.FOREIGN -> Icons.outside
        Option.PERFECT, Option.PLAGAL -> Icons.home
        Option.HALF, Option.DECEPTIVE -> Icons.move
        Option.INSIDE -> Icons.scale
        Option.OUTSIDE -> Icons.outside
        Option.SAME_KEY -> Icons.home
        Option.NEW_KEY -> Icons.move
        Option.SEVENTH -> Icons.seventh
        Option.SUS2 -> Icons.down
        Option.SUS4 -> Icons.up
        Option.BLUE -> Icons.blue
        Option.NOT_BLUE -> Icons.close
        Option.HALF_STEP -> Icons.halfBend
        Option.WHOLE_STEP -> Icons.bend
        Option.THREE -> Icons.three
        Option.FOUR -> Icons.four
        Option.THREE_FOUR -> Icons.threeFour
        Option.SIX_EIGHT -> Icons.sixEight
        Option.ON_CLICK -> Icons.onClick
        Option.OFF_CLICK -> Icons.offClick
        Option.FLAT -> Icons.down
        Option.TUNED -> Icons.check
        Option.SHARP -> Icons.up
    }

/** Che cosa vuol dire, per le parole che forse non si conoscono. */
private val Option.hint
    get() = when (this) {
        Option.FLAT -> tr("più bassa", "too low")
        Option.TUNED -> tr("giusta", "just right")
        Option.SHARP -> tr("più alta", "too high")
        else -> null
    }

/** Con tre risposte, oltre queste lettere il pulsante è più largo degli altri. */
private const val LONG_LABEL = 9

@Composable
private fun OptionContent(asking: Asking, question: OptionQuestion, playing: Playing?, model: AppViewModel) {
    val wording = question.exercise.wording
    Title(if (question is OffbeatQuestion && question.before.isNotEmpty()) tr("L’ultima nota è sul battito o in levare?", "Is the last note on or off the beat?") else wording.title)
    Listen(wording.listen, playing, model)
    val answered = asking.feedback != null
    if (question is ContinueQuestion) ImaginedMelody(question, answered, playing)
    if (question is InTuneQuestion) Tuner(question, answered, playing)
    if (question is InversionQuestion) AidText(tr("Tocca il nome della nota più grave. La fondamentale è quella che dà il nome all’accordo.", "Tap the name of the lowest note. The root is the one that gives the chord its name."))
    if (asking.aidVisible) OptionAid(question, answered, playing, model)
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        question.options.forEach { option ->
            val corner = RoundedCornerShape(22.dp)
            Column(
                Modifier
                    .weight(if (question.options.size > 2 && option.label.length > LONG_LABEL) 1.5f else 1f)
                    .heightIn(min = 112.dp)
                    .clip(corner)
                    .background(if (option == asking.selection) Palette.selected else Palette.card)
                    .border(3.dp, optionBorder(option, asking, Palette.line), corner)
                    .selectable(option == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(option) }
                    .padding(horizontal = if (question.options.size > 2) 4.dp else 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                Icon(option.icon, null, Modifier.size(32.dp), tint = Palette.link)
                if (question.options.size > 2) {
                    // Una parola sola in poco spazio: se non ci sta si rimpicciolisce, invece di spezzarsi.
                    BasicText(option.label, style = display(19.sp), maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(10.sp, 19.sp, 1.sp))
                    option.hint?.let { Text(it, style = body(14.sp, Palette.muted), maxLines = 1) }
                } else {
                    Text(option.label, style = display(21.sp), textAlign = TextAlign.Center)
                }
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
        // Le sue risposte sono già il disegno.
        is ContinueQuestion, is ChordNoteQuestion, is EndingQuestion, is SusQuestion -> {}
        is InTuneQuestion -> if (!answered) AidText(tr("Dopo la nota ne senti una intonata: è uguale, o si sposta?", "After the note you’ll hear one that’s in tune: is it the same, or does it move?"))
        is SameQuestion -> NoteDrawing(listOf(question.first, question.second), answered, playing, connected = false)
        is DirectionQuestion -> NoteDrawing(listOf(question.first, question.second), answered, playing)
        is MemoryQuestion -> NoteDrawing(question.notes + question.probe, answered, playing, connected = false)
        is MelodyQuestion -> if (answered) {
            NoteDrawing(question.first + question.second, true, playing, split = question.first.size)
        } else {
            VersionButtons(model)
        }
        is BeatQuestion -> if (!answered) Pulse(playing, 64.dp, Modifier.padding(top = 18.dp))
        is MeterQuestion -> if (!answered) {
            AidText(tr("La luce si accende sull’1 di ogni battuta: quanti battiti passano prima che torni?", "The light comes on at the 1 of each bar: how many beats go by before it comes back?"))
            Pulse(playing, 64.dp, Modifier.padding(top = 14.dp))
        } else if (playing?.clip == Clip.MINE || playing?.clip == Clip.RIGHT) {
            val right = question.tune.count
            BeatRow(if (playing.clip == Clip.MINE) 7 - right else right, Modifier.padding(top = 18.dp), numbered = true) { it == playing.cue }
        }
        is CompoundQuestion -> if (!answered) {
            AidText(tr("Il basso è più forte e la luce lo segue: due o tre colpi prima che si ricominci?", "The bass is louder and the light follows it: two or three strokes before it starts over?"))
            Pulse(playing, 64.dp, Modifier.padding(top = 14.dp))
        } else if (playing?.clip == Clip.MINE || playing?.clip == Clip.RIGHT) {
            val shown = if (playing.clip == Clip.RIGHT) question.meter else Meter.entries.first { it != question.meter }
            BeatRow(shown.beats, Modifier.padding(top = 18.dp), numbered = true) { it == playing.cue }
        }
        is OffbeatQuestion -> if (!answered) {
            AidText(tr("La luce si accende a ogni clic: la nota arriva insieme alla luce o dopo?", "The light comes on at every click: does the note come with the light or after it?"))
            Pulse(playing, 64.dp, Modifier.padding(top = 14.dp))
        }
        is ResolvedQuestion -> if (!answered) AidText(tr("Dopo la melodia senti la nota di casa: è la stessa su cui si era fermata?", "After the melody you’ll hear the home note: is it the one the melody stopped on?"))
        is WiderQuestion -> NoteDrawing(question.notes, answered, playing, split = 2)
        is StepQuestion -> NoteDrawing(listOf(question.note(question.first), question.note(question.second)), answered, playing)
        is PullQuestion -> if (!answered) AidText(tr("Dopo la nota senti il passo che la porta a fermarsi: va in su o in giù?", "After the note you’ll hear the step that lets it settle: does it go up or down?"))
        is ChordQualityQuestion ->
            if (answered) NoteDrawing(question.notes, true, playing, connected = false)
            else AidText(tr("Dopo l’accordo senti solo la prima nota e la terza: più lontane è maggiore, più vicine è minore.", "After the chord you’ll hear just the root and the third: farther apart is major, closer is minor."))
        is VoiceQuestion -> NoteDrawing(question.notes, answered, playing)
        is ModeQuestion -> if (!answered) AidText(tr("Dopo la musica senti l’1 e il 3: più lontani è maggiore, più vicini è minore.", "After the music you’ll hear the 1 and the 3: farther apart is major, closer is minor."))
        is InversionQuestion -> if (!answered) AidText(tr("Dopo senti lo stesso accordo con la fondamentale al basso: il basso è rimasto lì, o è sceso?", "Then you’ll hear the same chord with the root in the bass: did the bass stay there, or go down?"))
        is OutsideQuestion ->
            if (answered) { if (question.notes.size > 1) NoteDrawing(question.notes, true, playing) } else AidText(tr("Dopo la nota senti tutta la scala: la ritrovi?", "After the note you’ll hear the whole scale: can you find it there?"))
        is KeyChangeQuestion -> if (!answered) AidText(tr("Dopo la musica senti la tonica dell’inizio e poi quella della fine: sono la stessa nota?", "After the music you’ll hear the home from the start, then the one from the end: are they the same note?"))
        is SeventhQuestion -> if (!answered) AidText(tr("Dopo l’accordo senti l’1 e il ♭7: il ♭7 c’era già?", "After the chord you’ll hear the 1 and the ♭7: was the ♭7 already there?"))
        is BlueNoteQuestion -> if (!answered) AidText(tr("Dopo senti la frase senza blue note: è uguale a prima?", "Then you’ll hear the phrase without the blue note: is it the same as before?"))
        is PentatonicQuestion -> if (!answered) AidText(tr("Dopo la frase senti solo l’1 e la terza: più vicini è minore, più lontani è maggiore.", "After the phrase you’ll hear just the 1 and the third: closer is minor, farther apart is major."))
        is BluesScaleQuestion -> if (!answered) AidText(tr("Dopo la frase senti il ♭3 da solo: se sale al 3 è maggiore, se scende all’1 è minore.", "After the phrase you’ll hear the ♭3 on its own: if it rises to the 3 it’s major, if it falls to the 1 it’s minor."))
        is BendingQuestion -> if (!answered) AidText(tr("Dopo senti la nota di partenza e quella d’arrivo.", "Then you’ll hear the starting note and the one it reaches."))
        is HomeOrNotQuestion -> if (!answered) AidText(tr("Dopo la nota senti la strada fino a casa. Se era già la nota di casa, si ripete soltanto.", "After the note you’ll hear the way home. If it was already home, it just repeats."))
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
            .padding(horizontal = 20.dp).semantics { contentDescription = tr("Le note alla loro altezza", "The notes at their heights") },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        heights.chunked(split).forEachIndexed { i, part ->
            val from = i * split
            MelodyLine(
                part, cue?.minus(from)?.takeIf { it in part.indices }, Modifier.weight(1f).fillMaxHeight(),
                // Finché suona la prima metà, della seconda non si vede niente.
                drawnUpTo = (last - from).coerceAtLeast(-1), connected = connected,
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
    Title(tr("Batti il tempo con la musica", "Tap the beat along with the music"))
    Listen(tr("Ricomincia la musica", "Restart the music"), playing, model)
    val answered = asking.feedback != null
    TapArea(if (answered) 180.dp else 320.dp, tr("Batti qui a ogni pulsazione", "Tap here on every beat"), model) {
        // Senza aiuto il cerchio resta fermo.
        Pulse(playing.takeIf { asking.aidVisible || answered }, 150.dp) {
            Text(if (taps == 0) tr("Batti qui", "Tap here") else "$taps", style = display(if (taps == 0) 24.sp else 44.sp, if (playing.takeIf { asking.aidVisible || answered }?.cue != null) Palette.onTile else Palette.ink))
        }
    }
    if (!answered) {
        TapHint(
            if (listening || taps == 0) tr("Ascolta, poi tocca a ogni pulsazione per ${TapQuestion.TAPS} volte.", "Listen, then tap on every beat, ${TapQuestion.TAPS} times.") else tr("La musica è finita. Tocca per ricominciare.", "The music is over. Tap to start again."),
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
        Text(tr("Non posso battere il tempo", "I can’t tap the beat"), style = body(15.sp, Palette.muted, FontWeight.SemiBold))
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
            .background(Palette.card)
            .border(3.dp, Palette.line, RoundedCornerShape(28.dp))
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
                onClick { model.tap(uptimeMillis()); true }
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
private fun TapRhythmContent(asking: Asking, question: RepeatQuestion, playing: Playing?, model: AppViewModel) {
    val taps = (asking.selection as? List<*>)?.size ?: 0
    val listening = playing != null && playing.cue != Bar.OVER
    val answered = asking.feedback != null
    Title(
        if (question is TapMetersQuestion) question.bar.meter.label.let { tr("Ascolta e ripeti il ritmo in $it", "Listen and repeat the rhythm in $it") }
        else tr("Ascolta il ritmo, poi ripetilo", "Listen to the rhythm, then repeat it"),
    )
    Listen(tr("Riascolta il ritmo", "Hear the rhythm again"), playing, model)
    if (asking.aidVisible || answered) {
        val beat = playing?.takeIf { it.clip != Clip.MINE }?.cue
        RhythmCard {
            when (question) {
                is TapRhythmQuestion -> RhythmDrawing(question.answer, beat)
                is TapGroupsQuestion -> CellRow(question.answer, beat)
                is TapMetersQuestion -> CellRow(question.answer, beat, bar = question.bar.meter.beats)
            }
        }
    }
    TapArea(if (answered) 120.dp else 240.dp, tr("Batti qui il ritmo", "Tap the rhythm here"), model) {
        val ready = !listening && !answered
        Box(
            Modifier.size(if (answered) 90.dp else 150.dp).clip(CircleShape).background(if (ready) Palette.yellow else Palette.line)
                .border(4.dp, if (ready) Palette.yellowDark else Palette.lineStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (taps > 0) "$taps" else if (listening) tr("Ascolta", "Listen") else tr("Batti qui", "Tap here"),
                style = display(if (taps > 0) 40.sp else 22.sp, if (ready) Palette.onTile else Palette.ink),
            )
        }
    }
    if (!answered) TapHint(
        (if (question is TapMetersQuestion) tr("Una battuta di clic, poi il ritmo.", "One bar of clicks, then the rhythm.") else tr("Quattro clic, poi il ritmo.", "Four clicks, then the rhythm.")) +
            tr(" Quando finisce, batti ogni nota che hai sentito.", " When it ends, tap every note you heard."),
        model,
    )
}

@Composable
private fun RhythmCard(content: @Composable () -> Unit) {
    val corner = RoundedCornerShape(22.dp)
    Box(Modifier.padding(top = 14.dp).fillMaxWidth().clip(corner).background(Palette.card).border(3.dp, Palette.line, corner).padding(8.dp)) { content() }
}

@Composable
private fun RhythmContent(asking: Asking, question: RhythmQuestion, playing: Playing?, model: AppViewModel) {
    Title(tr("Quale ritmo hai sentito?", "Which rhythm did you hear?"))
    Listen(tr("Ascolta il ritmo", "Hear the rhythm"), playing, model)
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
                    .background(if (rhythm == asking.selection) Palette.selected else Palette.card)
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
    Title(tr("Componi il ritmo che senti", "Build the rhythm you hear"))
    Listen(tr("Ascolta il ritmo", "Hear the rhythm"), playing, model)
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
            val name = when (figure) { null -> tr("vuoto", "empty"); Figure.QUARTER -> tr("una nota", "one note"); Figure.EIGHTHS -> tr("due note", "two notes") }
            val corner = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(88.dp)
                    .clip(corner)
                    .background(if (lit) Palette.yellow else Palette.card)
                    .border(3.dp, border, corner)
                    .clickable(enabled = !answered && placed.isNotEmpty(), role = Role.Button, onClick = model::removeTile)
                    .semantics { contentDescription = tr("Battito ${i + 1}: $name", "Beat ${i + 1}: $name") }
                    .padding(8.dp, 16.dp),
            ) { if (figure != null) FigureDrawing(figure, Modifier.fillMaxWidth().fillMaxHeight(), if (lit) Palette.onTile else Palette.ink) }
        }
    }
    Row(Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(Figure.QUARTER to tr("Una nota", "One note"), Figure.EIGHTHS to tr("Due note", "Two notes")).forEach { (figure, name) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .raised(Palette.card, Palette.lineStrong, 22.dp, 5.dp)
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
            tr("Una tessera per ogni battito. Tocca una casella per togliere l’ultima.", "One tile for each beat. Tap a box to remove the last one."),
            style = body(15.sp, Palette.muted), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

/** I battiti in fila; [lit] dice quali sono accesi. */
@Composable
internal fun BeatRow(beats: Int, modifier: Modifier = Modifier, numbered: Boolean = false, lit: (Int) -> Boolean) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(beats) { i ->
            val corner = RoundedCornerShape(14.dp)
            Box(
                Modifier.weight(1f).height(if (numbered) 52.dp else 28.dp).clip(corner).background(if (lit(i)) Palette.yellow else Palette.card)
                    .border(3.dp, if (lit(i)) Palette.yellowDark else Palette.line, corner),
                contentAlignment = Alignment.Center,
            ) { if (numbered) Text("${i + 1}", style = display(22.sp, if (lit(i)) Palette.onTile else Palette.ink)) }
        }
    }
}

@Composable
private fun LengthContent(asking: Asking, question: LengthQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(if (question.before.isEmpty()) tr("Quanti battiti dura la nota?", "How many beats does the note last?") else tr("Quanti battiti dura l’ultima nota?", "How many beats does the last note last?"))
    Listen(if (question.before.isEmpty()) tr("Ascolta la nota", "Hear the note") else tr("Ascolta la melodia", "Hear the melody"), playing, model)
    if (asking.aidVisible || answered) {
        // Restano accesi tutti i battiti già passati, così si contano anche alla fine.
        val beat = playing?.cue
        BeatRow(4, Modifier.padding(top = 18.dp)) { beat != null && it <= beat }
    }
    Row(Modifier.padding(top = 18.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        question.choices.forEach { beats ->
            val corner = RoundedCornerShape(22.dp)
            val cell = Cell.lasting(beats)
            val count = if (beats == 1) tr("1 battito", "1 beat") else tr("$beats battiti", "$beats beats")
            Column(
                Modifier.weight(1f).clip(corner)
                    .background(if (beats == asking.selection) Palette.selected else Palette.card)
                    .border(3.dp, optionBorder(beats, asking, Palette.line), corner)
                    .selectable(beats == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(beats) }
                    .semantics(mergeDescendants = true) { contentDescription = "$count, ${cell.label.midSentence()}" }
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("$beats", style = display(34.sp))
                CellDrawing(cell, Modifier.fillMaxWidth().height(44.dp), Palette.link)
            }
        }
    }
}

/** Tra una battuta e l'altra. */
@Composable
private fun BarLine(height: Dp = 88.dp) = Box(Modifier.width(3.dp).height(height).background(Palette.lineStrong))

@Composable
private fun RestsContent(asking: Asking, question: CellsQuestion, playing: Playing?, model: AppViewModel) {
    val placed = (asking.selection as? List<*>).orEmpty().filterIsInstance<Cell>()
    val answered = asking.feedback != null
    val total = question.answer.beats
    val meter = (question as? BuildMetersQuestion)?.bar?.meter
    Title(if (meter == null) tr("Componi il ritmo che senti", "Build the rhythm you hear") else tr("Componi il ritmo in ${meter.label}", "Build the rhythm in ${meter.label}"))
    Listen(tr("Ascolta il ritmo", "Hear the rhythm"), playing, model)
    val comparing = answered && playing?.clip == Clip.RIGHT
    val shown = if (comparing) question.answer else placed
    val beat = playing?.takeIf { it.clip != Clip.SINGLE && (asking.aidVisible || answered) }?.cue
    val corner = RoundedCornerShape(22.dp)
    Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        var start = 0
        shown.forEachIndexed { i, cell ->
            val from = start
            if (meter != null && from == meter.beats) BarLine()
            start += cell.beats
            val lit = beat != null && beat in from until start
            val border = when {
                lit -> Palette.yellowDark
                answered && !comparing -> if (placed.take(i + 1) == question.answer.take(i + 1)) Palette.good else Palette.bad
                else -> Palette.lineStrong
            }
            Box(
                Modifier.weight(cell.beats.toFloat()).height(88.dp).clip(corner).background(if (lit) Palette.yellow else Palette.card).border(3.dp, border, corner)
                    .clickable(enabled = !answered, role = Role.Button, onClick = model::removeTile)
                    .semantics { contentDescription = tr("Battito ${from + 1}: ${cell.inSentence}", "Beat ${from + 1}: ${cell.inSentence}") }
                    .padding(8.dp, 14.dp),
            ) { CellDrawing(cell, Modifier.fillMaxSize(), if (lit) Palette.onTile else Palette.ink) }
        }
        for (i in start until total) {
            if (meter != null && i == meter.beats) BarLine()
            Box(
                Modifier.weight(1f).height(88.dp).clip(corner).background(if (beat == i) Palette.yellow else Palette.card)
                    .border(3.dp, if (beat == i) Palette.yellowDark else Palette.lineStrong, corner)
                    .semantics { contentDescription = tr("Battito ${i + 1}: vuoto", "Beat ${i + 1}: empty") },
            )
        }
    }
    // Prima le tessere da un battito, sotto quelle da due.
    Column(Modifier.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        question.tiles.groupBy { it.beats }.values.forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { cell ->
                    val fits = placed.beats + cell.beats <= total || answered
                    Column(
                        Modifier.weight(1f).fillMaxHeight().alpha(if (fits) 1f else 0.4f).clip(corner).raised(Palette.card, Palette.lineStrong, 22.dp, 5.dp)
                            .clickable(enabled = fits, role = Role.Button) { model.addTile(cell) }
                            .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        CellDrawing(cell, Modifier.fillMaxWidth().height(46.dp))
                        Text(cell.label, style = display(16.sp), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
    if (!answered) {
        Text(
            when (meter) {
                null -> tr("Riempi quattro battiti.", "Fill four beats.")
                Meter.THREE_FOUR -> tr("Riempi una battuta di tre battiti.", "Fill one bar of three beats.")
                Meter.SIX_EIGHT -> tr("Riempi due battute di due battiti.", "Fill two bars of two beats.")
            } + tr(" Tocca il ritmo per togliere l’ultima tessera.", " Tap the rhythm to remove the last tile."),
            style = body(15.sp, Palette.muted), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

/** Una battuta, con le figure larghe quanto durano e accesa quella che suona nel battito [active]. Dopo [bar] battiti comincia un’altra battuta. */
@Composable
internal fun CellRow(cells: List<Cell>, active: Int?, modifier: Modifier = Modifier, bar: Int = cells.beats) {
    Row(modifier.semantics { contentDescription = cells.joinToString(", ") { it.inSentence } }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        var start = 0
        cells.forEach { cell ->
            val lit = active != null && active in start until start + cell.beats
            if (start == bar) BarLine(60.dp)
            start += cell.beats
            Box(
                Modifier.weight(cell.beats.toFloat()).height(60.dp).clip(RoundedCornerShape(14.dp)).background(if (lit) Palette.yellow else Color.Transparent).padding(4.dp, 9.dp),
            ) { CellDrawing(cell, Modifier.fillMaxSize(), if (lit) Palette.onTile else Palette.ink) }
        }
    }
}

@Composable
private fun SyncopationContent(asking: Asking, question: SyncopationQuestion, playing: Playing?, model: AppViewModel) {
    Title(tr("Quale ritmo hai sentito?", "Which rhythm did you hear?"))
    Listen(tr("Ascolta il ritmo", "Hear the rhythm"), playing, model)
    val answered = asking.feedback != null
    Column(Modifier.padding(top = 18.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        question.choices.forEach { cells ->
            // Come aiuto si accende il battito che suona in tutti i disegni; nel confronto solo nel ritmo che si sente.
            val lit = when {
                !answered -> asking.aidVisible
                playing?.clip == Clip.MINE -> cells == asking.selection
                else -> cells == question.answer
            }
            val corner = RoundedCornerShape(22.dp)
            CellRow(
                cells, playing?.cue?.takeIf { lit },
                Modifier.fillMaxWidth().clip(corner)
                    .background(if (cells == asking.selection) Palette.selected else Palette.card)
                    .border(3.dp, optionBorder(cells, asking, Palette.line), corner)
                    .selectable(cells == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(cells) }
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun GroupContent(asking: Asking, question: GroupQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    val split = question.exercise == Exercise.SPLIT
    val beat = tr(listOf("primo", "secondo", "terzo", "quarto")[question.at], listOf("first", "second", "third", "fourth")[question.at])
    Title(
        if (!split) tr("Quale gruppo c’è nel $beat battito?", "Which group is on the $beat beat?")
        else if (question.template.any { it == Cell.QUARTER }) tr("In quante note si divide il $beat battito?", "How many notes is the $beat beat split into?")
        else tr("In quante note si divide il battito?", "How many notes is the beat split into?"),
    )
    Listen(tr("Ascolta il ritmo", "Hear the rhythm"), playing, model)
    if (split) {
        if (asking.aidVisible) NoteDots(question, answered, playing?.takeIf { it.clip == Clip.QUESTION && !answered }?.cue)
        Row(Modifier.padding(top = 18.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            question.choices.forEach { cell -> GroupButton(cell, asking, Modifier.weight(1f), number = cell.notes.size, model) }
        }
    } else {
        HiddenBeat(asking, question, playing)
        Column(Modifier.padding(top = 22.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            question.choices.chunked(2).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { cell -> GroupButton(cell, asking, Modifier.weight(1f).fillMaxHeight(), number = null, model) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Un punto per ogni nota del battito: compaiono mentre si sentono. */
@Composable
private fun NoteDots(question: GroupQuestion, complete: Boolean, cue: Int?) {
    var reached by remember(question) { mutableIntStateOf(-1) }
    LaunchedEffect(cue) { if (cue != null) reached = maxOf(reached, cue) }
    val shown = if (complete) question.answer.notes.size else reached + 1
    Row(
        Modifier.padding(top = 18.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(18.dp)).background(Palette.line)
            .semantics { contentDescription = tr("Un punto per ogni nota", "One dot for each note") },
        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(shown) { Box(Modifier.size(18.dp).clip(CircleShape).background(if (it == cue) Palette.yellowDark else Palette.ink)) }
    }
}

/** La battuta, con un punto interrogativo sul battito da riconoscere. Nel confronto mostra il ritmo che si sente. */
@Composable
private fun HiddenBeat(asking: Asking, question: GroupQuestion, playing: Playing?) {
    val cells = question.cells(if (playing?.clip == Clip.MINE) asking.selection as? Cell ?: question.answer else question.answer)
    Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.forEachIndexed { i, cell ->
            val hidden = i == question.at && asking.feedback == null
            val lit = playing?.cue == i
            val corner = RoundedCornerShape(20.dp)
            Box(
                Modifier.weight(1f).height(80.dp).clip(corner).background(if (lit) Palette.yellow else Palette.card)
                    .border(3.dp, if (lit) Palette.yellowDark else if (i == question.at) Palette.link else Palette.line, corner)
                    .semantics(mergeDescendants = true) {
                        contentDescription = if (hidden) tr("Battito ${i + 1}: da riconoscere", "Beat ${i + 1}: the one to recognize") else tr("Battito ${i + 1}: ${cell.inSentence}", "Beat ${i + 1}: ${cell.inSentence}")
                    }
                    .padding(6.dp, 16.dp),
                contentAlignment = Alignment.Center,
            ) { if (hidden) Text("?", style = display(32.sp, Palette.link)) else CellDrawing(cell, Modifier.fillMaxSize(), if (lit) Palette.onTile else Palette.ink) }
        }
    }
}

/** Una figura tra cui scegliere, con il suo nome o con quante note ha. */
@Composable
private fun GroupButton(cell: Cell, asking: Asking, modifier: Modifier, number: Int?, model: AppViewModel) {
    val corner = RoundedCornerShape(22.dp)
    Column(
        modifier.clip(corner)
            .background(if (cell == asking.selection) Palette.selected else Palette.card)
            .border(3.dp, optionBorder(cell, asking, Palette.line), corner)
            .selectable(cell == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(cell) }
            .semantics(mergeDescendants = true) { contentDescription = if (number == null) cell.label else "$number, ${cell.label.midSentence()}" }
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (number != null) Text("$number", style = display(34.sp))
        CellDrawing(cell, Modifier.fillMaxWidth().height(if (number == null) 54.dp else 44.dp), if (number == null) Palette.ink else Palette.link)
        if (number == null) Text(cell.label, style = display(16.sp), textAlign = TextAlign.Center)
    }
}

@Composable
private fun FindHomeContent(asking: Asking, question: FindHomeQuestion, playing: Playing?, model: AppViewModel) {
    Title(tr("Qual è la nota di casa?", "Which note is home?"))
    Listen(tr("Melodia e tre note", "Melody and three notes"), playing, model)
    Text(
        if (asking.aidVisible && asking.feedback == null) tr("In sottofondo senti sempre la nota di casa: quale delle tre è la stessa?", "The home note plays in the background all along: which of the three is the same?")
        else tr("Dopo la melodia le tre note si accendono una alla volta.", "After the melody the three notes light up one at a time."),
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    ThreeChoices(listOf(tr("Prima", "First"), tr("Seconda", "Second"), tr("Terza", "Third")), asking, playing, Icons.home, model)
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
                    .background(if (lit) Palette.yellow else Palette.card)
                    .border(3.dp, optionBorder(i, asking, if (lit) Palette.yellowDark else Palette.line), corner)
                    .selectable(i == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(i) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                val right = asking.feedback != null && i == asking.question.answer
                Icon(if (right) rightIcon else Icons.note, null, Modifier.size(32.dp), tint = if (lit) Palette.onTile else Palette.link)
                Text(label, style = display(17.sp, if (lit) Palette.onTile else Palette.ink), textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SingContent(asking: Asking, playing: Playing?, model: AppViewModel) {
    val voice = model.voice
    Title(tr("Canta la nota di casa", "Sing the home note"))
    Listen(tr("Ascolta la melodia", "Hear the melody"), playing, model)
    Text(
        when {
            asking.feedback != null -> tr("La linea gialla è la nota di casa, quella blu è la tua voce.", "The yellow line is home, the blue one is your voice.")
            voice.listening -> tr("Ora tocca a te: canta la nota di casa e tienila, nell’ottava che preferisci.", "Now it’s your turn: sing home and hold the note, in whichever octave you like.")
            else -> tr("La melodia resta sospesa. Quando finisce, canta la nota su cui si riposerebbe.", "The melody is left hanging. When it ends, sing the note it would rest on.")
        },
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    VoiceDrawing(
        asking, model, -7.0, 7.0, tr("Altezza della voce rispetto alla nota di casa", "Height of your voice compared to home"),
        listOf(VoiceLine(0.0, null, Palette.yellow, target = true)),
    )
    SingingChoices(asking, model)
}

/** Bordo di un'opzione: scelta, giusta o sbagliata. */
internal fun optionBorder(option: Any, asking: Asking, idle: Color): Color = outcomeBorder(option, asking, idle, Palette.good, Palette.bad)

/** Lo stesso per una tessera colorata, da usare con [tileBorder]. */
internal fun tileOptionBorder(option: Any, asking: Asking, idle: Color = Color.Transparent): Color = outcomeBorder(option, asking, idle, Palette.goodOnTile, Palette.badOnTile)

private fun outcomeBorder(option: Any, asking: Asking, idle: Color, good: Color, bad: Color) = when {
    asking.feedback != null && option == asking.question.answer -> good
    asking.feedback != null && option == asking.selection -> bad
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
    Title(tr("Che forma ha la melodia?", "What shape is the melody?"))
    Listen(tr("Ascolta le tre note", "Hear the three notes"), playing, model)
    val showLine = asking.aidVisible && asking.feedback == null
    if (showLine) {
        val low = question.notes.min()
        val span = question.notes.max() - low
        val cue = playing?.takeIf { it.clip == Clip.QUESTION }?.cue
        MelodyLine(
            question.notes.map { (it - low).toFloat() / span }, cue,
            Modifier.padding(top = 12.dp).fillMaxWidth().height(84.dp).clip(RoundedCornerShape(18.dp)).background(Palette.line)
                .padding(horizontal = 40.dp).semantics { contentDescription = tr("Il disegno segue le note che senti", "The drawing follows the notes you hear") },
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
                            .background(if (shape == asking.selection) Palette.selected else Palette.card)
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
    Title(tr("Se l’1 è la nota di casa, che numero è l’ultima?", "If 1 is home, which number is the last note?"))
    Listen(tr("Tonalità e nota", "Key and note"), playing, model)
    if (asking.feedback == null) {
        AidText(
            if (asking.aidVisible) tr("Gli accordi ti fanno sentire l’1, poi arriva la nota. Dopo senti le distanze dall’1, una alla volta: quale riconosci?", "The chords let you hear the 1, then comes the note. After that you’ll hear the distances from the 1, one at a time: which one do you recognize?")
            else tr("Gli accordi ti fanno sentire l’1. Tocca la nota che viene dopo: è una di quelle colorate.", "The chords let you hear the 1. Tap the note that comes after them: it’s one of the colored ones."),
        )
    }
    ScaleChoices(question.choices, asking, playing?.cue, model, question.mode)
}

/**
 * Tutta la scala: si risponde toccando uno dei gradi colorati, e un tocco basta. Gli altri sono grigi, ma si vede dove stanno.
 * Dopo la risposta ogni grado si può ascoltare.
 */
@Composable
internal fun ScaleChoices(choices: List<Degree>, asking: Asking, cue: Int?, model: AppViewModel, mode: Mode = Mode.MAJOR) {
    val answered = asking.feedback != null
    val height = if (answered) 170.dp else 240.dp
    // Nel primo gradino devono starci il numero e, sotto, la casa.
    val lowest = maxOf(height * 0.34f, 68.dp)
    Row(
        Modifier.padding(top = 18.dp).fillMaxWidth().height(height).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom,
    ) {
        for (step in 0..7) {
            val degree = Degree.at(step)
            // La nota di casa in cima non è una risposta: l'1 si tocca in basso.
            val choice = step < 7 && degree in choices
            val shape = RoundedCornerShape(10.dp, 10.dp, 5.dp, 5.dp)
            val name = mode.names.withArticle(degree) + if (step == 7) tr(" in alto", " up high") else ""
            val edge = if (cue == step) Palette.ink else if (choice) tileOptionBorder(degree, asking) else Color.Transparent
            Column(
                Modifier.weight(1f).height(lowest + (height - lowest) * step / 7).clip(shape).background(if (choice) degree.color else Palette.line)
                    .tileBorder(4.dp, edge, shape)
                    .then(
                        when {
                            answered -> Modifier.clickable(onClickLabel = tr("Ascolta", "Listen"), role = Role.Button) { model.playStep(step) }
                            choice -> Modifier.selectable(degree == asking.selection, role = Role.RadioButton) { model.select(degree) }
                            else -> Modifier
                        },
                    )
                    .semantics { contentDescription = name }.padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val color = if (choice) Palette.onTile else Palette.muted
                Text(mode.names.short(degree), style = display(22.sp, color), maxLines = 1, softWrap = false)
                if (degree == Degree.ONE) Icon(Icons.home, null, Modifier.size(18.dp), tint = color)
            }
        }
    }
}

@Composable
private fun MissingContent(asking: Asking, question: MissingQuestion, playing: Playing?, model: AppViewModel) {
    Title(tr("Quale nota manca nella scala?", "Which note is missing from the scale?"))
    Listen(tr("Tonalità e scala", "Key and scale"), playing, model)
    // Vedere la scala accendersi dice quale grado manca: prima della risposta è un aiuto.
    ScaleChoices(question.choices, asking, playing?.cue.takeIf { asking.aidVisible || asking.feedback != null }, model)
}

@Composable
private fun ChangedContent(asking: Asking, question: ChangedQuestion, playing: Playing?, model: AppViewModel) {
    Title(tr("Quale nota cambia?", "Which note changes?"))
    Listen(tr("Ascolta le due melodie", "Hear the two melodies"), playing, model)
    val answered = asking.feedback != null
    Text(
        tr("Una casella per nota, in ordine. Si accendono in entrambe le melodie.", "One box per note, in order. They light up in both melodies."),
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    PositionChoices(question.first.size, tr("Nota", "Note"), playing?.cue, asking, model)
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
                    .background(if (lit) Palette.yellow else Palette.card)
                    .border(3.dp, optionBorder(i, asking, if (lit) Palette.yellowDark else Palette.line), corner)
                    .selectable(i == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(i) }
                    .semantics { contentDescription = "$name ${i + 1}" },
                contentAlignment = Alignment.Center,
            ) {
                if (numbered) Text("${i + 1}", style = display(34.sp, if (lit) Palette.onTile else Palette.ink))
                else Icon(Icons.note, null, Modifier.size(34.dp), tint = if (lit) Palette.onTile else Palette.link)
            }
        }
    }
}

@Composable
private fun IntervalContent(asking: Asking, question: IntervalQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Che intervallo è?", "Which interval is it?"))
    Listen(
        when (question) {
            is KeyIntervalQuestion -> tr("Tonalità e due note", "Key and two notes")
            is IsolatedIntervalQuestion -> if (question.together) tr("Ascolta le note insieme", "Hear the notes together") else tr("Ascolta le due note", "Hear the two notes")
        },
        playing, model,
    )
    // Resta anche dopo la risposta, così i nomi non si spostano mentre li si tocca.
    AidText(
        if (question is KeyIntervalQuestion) tr("Gli accordi ti fanno sentire la nota di casa. Poi arrivano due note: tocca il nome della loro distanza.", "The chords let you hear where home is. Then come two notes: tap the name of the distance between them.")
        else tr("Quanto sono lontane le due note? Tocca il nome della distanza.", "How far apart are the two notes? Tap the name of the distance."),
    )
    if (question is KeyIntervalQuestion && (answered || asking.aidVisible)) {
        Stairs(Degree.entries, playing?.cue, 170.dp, Modifier.padding(top = 18.dp), onTap = model::playStep)
    }
    IntervalChoices(question.choices, asking, model)
    if (question is IsolatedIntervalQuestion) {
        if (answered) {
            NoteDrawing(question.notes, true, playing, connected = !question.together)
        } else if (asking.aidVisible && question.together) {
            AidText(tr("Dopo le due note insieme le senti anche una alla volta.", "After the two notes together you’ll also hear them one at a time."))
        } else if (asking.aidVisible) {
            AidText(tr("Confronta con gli intervalli che conosci, dalla stessa nota:", "Compare with the intervals you know, from the same note:"))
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
                            .background(if (interval == asking.selection) Palette.selected else Palette.card)
                            .border(3.dp, optionBorder(interval, asking, Palette.line), corner)
                            .selectable(interval == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(interval) }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // «Terza» grande e «minore» sotto: il numero si legge prima.
                        val words = interval.label.split(" ").let { if (Language.current == Language.ENGLISH) it.reversed() else it }
                        Text(words.first().cap(), style = display(18.sp), maxLines = 1)
                        if (words.size > 1) Text(words.last().lowercase(), style = body(14.sp, Palette.muted, FontWeight.SemiBold), maxLines = 1)
                    }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun FindIntervalContent(asking: Asking, question: FindIntervalQuestion, playing: Playing?, model: AppViewModel) {
    val direction = if (question.up) tr("in salita", "going up") else tr("in discesa", "going down")
    Title(tr("Quale coppia è ${question.target.indefinite} $direction?", "Which pair is ${question.target.indefinite} $direction?"))
    Listen(tr("Ascolta le tre coppie", "Hear the three pairs"), playing, model)
    Text(
        tr("Partono tutte dalla stessa nota e si accendono una alla volta.", "They all start from the same note and light up one at a time."),
        style = body(16.sp, Palette.muted), modifier = Modifier.padding(top = 14.dp),
    )
    ThreeChoices(List(3) { tr("Coppia ${it + 1}", "Pair ${it + 1}") }, asking, playing, Icons.check, model)
    if (asking.aidVisible && asking.feedback == null) {
        SecondaryButton(
            tr("Riascolta ${question.target.definite}, da un’altra nota", "Hear ${question.target.definite} again, from another note"), { model.playReference(question.target) },
            Modifier.fillMaxWidth().padding(top = 14.dp), Icons.sound,
        )
    }
}

/** Per riascoltare una melodia alla volta. */
@Composable
internal fun VersionButtons(model: AppViewModel, labels: List<String> = listOf(tr("Solo la prima", "Just the first"), tr("Solo la seconda", "Just the second"))) {
    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        labels.forEachIndexed { i, text ->
            SecondaryButton(text, { model.playVersion(i) }, Modifier.weight(1f), Icons.sound)
        }
    }
}

@Composable
private fun RebuildContent(asking: Asking, question: RebuildQuestion, playing: Playing?, model: AppViewModel) {
    Title(if (question.exercise == Exercise.REBUILD) tr("Rimetti in ordine le note", "Put the notes back in order") else tr("Quali note hai sentito?", "Which notes did you hear?"))
    Listen(tr("Tonalità e melodia", "Key and melody"), playing, model)
    AidText(tr("Dopo gli accordi senti due o più note. Tocca i loro numeri, in ordine.", "After the chords you’ll hear two or more notes. Tap their numbers, in order."))
    DegreeSequence(asking, question, question.choices, question.choices, playing, model, mode = question.mode)
}

@Composable
private fun ProgressionContent(asking: Asking, question: ProgressionQuestion, playing: Playing?, model: AppViewModel) {
    Title(if (question.bassOnly) tr("Quali note fa il basso?", "Which notes does the bass play?") else tr("Quali accordi hai sentito?", "Which chords did you hear?"))
    Listen(tr("Tonalità e accordi", "Key and chords"), playing, model)
    if (asking.aidVisible && asking.feedback == null) AidText(tr("Dopo gli accordi senti solo il basso.", "After the chords you’ll hear just the bass."))
    DegreeSequence(asking, question, Harmony.MAIN, Harmony.MAIN.map { it.root }, playing, model, roman = !question.bassOnly)
}

/**
 * Le caselle da riempire e le tessere [tiles], ognuna con il colore del suo grado in [degrees].
 * Con [roman] le tessere sono accordi e ne mostrano il numero romano.
 */
@Composable
internal fun DegreeSequence(
    asking: Asking, question: TileQuestion, tiles: List<Any>, degrees: List<Degree>, playing: Playing?, model: AppViewModel, roman: Boolean = false, mode: Mode = Mode.MAJOR,
) {
    fun degree(tile: Any?) = degrees[tiles.indexOf(tile)]
    fun name(degree: Degree) = if (roman) Harmony.MAIN.first { it.root == degree }.label else mode.names.short(degree)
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
                        asking.feedback != null && shown === placed -> if (degree == answer[i]) Palette.goodOnTile else Palette.badOnTile
                        else -> degree?.color ?: Palette.lineStrong
                    }
                    Row(
                        Modifier
                            .weight(1f)
                            .height(height)
                            .clip(corner)
                            .background(degree?.color ?: Palette.card)
                            .tileBorder(if (lit) 5.dp else 3.dp, border, corner)
                            .clickable(enabled = asking.feedback == null && placed.isNotEmpty(), role = Role.Button, onClick = model::removeTile)
                            .semantics { contentDescription = tr("Casella ${i + 1}: ${degree?.let(::name) ?: "vuota"}", "Box ${i + 1}: ${degree?.let(::name) ?: "empty"}") },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) { if (degree != null) Text(name(degree), style = display(if (answer.size > 5) 30.sp else 38.sp, Palette.onTile)) }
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
        ) { if (roman) Text(name(degree), style = display(34.sp, Palette.onTile)) else DegreeLabel(degree, if (many) 25 else 34, mode) }
    }
    if (asking.feedback == null) {
        Text(
            tr("Ogni tessera suona quando la tocchi. Tocca una casella per togliere l’ultima.", "Each tile plays when you tap it. Tap a box to remove the last one."),
            style = body(15.sp, Palette.muted), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

/** Gli accordi come risposte: il numero romano e, sotto, la nota del basso. */
@Composable
private fun ChordContent(asking: Asking, question: ChordQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Quale accordo è l’ultimo?", "Which chord is the last one?"))
    Listen(tr("Tonalità e accordo", "Key and chord"), playing, model)
    if (asking.aidVisible || answered) {
        Stairs(question.choices.map { it.root }, playing?.cue, 170.dp, Modifier.padding(top = 18.dp), onTap = model::playStep, mode = question.mode)
        if (!answered) AidText(tr("Dopo l’accordo senti il suo basso da solo: su quale grado sta?", "After the chord you’ll hear its bass on its own: which degree is it on?"))
    }
    HarmonyChoices(question.choices, asking, model)
}

/** Gli accordi come risposte: un tocco basta. Quando sono più di tre, o senza [bass], resta solo il numero romano. */
@Composable
internal fun HarmonyChoices(choices: List<Harmony>, asking: Asking, model: AppViewModel, bass: Boolean = choices.size <= 3) {
    val many = choices.size > 3
    // Con la stessa fondamentale il basso non dice niente: conta il tipo di accordo.
    val sameRoot = choices.map { it.root }.toSet().size == 1
    Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(if (many) 8.dp else 12.dp)) {
        choices.forEach { harmony ->
            val corner = RoundedCornerShape(22.dp)
            val edge = tileOptionBorder(harmony, asking)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 104.dp)
                    .clip(corner)
                    .background(harmony.fill)
                    .tileBorder(4.dp, edge, corner)
                    .selectable(harmony == asking.selection, enabled = asking.feedback == null, role = Role.RadioButton) { model.select(harmony) }
                    .padding(if (many) 2.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(harmony.label, style = display(if (!many) 36.sp else if (choices.size > 4 && harmony.label.length > 3) 22.sp else 28.sp, Palette.onTile), maxLines = 1, softWrap = false)
                val kind = if (harmony.target == null) tr("minore", "minor") else tr("dominante", "dominant")
                if (bass) Text(if (sameRoot) kind else tr("basso ${harmony.rootLabel}", "bass ${harmony.rootLabel}"), style = body(14.sp, Palette.onTile, FontWeight.SemiBold), maxLines = 1)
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
            // Con il titolo di una canzone la conferma dura di più: chi ha già letto tocca e va avanti.
            .then(if (feedback.song == null) Modifier else Modifier.clickable(onClickLabel = tr("Continua", "Continue"), onClick = model::next))
            .bottomInsetPadding()
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(feedback.title, style = display(22.sp, if (feedback.correct) Palette.good else Palette.bad))
            Text(feedback.text, style = body(), modifier = Modifier.padding(top = 4.dp))
            feedback.song?.let { Text(tr("Lo senti in «${it.title}», ${it.artist}", "You can hear it in “${it.title}”, ${it.artist}"), style = body(weight = FontWeight.SemiBold), modifier = Modifier.padding(top = 4.dp)) }
        }
        if (!feedback.correct) {
            fun edge(clip: Clip) = if (playing?.clip == clip) Palette.ink else Palette.badLine
            if (feedback.mineStrip != null && feedback.rightStrip != null) {
                StripButton(feedback.mineLabel, feedback.mineStrip, playing?.takeIf { it.clip == Clip.MINE }?.cue, Palette.bad, edge(Clip.MINE)) { model.listenMine() }
                StripButton(feedback.rightLabel, feedback.rightStrip, playing?.takeIf { it.clip == Clip.RIGHT }?.cue, Palette.good, edge(Clip.RIGHT)) { model.listenRight() }
            } else if (feedback.mineRoots != null && feedback.rightRoots != null) {
                ChordsButton(feedback.mineLabel, feedback.mineRoots.map { it.label to it.brush }, playing?.takeIf { it.clip == Clip.MINE }?.cue, edge(Clip.MINE)) { model.listenMine() }
                ChordsButton(feedback.rightLabel, feedback.rightRoots.map { it.label to it.brush }, playing?.takeIf { it.clip == Clip.RIGHT }?.cue, edge(Clip.RIGHT)) { model.listenRight() }
            } else if (feedback.mineChords != null && feedback.rightChords != null) {
                fun chips(chords: List<Harmony>) = chords.map { (feedback.chordKey?.chord(it)?.label ?: it.label) to it.fill }
                fun active(clip: Clip) = playing?.takeIf { it.clip == clip }?.cue?.minus(feedback.chordsFrom)
                ChordsButton(feedback.mineLabel, chips(feedback.mineChords), active(Clip.MINE), edge(Clip.MINE)) { model.listenMine() }
                ChordsButton(feedback.rightLabel, chips(feedback.rightChords), active(Clip.RIGHT), edge(Clip.RIGHT)) { model.listenRight() }
            } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(feedback.mineLabel, { model.listenMine() }, Modifier.weight(1f), Icons.sound, edge(Clip.MINE))
                SecondaryButton(feedback.rightLabel, { model.listenRight() }, Modifier.weight(1f), Icons.sound, edge(Clip.RIGHT))
            }
            PrimaryButton(tr("Continua", "Continue"), model::next)
        }
    }
}

/** Un ritmo da riascoltare, con la sua striscia accanto al nome. */
@Composable
private fun StripButton(label: String, strip: Strip, active: Int?, color: Color, edge: Color, onClick: () -> Unit) {
    val corner = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(corner).background(Palette.card).border(2.dp, edge, corner)
            .clickable(role = Role.Button, onClick = onClick).padding(12.dp, 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.sound, null, Modifier.size(22.dp), tint = Palette.link)
        Text(label, style = display(16.sp), modifier = Modifier.width(104.dp))
        StripDrawing(strip, active, color, Modifier.weight(1f))
    }
}
