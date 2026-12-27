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
import app.recia.audio.AndroidPlayer
import app.recia.audio.Clip
import app.recia.audio.Player
import app.recia.exercise.Exercise
import app.recia.exercise.Feedback
import app.recia.exercise.NumberQuestion
import app.recia.exercise.Question
import app.recia.exercise.QuestionFactory
import app.recia.exercise.RebuildQuestion
import app.recia.exercise.Shape
import app.recia.exercise.ShapeQuestion
import app.recia.exercise.check
import app.recia.music.Degree
import app.recia.music.DegreeNames
import app.recia.music.Score
import app.recia.music.cadence
import app.recia.music.melody
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface Screen

data class HomeScreen(val levels: Map<Exercise, Int>, val streak: Int) : Screen

data class LessonScreen(
    val number: Int,
    val total: Int,
    val phase: String,
    val content: Content,
) : Screen

sealed interface Content

data class Guided(val tonic: Int, val degrees: List<Degree>) : Content

data class Asking(
    val question: Question,
    val aidVisible: Boolean,
    val aidAvailable: Boolean,
    /** Forma o grado scelto, oppure la lista di gradi composta finora. */
    val selection: Any? = null,
    val feedback: Feedback? = null,
) : Content {
    val isComplete
        get() = when (question) {
            is RebuildQuestion -> (selection as? List<*>)?.size == question.answer.size
            else -> selection != null
        }
}

data class EndScreen(
    val title: String,
    val right: Int,
    val total: Int,
    val previous: Int?,
    val notes: List<String>,
    val streak: Int,
) : Screen

class AppViewModel(
    private val progress: Progress,
    private val factory: QuestionFactory = QuestionFactory(),
    createPlayer: (CoroutineScope) -> Player,
) : ViewModel() {
    val player = createPlayer(viewModelScope)

    var screen by mutableStateOf<Screen>(home())
        private set

    /** Prossimo passo automatico: la verifica dell'ultima tessera o la domanda successiva. */
    private var pending: Job? = null
    private var visible = true

    private var steps = emptyList<Step>()
    private var index = 0
    private var mode = ""
    private var right = 0
    private var keysHeard = mutableSetOf<Int>()
    private var degreesHeard = mutableSetOf<Degree>()
    private var confusions = mutableListOf<Set<Degree>>()
    private var changes = mutableListOf<Pair<Exercise, LevelChange>>()

    private fun home() = HomeScreen(Exercise.entries.associateWith(progress::level), progress.streak())

    fun startLesson() = start(LESSON, LessonPlan.lesson())

    fun startPractice(exercise: Exercise, level: Int) {
        if (level != progress.level(exercise)) progress.setLevel(exercise, level)
        start("${exercise.name}_$level", LessonPlan.practice(exercise, level))
    }

    private fun start(mode: String, steps: List<Step>) {
        this.mode = mode
        this.steps = steps
        index = 0
        right = 0
        keysHeard = mutableSetOf()
        degreesHeard = mutableSetOf()
        confusions = mutableListOf()
        changes = mutableListOf()
        show()
    }

    /** Quando l'app non è in primo piano non deve partire nessun suono. */
    fun onVisible(value: Boolean) {
        visible = value
        if (!value) player.stop()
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
        player.stop()
        screen = home()
    }

    fun next() {
        pending?.cancel()
        player.stop()
        index++
        if (index < steps.size) show() else finish()
    }

    private fun show() {
        val step = steps[index]
        val content = when (step) {
            GuidedListening -> Guided(factory.nextTonic(1), QuestionFactory.knownDegrees(progress.level(Exercise.NUMBER)))
            is Ask -> Asking(generate(step), step.aidVisible, aidAvailable(step))
        }
        screen = LessonScreen(
            number = steps.take(index + 1).count { it is Ask }.coerceAtLeast(1),
            total = steps.count { it is Ask },
            phase = if (mode == LESSON || step !is Ask) step.phase else step.exercise.let { it.levels[progress.level(it) - 1] },
            content = content,
        )
        listen(delayMillis = 300)
    }

    /** Al primo gradino l'aiuto si può chiedere; più avanti sparisce. In Ricostruisci le tessere suonano sempre. */
    private fun aidAvailable(step: Ask) = step.exercise != Exercise.REBUILD && progress.level(step.exercise) == 1

    private fun generate(step: Ask): Question {
        val level = progress.level(step.exercise)
        return when (step.exercise) {
            Exercise.SHAPE -> factory.shape(level, step.forced as? Shape)
            Exercise.NUMBER -> factory.number(level, step.forced as? Degree)
            Exercise.REBUILD -> {
                // Nella lezione si usano solo i gradi già presentati.
                val known = if (mode == LESSON) QuestionFactory.knownDegrees(progress.level(Exercise.NUMBER)) else Degree.entries
                factory.rebuild(level, known, (step.forced as? List<*>)?.filterIsInstance<Degree>())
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
        val score = when (val content = lesson?.content) {
            is Guided -> guidedScore(content)
            is Asking -> content.question.sound
            null -> return
        }
        player.play(Clip.QUESTION to score, delayMillis = delayMillis)
    }

    private fun guidedScore(guided: Guided): Score {
        val order = guided.degrees + guided.degrees.drop(1).reversed() + Degree.ONE
        return cadence(guided.tonic)
            .then(melody(order.map { guided.tonic + it.semitones }, 0.9, order.map { it.step }), 0.4)
    }

    /** Cambia tonalità durante l'ascolto guidato, per sentire che i gradi restano gli stessi. */
    fun changeKey() {
        val guided = lesson?.content as? Guided ?: return
        screen = lesson!!.copy(content = guided.copy(tonic = factory.nextTonic(2)))
        listen()
    }

    fun playDegree(degree: Degree) {
        val tonic = when (val content = lesson?.content) {
            is Guided -> content.tonic
            is Asking -> when (val question = content.question) {
                is NumberQuestion -> question.home
                is RebuildQuestion -> question.tonic
                is ShapeQuestion -> return
            }
            null -> return
        }
        player.play(Clip.SINGLE to melody(listOf(tonic + degree.semitones), cues = listOf(degree.step)))
    }

    /** Toccare una risposta la conferma subito. */
    fun select(choice: Any) {
        val asking = asking ?: return
        if (asking.feedback != null) return
        update(asking.copy(selection = choice))
        check()
    }

    fun addTile(degree: Degree) {
        val asking = asking ?: return
        val question = asking.question as? RebuildQuestion ?: return
        val current = (asking.selection as? List<*>).orEmpty()
        if (asking.feedback != null) return playDegree(degree)
        if (current.size == question.answer.size) return
        playDegree(degree)
        val placed = asking.copy(selection = current + degree)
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
        player.stop()
        if (feedback.correct) {
            right++
            if (question is NumberQuestion) {
                keysHeard += question.tonic % 12
                degreesHeard += question.answer
            }
        } else {
            if (question is NumberQuestion) confusions += setOf(question.answer, asking.selection as Degree)
            steps = LessonPlan.requeue(steps, index, question.exercise, question.answer)
        }
        if (!asking.aidVisible) {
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

    private fun finish() {
        progress.markToday()
        val total = steps.count { it is Ask }
        val previous = progress.saveResult(mode, right)
        val names = DegreeNames.current
        val notes = buildList {
            confusions.groupingBy { it }.eachCount().maxByOrNull { it.value }?.let { (pair, times) ->
                val (a, b) = pair.sorted()
                add("Hai scambiato ${names.withArticle(a)} e ${names.withArticle(b)}" + if (times == 1) " una volta" else ": $times volte")
            }
            // Conta solo l'ultimo cambio di ogni esercizio.
            changes.associate { it }.forEach { (exercise, change) ->
                val level = exercise.levels[progress.level(exercise) - 1].lowercase()
                add("«${exercise.title}»: " + if (change == LevelChange.UP) "sali a $level" else "torni a $level")
            }
        }
        screen = EndScreen(title(names), right, total, previous, notes, progress.streak())
    }

    private fun title(names: DegreeNames): String {
        if (degreesHeard.size < 2) return if (mode == LESSON) "Lezione finita" else "Esercizio finito"
        val degrees = degreesHeard.sorted().map(names::short)
        val list = degrees.dropLast(1).joinToString(", ") + " e " + degrees.last()
        val words = listOf("una", "due", "tre", "quattro", "cinque", "sei", "sette", "otto", "nove", "dieci")
        val keys = keysHeard.size
        return "Oggi hai distinto $list in ${words[keys - 1]} tonalità"
    }

    companion object {
        private const val LESSON = "lezione"
        const val LAST_TILE_MILLIS = 700L

        /** Quanto resta visibile la conferma prima di passare alla domanda dopo. */
        const val CONFIRMATION_MILLIS = 1200L

        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                AppViewModel(Progress(app)) { scope -> AndroidPlayer(app, scope) }
            }
        }
    }
}
