package app.recha.lesson

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.recha.audio.Clip
import app.recha.audio.Microphone
import app.recha.audio.Player
import app.recha.exercise.ArrivalQuestion
import app.recha.exercise.BendingQuestion
import app.recha.exercise.BlueNoteQuestion
import app.recha.exercise.BluesChordQuestion
import app.recha.exercise.BluesFactory
import app.recha.exercise.BluesScaleQuestion
import app.recha.exercise.ChangedBarQuestion
import app.recha.exercise.ChangedQuestion
import app.recha.exercise.ChordQualityQuestion
import app.recha.exercise.ChordNoteQuestion
import app.recha.exercise.ChordQuestion
import app.recha.exercise.ChordTypeQuestion
import app.recha.exercise.ChromaticQuestion
import app.recha.exercise.CompleteQuestion
import app.recha.exercise.EndingQuestion
import app.recha.exercise.DominantFactory
import app.recha.exercise.DominantQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.Feedback
import app.recha.exercise.FindIntervalQuestion
import app.recha.exercise.FindNoteQuestion
import app.recha.exercise.GuitarChordQuestion
import app.recha.exercise.GuitarLoopFactory
import app.recha.exercise.GuitarLoopQuestion
import app.recha.exercise.GuitarModeQuestion
import app.recha.exercise.InversionQuestion
import app.recha.exercise.IsolatedIntervalQuestion
import app.recha.exercise.KeyIntervalQuestion
import app.recha.exercise.LickQuestion
import app.recha.exercise.LoopFactory
import app.recha.exercise.LoopQuestion
import app.recha.exercise.LoopStartQuestion
import app.recha.exercise.MelodyQuestion
import app.recha.exercise.MissingChordQuestion
import app.recha.exercise.MissingQuestion
import app.recha.exercise.ModeFactory
import app.recha.exercise.ModeQuestion
import app.recha.exercise.NewChordFactory
import app.recha.exercise.NewChordQuestion
import app.recha.exercise.NewKeyQuestion
import app.recha.exercise.NumberQuestion
import app.recha.exercise.OffbeatQuestion
import app.recha.exercise.Option
import app.recha.exercise.PentatonicQuestion
import app.recha.exercise.PowerChordQuestion
import app.recha.exercise.ProgressionQuestion
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RepeatQuestion
import app.recha.exercise.SeventhQuestion
import app.recha.exercise.SusQuestion
import app.recha.exercise.Shape
import app.recha.exercise.ContinueQuestion
import app.recha.exercise.InTuneQuestion
import app.recha.exercise.SingQuestion
import app.recha.exercise.SungQuestion
import app.recha.exercise.TapQuestion
import app.recha.exercise.TileQuestion
import app.recha.exercise.InnerEarFactory
import app.recha.exercise.Track
import app.recha.exercise.TranscribeQuestion
import app.recha.exercise.TwelveBarQuestion
import app.recha.exercise.WriteLoopQuestion
import app.recha.exercise.check
import app.recha.exercise.example
import app.recha.music.BEATS_PER_BAR
import app.recha.music.Bar
import app.recha.music.BluesChord
import app.recha.music.BluesNote
import app.recha.music.Cell
import app.recha.music.Chart
import app.recha.music.ChordType
import app.recha.music.Chromatic
import app.recha.music.CompleteLoops
import app.recha.music.CountedTune
import app.recha.music.Degree
import app.recha.music.DegreeNames
import app.recha.music.DominantLoops
import app.recha.music.FamousTune
import app.recha.music.Figure
import app.recha.music.Fragment
import app.recha.music.Fretboard
import app.recha.music.GuitarKey
import app.recha.music.GuitarMode
import app.recha.music.Harmony
import app.recha.music.HeldBar
import app.recha.music.Instrument
import app.recha.music.Interval
import app.recha.music.Loops
import app.recha.music.MIXED_RHYTHMS
import app.recha.music.Meter
import app.recha.music.MeterBar
import app.recha.music.Mode
import app.recha.music.Position
import app.recha.music.Score
import app.recha.music.SixEighthsTune
import app.recha.music.SplitBar
import app.recha.music.Voicing
import app.recha.music.bluesCadence
import app.recha.music.cadence
import app.recha.music.chords
import app.recha.music.label
import app.recha.music.melody
import app.recha.music.overGround
import app.recha.music.pair
import app.recha.music.phrase
import app.recha.music.picked
import app.recha.music.scale
import app.recha.music.tonalMelody
import app.recha.text.Language
import app.recha.text.LanguageChoice
import app.recha.text.joined
import app.recha.text.midSentence
import app.recha.text.quoted
import app.recha.text.tr
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

sealed interface Screen

/** Primo avvio: si parte da zero o si fa il test. */
data object WelcomeScreen : Screen

enum class Tab { PATH, CHALLENGE, PROGRESS }

data class HomeScreen(
    val tab: Tab,
    val skills: List<Skill>,
    /** L'esercizio al centro della prossima lezione. */
    val focus: Exercise?,
    /** L'esercizio su cui il Percorso si deve portare, o null se resta dov'era. */
    val place: Exercise?,
    val today: LocalDate,
    val streak: Int,
    val practisedToday: Boolean,
    val canRepair: Boolean,
    val week: List<Pair<LocalDate, DayState>>,
    val challenges: List<Pair<LocalDate, Int?>>,
    /** Il livello che il test può far saltare, se ce n'è uno. */
    val testStage: Int?,
    /** La sessione quotidiana, quando il percorso è finito. */
    val daily: Daily?,
    val guitar: Guitar,
    val rhythm: OptionalPath,
    val loops: OptionalPath,
    val innerEar: OptionalPath,
    val rating: Rating,
    val stats: Stats,
) : Screen {
    val challengeToday get() = challenges.last().second

    fun isOn(track: Track) = when (track) {
        Track.MAIN -> true
        Track.GUITAR -> guitar.on
        Track.RHYTHM -> rhythm.on
        Track.LOOPS -> loops.on
        Track.INNER_EAR -> innerEar.on
    }
}

/** Da dove vengono i punti di bravura. */
data class RatingScreen(val rating: Rating) : Screen

/**
 * Le scelte che restano da un giorno all'altro. [tapping]: gli esercizi in cui si batte il tempo entrano nelle lezioni. [singing]: anche quelli in cui si canta.
 * [statistics] è null dove l'app non ne raccoglie.
 */
data class SettingsScreen(
    val guitar: Guitar,
    val rhythm: OptionalPath,
    val loops: OptionalPath,
    val innerEar: OptionalPath,
    val daily: Boolean,
    val tapping: Boolean,
    val singing: Boolean,
    val language: LanguageChoice,
    val statistics: Boolean?,
) : Screen

/** Propone il percorso ritmo, una volta sola. [daily]: le lezioni sono già finite e c'è la sessione. [others]: ci sono altri percorsi facoltativi accesi. */
data class RhythmOfferScreen(val daily: Boolean, val others: Boolean) : Screen

/** Una lezione di teoria riletta dal Percorso. */
data class TheoryScreen(val reading: Reading) : Screen

/** Il percorso chitarra. Entra nelle lezioni se è [on]; si può accendere quando il livello 6 è completo. */
data class Guitar(val on: Boolean, val available: Boolean, val leftHanded: Boolean)

/** Un altro percorso facoltativo. Il ritmo e l'orecchio interiore si possono accendere quando il livello 3 è completo, i giri di accordi dopo il 7. */
data class OptionalPath(val on: Boolean, val available: Boolean)

data class Daily(val week: WeekTheme, val themes: Map<Theme, ThemeProgress>)

data class LessonScreen(
    val number: Int,
    val total: Int,
    val phase: String,
    val content: Content,
    /** Che cosa succede uscendo adesso. */
    val leavingNote: String,
) : Screen

sealed interface Content

/** Ascolto dei gradi della scala, che si possono toccare. */
data class Guided(val tonic: Int, val degrees: List<Degree>, val mode: Mode = Mode.MAJOR) : Content

/** Una pagina di teoria, con l'esempio scelto. */
data class Reading(val topic: Topic, val number: Int = 0, val chosen: Int = topic.pages[number].start) : Content {
    val page get() = topic.pages[number]
    val example get() = page.examples[chosen]

    /** La pagina dopo, null se è l'ultima. */
    val next get() = if (number < topic.pages.lastIndex) Reading(topic, number + 1) else null
}

/** La tastiera da ascoltare e toccare, con le note che servono all'esercizio. */
data class GuidedBoard(val exercise: Exercise, val board: Fretboard, val notes: List<BluesNote>, val strings: Int, val leftHanded: Boolean) : Content

/** Un esempio per ogni risposta possibile. */
data class Examples(
    val exercise: Exercise,
    val items: List<Pair<String, Score>>,
    /** Le figure da presentare con il nome e una spiegazione semplice, una per ogni esempio a partire dal primo. */
    val cells: List<Cell> = emptyList(),
    /** Allo stesso modo gli accordi: il primo dell'elenco presenta il primo esempio, e così via; null se l'accordo è già noto. */
    val chords: List<Harmony?> = emptyList(),
    /** Gli accordi alla chitarra, uno per esempio, con il disegno delle dita. */
    val guitar: GuitarExamples? = null,
) : Content

data class GuitarExamples(val key: GuitarKey, val chords: List<Harmony>, val leftHanded: Boolean)

data class Asking(
    val question: Question,
    val aidVisible: Boolean,
    val aidAvailable: Boolean,
    /** La risposta data; con le tessere e con i tocchi ciò che è stato composto o battuto finora. */
    val selection: Any? = null,
    val feedback: Feedback? = null,
    /** Strumento, velocità e lunghezza, nella sessione quotidiana. Nei ripassi delle lezioni solo lo strumento. */
    val variation: Variation? = null,
    val leftHanded: Boolean = false,
) : Content {
    val isComplete
        get() = when (question) {
            is TileQuestion -> (selection as? List<*>).orEmpty().filterNotNull().sumOf(question::size) == question.answer.sumOf(question::size)
            // Con due tocchi c'è già un ritmo; si verifica quando chi batte si ferma.
            is RepeatQuestion -> (selection as? List<*>).orEmpty().size >= 2
            is TapQuestion -> (selection as? List<*>)?.size == TapQuestion.TAPS
            else -> selection != null
        }
}

/** Ciò che il microfono sente quando si canta. [heights] sono i semitoni da casa, null quando non si canta. [denied]: il microfono non c'è o non è consentito. */
data class Voice(val listening: Boolean = false, val heights: List<Double?> = emptyList(), val denied: Boolean = false)

data class EndScreen(
    val title: String,
    val right: Int,
    val total: Int,
    /** Confronto con la volta precedente o soglia del test, se c'è. */
    val comparison: String?,
    val notes: List<String>,
    /** Solo la prima volta della giornata. */
    val firstToday: FirstToday? = null,
    /** Null in una prova, che non salva niente. */
    val rating: Rating? = null,
    /** Il traguardo appena raggiunto. */
    val milestone: Milestone? = null,
    /** Il percorso facoltativo che era al centro. */
    val extra: TrackRating? = null,
    /** Il titolo dice solo che si è finito: una festa può prenderne il posto. */
    val plainTitle: Boolean = false,
) : Screen

/** Ciò che si vede alla fine della prima lezione, sfida o prova della giornata. */
data class FirstToday(
    val streak: Int,
    val week: List<Pair<LocalDate, DayState>>,
    /** Dopo una pausa la serie riparte: si dà il bentornato e non se ne parla. */
    val back: Boolean,
    val curiosity: Curiosity,
) {
    /** I giorni in cui il fennec festeggia. */
    val party get() = !back && (streak == 7 || streak == 30 || streak > 0 && streak % 100 == 0)
}

class AppViewModel(
    private val progress: Progress,
    private val factory: QuestionFactory = QuestionFactory(),
    private val microphone: Microphone = Microphone.none,
    private val random: Random = Random.Default,
    private val statistics: Statistics? = null,
    createPlayer: (CoroutineScope) -> Player,
) : ViewModel() {
    val player = createPlayer(viewModelScope)

    init {
        Language.current = progress.language()
        Appearance.current = progress.appearance
        if (!progress.isNew()) openStages()
        progress.startRating()
        statistics?.turn(progress.statistics)
    }

    private var tab = Tab.PATH

    /** L'esercizio al centro della lezione appena fatta: il Percorso torna lì, anche quando il prossimo è molto più avanti. */
    private var place: Exercise? = null

    /** All'apertura, e quando i progressi cambiano tutti insieme, il Percorso va sull'esercizio di oggi. */
    private var placeToday = true

    var screen by mutableStateOf(if (progress.isNew()) WelcomeScreen else home())
        private set
    var voice by mutableStateOf(Voice())
        private set

    /** Prossimo passo automatico: la verifica dell'ultima tessera o la domanda successiva. */
    private var pending: Job? = null
    private var singing: Job? = null
    private var visible = true

    private var steps = emptyList<Step>()
    private var index = 0
    private var mode = ""
    private var focus: Exercise? = null
    private var sessionTrack: Track? = null

    /** I punti extra dei percorsi facoltativi all'inizio della lezione. */
    private var extrasBefore = emptyMap<Track, Int>()

    /** Gradino scelto per esercitarsi su un'abilità già acquisita, senza toccare i progressi. */
    private var fixedLevel: Int? = null

    /** Un suono non è partito perché l'app era in secondo piano. */
    private var missed = false

    /** Livello su cui si sta facendo il test, e livelli già saltati in questo test. */
    private var testing: Int? = null
    private var skipped = listOf<Int>()

    /** I gradini dei temi all'inizio della sessione e, in una prova, quelli raggiunti senza salvarli. */
    private var laddersBefore = mapOf<Theme, Ladder>()
    private var trialLadders = mapOf<Theme, Ladder>()
    private var mistakes = mutableListOf<Exercise>()
    private var right = 0
    private var keysHeard = mutableSetOf<Int>()
    private var degreesHeard = mutableSetOf<Degree>()

    /** Coppie di risposte scambiate tra loro, già pronte da leggere: «il 3 e il 5». */
    private var confusions = mutableListOf<String>()
    private var changes = mutableListOf<Pair<Exercise, LevelChange>>()

    private fun plan() = LessonPlan(
        progress.skills(), progress.today(), progress.skipsTapping, extra = progress.extraTracks, last = progress.lastTrack, skipsSinging = progress.skipsSinging,
    )

    /** Il percorso resta finito anche se più avanti un'abilità cala: la si recupera nella sessione. */
    private fun pathFinished(): Boolean {
        if (!progress.pathFinished && plan().pathFinished) progress.pathFinished = true
        return progress.pathFinished
    }

    /** Apre i livelli a cui si è arrivati. Di un percorso spento, ma che si può accendere, vale solo la prima tappa. */
    private fun openStages() {
        progress.startStages()
        plan().openStages.forEach { (track, stage) -> progress.reach(track, stage) }
        val available = mapOf(Track.GUITAR to guitar().available, Track.RHYTHM to rhythm().available, Track.LOOPS to loops().available, Track.INNER_EAR to innerEar().available)
        available.filterValues { it }.keys.forEach { progress.reach(it, it.stages.first) }
    }

    private fun home(): HomeScreen {
        openStages()
        val finished = pathFinished()
        val focus = plan().let { if (finished) it.newcomer ?: it.extraFocus else it.focus }
        return HomeScreen(
            tab, progress.skills(), focus, place ?: focus.takeIf { placeToday }, progress.today(), progress.streak(), progress.practisedToday(),
            progress.canRepair(), progress.week(), progress.challengeWeek(), plan().testStage.takeIf { !finished },
            if (finished) Daily(progress.weekTheme(), progress.themes()) else null,
            guitar(), rhythm(), loops(), innerEar(), progress.rating(), progress.stats(),
        )
    }

    /** Il Percorso si è portato dove doveva: da qui in poi resta dove lo lascia chi lo scorre. */
    fun onPlaced() {
        place = null
        placeToday = false
    }

    private fun placeOnToday() {
        place = null
        placeToday = true
    }

    fun openRating() {
        screen = RatingScreen(progress.rating())
    }

    private fun guitar() = Guitar(progress.guitar, progress.guitar || available(Track.GUITAR, 6), progress.leftHanded)

    private fun rhythm() = OptionalPath(progress.rhythm, progress.rhythm || available(Track.RHYTHM, 3))

    private fun loops() = OptionalPath(progress.loops, progress.loops || available(Track.LOOPS, 7))

    private fun innerEar() = OptionalPath(progress.innerEar, progress.innerEar || available(Track.INNER_EAR, 3))

    /** Un percorso facoltativo si può accendere quando il livello [after] è completo. Da lì in poi resta aperto, anche se a quel livello si aggiunge un esercizio. */
    private fun available(track: Track, after: Int) =
        pathFinished() || plan().testStage.let { it == null || it > after } || Exercise.entries.filter { it.stage == after + 1 || it.stage == track.stages.first }.none(progress::isAhead)

    fun openSettings() {
        screen = SettingsScreen(
            guitar(), rhythm(), loops(), innerEar(), pathFinished(), !progress.skipsTapping, !progress.skipsSinging, progress.languageChoice,
            progress.statistics.takeIf { statistics != null },
        )
    }

    fun setAppearance(choice: Appearance) {
        progress.appearance = choice
        Appearance.current = choice
    }

    fun setLanguage(choice: LanguageChoice) {
        progress.languageChoice = choice
        Language.current = progress.language()
        openSettings()
    }

    fun setGuitar(on: Boolean) {
        progress.guitar = on
        openSettings()
    }

    fun setRhythm(on: Boolean) {
        progress.rhythm = on
        openSettings()
    }

    fun setLoops(on: Boolean) {
        progress.loops = on
        openSettings()
    }

    fun setInnerEar(on: Boolean) {
        progress.innerEar = on
        openSettings()
    }

    fun setSinging(on: Boolean) {
        progress.skipsSinging = !on
        openSettings()
    }

    fun setLeftHanded(on: Boolean) {
        progress.leftHanded = on
        openSettings()
    }

    fun setTapping(on: Boolean) {
        progress.skipsTapping = !on
        openSettings()
    }

    fun setStatistics(on: Boolean) {
        progress.statistics = on
        statistics?.turn(on)
        openSettings()
    }

    /** Dice che una lezione comincia o finisce, senza dire com'è andata. */
    private fun report(finished: Boolean) {
        // Quando si sceglie un esercizio la modalità è il suo nome con il gradino.
        val chosen = steps.filterIsInstance<Ask>().firstOrNull()?.exercise.takeIf { mode !in MIXED_MODES }
        val exercise = chosen ?: focus.takeIf { mode == LESSON }
        val track = exercise?.track ?: sessionTrack.takeIf { mode == SESSION }
        val stage = if (mode == TEST) testing else exercise?.stage?.takeIf { track == Track.MAIN }
        statistics?.send(LessonEvent(finished, if (chosen != null) "esercizio" else mode, track, stage))
    }

    fun summary() = progress.summary()

    fun backup() = progress.backup()

    /** Vero se il file è stato salvato, falso se non si è riusciti, null se non si è ancora esportato. */
    var exported by mutableStateOf<Boolean?>(null)
        private set

    /** Il file scelto, finché non si conferma di sostituire i progressi. */
    var found by mutableStateOf<Backup?>(null)
        private set

    /** Il file scelto non va bene. */
    var refused by mutableStateOf(false)
        private set

    /** Se l'app era stata chiusa durante la scelta si torna nelle Impostazioni, dove si legge com'è andata. */
    fun onExported(saved: Boolean) {
        exported = saved
        if (screen is HomeScreen) openSettings()
    }

    /** I progressi vengono dal vecchio indirizzo e non da un file. */
    var moving by mutableStateOf(false)
        private set
    private var settled = {}

    /** Come [onFileRead], per i progressi portati dal vecchio indirizzo. [done] quando sono stati presi o rifiutati. */
    fun onArrived(text: String, done: () -> Unit) {
        moving = true
        settled = done
        onFileRead(text)
    }

    /** Se non c'è niente da sostituire si importa subito. */
    fun onFileRead(text: String?) {
        val backup = text?.let(Backup::parse)
        refused = backup == null
        if (backup != null) if (progress.isEmpty()) import(backup) else found = backup
    }

    fun closeImport() {
        found = null
        refused = false
        moving = false
        settled()
        settled = {}
    }

    /** I progressi importati si vedono subito nella loro pagina. */
    fun import(backup: Backup) {
        progress.restore(backup)
        openStages()
        progress.startRating()
        closeImport()
        placeOnToday()
        show(Tab.PROGRESS)
    }

    fun reset() {
        progress.reset()
        placeOnToday()
        tab = Tab.PATH
        screen = WelcomeScreen
    }

    fun startFromZero() {
        progress.markWelcomed()
        show(Tab.PATH)
    }

    fun show(tab: Tab) {
        this.tab = tab
        screen = home()
    }

    fun startLesson() {
        if (pathFinished()) return startSession()
        val plan = plan()
        fixedLevel = null
        focus = plan.focus
        place = focus
        start(LESSON, plan.lesson())
    }

    private fun startSession() {
        fixedLevel = null
        laddersBefore = Theme.entries.associateWith(progress::ladder)
        val plan = plan()
        // Un percorso facoltativo si può ancora stare imparando: conta le lezioni come nel percorso.
        focus = plan.newcomer ?: plan.extraFocus
        place = focus
        // I percorsi facoltativi accesi si alternano, una sessione per uno.
        sessionTrack = if (plan.newcomer != null) Track.MAIN else plan.extraTrack
        plan.newcomer?.let(progress::markAdded)
        val steps = SessionPlan(progress.skills(), progress.weekTheme().theme, progress.today(), progress.skipsTapping, random, plan.extraSteps()).steps()
        start(SESSION, steps)
    }

    /** La sessione come la vedrà chi finisce il percorso, dal gradino [step]. Non salva niente. */
    fun startTrial(step: Int) {
        fixedLevel = null
        focus = null
        laddersBefore = Theme.entries.associateWith { Ladder(step) }
        trialLadders = laddersBefore
        val today = progress.today()
        start(TRIAL, SessionPlan(SessionPlan.trialSkills(today), Theme.entries.random(random), today, progress.skipsTapping, random).steps())
    }

    fun chooseTheme(theme: Theme) {
        progress.chooseTheme(theme)
        screen = home()
    }

    /** Una sola sfida al giorno. */
    fun startChallenge() {
        val steps = plan().challenge()
        if (steps.isEmpty() || progress.challenge(progress.today()) != null) return
        fixedLevel = null
        focus = null
        start(CHALLENGE, steps)
    }

    /** Le risposte del test non toccano i progressi: può solo far saltare dei livelli. */
    fun startTest() {
        val stage = plan().testStage ?: return
        progress.markWelcomed()
        skipped = emptyList()
        startTest(stage)
    }

    private fun startTest(stage: Int) {
        fixedLevel = null
        focus = null
        testing = stage
        start(TEST, plan().test(stage))
    }

    fun startPractice(exercise: Exercise, level: Int) {
        val skill = progress.skill(exercise)
        fixedLevel = level.takeIf { it != skill.level }
        focus = null
        start("${exercise.name}_$level", LessonPlan.practice(exercise, level, skill.introduced, exercise.newAtTwo && level == 2 && (skill.unheard || skill.level == 1), skill.explained))
    }

    /** Test e prove non toccano i progressi. */
    private val saving get() = mode != TEST && mode != TRIAL

    /** Domande di esercizi diversi, scelte dall'app. */
    val mixed get() = mode in MIXED_MODES

    /** Un esercizio scelto dal Percorso oltre il proprio livello. */
    private val trying get() = mode !in MIXED_MODES && steps.any { it is Ask && progress.isAhead(it.exercise) }

    private fun ladder(theme: Theme) = if (mode == TRIAL) trialLadders.getValue(theme) else progress.ladder(theme)

    /**
     * Un'abilità calata si riprende com'era nelle lezioni, senza variazioni.
     * Nelle lezioni, dal livello 4, cambia lo strumento dei ripassi e delle domande miste su ciò che si sa già.
     */
    private fun variation(step: Ask): Variation? = when {
        mode == LESSON && step.phase in REVIEW_PHASES && !progress.isAhead(FIRST_VARIED) ->
            step.exercise.takeIf { Theme.of(it) != null && progress.skill(it).acquired }?.let { Variation.review(it, random) }
        mode != SESSION && mode != TRIAL -> null
        mode == SESSION && !progress.skill(step.exercise).acquired -> null
        else -> Theme.of(step.exercise)?.let { Variation.of(step.exercise, ladder(it).step, random) }
    }

    private fun level(exercise: Exercise) = if (!saving) exercise.required else fixedLevel ?: progress.askedLevel(exercise)

    private fun start(mode: String, steps: List<Step>) {
        this.mode = mode
        this.steps = steps
        index = 0
        right = 0
        keysHeard = mutableSetOf()
        degreesHeard = mutableSetOf()
        confusions = mutableListOf()
        changes = mutableListOf()
        mistakes = mutableListOf()
        extrasBefore = progress.rating().extras
        report(finished = false)
        show()
    }

    /** Quando l'app non è in primo piano non deve partire nessun suono. */
    fun onVisible(value: Boolean) {
        visible = value
        // La lingua del telefono può essere cambiata mentre l'app era in secondo piano.
        if (value) Language.current = progress.language()
        if (!value) {
            stopSinging()
            player.stop()
        } else if (screen is HomeScreen) {
            // Può essere passata la mezzanotte.
            screen = home()
        } else if (missed) {
            listen(delayMillis = 300)
        }
    }

    private fun after(millis: Long, action: () -> Unit) {
        pending?.cancel()
        pending = viewModelScope.launch {
            delay(millis)
            action()
        }
    }

    fun goHome() {
        exported = null
        missed = false
        pending?.cancel()
        stopSinging()
        player.stop()
        screen = home()
    }

    /** Dalla fine di una lezione si torna al Percorso. La prima volta che si può accendere il percorso ritmo, prima lo si propone. */
    fun closeEnd() {
        val trial = mode == TRIAL
        goHome()
        val new = Exercise.entries.none { it.track == Track.RHYTHM && progress.skill(it).introduced }
        if (trial || progress.rhythmOffered || progress.rhythm || !rhythm().available || !new) return
        progress.rhythmOffered = true
        screen = RhythmOfferScreen(pathFinished(), progress.extraTracks.isNotEmpty())
    }

    fun answerRhythmOffer(accepted: Boolean) {
        if (accepted) progress.rhythm = true
        goHome()
    }

    /** Rilegge una lezione dal Percorso. */
    fun openTheory(topic: Topic) = read(Reading(topic))

    private val reading get() = (screen as? TheoryScreen)?.reading ?: lesson?.content as? Reading

    private fun read(reading: Reading) {
        player.stop()
        screen = lesson?.copy(content = reading) ?: TheoryScreen(reading)
        listen(delayMillis = 300)
    }

    /** Un esempio scelto si sente subito. */
    fun chooseExample(i: Int) {
        val reading = reading ?: return
        screen = reading.copy(chosen = i).let { lesson?.copy(content = it) ?: TheoryScreen(it) }
        listen()
    }

    /** Un gradino o un tasto toccato in una pagina di teoria, a [semitones] dal do. */
    fun playTheoryNote(semitones: Int, cue: Int) = play(Clip.SINGLE to melody(listOf(THEORY_TONIC + semitones), cues = listOf(cue)))

    /** Un punto toccato sulla tastiera di una pagina di teoria. */
    fun playTheoryString(position: Position) = play(Clip.SINGLE to picked(listOf(position.midi), cues = listOf(position.cue)))

    /** La tastiera è disegnata per chi suona con la sinistra. */
    val leftHanded get() = progress.leftHanded

    /** La pagina dopo; finita la teoria la lezione continua, oppure si torna al Percorso. */
    fun turnPage() {
        reading?.next?.let { return read(it) }
        skipTheory()
    }

    fun skipTheory() {
        if (screen is TheoryScreen) return goHome()
        reading?.let { progress.markExplained(it.topic) }
        next()
    }

    fun next() {
        pending?.cancel()
        stopSinging()
        player.stop()
        index++
        // Quando il livello non si può più saltare il test finisce, senza altre domande difficili.
        val failed = mode == TEST && mistakes.size > LessonPlan.TEST_QUESTIONS - LessonPlan.TEST_PASS
        if (index < steps.size && !failed) show() else if (mode == TEST) finishTest() else finish()
    }

    private fun show() {
        val step = steps[index]
        val content = when (step) {
            is Study -> Reading(step.topic)
            is GuidedListening -> {
                if (saving && fixedLevel == null) progress.markHeard(step.exercise)
                guided(step.exercise)
            }
            is Ask -> variation(step).let { variation ->
                val question = factory.question(step.exercise, level(step.exercise), step.forced, knownDegrees(), variation?.beyond == true)
                Asking(
                    question, step.aidVisible, aidAvailable(step), selection = (question as? TileQuestion)?.given?.ifEmpty { null },
                    variation = variation, leftHanded = progress.leftHanded,
                )
            }
        }
        screen = LessonScreen(
            number = steps.take(index + 1).count { it is Ask }.coerceAtLeast(1),
            total = steps.count { it is Ask },
            phase = when {
                index == 0 && step !is Ask && skipped.isNotEmpty() && mode == TEST -> tr("Livello ${skipped.last()} superato! Ora il livello $testing", "Level ${skipped.last()} passed! Now level $testing")
                mode in MIXED_MODES || step !is Ask -> step.phase.text
                else -> step.exercise.let { it.levels[level(it) - 1] }
            },
            content = content,
            leavingNote = when {
                mode == TRIAL || trying -> tr("È solo una prova: i tuoi progressi restano come prima.", "This is only a trial: your progress stays as it was.")
                mode != TEST -> tr("Le risposte date restano valide, ma la prossima volta riparti dalla prima domanda.", "The answers you gave still count, but next time you’ll start from the first question.")
                skipped.isEmpty() -> tr("Il test si interrompe e i tuoi progressi restano come prima.", "The test will stop and your progress stays as it was.")
                else -> tr("Il livello ${skipped.last()} resta superato. Il livello $testing lo farai con le lezioni.", "Level ${skipped.last()} stays passed. You’ll do level $testing in the lessons.")
            },
        )
        listen(delayMillis = 300)
    }

    /** Al primo gradino l'aiuto si può chiedere; più avanti sparisce, e nella sfida non c'è mai. */
    private fun aidAvailable(step: Ask) =
        mode != CHALLENGE && mode != TEST && LessonPlan.hasAid(step.exercise) && level(step.exercise) == 1

    /** In lezioni e sfide si usano solo i gradi già presentati. */
    private fun knownDegrees() =
        if (mode == LESSON || mode == CHALLENGE || mode == SESSION) QuestionFactory.knownDegrees(progress.askedLevel(Exercise.NUMBER)) else Degree.TRIAD

    private fun guided(exercise: Exercise): Content {
        fun example(name: String, forced: Any?, level: Int = level(exercise)) =
            name to factory.question(exercise, level, forced).sound
        val options = Option.of(exercise)
        return when {
            exercise.modal -> modeExamples(exercise)
            exercise.track == Track.GUITAR -> bluesExamples(exercise)
            exercise.track == Track.RHYTHM -> rhythmExamples(exercise)
            exercise.stage == 21 -> guitarLoopExamples(exercise)
            exercise.stage == 20 -> dominantExamples(exercise)
            exercise.stage == 19 -> newChordExamples(exercise)
            exercise.track == Track.LOOPS -> loopExamples(exercise)
            exercise.track == Track.INNER_EAR -> innerEarExamples(exercise)
            exercise == Exercise.NUMBER || exercise == Exercise.REBUILD -> Guided(
                factory.nextTonic(1),
                if (exercise == Exercise.NUMBER) QuestionFactory.knownDegrees(level(exercise)) else knownDegrees(),
            )
            // Insieme ai gradi nuovi si sente sempre casa.
            exercise == Exercise.DEGREES ->
                Guided(factory.nextTonic(1), (listOf(Degree.ONE) + QuestionFactory.degreeChoices(level(exercise))).distinct())
            exercise == Exercise.DEGREE_MELODY -> Guided(factory.nextTonic(1), Degree.FIRST_FIVE)
            exercise == Exercise.SCALE_DEGREES ->
                Guided(factory.nextTonic(1), (listOf(Degree.ONE) + QuestionFactory.scaleChoices(level(exercise))).distinct())
            exercise == Exercise.MISSING || exercise == Exercise.SCALE_MELODY -> Guided(factory.nextTonic(1), Degree.entries)
            // Dopo ogni nota si sente anche dove si ferma; dopo gli accordi, la voce da seguire.
            exercise == Exercise.PULL || exercise == Exercise.TOP_VOICE || exercise == Exercise.BASS_VOICE ->
                Examples(exercise, options!!.map { it.label to factory.question(exercise, 1, it).aidedSound })
            exercise == Exercise.CHORD_NOTE -> chordNoteExamples()
            exercise.stage == 6 || exercise == Exercise.COLOR_CHORDS || exercise == Exercise.MINOR_CHORDS -> chordExamples(exercise)
            // Tra i gradi del minore si sente sempre casa.
            exercise == Exercise.MINOR_DEGREES ->
                Guided(factory.nextTonic(1), (listOf(Degree.ONE) + QuestionFactory.minorChoices(level(exercise))).distinct(), Mode.MINOR)
            exercise == Exercise.MINOR_MELODY -> Guided(factory.nextTonic(1), Degree.entries, Mode.MINOR)
            exercise.stage > 6 -> advancedExamples(exercise)
            exercise == Exercise.CHANGED -> Examples(
                exercise,
                listOf(tr("Cambia la prima nota", "The first note changes"), tr("Cambia la seconda nota", "The second note changes"), tr("Cambia l’ultima nota", "The last note changes")).mapIndexed { i, name -> example(name, i, 1) },
            )
            exercise == Exercise.RHYTHM || exercise == Exercise.COMPOSE || exercise == Exercise.TAP_RHYTHM -> {
                val bar = Bar.random(Random.Default, factory.nextTonic(2), clicked = true, melodic = false)
                Examples(
                    exercise,
                    listOf(
                        tr("Semiminime", "Quarter notes") to bar.question(List(BEATS_PER_BAR) { Figure.QUARTER }),
                        tr("Crome, a due a due", "Eighth notes, two by two") to bar.question(List(BEATS_PER_BAR) { Figure.EIGHTHS }),
                        tr("Insieme", "Together") to bar.question(MIXED_RHYTHMS.random()),
                    ),
                )
            }
            exercise.listensAtEveryLevel -> intervalExamples(exercise)
            exercise == Exercise.WIDER -> {
                val first = factory.nextTonic(2)
                val sizes = listOf(tr("Stretto", "Narrow") to Interval.MAJOR_SECOND, tr("Più ampio", "Wider") to Interval.FIFTH, tr("Molto ampio", "Very wide") to Interval.OCTAVE)
                Examples(exercise, sizes.map { (name, interval) -> name to pair(first, interval, up = true) })
            }
            options != null -> Examples(exercise, options.map { example(it.label, it) })
            exercise == Exercise.SHAPE -> Examples(exercise, Shape.entries.map { example(it.label, it) })
            exercise == Exercise.TAP -> {
                val tune = (factory.question(exercise, 1) as TapQuestion).tune
                Examples(exercise, listOf(tr("Con il clic", "With the click") to tune.score(2).with(tune.clicks(0, 8)), tr("Solo musica", "Music only") to tune.score(2)))
            }
            else -> {
                val steps = tonalMelody(Random.Default, 6, 0)
                val tonic = factory.nextTonic(2)
                val home = melody(listOf(tonic), 1.2)
                Examples(exercise, listOf(tr("Una melodia", "A melody") to phrase(steps.map { tonic + scale(it) }), tr("La sua nota di casa", "Its home") to home))
            }
        }
    }

    private fun chordNoteExamples(): Examples {
        val question = factory.question(Exercise.CHORD_NOTE, level(Exercise.CHORD_NOTE)) as ChordNoteQuestion
        val names = DegreeNames.current
        val items = if (question.before == null) question.options.map { option ->
            question.stepOf(option).let { "${option.label}: ${names.withArticle(Degree.at(it))}" to question.over(it) }
        } else listOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.SUBMEDIANT, Harmony.DOMINANT).map { harmony ->
            // Sempre l'1, così cambia solo l'accordo.
            val home = question.copy(chord = Voicing.close(harmony), step = 7, before = null)
            tr("L’1 sul ${harmony.label}: ${home.answer.label.midSentence()}", "The 1 over ${harmony.label}: ${home.answer.label.midSentence()}") to home.over(home.step)
        }
        return Examples(Exercise.CHORD_NOTE, items.mapIndexed { i, (name, score) -> name to if (i == 0) cadence(question.tonic).then(score, 0.4) else score })
    }

    private fun innerEarExamples(exercise: Exercise): Content = when (val question = factory.question(exercise, level(exercise))) {
        // La stessa nota, così cambia solo l'intonazione.
        is InTuneQuestion -> Examples(exercise, question.options.mapIndexed { i, option ->
            option.label to question.note(option).let { if (i == 0) cadence(question.tonic).then(it, 0.4) else it }
        })
        is ContinueQuestion -> question.steps.last().let { end ->
            Examples(exercise, listOf(tr("Con il silenzio", "With the silence") to cadence(question.tonic).then(question.line(end, whole = false), 0.4), tr("Tutta intera", "All of it") to question.line(end, whole = true)))
        }
        else -> Guided(factory.nextTonic(1), listOf(Degree.ONE) + InnerEarFactory.toSing(level(exercise)))
    }

    /** Gli intervalli del gradino, ognuno con la sua canzone se si sentono due note in fila. */
    private fun intervalExamples(exercise: Exercise): Examples {
        val intervals = QuestionFactory.intervals(exercise, level(exercise))
        val up = exercise != Exercise.INTERVALS_DOWN
        // Tutti dalla stessa nota, così cambia solo l'ampiezza.
        val tonic = factory.nextTonic(2)
        return Examples(
            exercise,
            intervals.mapIndexed { i, interval ->
                when (exercise) {
                    Exercise.INTERVALS_TOGETHER ->
                        interval.label to pair(tonic, interval, up, together = true).then(pair(tonic, interval, up), 0.3)
                    Exercise.INTERVALS_IN_KEY -> {
                        val steps = listOf(interval.from.step, interval.from.step + interval.number - 1)
                        val notes = melody(steps.map { tonic + scale(it) })
                        val high = if (steps.last() == 7) tr(" in alto", " up high") else ""
                        "${interval.label}: ${DegreeNames.current.from(interval.from)} ${DegreeNames.current.to(interval.to)}$high" to
                            if (i == 0) cadence(tonic).then(notes, 0.4) else notes
                    }
                    // Qui le canzoni sono già sparite.
                    Exercise.FIND_INTERVAL -> interval.label to pair(tonic, interval, up)
                    else -> "${interval.label}: ${interval.hint(up)}" to reference(if (up) tonic else tonic + 12, interval, up)
                }
            },
        )
    }

    /** Gli esempi dei livelli 7 e 8. Dove si può, tutti nella stessa tonalità: così cambia solo ciò che si deve notare. */
    private fun advancedExamples(exercise: Exercise): Examples {
        val level = level(exercise)
        val names = DegreeNames.current
        val items: List<Pair<String, Score>> = when (exercise) {
            Exercise.MODE -> (factory.question(exercise, 1) as ModeQuestion).let { question ->
                Option.of(exercise)!!.map { it.label to question.play(it) }
            }
            Exercise.CHORD_TYPES -> (factory.question(exercise, level) as ChordTypeQuestion).let { question ->
                question.choices.map { it.label to question.split(it) }
            }
            Exercise.INVERSIONS -> (factory.question(exercise, 1) as InversionQuestion).let { question ->
                question.options.map { tr("${it.label} al basso", "${it.label} in the bass") to question.withBass(it) }
            }
            // La stessa frase con ogni finale.
            Exercise.ENDING -> (factory.question(exercise, level) as EndingQuestion).let { question ->
                question.options.map(question::example).mapIndexed { i, (name, score) -> name to if (i == 0) cadence(question.tonic).then(score, 0.4) else score }
            }
            Exercise.COMPLETE -> {
                val mode = if (level == 2) Mode.MINOR else Mode.MAJOR
                val tonic = factory.nextTonic(1, QuestionFactory.CHORD_TONICS)
                (if (mode == Mode.MINOR) CompleteQuestion.MINOR else CompleteQuestion.MAJOR).take(3).mapIndexed { i, giro ->
                    val chords = chords(giro.map(Voicing::close), tonic, 1.0)
                    giro.joinToString("–") { it.label } to if (i == 0) cadence(tonic, mode).then(chords, 0.4) else chords
                }
            }
            Exercise.CHROMATIC -> QuestionFactory.chromatics(level).let { choices ->
                val question = ChromaticQuestion(factory.nextTonic(1), listOf(choices.first().semitones), 0, choices)
                choices.mapIndexed { i, chromatic ->
                    val name = tr("${chromatic.label}: tra ${names.withArticle(chromatic.lower)} e ${names.withArticle(chromatic.upper)}", "${chromatic.label}: between ${names.withArticle(chromatic.lower)} and ${names.withArticle(chromatic.upper)}")
                    name to question.between(chromatic).let { if (i == 0) cadence(question.tonic).then(it, 0.4) else it }
                }
            }
            Exercise.NEW_KEY -> QuestionFactory.newKeys(level).map { degree ->
                val question = factory.question(exercise, level, degree) as NewKeyQuestion
                tr("La nuova tonica è ${names.withArticle(degree)}", "Home moves ${names.to(degree)}") to question.aidedSound
            }
            Exercise.CHANGED_BAR ->
                listOf(tr("Cambia la prima battuta", "The first bar changes"), tr("Cambia la seconda battuta", "The second bar changes")).mapIndexed { i, name -> name to factory.question(exercise, 1, i).sound }
            Exercise.TRANSCRIBE -> {
                val tonic = factory.nextTonic(1)
                listOf(FamousTune.FRERE_JACQUES to 4, FamousTune.ODE_TO_JOY to 8, FamousTune.MAHLER to 5).mapIndexed { i, (tune, size) ->
                    val fragment = Fragment(tune, 0, size)
                    val score = fragment.score(tonic, 0.5, accompanied = false)
                    val degrees = fragment.notes.joinToString("–") { tune.mode.names.short(Degree.at(it.step)) }
                    "${tune.title}: $degrees" to if (i == 0 || tune.mode == Mode.MINOR) cadence(tonic, tune.mode).then(score, 0.4) else score
                }
            }
            else -> Option.of(exercise)!!.map { it.label to factory.question(exercise, 1, it).aidedSound }
        }
        return Examples(exercise, items)
    }

    /** I giri si ascoltano tutti nella stessa tonalità, e la cadenza la fissa all'inizio. */
    private fun loopExamples(exercise: Exercise): Examples {
        val level = level(exercise)
        val tonic = factory.nextTonic(1, QuestionFactory.CHORD_TONICS)
        val items = when (exercise) {
            Exercise.LOOP -> LoopQuestion(tonic, Loops.CIRCLE, emptyList(), strummed = true).let { question ->
                listOf("I V vi IV", "I vi IV V", "I vi ii V").map(Loops::of).map { it.label to question.play(it, strongBass = false) }
            }
            Exercise.LOOP_START -> LoopFactory.startChoices(level).map { start ->
                LoopStartQuestion(tonic, start, emptyList()).let { tr("Dal ${start.label}: ${it.loop.label}", "From the ${start.label}: ${it.loop.label}") to it.play(start) }
            }
            else -> WriteLoopQuestion(tonic, Chart.SINGLE.first(), 0).let { question ->
                listOf(question.answer.label to question.play(question.answer), tr("Solo il suo basso", "Just its bass") to question.bassLine)
            }
        }
        return Examples(exercise, items.mapIndexed { i, (name, score) -> name to if (i == 0) cadence(tonic).then(score, 0.4) else score })
    }

    /** Gli accordi nuovi, accanto a quelli a cui somigliano. Quando arrivano si presentano con una spiegazione semplice. */
    private fun newChordExamples(exercise: Exercise): Examples {
        val level = level(exercise)
        val tonic = factory.nextTonic(1, QuestionFactory.CHORD_TONICS)
        val choices = NewChordFactory.choices(exercise, level)
        val new = if (exercise == Exercise.THIRD_CHORD) Harmony.MEDIANT else if (exercise == Exercise.FLAT_SEVEN_CHORD) Harmony.SUBTONIC else CompleteLoops.newChord(level)
        if (exercise == Exercise.MISSING_CHORD || exercise == Exercise.FLAT_SEVEN_CHORD && level == 3) {
            val loops = if (exercise == Exercise.MISSING_CHORD) CompleteLoops.of(level) else CompleteLoops.FLAT_SEVEN
            val alone = Voicing.close(new).score(tonic, 1.6, null)
            val items = listOf(new.withArticle.replaceFirstChar { it.uppercase() } to cadence(tonic, loops.mode).then(alone, 0.4)) +
                loops.with.take(3).map { loop -> loop.label to MissingChordQuestion(exercise, tonic, loops.mode, loop, 1, choices).play(loop[1]) }
            return Examples(exercise, items, chords = listOf(new))
        }
        // Il V e il ♭VII si sentono andare al I; degli altri si sente il basso da solo.
        val inverted = Voicing.INVERTED.first().takeIf { exercise == Exercise.THIRD_CHORD && level == 3 }
        val voicings = choices.map(Voicing::close) + listOfNotNull(inverted)
        val items = voicings.map { chord ->
            val question = NewChordQuestion(exercise, tonic, chord, choices)
            val name = if (chord.inversion > 0) tr("I con il 3 al basso", "I with the 3 in the bass") else tr("${chord.harmony.label}: il basso è ${chord.bassName}", "${chord.harmony.label}: the bass is ${chord.bassName}")
            name to if (exercise == Exercise.FLAT_SEVEN_CHORD) question.goingHome(chord) else question.withBass(chord)
        }
        return Examples(
            exercise, items.mapIndexed { i, (name, score) -> name to if (i == 0) cadence(tonic).then(score, 0.4) else score },
            chords = voicings.map { it.harmony.takeIf { harmony -> harmony == new } },
        )
    }

    /** Le dominanti secondarie, accanto agli accordi minori con la stessa fondamentale o seguite dall'accordo verso cui tirano. */
    private fun dominantExamples(exercise: Exercise): Examples {
        val level = level(exercise)
        val tonic = factory.nextTonic(1, QuestionFactory.CHORD_TONICS)
        var cards = emptyList<Harmony?>()
        val items = when {
            exercise == Exercise.WRITE_DOMINANTS -> DominantLoops.toWrite(level).take(2).map { loop ->
                loop.label to WriteLoopQuestion(tonic, Chart(loop.map(::listOf)), 0, exercise).play(loop)
            }
            exercise == Exercise.DOMINANT_PULL -> {
                val dominants = DominantFactory.arrivals(level).map { target -> Harmony.SECONDARY.first { it.target == target } }
                cards = dominants
                dominants.map { "${it.label}–${it.target!!.label}" to ArrivalQuestion(tonic, emptyList(), it, emptyList()).arriving(it.target!!) }
            }
            level == 3 -> DominantFactory.pairs(1).single().let { pair ->
                val (loop, missing) = DominantLoops.gaps(pair.last()).first()
                val question = MissingChordQuestion(exercise, tonic, Mode.MAJOR, loop, missing, pair)
                pair.map { question.with(it).label to question.play(it) }
            }
            // Al secondo gradino si presentano le coppie nuove.
            else -> DominantFactory.pairs(level).drop(level - 1).flatten().let { chords ->
                cards = chords.map { it.takeIf { chord -> chord.target != null } }
                chords.map { it.label to Voicing.close(it).let { chord -> DominantQuestion(tonic, chord, emptyList()).withThird(chord) } }
            }
        }
        return Examples(exercise, items.mapIndexed { i, (name, score) -> name to if (i == 0) cadence(tonic).then(score, 0.4) else score }, chords = cards)
    }

    /** Gli stessi giri alla chitarra: gli accordi con il disegno delle dita, le pennate e il capotasto, i power chord. */
    private fun guitarLoopExamples(exercise: Exercise): Examples {
        val level = level(exercise)
        fun List<Pair<String, Score>>.after(cadence: Score) = mapIndexed { i, (name, score) -> name to if (i == 0) cadence.then(score, 0.4) else score }
        return when (exercise) {
            Exercise.GUITAR_CHORD -> {
                val key = GuitarLoopFactory.keys(level).random(random)
                val chords = if (level < 3) Harmony.MAJOR_KEY else GuitarLoopFactory.choices(3) - Harmony.MAJOR_KEY.toSet()
                val question = GuitarChordQuestion(key, Harmony.TONIC, chords)
                Examples(exercise, chords.map { key.chord(it).name to question.play(it) }.after(key.cadence()), guitar = GuitarExamples(key, chords, progress.leftHanded))
            }
            Exercise.WRITE_GUITAR_LOOP -> {
                val question = GuitarLoopQuestion(GuitarKey.G, Loops.CIRCLE, strummed = level > 1)
                val names = question.answer.joinToString("–") { question.key.chord(it).label }
                val items = when (level) {
                    1 -> listOf(question, question.copy(answer = Loops.of("I vi ii V"))).map { q -> q.answer.joinToString("–") { q.key.chord(it).label } to q.play(q.answer) }
                    2 -> listOf(names to question.play(question.answer))
                    else -> listOf(tr("Senza capotasto", "Without a capo") to question.play(question.answer), tr("Capotasto al 2", "Capo 2") to question.copy(capo = 2).let { it.play(it.answer) })
                }
                Examples(exercise, items.after(question.key.cadence()))
            }
            else -> {
                val question = PowerChordQuestion(5, listOf(0), level)
                val new = when (level) { 1 -> listOf(0, 5, 7); 2 -> listOf(3, -2); else -> listOf(8) }
                val items = new.map { root ->
                    if (root == 0) tr("Sull’1", "On the 1") to question.play(listOf(0))
                    else tr("Dall’1 al ${BluesNote.at(root).label}", "From the 1 to the ${BluesNote.at(root).label}") to question.play(listOf(0, root))
                }
                Examples(exercise, items)
            }
        }
    }

    /** Le figure nuove si presentano qui, con il nome vero e una spiegazione semplice. */
    private fun rhythmExamples(exercise: Exercise): Examples {
        val level = level(exercise)
        if (exercise == Exercise.METER) {
            return Examples(exercise, listOf(3, 4).map { count ->
                val tune = CountedTune.random(random, count, factory.nextTonic(2), lightBass = false)
                tr("In $count", "In $count") to tune.counted(count)
            })
        }
        if (exercise.stage == 15) return splitExamples(exercise, level)
        if (exercise.stage == 17) return meterExamples(exercise, level)
        if (exercise.stage == 16) return syncopationExamples(exercise, level)
        val bar = HeldBar.random(random, factory.nextTonic(2))
        fun Cell.example() = label to bar.play(List(maxOf(1, BEATS_PER_BAR / beats)) { this })
        if (exercise == Exercise.LENGTH) {
            val cells = (if (level == 1) listOf(1, 2, 4) else listOf(1, 2, 3, 4)).map(Cell::lasting)
            return Examples(exercise, cells.map { it.example() }, cells)
        }
        val tiles = Cell.tiles(level)
        // Al primo gradino si presentano tutte, poi solo quella che arriva. Da sola la pausa non si sentirebbe.
        val cells = if (level == 1) tiles else listOf(tiles.last())
        val examples = cells.map { if (it == Cell.REST) it.label to bar.play(listOf(Cell.QUARTER, it, Cell.QUARTER, it)) else it.example() }
        return Examples(exercise, examples + ((if (level == 1) tr("Tutte insieme", "All together") else tr("Insieme alle altre", "Together with the others")) to bar.question(Cell.bars(level).random(random))), cells)
    }

    private fun splitExamples(exercise: Exercise, level: Int): Examples {
        val bar = SplitBar.random(random, factory.nextTonic(2))
        fun Cell.example() = label to bar.play(List(BEATS_PER_BAR) { this })
        if (exercise == Exercise.SPLIT) return Examples(exercise, Cell.SPLITS.map { it.example() }, Cell.SPLITS)
        if (exercise == Exercise.TAP_GROUPS) {
            val fast = if (level == 2) Cell.TRIPLET else Cell.SIXTEENTHS
            return Examples(exercise, listOf(
                fast.example(), tr("Una battuta da ripetere", "A bar to repeat") to bar.question(Cell.tapped(level).random(random)),
            ))
        }
        // Solo il gruppo che arriva è nuovo; quello di prima si riascolta per confronto.
        val (before, new) = Cell.groups(level).takeLast(2)
        return Examples(exercise, listOf(
            new.example(), before.example(), tr("Dentro una battuta", "Inside a bar") to bar.question(listOf(Cell.QUARTER, Cell.QUARTER, new, Cell.QUARTER)),
        ), listOf(new))
    }

    private fun meterExamples(exercise: Exercise, level: Int): Examples {
        val tonic = factory.nextTonic(2)
        fun bar(meter: Meter) = MeterBar.random(random, meter, tonic, melodic = level == 3)
        fun example(meter: Meter) = "In ${meter.label}" to bar(meter).question(meter.tapped.random(random))
        return when {
            exercise == Exercise.COMPOUND -> SixEighthsTune.random(random, Meter.THREE_FOUR, tonic, chorded = true, varied = false).let { tune ->
                Examples(exercise, Meter.entries.map { "In ${it.label}" to tune.counted(it) })
            }
            // Le figure del 6/8 sono nuove; quelle del 3/4 si conoscono già.
            exercise == Exercise.BUILD_METERS && level == 2 -> bar(Meter.SIX_EIGHT).let { bar ->
                val tiles = Meter.SIX_EIGHT.tiles
                Examples(exercise, tiles.map { cell -> cell.label to bar.play(List(Meter.SIX_EIGHT.total) { cell }) }, tiles)
            }
            level == 3 || exercise == Exercise.TAP_METERS -> Examples(exercise, Meter.entries.map(::example))
            else -> Examples(exercise, List(2) { i ->
                (if (i == 0) tr("Una battuta in 3/4", "A bar in 3/4") else tr("Un’altra", "Another one")) to example(Meter.THREE_FOUR).second
            })
        }
    }

    private fun syncopationExamples(exercise: Exercise, level: Int): Examples {
        val bar = SplitBar.steady(random, factory.nextTonic(2))
        if (exercise == Exercise.OFFBEAT) {
            return Examples(exercise, listOf(Option.ON_CLICK, Option.OFF_CLICK).map { it.label to OffbeatQuestion(bar, emptyList(), it).sound })
        }
        val quarters = List(2) { Cell.QUARTER }
        val twice = bar.play(List(2) { Cell.SYNCOPATION })
        return when {
            exercise == Exercise.BUILD_SYNCOPATION -> Examples(exercise, listOf(
                Cell.SYNCOPATION.label to twice, tr("Insieme alle altre", "Together with the others") to bar.question(Cell.SYNCOPATED.random(random)),
            ))
            level == 1 -> Examples(exercise, listOf(
                Cell.SYNCOPATION.label to twice, tr("Senza sincope", "Without syncopation") to bar.play(List(4) { if (it % 2 == 0) Cell.EIGHTHS else Cell.QUARTER }),
            ), listOf(Cell.SYNCOPATION))
            level == 2 -> Examples(exercise, listOf(
                tr("Nella prima metà della battuta", "In the first half of the bar") to bar.question(listOf(Cell.SYNCOPATION) + quarters),
                tr("Nella seconda metà", "In the second half") to bar.question(quarters + Cell.SYNCOPATION),
            ))
            else -> Examples(exercise, listOf(
                Cell.TIED.label to bar.question(listOf(Cell.QUARTER, Cell.TIED, Cell.QUARTER)),
                tr("Le stesse crome, senza l’arco", "The same eighth notes, not tied") to bar.question(listOf(Cell.QUARTER, Cell.EIGHTHS, Cell.EIGHTHS, Cell.QUARTER)),
            ), listOf(Cell.TIED))
        }
    }

    private fun bluesExamples(exercise: Exercise): Content {
        val level = level(exercise)
        val board = factory.nextBoard()
        fun <T : Question> same(of: (T) -> List<Pair<String, Score>>): Examples {
            @Suppress("UNCHECKED_CAST")
            return Examples(exercise, of(factory.question(exercise, 1) as T))
        }
        return when (exercise) {
            Exercise.FIND_NOTE -> GuidedBoard(exercise, board, (listOf(BluesNote.ONE) + BluesFactory.notes(level)).distinct(), 4, progress.leftHanded)
            Exercise.LICK -> GuidedBoard(exercise, board, if (level == 3) BluesNote.BLUES else BluesNote.MINOR_PENTATONIC, 4, progress.leftHanded)
            Exercise.MAJOR_NOTE -> GuidedBoard(exercise, board.copy(major = true), (listOf(BluesNote.ONE) + BluesFactory.majorNotes(level)).distinct(), 4, progress.leftHanded)
            Exercise.MAJOR_LICK -> GuidedBoard(exercise, board.copy(major = true), BluesNote.MAJOR_BLUES, 4, progress.leftHanded)
            // Dalla stessa nota: così cambia solo il ♭7.
            Exercise.BLUES_SEVENTH -> same<SeventhQuestion> { q -> Option.of(exercise)!!.map { it.label to q.copy(answer = it).sound } }
            Exercise.BLUES_CHORDS -> same<BluesChordQuestion> { q ->
                BluesFactory.chords(level).mapIndexed { i, chord ->
                    val sound = q.withBass(chord)
                    tr("${chord.label}: il basso è ${DegreeNames.current.withArticle(chord.root)}", "${chord.label}: the bass is ${DegreeNames.current.withArticle(chord.root)}") to if (i == 0) bluesCadence(q.tonic).then(sound, 0.4) else sound
                }
            }
            Exercise.TWELVE_BARS -> same<TwelveBarQuestion> { q ->
                listOf(tr("Prima riga: I, I, I, I", "First row: I, I, I, I"), tr("Seconda riga: IV, IV, I, I", "Second row: IV, IV, I, I"), tr("Terza riga: V, IV, I, V", "Third row: V, IV, I, V")).mapIndexed { i, name -> name to q.row(i + 1) }
            }
            // Lo stesso accordo con ogni nota al centro.
            Exercise.SUS -> (factory.question(exercise, level) as SusQuestion).let { q ->
                Examples(exercise, q.options.map(q::example).mapIndexed { i, (name, score) -> name to if (i == 0) q.key.then(score, 0.4) else score })
            }
            Exercise.BLUE_NOTE -> same<BlueNoteQuestion> { q -> listOf(tr("Senza la blue note", "Without the blue note") to q.play(q.without), tr("Con la blue note", "With the blue note") to q.play(q.with)) }
            Exercise.PENTATONIC -> same<PentatonicQuestion> { q -> Option.of(exercise)!!.map { it.label to q.copy(answer = it).sound } }
            Exercise.BLUES_SCALES -> same<BluesScaleQuestion> { q -> Option.of(exercise)!!.map { it.label to q.copy(answer = it).sound } }
            else -> same<BendingQuestion> { q -> Option.of(exercise)!!.map { it.label to q.copy(start = 5, answer = it).sound } }
        }
    }

    /** I modi si ascoltano sopra la stessa nota di fondo: cambia solo il loro colore. */
    private fun modeExamples(exercise: Exercise): Content {
        val level = level(exercise)
        fun guided(modes: List<GuitarMode>) = modes.random(random).let { mode ->
            GuidedBoard(exercise, factory.nextBoard().copy(mode = mode), mode.notes, 4, progress.leftHanded)
        }
        if (exercise == Exercise.MODE_NOTE) return guided(ModeFactory.noteModes(level))
        if (exercise == Exercise.MODE_PHRASE) return guided(ModeFactory.phraseModes(level))
        val question = factory.question(exercise, minOf(level, 2)) as GuitarModeQuestion
        val items = if (question.byNote) {
            ModeFactory.pairs(exercise, level).flatMap { pair ->
                val example = GuitarModeQuestion(exercise, question.board, emptyList(), pair.first, pair.toList())
                pair.toList().map { mode ->
                    val steps = (if (example.tell == 4) listOf(0, 2, 3) else listOf(0, 2, 4)) + example.tell
                    "${example.note(mode).label}: ${mode.label.midSentence()}" to example.copy(steps = steps).play(mode)
                }
            }
        } else {
            ModeFactory.choices(exercise, level).map { mode ->
                tr("${mode.label}, con ${mode.signature { it.withArticle }}", "${mode.label}, with ${mode.signature { it.withArticle }}") to question.copy(steps = (0..7).toList()).play(mode)
            }
        }
        return Examples(exercise, items)
    }

    /** Un punto toccato sulla tastiera: suona sempre, e prima della correzione è anche la risposta. */
    fun touch(position: Position) {
        val single = Clip.SINGLE to picked(listOf(position.midi), cues = listOf(position.cue))
        when (val content = lesson?.content) {
            is GuidedBoard -> play(single)
            is Asking -> when {
                content.question is LickQuestion && content.feedback == null -> addTile(position)
                content.question is PowerChordQuestion -> addTile(content.question.board.semitones(position))
                content.feedback != null -> play(single)
                else -> {
                    select(position)
                    // Se è sbagliata parte già il confronto.
                    if (asking?.feedback?.correct == true) play(single)
                }
            }
            else -> {}
        }
    }

    private fun chordExamples(exercise: Exercise): Examples {
        val level = level(exercise)
        if (exercise == Exercise.CHORD_QUALITY) {
            // Dalla stessa nota, così cambia solo la terza.
            val question = factory.question(exercise, 1) as ChordQualityQuestion
            return Examples(exercise, Option.of(exercise)!!.map { it.label to question.split(it) })
        }
        val tonic = factory.nextTonic(1, QuestionFactory.CHORD_TONICS)
        fun chords(vararg harmonies: Harmony) = ProgressionQuestion(exercise, tonic, harmonies.map(Voicing::close))
        val items = when (exercise) {
            Exercise.CHORDS, Exercise.COLOR_CHORDS, Exercise.MINOR_CHORDS -> QuestionFactory.harmonies(exercise, level).map { harmony ->
                val chord = Voicing.close(harmony)
                tr("${harmony.label}: il basso è ${harmony.rootName}", "${harmony.label}: the bass is ${harmony.rootName}") to ChordQuestion(tonic, chord, emptyList()).withBass(chord)
            }
            Exercise.BASS_LINE -> chords(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT).let {
                listOf(tr("Tre accordi", "Three chords") to it.play(it.chords), tr("Solo il loro basso", "Just their bass") to it.bassLine(it.chords))
            }
            else -> listOf(
                chords(Harmony.TONIC, Harmony.DOMINANT, Harmony.TONIC),
                chords(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.TONIC),
                chords(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.TONIC),
            ).map { question -> question.answer.joinToString("–") { it.label } to question.play(question.chords) }
        }
        // La cadenza prima del primo esempio dà la tonalità.
        val mode = if (exercise == Exercise.MINOR_CHORDS) Mode.MINOR else Mode.MAJOR
        return Examples(exercise, items.mapIndexed { i, (name, score) -> name to if (i == 0) cadence(tonic, mode).then(score, 0.4) else score })
    }

    private fun reference(first: Int, interval: Interval, up: Boolean): Score {
        val notes = pair(first, interval, up)
        return interval.song(up)?.let { notes.then(it.score(first), 0.4) } ?: notes
    }

    /** Aiuto degli intervalli: quello scelto dalla stessa nota della domanda, seguito dalla sua canzone. */
    fun playReference(interval: Interval) {
        val score = when (val question = asking?.question) {
            is IsolatedIntervalQuestion -> reference(question.first, interval, question.up)
            is FindIntervalQuestion -> question.reference
            else -> return
        }
        play(Clip.SINGLE to score.withCue(null))
    }

    private val lesson get() = screen as? LessonScreen
    private val asking get() = lesson?.content as? Asking

    private fun update(content: Asking) {
        lesson?.let { screen = it.copy(content = content) }
    }

    /** Nella sessione e nei ripassi cambia lo strumento; la velocità solo per la domanda, così un errore si riascolta con calma. */
    private fun play(vararg clips: Pair<Clip, Score>, delayMillis: Long = 0) {
        val variation = asking?.variation ?: return player.play(*clips, delayMillis = delayMillis)
        val played = clips.map { (clip, score) -> clip to score.played(variation.instrument, if (clip == Clip.QUESTION) variation.speed else 1.0) }
        player.play(*played.toTypedArray(), delayMillis = delayMillis)
    }

    fun listen(delayMillis: Long = 0) {
        missed = !visible
        if (missed) return
        stopSinging()
        val score = when (val content = reading ?: lesson?.content) {
            is Reading -> content.example.sound
            is Guided -> guidedScore(content)
            is GuidedBoard -> {
                val board = content.board
                val up = board.line(content.notes, content.strings)
                // Dei modi si sente un'ottava sola, da casa a casa.
                val notes = if (board.mode == null) up else up.filter { board.semitones(it) in 12..24 }
                val way = notes + notes.dropLast(1).reversed()
                val melody = picked(way.map { it.midi }, if (board.mode == null) 0.6 else 0.45, way.map { it.cue })
                if (board.mode == null) bluesCadence(board.tonic).then(melody, 0.4) else overGround(board.tonic, melody)
            }
            is Examples -> content.items.indices.map { content.score(it) }.reduce { all, next -> all.then(next, 0.9) }
            is Asking -> {
                // Riascoltando un esercizio da battere si ricomincia a contare.
                if (content.question.exercise.tapping && content.feedback == null) {
                    pending?.cancel()
                    update(content.copy(selection = null))
                }
                if (content.aidVisible) content.question.aidedSound else content.question.sound
            }
            null -> return
        }
        play(Clip.QUESTION to score, delayMillis = delayMillis)
        if (asking?.question is SungQuestion && asking?.feedback == null) sing()
    }

    private fun Examples.score(i: Int) = items[i].second.withCue(i)

    fun playExample(i: Int) {
        val examples = lesson?.content as? Examples ?: return
        play(Clip.SINGLE to examples.score(i))
    }

    /** Aiuto di «Stessa melodia?», «Quale nota cambia?» e «Quale battuta cambia?»: si riascolta una melodia alla volta. */
    fun playVersion(version: Int) {
        val score = when (val question = asking?.question) {
            is MelodyQuestion -> question.play(version)
            is ChangedQuestion -> question.play(version)
            is ChangedBarQuestion -> question.play(version)
            is TranscribeQuestion -> question.half(second = version == 1)
            else -> return
        }
        play(Clip.SINGLE to score)
    }

    private fun guidedScore(guided: Guided): Score {
        val steps = guided.degrees.map { it.step }
        // Il 7 porta alla casa sopra: ci si arriva prima di tornare indietro.
        val up = if (Degree.SEVEN in guided.degrees) steps + 7 else steps
        val order = up + up.dropLast(1).reversed().ifEmpty { listOf(0) }
        return cadence(guided.tonic, guided.mode).then(melody(order.map { guided.tonic + scale(it, guided.mode) }, 0.9, order), 0.4)
    }

    /** Cambia tonalità durante l'ascolto guidato, per sentire che i gradi restano gli stessi. */
    fun changeKey() {
        val guided = lesson?.content as? Guided ?: return
        screen = lesson!!.copy(content = guided.copy(tonic = factory.nextTonic(2)))
        listen()
    }

    /** Un gradino toccato nel disegno della scala. */
    fun playStep(step: Int) {
        var mode = Mode.MAJOR
        val tonic = when (val content = lesson?.content) {
            is Guided -> content.tonic.also { mode = content.mode }
            is Asking -> when (val question = content.question) {
                is NumberQuestion -> question.home.also { mode = question.mode }
                is MissingQuestion -> question.tonic
                is KeyIntervalQuestion -> question.tonic
                // Nel registro del basso, come nella domanda.
                is ChordQuestion -> (question.tonic - 12).also { mode = question.mode }
                is NewChordQuestion -> (question.tonic - 12).also { if (step == 6 && question.exercise == Exercise.FLAT_SEVEN_CHORD) mode = Mode.MINOR }
                is ChromaticQuestion -> question.tonic
                is NewKeyQuestion -> question.path.tonic
                else -> return
            }
            else -> return
        }
        play(Clip.SINGLE to melody(listOf(tonic + scale(step, mode)), cues = listOf(step)))
    }

    /** Toccare una risposta la conferma subito. */
    fun select(choice: Any) {
        val asking = asking ?: return
        if (asking.feedback != null) return
        update(asking.copy(selection = choice))
        check()
    }

    fun addTile(tile: Any) {
        val asking = asking ?: return
        val question = asking.question as? TileQuestion ?: return
        val current = (asking.selection as? List<*>).orEmpty()
        // Una tessera che non ci sta più non si aggiunge.
        if (asking.feedback == null && (current + tile).filterNotNull().sumOf(question::size) > question.answer.sumOf(question::size)) return
        play(Clip.SINGLE to question.tile(tile))
        if (asking.feedback != null) return
        val placed = asking.copy(selection = current + tile)
        update(placed)
        // L'ultima tessera finisce di suonare, poi la risposta si verifica da sola.
        if (placed.isComplete) after(LAST_TILE_MILLIS, ::check)
    }

    fun removeTile() {
        val asking = asking ?: return
        pending?.takeIf { asking.feedback == null }?.cancel()
        val current = (asking.selection as? List<*>).orEmpty()
        val given = (asking.question as? TileQuestion)?.given.orEmpty()
        if (asking.feedback == null && current.size > given.size) update(asking.copy(selection = current.dropLast(1)))
    }

    /** Un tocco a tempo. [millis] è l'istante del tocco, non quello in cui l'app lo riceve. */
    fun tap(millis: Long) {
        val asking = asking ?: return
        if (asking.question is RepeatQuestion) return tapRhythm(asking, asking.question, millis)
        val question = asking.question as? TapQuestion ?: return
        if (asking.feedback != null) return
        // Il primo tocco dopo la fine della musica la fa ripartire.
        if (player.playing.value?.clip != Clip.QUESTION) return listen()
        val taps = (asking.selection as? List<*>).orEmpty().filterIsInstance<Long>()
        // Dopo una pausa si ricomincia a contare, senza dover riascoltare.
        val paused = taps.isNotEmpty() && millis - taps.last() > question.tune.beat * 2500
        update(asking.copy(selection = if (paused) listOf(millis) else taps + millis))
        check()
    }

    /** Si batte dopo aver ascoltato, e la risposta si verifica quando ci si ferma. */
    private fun tapRhythm(asking: Asking, question: RepeatQuestion, millis: Long) {
        if (asking.feedback != null) return
        val playing = player.playing.value
        if (playing != null && playing.cue != Bar.OVER) return
        player.stop()
        val taps = (asking.selection as? List<*>).orEmpty().filterIsInstance<Long>() + millis
        update(asking.copy(selection = taps))
        after((question.beat * TAPPING_OVER_BEATS * 1000).toLong()) {
            // Un tocco solo è quasi sempre uno sbaglio: si ricomincia.
            if (taps.size == 1) update(asking.copy(selection = null)) else check()
        }
    }

    /** Chi non può battere il tempo prosegue con un esercizio simile, senza tocchi a tempo. */
    fun skipTapping() {
        if (asking?.question?.exercise?.tapping != true) return
        pending?.cancel()
        if (mode != TRIAL) progress.skipsTapping = true
        if (mode !in MIXED_MODES) return goHome()
        steps = steps.mapIndexed { i, step ->
            if (i >= index && step is Ask && step.exercise.tapping) step.copy(exercise = step.exercise.sibling, forced = null) else step
        }
        if (focus?.tapping == true) focus = null
        player.stop()
        show()
    }

    private fun stopSinging() {
        singing?.cancel()
        voice = Voice()
    }

    /** Finito l'ascolto si accende il microfono; una nota tenuta vale come risposta. */
    private fun sing() {
        val question = asking?.question as? SungQuestion ?: return
        singing = viewModelScope.launch {
            player.playing.first { it != null }
            player.playing.first { it == null }
            delay(250)
            voice = Voice(listening = true)
            val heard = ArrayDeque<Double?>()
            microphone.pitches().collect { pitch ->
                heard.addLast(pitch)
                if (heard.size > HELD_WRONG) heard.removeFirst()
                voice = Voice(true, (voice.heights + pitch?.let(question::height)).takeLast(VOICE_TRACE))
                val answer = held(heard, HELD_RIGHT)?.takeIf { abs(question.distance(it)) <= 0.5 } ?: held(heard, HELD_WRONG)
                if (answer != null) select(answer)
            }
            // Dopo la risposta il disegno resta com'è; altrimenti il microfono non è disponibile.
            ensureActive()
            voice = Voice(denied = true)
        }
    }

    /** L'altezza media, se le ultime [count] misure sono una sola nota tenuta. */
    private fun held(heard: List<Double?>, count: Int): Double? {
        val last = heard.takeLast(count).filterNotNull().sorted()
        // Qualche misura mancata è normale; il vibrato resta entro un semitono e mezzo.
        if (heard.size < count || last.size < count * 0.9) return null
        val trimmed = last.subList(last.size / 10, last.size - last.size / 10)
        return if (trimmed.last() - trimmed.first() <= 1.5) trimmed[trimmed.size / 2] else null
    }

    /**
     * Chi adesso non può cantare passa oltre. In una lezione le domande cantate che restano diventano quelle dell'esercizio simile,
     * solo per questa volta: per non averle più c'è l'interruttore nelle Impostazioni.
     */
    fun skip() {
        val exercise = asking?.question?.exercise?.takeIf { it.singing } ?: return
        if (mode !in MIXED_MODES) return next()
        steps = steps.take(index) + steps.drop(index).mapNotNull { step ->
            when {
                step is Ask && step.exercise.singing -> step.copy(exercise = step.exercise.sibling, forced = null)
                step is GuidedListening && step.exercise.singing -> GuidedListening(step.exercise.sibling)
                step is Study && step.topic.before.singing -> null
                else -> step
            }
        }
        if (focus == exercise) focus = exercise.sibling
        stopSinging()
        player.stop()
        show()
    }

    fun showAid() {
        val asking = asking ?: return
        update(asking.copy(aidVisible = true))
        listen()
    }

    private fun check() {
        val asking = asking ?: return
        if (!asking.isComplete || asking.feedback != null) return
        val question = asking.question
        val feedback = question.check(asking.selection!!)
        singing?.cancel()
        player.stop()
        if (saving && !progress.isAhead(question.exercise)) {
            // La difficoltà scelta vale dalla prima risposta: aprire un esercizio e uscire non cambia niente.
            fixedLevel?.takeIf { !progress.skill(question.exercise).acquired }?.let {
                progress.chooseLevel(question.exercise, it)
                progress.markHeard(question.exercise)
                fixedLevel = null
            }
            progress.markIntroduced(question.exercise)
        }
        if (feedback.correct) {
            right++
            if (question is NumberQuestion) {
                keysHeard += question.tonic % 12
                degreesHeard += question.answer
            }
        } else {
            when (val given = asking.selection) {
                is Degree -> if (question is NumberQuestion) {
                    confusions += listOf(question.answer, given).sorted().map(question.mode.names::withArticle).joined()
                }
                is Interval -> confusions += listOf(question.answer as Interval, given).sorted().map { it.definite }.joined()
                is BluesChord -> confusions += listOf(question.answer as BluesChord, given).sorted().map { it.withArticle }.joined()
                is Position -> if (question is FindNoteQuestion) {
                    confusions += listOf(question.answer, question.board.note(given)).sortedBy { it.semitones }.map { it.withArticle }.joined()
                }
                is GuitarMode -> confusions += listOf(question.answer as GuitarMode, given).sorted().map { it.withArticle }.joined()
                is Harmony -> confusions += listOf(question.answer as Harmony, given).sorted().map { it.withArticle }.joined()
                is ChordType -> confusions += listOf(question.answer as ChordType, given).sorted().map { it.withArticle }.joined()
                is Chromatic -> confusions += listOf(question.answer as Chromatic, given).sorted().map { it.withArticle }.joined()
            }
            mistakes += question.exercise
            // La sfida è di cinque domande diverse: gli errori tornano nelle lezioni.
            if (mode != CHALLENGE && mode != TEST) steps = LessonPlan.requeue(steps, index, question.exercise, question.answer)
        }
        if (!asking.aidVisible) {
            record(question.exercise, feedback.correct)
            // In minore il 3, il 6 e il 7 hanno un altro suono.
            if (saving && !progress.isAhead(question.exercise) && question is NumberQuestion && question.mode == Mode.MAJOR) progress.recordDegree(question.answer, asking.selection as Degree)
        }
        update(asking.copy(feedback = feedback))
        if (feedback.correct) {
            val arrival = feedback.arrival?.takeIf { visible }
            if (arrival != null) play(Clip.RIGHT to arrival, delayMillis = 200)
            after(if (arrival != null) 400 + (arrival.duration * 1000).toLong() else if (feedback.song == null) CONFIRMATION_MILLIS else SONG_MILLIS, ::next)
        } else if (visible) {
            play(Clip.MINE to feedback.mine!!, Clip.RIGHT to feedback.right!!, delayMillis = 400)
        }
    }

    private fun record(exercise: Exercise, correct: Boolean) {
        when {
            mode == TRIAL -> Theme.of(exercise)?.let { theme -> trialLadders = trialLadders + (theme to ladder(theme).after(correct)) }
            progress.isAhead(exercise) -> {}
            mode == SESSION -> progress.recordSession(exercise, correct, progress.askedLevel(exercise))?.let { changes += exercise to it }
            saving && fixedLevel == null -> progress.record(exercise, correct, progress.askedLevel(exercise))?.let { changes += exercise to it }
        }
    }

    fun listenMine() = asking?.feedback?.mine?.let { play(Clip.MINE to it) }
    fun listenRight() = asking?.feedback?.right?.let { play(Clip.RIGHT to it) }

    /** Superato un livello si salta subito, poi si prova il successivo. */
    private fun finishTest() {
        report(finished = true)
        placeOnToday()
        val stage = testing!!
        val firstToday = markToday()
        val passed = right >= LessonPlan.TEST_PASS
        if (passed) {
            val exercises = plan().test(stage).filterIsInstance<Ask>().map { it.exercise }.distinct()
            // Prima si ripassa ciò che è andato peggio.
            progress.acquireFromTest(exercises.sortedByDescending { exercise -> mistakes.count { it == exercise } })
            skipped = skipped + stage
            plan().testStage?.takeIf { it > stage }?.let {
                postponed = firstToday
                return startTest(it)
            }
        }
        val notes = buildList {
            if (mistakes.isNotEmpty()) add(tr("Da allenare: ", "To practice: ") + mistakes.distinct().joinToString(", ") { quoted(it.title) })
            if (skipped.isNotEmpty()) add(tr("Ciò che hai saltato torna nei ripassi, a partire da domani", "What you skipped comes back in the reviews, starting tomorrow"))
            if (plan().testStage == null) add(PATH_FINISHED)
        }
        screen = EndScreen(
            title = when (skipped.size) {
                0 -> if (stage == 1) tr("Si parte dal livello 1", "You start from level 1") else tr("Si continua dal livello $stage", "You continue from level $stage")
                1 -> tr("Livello ${skipped.single()} superato", "Level ${skipped.single()} passed")
                else -> tr("Livelli ${skipped.map(Int::toString).joined()} superati", "Levels ${skipped.map(Int::toString).joined()} passed")
            },
            right = right,
            total = right + mistakes.size,
            comparison = if (passed) null else tr("Per saltare il livello $stage ne servono ${LessonPlan.TEST_PASS} su ${LessonPlan.TEST_QUESTIONS}", "To skip level $stage you need ${LessonPlan.TEST_PASS} out of ${LessonPlan.TEST_QUESTIONS}"),
            notes = notes,
            firstToday = firstToday,
            milestone = progress.saveRating(),
            rating = progress.rating(),
        )
    }

    /** Un livello superato nel test porta subito al test dopo: ciò che spetta alla prima volta di oggi si vede alla fine. */
    private var postponed: FirstToday? = null

    /** Segna la giornata. Null se oggi ci si era già esercitati e non resta niente da mostrare. */
    private fun markToday(): FirstToday? {
        val first = !progress.practisedToday()
        progress.markToday()
        if (!first) return postponed.also { postponed = null }
        postponed = null
        val asked = steps.filterIsInstance<Ask>().map { it.exercise }.toSet()
        return FirstToday(progress.streak(), progress.week(), progress.isBack(), progress.nextCuriosity(focus, asked, random))
    }

    private fun finish() {
        report(finished = true)
        if (mode == TRIAL) return finishTrial()
        val firstToday = markToday()
        val total = steps.count { it is Ask }
        val previous = progress.saveResult(mode, right)
        if (mode == CHALLENGE) progress.saveChallenge(right) else progress.countFinished()
        // Conta solo l'ultimo cambio di ogni esercizio.
        val lastChanges = changes.associate { it }
        focus?.let {
            if (it !in lastChanges && !progress.skill(it).acquired) progress.countLesson(it)
            if (mode == LESSON) progress.lastTrack = it.track
        }
        if (mode == SESSION) sessionTrack?.let { progress.lastTrack = it }
        val names = DegreeNames.current
        val notes = buildList {
            confusions.groupingBy { it }.eachCount().maxByOrNull { it.value }?.let { (pair, times) ->
                add(tr("Hai scambiato $pair", "You mixed up $pair") + if (times == 1) tr(" una volta", " once") else tr(": $times volte", " $times times"))
            }
            lastChanges.forEach { (exercise, change) ->
                val level = exercise.levels[progress.level(exercise) - 1].midSentence()
                add(
                    quoted(exercise.title) + ": " + when (change) {
                        LevelChange.UP -> tr("sali a $level", "up to $level")
                        LevelChange.DOWN -> tr("torni a $level", "back to $level")
                        LevelChange.ACQUIRED -> tr("abilità imparata", "skill acquired")
                    },
                )
            }
            if (trying) add(tr("È oltre il tuo livello: lezioni e punti restano come prima", "It’s beyond your level: your lessons and points stay as they were"))
            if (mode == SESSION) addAll(themeNotes())
            if (mode == LESSON && pathFinished()) add(PATH_FINISHED)
        }
        val comparison = previous?.let { if (mode == CHALLENGE) tr("Nella sfida precedente erano $it", "You got $it in the previous challenge") else tr("La volta scorsa erano $it", "You got $it last time") }
        val milestone = progress.saveRating()
        val rating = progress.rating()
        screen = EndScreen(title(names), right, total, comparison, notes, firstToday, rating, milestone, extra(rating), plainTitle = mode == SESSION || degreesHeard.size < 2)
    }

    /** I punti del percorso facoltativo che era al centro: negli 8 livelli questa lezione si vede appena. */
    private fun extra(rating: Rating): TrackRating? {
        val track = when (mode) {
            LESSON -> focus?.track
            SESSION -> sessionTrack
            CHALLENGE -> null
            else -> steps.firstNotNullOfOrNull { (it as? Ask)?.exercise?.track }
        } ?: return null
        return rating.extras[track]?.let { TrackRating(track, it, extrasBefore[track] ?: 0) }
    }

    private fun finishTrial() {
        screen = EndScreen(tr("Prova finita", "Trial finished"), right, steps.count { it is Ask }, null, themeNotes() + tr("I tuoi progressi sono rimasti come prima", "Your progress stayed as it was"))
    }

    private fun themeNotes() = laddersBefore.mapNotNull { (theme, before) ->
        val step = ladder(theme).step
        if (step == before.step) return@mapNotNull null
        tr("«${theme.label}» ${if (step > before.step) "diventa più difficile" else "diventa più facile"}: ${Ladder.STEPS[step - 1].midSentence()}", "“${theme.label}” gets ${if (step > before.step) "harder" else "easier"}: ${Ladder.STEPS[step - 1].midSentence()}")
    }

    private fun title(names: DegreeNames): String {
        if (mode == SESSION) return tr("Sessione finita", "Session finished")
        if (degreesHeard.size < 2) return when (mode) {
            LESSON -> tr("Lezione finita", "Lesson finished")
            CHALLENGE -> tr("Sfida finita", "Challenge finished")
            else -> tr("Esercizio finito", "Exercise finished")
        }
        val degrees = degreesHeard.sorted().map(names::short)
        val list = degrees.joined()
        val words = listOf(tr("una sola", "one"), tr("due", "two"), tr("tre", "three"), tr("quattro", "four"), tr("cinque", "five"), tr("sei", "six"), tr("sette", "seven"), tr("otto", "eight"), tr("nove", "nine"), tr("dieci", "ten"), tr("undici", "eleven"), tr("dodici", "twelve"))
        val keys = keysHeard.size
        return tr("Oggi hai distinto $list in ${words[keys - 1]} tonalità", "Today you told $list apart in ${words[keys - 1]} ${if (keys == 1) "key" else "keys"}")
    }

    companion object {
        private const val LESSON = "lezione"
        private const val CHALLENGE = "sfida"
        private const val TEST = "test"
        private const val SESSION = "sessione"
        private const val TRIAL = "prova"
        private val PATH_FINISHED get() = tr("Hai finito il percorso: da adesso c’è la sessione quotidiana", "You’ve finished the path: from now on there’s the daily session")

        /** Più esercizi insieme, scelti dal piano e non dall'utente. */
        private val MIXED_MODES = setOf(LESSON, CHALLENGE, TEST, SESSION, TRIAL)

        /** Le domande delle lezioni su ciò che si è già incontrato, e il primo esercizio del livello da cui cambia lo strumento. */
        private val REVIEW_PHASES = setOf(LessonPlan.REVIEW, LessonPlan.MIXED)
        private val FIRST_VARIED = Exercise.PULL

        /** Misure del microfono, circa 43 al secondo: una nota giusta si accetta prima di una sbagliata. */
        private const val HELD_RIGHT = 26
        private const val HELD_WRONG = 48
        const val VOICE_TRACE = 130
        const val LAST_TILE_MILLIS = 700L

        /** Dopo quanti battiti di silenzio un ritmo battuto si considera finito. */
        private const val TAPPING_OVER_BEATS = 1.8

        /** Quanto resta visibile la conferma prima di passare alla domanda dopo. */
        const val CONFIRMATION_MILLIS = 1200L

        /** Il tempo di leggere anche il titolo di una canzone. */
        const val SONG_MILLIS = 3200L
    }
}
