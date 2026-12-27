package app.recia.exercise

import app.recia.music.BEATS_PER_BAR
import app.recia.music.Degree
import app.recia.music.Tune
import app.recia.music.scale
import app.recia.music.tonalMelody
import kotlin.math.abs
import kotlin.random.Random

/** Note usate nelle domande: da sol2 a sol4 in notazione italiana, circa 196–784 Hz. */
val RANGE = 55..79

/** Genera domande sempre nuove, con risposte giuste distribuite in modo equilibrato. */
class QuestionFactory(private val random: Random = Random.Default) {
    private val shapes = Bag { Shape.entries }
    private val positions = Bag { listOf(0, 1, 2) }
    private val optionBags = Exercise.entries.associateWith { exercise -> Bag { Option.of(exercise).orEmpty() } }
    private val degreeBags = mutableMapOf<List<Degree>, Bag<Degree>>()
    private var tonic: Int? = null
    private var questionsInKey = 0
    private var lastSequence: List<Degree>? = null
    private var lastStart: Int? = null

    /** Una domanda sul gradino [level]. [forced] ripropone la risposta giusta di un errore precedente. */
    fun question(exercise: Exercise, level: Int, forced: Any? = null, degrees: List<Degree> = Degree.entries): Question {
        fun option() = forced as? Option ?: optionBags.getValue(exercise).next()
        return when (exercise) {
            Exercise.SAME -> same(level, option())
            Exercise.DIRECTION -> direction(level, option())
            Exercise.SHAPE -> shape(level, forced as? Shape)
            Exercise.MEMORY -> memory(level, option())
            Exercise.MELODY -> melody(level, option())
            Exercise.ON_BEAT -> onBeat(level, option())
            Exercise.TAP -> tap(level)
            Exercise.RESOLVED -> resolved(level, option())
            Exercise.FIND_HOME -> findHome(level)
            Exercise.HOME_OR_NOT -> homeOrNot(level, option())
            Exercise.NUMBER -> number(level, forced as? Degree)
            Exercise.REBUILD -> rebuild(level, degrees, (forced as? List<*>)?.filterIsInstance<Degree>())
            Exercise.SING -> sing(level)
        }
    }

    /** Una nota di partenza diversa dalla precedente, per cui tutte le note restano udibili. */
    private fun start(vararg offsets: Int): Int =
        RANGE.filter { note -> note != lastStart && offsets.all { note + it in RANGE } }.random(random).also { lastStart = it }

    private fun same(level: Int, answer: Option): SameQuestion {
        val distance = listOf(7, 4, 2, 1)[level - 1]
        val jump = if (answer == Option.SAME) 0 else distance * sign()
        val first = start(jump)
        return SameQuestion(first, first + jump, distance)
    }

    private fun direction(level: Int, answer: Option): DirectionQuestion {
        val jump = listOf(12, 7, 4, 2, 1)[level - 1] * if (answer == Option.UP) 1 else -1
        val first = start(jump)
        return DirectionQuestion(first, first + jump)
    }

    private fun sign() = if (random.nextBoolean()) 1 else -1

    /** Note di una scala maggiore, senza salti oltre la quinta e senza note ripetute di seguito. */
    private fun scaleNotes(length: Int, tonic: Int = nextTonic(2)): List<Int> {
        while (true) {
            val notes = List(length) { tonic + scale((0..7).random(random)) }
            if (notes.all { it in RANGE } && notes.zipWithNext().all { (a, b) -> abs(a - b) in 1..7 }) return notes
        }
    }

    private fun memory(level: Int, answer: Option): MemoryQuestion {
        val distance = listOf(5, 3, 2)[level - 1]
        while (true) {
            val notes = scaleNotes(level + 1)
            if (notes.toSet().size < notes.size) continue
            if (answer == Option.YES) return MemoryQuestion(notes, notes.random(random))
            val strangers = RANGE.filter { note -> notes.minOf { abs(it - note) } == distance }
            if (strangers.isNotEmpty()) return MemoryQuestion(notes, strangers.random(random))
        }
    }

    private fun melody(level: Int, answer: Option): MelodyQuestion {
        while (true) {
            val tonic = nextTonic(2)
            val notes = scaleNotes(level + 2, tonic)
            if (answer == Option.SAME_MELODY) return MelodyQuestion(notes, notes)
            val i = notes.indices.random(random)
            val changed = notes.toMutableList().also { it[i] = tonic + scale((0..7).random(random)) }
            val distance = abs(changed[i] - notes[i])
            val fits = when (level) {
                1 -> distance >= 3 && contour(changed) != contour(notes)
                2 -> distance in 3..5
                else -> distance in 1..3
            }
            if (fits && changed.zipWithNext().all { (a, b) -> a != b }) return MelodyQuestion(notes, changed)
        }
    }

    private fun contour(notes: List<Int>) = notes.zipWithNext { a, b -> a < b }

    private fun onBeat(level: Int, answer: Option): BeatQuestion {
        val offset = listOf(0.35, 0.24, 0.15)[level - 1] * sign()
        return BeatQuestion(Tune.random(random), if (answer == Option.ON_TIME) 0.0 else offset, offset)
    }

    private fun tap(level: Int) = TapQuestion(
        Tune.random(random),
        clicksUntil = when (level) {
            1 -> TapQuestion.BARS * BEATS_PER_BAR
            2 -> 12
            else -> 0
        },
    )

    /** Mai sul 3 o sul 5: sono abbastanza stabili da rendere discutibile la risposta. */
    private val suspended = listOf(-1, 3, 1)

    private fun resolved(level: Int, answer: Option): ResolvedQuestion {
        val end = suspended[level - 1]
        val steps = tonalMelody(random, (5..8).random(random), if (answer == Option.RESOLVED) 0 else end)
        return ResolvedQuestion(nextTonic(level), steps, end)
    }

    private fun findHome(level: Int): FindHomeQuestion {
        val steps = tonalMelody(random, (5..8).random(random), if (level == 1) 0 else listOf(2, 4).random(random))
        val others = listOf(listOf(-1, 1, 3).random(random), listOf(2, 4).random(random)).shuffled(random)
        return FindHomeQuestion(nextTonic(level), steps, others.toMutableList().also { it.add(positions.next(), 0) })
    }

    private fun homeOrNot(level: Int, answer: Option): HomeOrNotQuestion {
        val tonic = nextTonic(level)
        val step = if (answer == Option.HOME) 0 else listOf(listOf(-1, 3), listOf(1), listOf(2, 4), listOf(1, 2, 3, 4, 6))[level - 1].random(random)
        val up = level == 4 && tonic + scale(step + 7) in RANGE && random.nextBoolean()
        return HomeOrNotQuestion(tonic, if (up) step + 7 else step)
    }

    private fun sing(level: Int) = SingQuestion(
        nextTonic(level), tonalMelody(random, (5..7).random(random), suspended.random(random)), noteGiven = level == 1,
    )

    fun shape(level: Int, answer: Shape? = null): ShapeQuestion {
        val jumps = listOf(5..7, 3..4, 1..2)[level - 1]
        val shape = answer ?: shapes.next()
        val first = jumps.random(random)
        val second = jumps.random(random)
        val starts = RANGE.filter { start ->
            start != lastStart && ShapeQuestion(start, first, second, shape).notes.all { it in RANGE }
        }
        val start = starts.random(random).also { lastStart = it }
        return ShapeQuestion(start, first, second, shape)
    }

    fun number(level: Int, answer: Degree? = null): NumberQuestion {
        val choices = knownDegrees(level)
        val degree = answer?.takeIf { it in choices } ?: degreeBags.getOrPut(choices) { Bag { choices } }.next()
        val tonic = nextTonic(level)
        val fitsAbove = tonic + 12 + degree.semitones in RANGE
        return NumberQuestion(tonic, degree, level >= 3 && fitsAbove && random.nextBoolean(), choices)
    }

    /** [choices] si restringe nelle lezioni finché il 3 non è stato presentato. */
    fun rebuild(level: Int, choices: List<Degree> = Degree.entries, answer: List<Degree>? = null): RebuildQuestion {
        val length = level + 1
        var sequence = answer?.takeIf { it.size == length && choices.containsAll(it) }
        while (sequence == null) {
            val candidate = List(length) { choices.random(random) }
            // Mai la stessa nota due volte di seguito, mai la sequenza appena sentita (se ce n'è un'altra).
            val repeats = candidate.zipWithNext().any { (a, b) -> a == b }
            if (!repeats && (candidate != lastSequence || choices.size == 2)) sequence = candidate
        }
        lastSequence = sequence
        return RebuildQuestion(nextTonic(level), sequence, choices)
    }

    /** Al primo gradino la tonalità cambia ogni quattro domande, poi a ogni domanda. */
    fun nextTonic(level: Int): Int {
        val current = tonic
        if (current == null || level > 1 || questionsInKey >= 4) {
            tonic = TONICS.filter { it != current }.random(random)
            questionsInKey = 0
        }
        questionsInKey++
        return tonic!!
    }

    /** Sacchetto da cui si estraggono tutte le risposte prima di ricominciare. */
    private inner class Bag<T>(val content: () -> List<T>) {
        private val left = ArrayDeque<T>()
        private val history = ArrayDeque<T>()

        fun next(): T {
            if (left.isEmpty()) {
                // Due copie per volta: le ultime risposte restano meno prevedibili.
                do {
                    left.clear()
                    left.addAll((content() + content()).shuffled(random))
                } while (history.size == 2 && history[0] == history[1] && left.first() == history[0])
            }
            val value = left.removeFirst()
            history.addLast(value)
            if (history.size > 2) history.removeFirst()
            return value
        }
    }

    companion object {
        val TONICS = (56..66).toList()

        fun knownDegrees(numberLevel: Int): List<Degree> =
            if (numberLevel == 1) listOf(Degree.ONE, Degree.FIVE) else Degree.entries
    }
}
