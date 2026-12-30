package app.recha.exercise

import app.recha.music.Degree
import app.recha.music.Harmony
import app.recha.music.Instrument
import app.recha.music.Score
import app.recha.music.SoundEvent
import app.recha.music.Voice
import app.recha.music.Voicing
import app.recha.music.cadence
import app.recha.music.scale
import app.recha.text.joined
import app.recha.text.tr
import kotlin.math.abs
import kotlin.random.Random

/**
 * Un accordo di pianoforte e una nota di chitarra elettrica, sempre più acuta dell'accordo. [step] è il gradino della nota.
 * Se c'è [before] la nota si sente prima su quell'accordo e poi su [chord], ed è sul secondo che si risponde.
 */
data class ChordNoteQuestion(
    val tonic: Int, val chord: Voicing, val step: Int, override val options: List<Option>, val before: Voicing? = null,
) : OptionQuestion {
    override val exercise get() = Exercise.CHORD_NOTE
    override val answer get() = role(chord.harmony, step)
    val degree get() = Degree.at(step)

    /** Il gradino sopra cui suona la nota: la voce più alta dell'accordo, o dei due accordi. */
    private val top get() = maxOf(chord.top, before?.top ?: chord.top)

    private fun note(step: Int, start: Double, seconds: Double, cue: Int?) =
        SoundEvent(start, seconds, tonic + scale(step), 0.65f, cue, Instrument.ELECTRIC_GUITAR)

    private fun cue(step: Int) = Option.of(exercise)!!.indexOf(role(chord.harmony, step))

    /** L'accordo, e poco dopo la nota. Con [shown] il cue è la posizione della risposta tra quelle dell'esercizio. */
    fun over(step: Int, chord: Voicing = this.chord, seconds: Double = 2.6, shown: Boolean = true) =
        Score(chord.score(tonic, seconds, null).events + note(step, ENTRY, seconds - ENTRY, if (shown) cue(step) else null))

    /** Le note dell'accordo una alla volta, nell'ottava della nota sentita se non diventano troppo acute. */
    val spelled: Score
        get() {
            val from = (step - chord.harmony.root.step).mod(7).let { step - it }.let { if (tonic + scale(it + 4) > HIGHEST) it - 7 else it }
            return Score(listOf(0, 2, 4).mapIndexed { i, offset -> note(from + offset, i * 0.5, if (i == 2) 1.0 else 0.5, i) })
        }

    /** Una nota estranea che scende sulla nota dell'accordo subito sotto. */
    val resolved: Score
        get() = Score(chord.score(tonic, 3.4, null).events + note(step, ENTRY, 1.3, cue(step)) + note(step - 1, ENTRY + 1.3, 1.5, cue(step - 1)))

    /** Un'altra risposta sopra lo stesso accordo, più vicina possibile alla nota sentita. */
    fun stepOf(option: Option): Int {
        val offset = when (option) {
            answer -> return step
            Option.ROOT -> 0
            Option.THIRD -> 2
            Option.FIFTH -> 4
            // Sopra la quinta c'è la sesta, che qui non si usa: allora la nota sotto.
            else -> return if (answer == Option.FIFTH) step - 1 else step + 1
        }
        return (top + 1..top + 7 * 3).filter { (it - chord.harmony.root.step).mod(7) == offset }.minBy { abs(it - step) }
    }

    override val sound: Score
        get() = cadence(tonic).then(
            // La nota si ribatte insieme al secondo accordo: quella di prima si starebbe già spegnendo.
            if (before == null) over(step, shown = false) else over(step, before, 2.1, shown = false).then(chord.score(tonic, 2.6, null).with(Score(listOf(note(step, 0.0, 2.6, null)))), 0.0),
            PAUSE_AFTER_CADENCE,
        )
    override val aidedSound get() = sound.then(spelled, 0.5)

    companion object {
        /** Dopo quanti secondi dall'accordo arriva la nota. */
        private const val ENTRY = 0.6

        /** Più in su la chitarra si assottiglia. */
        const val HIGHEST = 81

        /** Che nota è un gradino per un accordo. Tra quelle estranee si usano solo la seconda e la quarta, che scendono da sole. */
        fun role(harmony: Harmony, step: Int) = when ((step - harmony.root.step).mod(7)) {
            0 -> Option.ROOT
            2 -> Option.THIRD
            4 -> Option.FIFTH
            else -> Option.FOREIGN
        }
    }
}

internal class ChordNoteFactory(private val random: Random) {
    private val roles = mutableMapOf<List<Option>, Bag<Option>>()

    fun question(level: Int, forced: Option?, tonic: Int): ChordNoteQuestion {
        val options = options(level)
        val answer = forced?.takeIf { it in options } ?: roles.getOrPut(options) { Bag(random) { options } }.next()
        return generateSequence { candidate(level, answer, tonic, options) }.first { tonic + scale(it.step) <= ChordNoteQuestion.HIGHEST }
    }

    private fun candidate(level: Int, answer: Option, tonic: Int, options: List<Option>): ChordNoteQuestion {
        val (before, harmony, offset) = if (level < 4) Triple(null, harmonies(level).random(random), offsets(answer).random(random)) else changes(answer).random(random)
        fun voicing(harmony: Harmony) = Voicing(harmony, harmony.tops.random(random))
        val chord = voicing(harmony)
        val first = before?.let(::voicing)
        val top = maxOf(chord.top, first?.top ?: chord.top)
        val step = (top + 1..top + 7).first { (it - harmony.root.step).mod(7) == offset }
        return ChordNoteQuestion(tonic, chord, step, options, first)
    }

    companion object {
        /** Più in basso degli altri esercizi sugli accordi, perché la nota sta sopra l'accordo: da qui ogni risposta ha una nota non troppo acuta. */
        val TONICS = (55..60).toList()

        /** Le note estranee arrivano al terzo gradino. */
        fun options(level: Int) = Option.of(Exercise.CHORD_NOTE)!!.let { if (level < 3) it - Option.FOREIGN else it }

        fun harmonies(level: Int) = when (level) {
            1 -> listOf(Harmony.TONIC)
            2, 3 -> Harmony.MAIN
            else -> Harmony.MAJOR_KEY
        }

        /** Quanti gradini sopra la fondamentale. */
        private fun offsets(answer: Option) = when (answer) {
            Option.ROOT -> listOf(0)
            Option.THIRD -> listOf(2)
            Option.FIFTH -> listOf(4)
            else -> listOf(1, 3)
        }

        /** Due accordi di seguito: la nota fa parte del primo e sul secondo è [answer], a tanti gradini dalla fondamentale. */
        private fun changes(answer: Option) = harmonies(4).flatMap { first ->
            harmonies(4).filter { it != first }.flatMap { second ->
                offsets(answer).filter { ChordNoteQuestion.role(first, second.root.step + it) != Option.FOREIGN }.map { Triple(first, second, it) }
            }
        }
    }
}

/** Le tre note di un accordo, dalla fondamentale. */
internal val Harmony.members get() = listOf(0, 2, 4).map { Degree.at(root.step + it) }

/** «è la quinta» */
internal val Option.asRole get() = when (this) {
    Option.ROOT -> tr("la fondamentale", "the root")
    Option.THIRD -> tr("la terza", "the third")
    Option.FIFTH -> tr("la quinta", "the fifth")
    else -> tr("una nota estranea", "a note outside the chord")
}

internal fun ChordNoteQuestion.checkChordNote(given: Option): Feedback {
    val name = chord.harmony.label
    val note = names.withArticle(degree)
    if (given == answer) {
        val text = if (answer == Option.FOREIGN) tr("${note.cap()} non fa parte dell’accordo $name.", "${note.cap()} isn’t part of the $name chord.")
        else tr("${note.cap()} sul $name è ${answer.asRole}.", "${note.cap()} on the $name is ${answer.asRole}.")
        return Feedback(true, RIGHT, text)
    }
    val members = chord.harmony.members.map(names::short).joined()
    val under = if (before == null) tr("Sotto c’era l’accordo $name, fatto di $members.", "Underneath was the $name chord, made of $members.")
    else tr("Il secondo accordo era il $name, fatto di $members.", "The second chord was the $name, made of $members.")
    val heard = if (answer == Option.FOREIGN) tr("${note.cap()} non c’è: qui può scendere ${names.to(Degree.at(step - 1))}.", "${note.cap()} isn’t in it: here it can move down ${names.to(Degree.at(step - 1))}.")
    else tr("Hai sentito $note: è ${answer.asRole}.", "You heard $note: it’s ${answer.asRole}.")
    return Feedback(
        false, tr("Era ${answer.asRole}", "It was ${answer.asRole}"), "$under $heard",
        over(stepOf(given)), if (answer == Option.FOREIGN) resolved else over(step).then(spelled, 0.3),
        rightLabel = if (answer == Option.FOREIGN) tr("Dove scende", "Where it goes") else tr("Nota e accordo", "Note and chord"),
    )
}
