package app.recia.lesson

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.recia.audio.AndroidMicrophone
import app.recia.audio.AndroidPlayer
import app.recia.audio.Clip
import app.recia.audio.Microphone
import app.recia.audio.Player
import app.recia.exercise.ChangedQuestion
import app.recia.exercise.Exercise
import app.recia.exercise.Feedback
import app.recia.exercise.MelodyQuestion
import app.recia.exercise.MissingQuestion
import app.recia.exercise.NumberQuestion
import app.recia.exercise.Option
import app.recia.exercise.PullQuestion
import app.recia.exercise.Question
import app.recia.exercise.QuestionFactory
import app.recia.exercise.Shape
import app.recia.exercise.SingQuestion
import app.recia.exercise.TapQuestion
import app.recia.exercise.TapRhythmQuestion
import app.recia.exercise.TileQuestion
import app.recia.exercise.check
import app.recia.music.BEATS_PER_BAR
import app.recia.music.Bar
import app.recia.music.Degree
import app.recia.music.DegreeNames
import app.recia.music.Figure
import app.recia.music.MIXED_RHYTHMS
import app.recia.music.Score
import app.recia.music.cadence
import app.recia.music.melody
import app.recia.music.phrase
import app.recia.music.scale
import app.recia.music.tonalMelody
import java.time.LocalDate
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface Screen

/** Primo avvio: si parte da zero o si fa il test. */
data object WelcomeScreen : Screen

enum class Tab { PATH, CHALLENGE, PROGRESS }

data class HomeScreen(
    val tab: Tab,
    val skills: List<Skill>,
    /** L'esercizio al centro della prossima lezione. */
    val focus: Exercise?,
    val today: LocalDate,
    val streak: Int,
    val practisedToday: Boolean,
    val canRepair: Boolean,
    val week: List<Pair<LocalDate, DayState>>,
    val challenges: List<Pair<LocalDate, Int?>>,
    /** Il livello che il test può far saltare, se ce n'è uno. */
    val testStage: Int?,
) : Screen {
    val challengeToday get() = challenges.last().second
}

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
data class Guided(val tonic: Int, val degrees: List<Degree>) : Content

/** Un esempio per ogni risposta possibile. */
data class Examples(val exercise: Exercise, val items: List<Pair<String, Score>>) : Content

data class Asking(
    val question: Question,
    val aidVisible: Boolean,
    val aidAvailable: Boolean,
    /** La risposta data; con le tessere e con i tocchi ciò che è stato composto o battuto finora. */
    val selection: Any? = null,
    val feedback: Feedback? = null,
) : Content {
    val isComplete
        get() = when (question) {
            is TileQuestion -> (selection as? List<*>)?.size == question.answer.size
            // Con due tocchi c'è già un ritmo; si verifica quando chi batte si ferma.
            is TapRhythmQuestion -> (selection as? List<*>).orEmpty().size >= 2
            is TapQuestion -> (selection as? List<*>)?.size == TapQuestion.TAPS
            else -> selection != null
        }
}

/** Ciò che il microfono sente in «Canta casa». [distances] sono i semitoni da casa, null quando non si canta. */
data class Voice(val listening: Boolean = false, val distances: List<Double?> = emptyList())

data class EndScreen(
    val title: String,
    val right: Int,
    val total: Int,
    /** Confronto con la volta precedente o soglia del test, se c'è. */
    val comparison: String?,
    val notes: List<String>,
    val streak: Int,
) : Screen

class AppViewModel(
    private val progress: Progress,
    private val factory: QuestionFactory = QuestionFactory(),
    private val microphone: Microphone = Microphone.none,
    createPlayer: (CoroutineScope) -> Player,
) : ViewModel() {
    val player = createPlayer(viewModelScope)

    private var tab = Tab.PATH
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

    /** Gradino scelto per esercitarsi su un'abilità già acquisita, senza toccare i progressi. */
    private var fixedLevel: Int? = null

    /** Livello su cui si sta facendo il test, e livelli già saltati in questo test. */
    private var testing: Int? = null
    private var skipped = listOf<Int>()
    private var mistakes = mutableListOf<Exercise>()
    private var right = 0
    private var keysHeard = mutableSetOf<Int>()
    private var degreesHeard = mutableSetOf<Degree>()
    private var confusions = mutableListOf<Set<Degree>>()
    private var changes = mutableListOf<Pair<Exercise, LevelChange>>()

    private fun plan() = LessonPlan(progress.skills(), progress.today(), progress.skipsTapping)

    private fun home() = HomeScreen(
        tab, progress.skills(), plan().focus, progress.today(), progress.streak(), progress.practisedToday(),
        progress.canRepair(), progress.week(), progress.challengeWeek(), plan().testStage,
    )

    fun startFromZero() {
        progress.markWelcomed()
        show(Tab.PATH)
    }

    fun show(tab: Tab) {
        this.tab = tab
        screen = home()
    }

    fun startLesson() {
        val plan = plan()
        fixedLevel = null
        focus = plan.focus
        start(LESSON, plan.lesson())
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
        fixedLevel = level.takeIf { skill.acquired && level != skill.level }
        if (fixedLevel == null && level != skill.level) progress.setLevel(exercise, level)
        if (exercise.tapping) progress.skipsTapping = false
        focus = null
        start("${exercise.name}_$level", LessonPlan.practice(exercise, level, skill.introduced))
    }

    private fun level(exercise: Exercise) = if (mode == TEST) exercise.required else fixedLevel ?: progress.level(exercise)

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
        show()
    }

    /** Quando l'app non è in primo piano non deve partire nessun suono. */
    fun onVisible(value: Boolean) {
        visible = value
        if (!value) {
            stopSinging()
            player.stop()
        } else if (screen is HomeScreen) {
            // Può essere passata la mezzanotte.
            screen = home()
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
        pending?.cancel()
        stopSinging()
        player.stop()
        screen = home()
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
            is GuidedListening -> guided(step.exercise)
            is Ask -> Asking(
                factory.question(step.exercise, level(step.exercise), step.forced, knownDegrees()),
                step.aidVisible, aidAvailable(step),
            )
        }
        screen = LessonScreen(
            number = steps.take(index + 1).count { it is Ask }.coerceAtLeast(1),
            total = steps.count { it is Ask },
            phase = when {
                step !is Ask && skipped.isNotEmpty() && mode == TEST -> "Livello ${skipped.last()} superato! Ora il livello $testing"
                mode in MIXED_MODES || step !is Ask -> step.phase
                else -> step.exercise.let { it.levels[level(it) - 1] }
            },
            content = content,
            leavingNote = when {
                mode != TEST -> "Le risposte date restano valide, ma la prossima volta riparti dalla prima domanda."
                skipped.isEmpty() -> "Il test si interrompe e i tuoi progressi restano come prima."
                else -> "Il livello ${skipped.last()} resta superato. Il livello $testing lo farai con le lezioni."
            },
        )
        listen(delayMillis = 300)
    }

    /** Al primo gradino l'aiuto si può chiedere; più avanti sparisce, e nella sfida non c'è mai. */
    private fun aidAvailable(step: Ask) =
        mode != CHALLENGE && mode != TEST && LessonPlan.hasAid(step.exercise) && level(step.exercise) == 1

    /** In lezioni e sfide si usano solo i gradi già presentati. */
    private fun knownDegrees() =
        if (mode == LESSON || mode == CHALLENGE) QuestionFactory.knownDegrees(progress.level(Exercise.NUMBER)) else Degree.TRIAD

    private fun guided(exercise: Exercise): Content {
        fun example(name: String, forced: Any?, level: Int = level(exercise)) =
            name to factory.question(exercise, level, forced).sound
        val options = Option.of(exercise)
        return when {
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
            // Dopo ogni nota si sente anche dove si ferma.
            exercise == Exercise.PULL -> Examples(
                exercise,
                options!!.map { it.label to (factory.question(exercise, 1, it) as PullQuestion).aidedSound },
            )
            exercise == Exercise.CHANGED -> Examples(
                exercise,
                listOf("Cambia la prima nota", "Cambia la seconda nota", "Cambia l’ultima nota").mapIndexed { i, name -> example(name, i, 1) },
            )
            exercise == Exercise.RHYTHM || exercise == Exercise.COMPOSE || exercise == Exercise.TAP_RHYTHM -> {
                val bar = Bar.random(Random.Default, factory.nextTonic(2), clicked = true, melodic = false)
                Examples(
                    exercise,
                    listOf(
                        "Semiminime" to bar.question(List(BEATS_PER_BAR) { Figure.QUARTER }),
                        "Crome, a due a due" to bar.question(List(BEATS_PER_BAR) { Figure.EIGHTHS }),
                        "Insieme" to bar.question(MIXED_RHYTHMS.random()),
                    ),
                )
            }
            options != null -> Examples(exercise, options.map { example(it.label, it) })
            exercise == Exercise.SHAPE -> Examples(exercise, Shape.entries.map { example(it.label, it) })
            exercise == Exercise.TAP -> {
                val tune = (factory.question(exercise, 1) as TapQuestion).tune
                Examples(exercise, listOf("Con il clic" to tune.score(2).with(tune.clicks(0, 8)), "Solo musica" to tune.score(2)))
            }
            else -> {
                val steps = tonalMelody(Random.Default, 6, 0)
                val tonic = factory.nextTonic(2)
                val home = melody(listOf(tonic), 1.2)
                Examples(exercise, listOf("Una melodia" to phrase(steps.map { tonic + scale(it) }), "La sua casa" to home))
            }
        }
    }

    private val lesson get() = screen as? LessonScreen
    private val asking get() = lesson?.content as? Asking

    private fun update(content: Asking) {
        lesson?.let { screen = it.copy(content = content) }
    }

    fun listen(delayMillis: Long = 0) {
        if (!visible) return
        stopSinging()
        val score = when (val content = lesson?.content) {
            is Guided -> guidedScore(content)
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
        player.play(Clip.QUESTION to score, delayMillis = delayMillis)
        if (asking?.question is SingQuestion && asking?.feedback == null) sing()
    }

    private fun Examples.score(i: Int) = items[i].second.withCue(i)

    fun playExample(i: Int) {
        val examples = lesson?.content as? Examples ?: return
        player.play(Clip.SINGLE to examples.score(i))
    }

    /** Aiuto di «Stessa melodia?» e «Quale nota cambia?»: si riascolta una melodia alla volta. */
    fun playVersion(version: Int) {
        val score = when (val question = asking?.question) {
            is MelodyQuestion -> question.play(version)
            is ChangedQuestion -> question.play(version)
            else -> return
        }
        player.play(Clip.SINGLE to score)
    }

    private fun guidedScore(guided: Guided): Score {
        val steps = guided.degrees.map { it.step }
        // Il 7 porta alla casa sopra: ci si arriva prima di tornare indietro.
        val up = if (Degree.SEVEN in guided.degrees) steps + 7 else steps
        val order = up + up.dropLast(1).reversed().ifEmpty { listOf(0) }
        return cadence(guided.tonic).then(melody(order.map { guided.tonic + scale(it) }, 0.9, order), 0.4)
    }

    /** Cambia tonalità durante l'ascolto guidato, per sentire che i gradi restano gli stessi. */
    fun changeKey() {
        val guided = lesson?.content as? Guided ?: return
        screen = lesson!!.copy(content = guided.copy(tonic = factory.nextTonic(2)))
        listen()
    }

    /** Un gradino toccato nel disegno della scala. */
    fun playStep(step: Int) {
        val tonic = when (val content = lesson?.content) {
            is Guided -> content.tonic
            is Asking -> when (val question = content.question) {
                is NumberQuestion -> question.home
                is MissingQuestion -> question.tonic
                else -> return
            }
            else -> return
        }
        player.play(Clip.SINGLE to melody(listOf(tonic + scale(step)), cues = listOf(step)))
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
        if (asking.feedback == null && current.size == question.answer.size) return
        player.play(Clip.SINGLE to question.tile(tile))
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
        if (asking.feedback == null && current.isNotEmpty()) update(asking.copy(selection = current.dropLast(1)))
    }

    /** Un tocco a tempo. [millis] è l'istante del tocco, non quello in cui l'app lo riceve. */
    fun tap(millis: Long) {
        val asking = asking ?: return
        if (asking.question is TapRhythmQuestion) return tapRhythm(asking, asking.question, millis)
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
    private fun tapRhythm(asking: Asking, question: TapRhythmQuestion, millis: Long) {
        if (asking.feedback != null) return
        val playing = player.playing.value
        if (playing != null && playing.cue != Bar.OVER) return
        player.stop()
        val taps = (asking.selection as? List<*>).orEmpty().filterIsInstance<Long>() + millis
        update(asking.copy(selection = taps))
        after((question.bar.beat * TAPPING_OVER_BEATS * 1000).toLong()) {
            // Un tocco solo è quasi sempre uno sbaglio: si ricomincia.
            if (taps.size == 1) update(asking.copy(selection = null)) else check()
        }
    }

    /** Chi non può battere il tempo prosegue con un esercizio simile, senza tocchi a tempo. */
    fun skipTapping() {
        if (asking?.question?.exercise?.tapping != true) return
        pending?.cancel()
        progress.skipsTapping = true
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
        val question = asking?.question as? SingQuestion ?: return
        singing = viewModelScope.launch {
            player.playing.first { it != null }
            player.playing.first { it == null }
            delay(250)
            voice = Voice(listening = true)
            val heard = ArrayDeque<Double?>()
            microphone.pitches().collect { pitch ->
                heard.addLast(pitch)
                if (heard.size > HELD_WRONG) heard.removeFirst()
                voice = Voice(true, (voice.distances + pitch?.let(question::distance)).takeLast(VOICE_TRACE))
                val answer = held(heard, HELD_RIGHT)?.takeIf { abs(question.distance(it)) <= 0.5 } ?: held(heard, HELD_WRONG)
                if (answer != null) select(answer)
            }
            // Il microfono non è disponibile.
            voice = Voice()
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

    /** Passa oltre senza rispondere, solo negli esercizi facoltativi. */
    fun skip() {
        if (asking?.question is SingQuestion) next()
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
        if (mode != TEST) progress.markIntroduced(question.exercise)
        if (feedback.correct) {
            right++
            if (question is NumberQuestion) {
                keysHeard += question.tonic % 12
                degreesHeard += question.answer
            }
        } else {
            if (question is NumberQuestion) confusions += setOf(question.answer, asking.selection as Degree)
            mistakes += question.exercise
            // La sfida è di cinque domande diverse: gli errori tornano nelle lezioni.
            if (mode != CHALLENGE && mode != TEST) steps = LessonPlan.requeue(steps, index, question.exercise, question.answer)
        }
        if (!asking.aidVisible && fixedLevel == null && mode != TEST) {
            progress.record(question.exercise, feedback.correct)?.let { changes += question.exercise to it }
        }
        update(asking.copy(feedback = feedback))
        if (feedback.correct) {
            after(CONFIRMATION_MILLIS, ::next)
        } else if (visible) {
            player.play(Clip.MINE to feedback.mine!!, Clip.RIGHT to feedback.right!!, delayMillis = 400)
        }
    }

    fun listenMine() = asking?.feedback?.mine?.let { player.play(Clip.MINE to it) }
    fun listenRight() = asking?.feedback?.right?.let { player.play(Clip.RIGHT to it) }

    /** Superato un livello si salta subito, poi si prova il successivo. */
    private fun finishTest() {
        val stage = testing!!
        progress.markToday()
        val passed = right >= LessonPlan.TEST_PASS
        if (passed) {
            val exercises = plan().test(stage).filterIsInstance<Ask>().map { it.exercise }.distinct()
            // Prima si ripassa ciò che è andato peggio.
            progress.acquireFromTest(exercises.sortedByDescending { exercise -> mistakes.count { it == exercise } })
            skipped = skipped + stage
            plan().testStage?.takeIf { it > stage }?.let { return startTest(it) }
        }
        val notes = buildList {
            if (mistakes.isNotEmpty()) add("Da allenare: " + mistakes.distinct().joinToString(", ") { "«${it.title}»" })
            if (skipped.isNotEmpty()) add("Ciò che hai saltato torna nei ripassi, a partire da domani")
            if (plan().testStage == null) add("I livelli dopo il ${Exercise.stages.size} non ci sono ancora: per ora le lezioni sono di ripasso")
        }
        screen = EndScreen(
            title = when (skipped.size) {
                0 -> if (stage == 1) "Si parte dal livello 1" else "Si continua dal livello $stage"
                1 -> "Livello ${skipped.single()} superato"
                else -> "Livelli ${skipped.dropLast(1).joinToString(", ")} e ${skipped.last()} superati"
            },
            right = right,
            total = right + mistakes.size,
            comparison = if (passed) null else "Per saltare il livello $stage ne servono ${LessonPlan.TEST_PASS} su ${LessonPlan.TEST_QUESTIONS}",
            notes = notes,
            streak = progress.streak(),
        )
    }

    private fun finish() {
        progress.markToday()
        val total = steps.count { it is Ask }
        val previous = progress.saveResult(mode, right)
        if (mode == CHALLENGE) progress.saveChallenge(right)
        // Conta solo l'ultimo cambio di ogni esercizio.
        val lastChanges = changes.associate { it }
        focus?.let { if (it !in lastChanges && !progress.skill(it).acquired) progress.countLesson(it) }
        val names = DegreeNames.current
        val notes = buildList {
            confusions.groupingBy { it }.eachCount().maxByOrNull { it.value }?.let { (pair, times) ->
                val (a, b) = pair.sorted()
                add("Hai scambiato ${names.withArticle(a)} e ${names.withArticle(b)}" + if (times == 1) " una volta" else ": $times volte")
            }
            lastChanges.forEach { (exercise, change) ->
                val level = exercise.levels[progress.level(exercise) - 1].lowercase()
                add(
                    "«${exercise.title}»: " + when (change) {
                        LevelChange.UP -> "sali a $level"
                        LevelChange.DOWN -> "torni a $level"
                        LevelChange.ACQUIRED -> "abilità acquisita"
                    },
                )
            }
        }
        val comparison = previous?.let { if (mode == CHALLENGE) "Nella sfida precedente erano $it" else "La volta scorsa erano $it" }
        screen = EndScreen(title(names), right, total, comparison, notes, progress.streak())
    }

    private fun title(names: DegreeNames): String {
        if (degreesHeard.size < 2) return when (mode) {
            LESSON -> "Lezione finita"
            CHALLENGE -> "Sfida finita"
            else -> "Esercizio finito"
        }
        val degrees = degreesHeard.sorted().map(names::short)
        val list = degrees.dropLast(1).joinToString(", ") + " e " + degrees.last()
        val words = listOf("una sola", "due", "tre", "quattro", "cinque", "sei", "sette", "otto", "nove", "dieci", "undici", "dodici")
        val keys = keysHeard.size
        return "Oggi hai distinto $list in ${words[keys - 1]} tonalità"
    }

    companion object {
        private const val LESSON = "lezione"
        private const val CHALLENGE = "sfida"
        private const val TEST = "test"

        /** Più esercizi insieme, scelti dal piano e non dall'utente. */
        private val MIXED_MODES = setOf(LESSON, CHALLENGE, TEST)

        /** Misure del microfono, circa 43 al secondo: una nota giusta si accetta prima di una sbagliata. */
        private const val HELD_RIGHT = 26
        private const val HELD_WRONG = 48
        private const val VOICE_TRACE = 130
        const val LAST_TILE_MILLIS = 700L

        /** Dopo quanti battiti di silenzio un ritmo battuto si considera finito. */
        private const val TAPPING_OVER_BEATS = 1.8

        /** Quanto resta visibile la conferma prima di passare alla domanda dopo. */
        const val CONFIRMATION_MILLIS = 1200L

        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                AppViewModel(Progress(app), microphone = AndroidMicrophone()) { scope -> AndroidPlayer(app, scope) }
            }
        }
    }
}
