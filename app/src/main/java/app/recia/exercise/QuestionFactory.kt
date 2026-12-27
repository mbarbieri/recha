package app.recia.exercise

import app.recia.music.Degree
import kotlin.random.Random

/** Note usate nelle domande: da sol2 a sol4 in notazione italiana, circa 196–784 Hz. */
val RANGE = 55..79

/** Genera domande sempre nuove, con risposte giuste distribuite in modo equilibrato. */
class QuestionFactory(private val random: Random = Random.Default) {
    private val shapes = Bag { Shape.entries }
    private val degreeBags = mutableMapOf<List<Degree>, Bag<Degree>>()
    private var tonic: Int? = null
    private var questionsInKey = 0
    private var lastSequence: List<Degree>? = null
    private var lastStart: Int? = null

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
        val TONICS = (55..66).toList()

        fun knownDegrees(numberLevel: Int): List<Degree> =
            if (numberLevel == 1) listOf(Degree.ONE, Degree.FIVE) else Degree.entries
    }
}
