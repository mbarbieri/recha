package app.recia.exercise

import app.recia.music.Degree
import app.recia.music.Score
import app.recia.music.cadence
import app.recia.music.melody

/** Gli esercizi del prototipo, con i nomi dei loro gradini di difficoltà. */
enum class Exercise(val title: String, val levels: List<String>) {
    SHAPE("Che forma ha?", listOf("Salti ampi", "Salti medi", "Passi piccoli")),
    NUMBER("Che numero è?", listOf("1 o 5", "1, 3 o 5", "In due ottave")),
    REBUILD("Ricostruisci", listOf("Due note", "Tre note", "Quattro note")),
}

enum class Shape(val label: String, val first: Int, val second: Int) {
    UP("Sale", 1, 1),
    DOWN("Scende", -1, -1),
    UP_DOWN("Sale e scende", 1, -1),
    DOWN_UP("Scende e sale", -1, 1),
}

/** Una domanda già generata. [answer] è la risposta giusta: una forma, un grado o una lista di gradi. */
sealed interface Question {
    val exercise: Exercise
    val answer: Any
    val sound: Score
}

data class ShapeQuestion(val start: Int, val firstJump: Int, val secondJump: Int, override val answer: Shape) : Question {
    override val exercise get() = Exercise.SHAPE
    val notes = notesFor(answer)
    override val sound get() = melody(notes)

    /** La stessa melodia con un'altra forma: serve a confrontare la risposta data con quella giusta. */
    fun notesFor(shape: Shape): List<Int> {
        val second = start + shape.first * firstJump
        return listOf(start, second, second + shape.second * secondJump)
    }
}

private const val PAUSE_AFTER_CADENCE = 0.4

data class NumberQuestion(
    val tonic: Int,
    override val answer: Degree,
    val upperOctave: Boolean,
    val choices: List<Degree>,
) : Question {
    override val exercise get() = Exercise.NUMBER

    /** La casa più vicina sotto la nota suonata. */
    val home get() = if (upperOctave) tonic + 12 else tonic
    override val sound
        get() = cadence(tonic).then(melody(listOf(home + answer.semitones), 1.0, listOf(null)), PAUSE_AFTER_CADENCE)
}

data class RebuildQuestion(val tonic: Int, override val answer: List<Degree>, val choices: List<Degree>) : Question {
    override val exercise get() = Exercise.REBUILD
    fun play(degrees: List<Degree>) = melody(degrees.map { tonic + it.semitones })
    override val sound get() = cadence(tonic).then(play(answer), PAUSE_AFTER_CADENCE)
}
