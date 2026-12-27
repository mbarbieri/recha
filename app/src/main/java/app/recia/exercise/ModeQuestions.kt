package app.recia.exercise

import app.recia.music.BluesNote
import app.recia.music.Fretboard
import app.recia.music.GuitarMode
import app.recia.music.Score
import app.recia.music.overGround
import app.recia.music.picked

private const val NOTE = 0.4

/**
 * Note di un modo sopra la nota di fondo. [steps] sono gradini della scala: suonati in un altro modo hanno la stessa forma.
 * Si risponde con uno dei modi in [choices]; con [byNote] i due modi si scelgono dalla nota che li distingue.
 */
data class GuitarModeQuestion(
    override val exercise: Exercise, val board: Fretboard, val steps: List<Int>, override val answer: GuitarMode, val choices: List<GuitarMode>,
) : Question {
    val byNote get() = exercise == Exercise.MODE_COLOR || exercise == Exercise.MORE_COLORS

    /** Il gradino da ascoltare: l'unico diverso tra le due scelte o, se sono di più, la nota caratteristica. */
    val tell get() = choices.takeIf { it.size == 2 }?.let { (a, b) -> a.differences(b).singleOrNull() } ?: answer.notes.indexOf(answer.signature.first())

    /** La nota che fa scegliere questo modo. */
    fun note(mode: GuitarMode) = mode.note(tell)

    /** Un modo diverso si riconosce solo se la frase tocca un gradino in cui cambia. */
    fun heardDifferences(other: GuitarMode) = answer.differences(other).filter { step -> steps.any { Math.floorMod(it, 7) == step } }

    /** La tastiera con le note di un modo, nella stessa posizione. */
    fun board(mode: GuitarMode) = board.copy(mode = mode)

    private fun notes(steps: List<Int>, mode: GuitarMode, last: Double) = steps.map { 12 + mode.semitones(it) }.let { notes ->
        picked(notes.map { board.tonic + it }, NOTE, notes.map { board(mode).at(it).cue }, last)
    }

    /** La stessa frase in un modo qualunque. */
    fun play(mode: GuitarMode) = overGround(board.tonic, notes(steps, mode, 1.5))

    /** La nota che distingue il modo e poi quella stabile più vicina. */
    private val resolution get() = listOf(tell, mapOf(1 to 0, 2 to 0, 3 to 4, 4 to 3, 5 to 4, 6 to 7).getValue(tell))
    override val sound: Score get() = play(answer)
    override val aidedSound get() = sound.then(overGround(board.tonic, picked(resolution.map { board.tonic + 12 + answer.semitones(it) }, 0.9), 0.0), 0.4)
}

internal fun GuitarModeQuestion.checkGuitarMode(given: GuitarMode): Feedback {
    fun name(mode: GuitarMode) = if (byNote) note(mode).withArticle else mode.withArticle
    if (given == answer) return Feedback(true, "Giusto, è ${name(answer)}!", answer.description)
    val differences = heardDifferences(given)
    val step = differences.firstOrNull { answer.note(it) in answer.signature } ?: differences.first()
    val (mine, right) = listOf(given, answer).map { if (byNote) note(it).label else it.label }
    return Feedback(
        false, "Era ${name(answer)}", "Hai sentito ${answer.note(step).withArticle}, non ${given.note(step).withArticle}. ${answer.description}",
        play(given), play(answer), if (byNote) "Con il $mine" else mine, if (byNote) "Con il $right" else right,
    )
}

/** Le note tra cui scegliere, o da ascoltare, in «Trova la nota del modo». */
internal fun modeNotes(mode: GuitarMode, level: Int) = when (level) {
    1 -> listOf(BluesNote.FIVE, BluesNote.SIX, BluesNote.FLAT_SEVEN)
    2 -> listOf(BluesNote.THREE, BluesNote.SIX, BluesNote.FLAT_SEVEN)
    else -> mode.notes
}
