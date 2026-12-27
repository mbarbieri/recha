package app.recia.exercise

import app.recia.music.BluesNote
import app.recia.music.Fretboard
import app.recia.music.GuitarMode
import kotlin.math.abs
import kotlin.random.Random

/** Genera le domande sui modi. [nextBoard] sceglie dove sta la mano, a seconda del gradino. */
internal class ModeFactory(private val random: Random, private val nextBoard: (Int) -> Fretboard) {
    private val bags = mutableMapOf<List<Any>, Bag<Any>>()
    private var lastPhrase: List<Int>? = null

    fun question(exercise: Exercise, level: Int, forced: Any?): Question = when (exercise) {
        Exercise.MODE_COLOR, Exercise.MORE_COLORS -> color(exercise, level, forced)
        Exercise.MODES, Exercise.ALL_MODES -> mode(exercise, level, forced)
        Exercise.MODE_NOTE -> note(level, forced)
        Exercise.MODE_PHRASE -> phrase(level, (forced as? List<*>)?.filterIsInstance<Int>())
        else -> error("$exercise non è del percorso chitarra")
    }

    /** La prossima di queste scelte che va bene. Un errore precedente può restringerle. */
    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> next(choices: List<T>, wanted: (T) -> Boolean = { false }): T =
        (choices.filter(wanted).ifEmpty { null }?.random(random) ?: bags.getOrPut(choices) { Bag(random) { choices } }.next()) as T

    /** Una nota dopo l'accordo di casa spezzato, poi dentro una frase. */
    private fun color(exercise: Exercise, level: Int, forced: Any?): GuitarModeQuestion {
        val phrase = level == exercise.levels.size
        val (pair, answer) = next(pairs(exercise, level).flatMap { listOf(it to it.first, it to it.second) }) { it.second == forced }
        val question = GuitarModeQuestion(exercise, nextBoard(level), emptyList(), answer, pair.toList())
        if (phrase) return question.withPhrase(6)
        // L'accordo non deve contenere già la nota da riconoscere.
        val lead = if (question.tell == 4) listOf(0, 2, 3) else listOf(0, 2, 4)
        return question.copy(steps = lead + question.tell)
    }

    /** Prima la scala in fila, poi una frase che contiene quello che serve a distinguere il modo dagli altri. */
    private fun mode(exercise: Exercise, level: Int, forced: Any?): GuitarModeQuestion {
        val choices = choices(exercise, level)
        val question = GuitarModeQuestion(exercise, nextBoard(level), (0..7).toList().let { if (random.nextBoolean()) it else it.reversed() }, next(choices) { it == forced }, choices)
        return if (level < 3) question else question.withPhrase(8)
    }

    /** Note vicine che cominciano da una nota stabile e finiscono a casa. */
    private fun GuitarModeQuestion.withPhrase(length: Int): GuitarModeQuestion {
        while (true) {
            val steps = wander(listOf(0, 2, 4, 7).random(random), length, -1..8)
            if (steps == lastPhrase || steps.last() !in listOf(0, 7)) continue
            val question = copy(steps = steps)
            if (choices.all { it == answer || question.heardDifferences(it).isNotEmpty() }) return question.also { lastPhrase = steps }
        }
    }

    /** Una passeggiata di [length] gradini, uno o due alla volta. */
    private fun wander(from: Int, length: Int, range: IntRange) = generateSequence(from) { last ->
        listOf(-2, -1, 1, 2).map { last + it }.filter { it in range }.random(random)
    }.take(length).toList()

    private fun note(level: Int, forced: Any?): FindNoteQuestion {
        val mode = next(noteModes(level)) { forced in modeNotes(it, level) }
        val board = nextBoard(level).copy(mode = mode)
        val choices = modeNotes(mode, level)
        // Il sacchetto è diverso per ogni modo, anche quando le note sono le stesse.
        val note = choices.firstOrNull { it == forced } ?: next(choices.map { mode to it }).second
        val strings = if (level < 4) 4 else 6
        val help = if (level < 3) BoardHelp.NUMBERS else if (level == 3) BoardHelp.DOTS else BoardHelp.EMPTY
        return FindNoteQuestion(board, board.positions(listOf(note), strings).random(random), choices, help, strings)
    }

    /** Note vicine sulla scala, con la nota caratteristica, che finiscono sull'1 o sul 5. */
    private fun phrase(level: Int, forced: List<Int>?): LickQuestion {
        fun fits(board: Fretboard, notes: List<Int>): Boolean {
            val range = board.line(board.scale, 4).map(board::semitones)
            return notes.size == level + 2 && range.containsAll(notes) && board.note(notes.last()) in listOf(BluesNote.ONE, BluesNote.FIVE) &&
                notes.any { board.note(it) == board.mode!!.signature.first() } &&
                notes.zipWithNext().all { (a, b) -> abs(range.indexOf(a) - range.indexOf(b)) in 1..2 }
        }
        val place = nextBoard(level)
        val board = place.copy(mode = next(phraseModes(level)) { forced != null && fits(place.copy(mode = it), forced) })
        val range = board.line(board.scale, 4).map(board::semitones)
        var notes = forced?.takeIf { fits(board, it) }
        while (notes == null) {
            notes = wander(range.indices.random(random), level + 2, range.indices).map(range::get).takeIf { it != lastPhrase && fits(board, it) }
        }
        lastPhrase = notes
        return LickQuestion(board, notes, if (level == 1) BoardHelp.NUMBERS else BoardHelp.DOTS, board.scale)
    }

    companion object {
        /** Le coppie di modi con una nota sola diversa: una per gradino, poi tutte. */
        fun pairs(exercise: Exercise, level: Int): List<Pair<GuitarMode, GuitarMode>> =
            (if (exercise == Exercise.MODE_COLOR) GuitarMode.FIRST_PAIRS else GuitarMode.OTHER_PAIRS).let { all -> all.getOrNull(level - 1)?.let(::listOf) ?: all }

        fun choices(exercise: Exercise, level: Int): List<GuitarMode> = when {
            exercise == Exercise.MODES && level == 1 -> listOf(GuitarMode.DORIAN, GuitarMode.MIXOLYDIAN)
            exercise == Exercise.MODES -> listOf(GuitarMode.MAJOR, GuitarMode.MIXOLYDIAN, GuitarMode.DORIAN, GuitarMode.MINOR)
            level == 1 -> listOf(GuitarMode.PHRYGIAN, GuitarMode.LYDIAN)
            level == 2 -> listOf(GuitarMode.LYDIAN, GuitarMode.MIXOLYDIAN, GuitarMode.DORIAN, GuitarMode.PHRYGIAN)
            level == 3 -> listOf(GuitarMode.LYDIAN, GuitarMode.MIXOLYDIAN, GuitarMode.DORIAN, GuitarMode.PHRYGIAN, GuitarMode.LOCRIAN)
            else -> GuitarMode.entries
        }

        fun noteModes(level: Int) = when (level) {
            1 -> listOf(GuitarMode.DORIAN)
            2 -> listOf(GuitarMode.MIXOLYDIAN)
            else -> listOf(GuitarMode.DORIAN, GuitarMode.MIXOLYDIAN)
        }

        fun phraseModes(level: Int) = when (level) {
            1 -> listOf(GuitarMode.DORIAN, GuitarMode.MIXOLYDIAN)
            2 -> listOf(GuitarMode.PHRYGIAN, GuitarMode.LYDIAN)
            else -> GuitarMode.entries
        }
    }
}
