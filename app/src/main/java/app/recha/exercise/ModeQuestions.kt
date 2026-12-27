package app.recha.exercise

import app.recha.music.BluesNote
import app.recha.music.Fretboard
import app.recha.music.GuitarMode
import app.recha.music.Score
import app.recha.music.overGround
import app.recha.music.picked
import app.recha.text.tr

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

/** Come si riconosce una nota che cambia il colore della scala: quanto dista da casa, dal 5 o dal 4. */
private fun color(note: BluesNote) = when (note) {
    BluesNote.SIX -> tr("Il 6 sta un tono sopra il 5: è il colore del dorico.", "The 6 is a whole step above the 5: it’s the color of Dorian.")
    BluesNote.FLAT_SIX -> tr("Il ♭6 sta mezzo tono sopra il 5 e ci vuole scendere: è il colore della scala minore.", "The ♭6 is a half step above the 5 and wants to fall to it: it’s the color of the minor scale.")
    BluesNote.SEVEN -> tr("Il 7 sta mezzo tono sotto casa e ci vuole salire: è il colore della scala maggiore.", "The 7 is a half step below home and wants to rise to it: it’s the color of the major scale.")
    BluesNote.FLAT_SEVEN -> tr("Il ♭7 sta un tono sotto casa: è il colore del misolidio.", "The ♭7 is a whole step below home: it’s the color of Mixolydian.")
    BluesNote.TWO -> tr("Il 2 sta un tono sopra casa: è quello della scala minore.", "The 2 is a whole step above home: it’s the one in the minor scale.")
    BluesNote.FLAT_TWO -> tr("Il ♭2 sta mezzo tono sopra casa e la stringe da vicino: è il colore del frigio.", "The ♭2 is a half step above home and presses right up against it: it’s the color of Phrygian.")
    BluesNote.FOUR -> tr("Il 4 sta un tono sotto il 5: è quello della scala maggiore.", "The 4 is a whole step below the 5: it’s the one in the major scale.")
    BluesNote.SHARP_FOUR -> tr("Il ♯4 sta mezzo tono sotto il 5 e resta sospeso: è il colore del lidio.", "The ♯4 is a half step below the 5 and stays floating: it’s the color of Lydian.")
    BluesNote.FIVE -> tr("Il 5 è fermo, quasi quanto casa: il frigio ce l’ha, il locrio no.", "The 5 is steady, almost as much as home: Phrygian has it, Locrian doesn’t.")
    BluesNote.FLAT_FIVE -> tr("Il ♭5 sta mezzo tono sopra il 4 e non trova riposo: è il colore del locrio.", "The ♭5 is a half step above the 4 and never comes to rest: it’s the color of Locrian.")
    else -> error("$note non distingue due modi")
}

internal fun GuitarModeQuestion.checkGuitarMode(given: GuitarMode): Feedback {
    fun name(mode: GuitarMode) = if (byNote) note(mode).withArticle else mode.withArticle
    val description = if (byNote) color(note(answer)) else answer.description
    if (given == answer) return Feedback(true, tr("Giusto, è ${name(answer)}!", "Correct, it’s ${name(answer)}!"), description)
    val differences = heardDifferences(given)
    val step = differences.firstOrNull { answer.note(it) in answer.signature } ?: differences.first()
    val (mine, right) = listOf(given, answer).map { if (byNote) note(it).label else it.label }
    return Feedback(
        false, tr("Era ${name(answer)}", "It was ${name(answer)}"), tr("Hai sentito ${answer.note(step).withArticle}, non ${given.note(step).withArticle}. $description", "You heard ${answer.note(step).withArticle}, not ${given.note(step).withArticle}. $description"),
        play(given), play(answer), if (byNote) tr("Con il $mine", "With the $mine") else mine, if (byNote) tr("Con il $right", "With the $right") else right,
    )
}

/** Le note tra cui scegliere, o da ascoltare, in «Trova la nota del modo». */
internal fun modeNotes(mode: GuitarMode, level: Int) = when (level) {
    1 -> listOf(BluesNote.FIVE, BluesNote.SIX, BluesNote.FLAT_SEVEN)
    2 -> listOf(BluesNote.THREE, BluesNote.SIX, BluesNote.FLAT_SEVEN)
    else -> mode.notes
}
