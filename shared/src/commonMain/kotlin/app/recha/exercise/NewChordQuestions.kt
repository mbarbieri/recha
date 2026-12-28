package app.recha.exercise

import app.recha.music.CompleteLoops
import app.recha.music.Harmony
import app.recha.music.Loop
import app.recha.music.Loops
import app.recha.music.Mode
import app.recha.music.NOTE_SECONDS
import app.recha.music.Score
import app.recha.music.Voicing
import app.recha.music.cadence
import app.recha.music.label
import app.recha.music.melody
import app.recha.music.scale
import app.recha.text.tr
import kotlin.math.abs
import kotlin.random.Random

private const val NEW_CHORD_SECONDS = 1.6

/** Cadenza, poi il iii o il ♭VII, o un accordo che gli somiglia. Il cue è il gradino del basso. */
data class NewChordQuestion(override val exercise: Exercise, val tonic: Int, val chord: Voicing, val choices: List<Harmony>, val inversions: Boolean = false) : Question {
    override val answer get() = chord.harmony

    private val Voicing.cue get() = bassDegree.step

    /** Un accordo e poi il suo basso da solo. */
    fun withBass(chord: Voicing) = chord.score(tonic, NEW_CHORD_SECONDS, chord.cue).then(melody(listOf(chord.bass(tonic)), 1.0, listOf(chord.cue)), 0.3)

    /** Un accordo e poi la nota che distingue il I dal iii: l'1 o il 7. */
    fun withDifference(chord: Voicing): Score {
        val step = if (chord.harmony == Harmony.TONIC) 0 else 6
        val note = chord.upper(tonic).first { (it - tonic - scale(step)).mod(12) == 0 }
        return chord.score(tonic, NEW_CHORD_SECONDS, chord.cue).then(melody(listOf(note), 1.0, listOf(step)), 0.3)
    }

    /** Un accordo seguito dal I, con le voci che salgono: il ♭7 all'1 di un tono, il 7 di mezzo tono. */
    fun goingHome(chord: Voicing) = chord.score(tonic, 1.2, chord.cue).then(Voicing(Harmony.TONIC, 7, highBass = true).score(tonic, NEW_CHORD_SECONDS, 0), 0.0)

    /** L'accordo [harmony] nella posizione più vicina a quella sentita, così cambia il meno possibile. */
    fun rival(harmony: Harmony): Voicing {
        val notes = chord.upper(tonic)
        val positions = harmony.tops.map { Voicing(harmony, it) } + if (inversions) Voicing.INVERTED.filter { it.harmony == harmony } else emptyList()
        return positions.minBy { other ->
            (if (other.bass(tonic) == chord.bass(tonic)) 0 else 100) + other.upper(tonic).zip(notes) { a, b -> abs(a - b) }.sum()
        }
    }

    override val sound get() = cadence(tonic).then(chord.score(tonic, NEW_CHORD_SECONDS, null), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = cadence(tonic).then(withBass(chord), PAUSE_AFTER_CADENCE)
}

/** Cadenza e un giro a cui manca un accordo, che si sente ma non si legge. Il cue è la posizione dell'accordo. */
data class MissingChordQuestion(override val exercise: Exercise, val tonic: Int, val mode: Mode, val loop: Loop, val missing: Int, val choices: List<Harmony>) : Question {
    override val answer get() = loop[missing]

    /** Il giro con [harmony] al posto dell'accordo mancante. */
    fun with(harmony: Harmony) = loop.mapIndexed { i, chord -> if (i == missing) harmony else chord }
    fun play(harmony: Harmony) = with(harmony).play(tonic, strummed = true)
    val bassLine get() = melody(loop.map { Voicing.close(it).bass(tonic) }, NOTE_SECONDS)
    override val sound get() = cadence(tonic, mode).then(play(answer), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(bassLine, 0.5)
}

/** Le domande della seconda tappa dei giri: gli accordi iii e ♭VII, e il III in minore. */
class NewChordFactory(private val random: Random) {
    private val bags = mutableMapOf<List<Harmony>, Bag<Harmony>>()
    private var last: Loop? = null

    private fun next(choices: List<Harmony>, answer: Harmony?, content: List<Harmony> = choices) =
        answer?.takeIf { it in choices } ?: bags.getOrPut(content) { Bag(random) { content } }.next()

    /** «I, iii o vi?» All'ultimo gradino il I ha spesso il 3 al basso, come il iii. */
    fun third(level: Int, answer: Harmony?, tonic: Int): NewChordQuestion {
        val choices = choices(Exercise.THIRD_CHORD, level)
        val harmony = next(choices, answer)
        val chord = when {
            level == 1 -> Voicing.close(harmony)
            level == 3 && harmony == Harmony.TONIC && random.nextInt(3) > 0 -> Voicing.INVERTED.filter { it.harmony == harmony }.random(random)
            else -> Voicing(harmony, harmony.tops.random(random))
        }
        return NewChordQuestion(Exercise.THIRD_CHORD, tonic, chord, choices, inversions = level == 3)
    }

    /** «V o ♭VII?» All'ultimo gradino l'accordo sta dentro un giro. */
    fun flatSeven(level: Int, answer: Harmony?, tonic: Int): Question {
        val choices = choices(Exercise.FLAT_SEVEN_CHORD, level)
        if (level == 3) return missing(Exercise.FLAT_SEVEN_CHORD, CompleteLoops.FLAT_SEVEN, choices, next(choices, answer), tonic)
        val harmony = next(choices, answer)
        return NewChordQuestion(Exercise.FLAT_SEVEN_CHORD, tonic, if (level == 1) Voicing(harmony, 6) else Voicing(harmony, harmony.tops.random(random)), choices)
    }

    fun complete(level: Int, answer: Harmony?, tonic: Int): MissingChordQuestion {
        val choices = choices(Exercise.MISSING_CHORD, level)
        // L'accordo nuovo torna più spesso degli altri.
        return missing(Exercise.MISSING_CHORD, CompleteLoops.of(level), choices, next(choices, answer, choices + CompleteLoops.newChord(level)), tonic)
    }

    /** Metà delle volte il giro non ha l'accordo nuovo tra quelli scritti: altrimenti basterebbe non vederlo per sapere che manca. */
    private fun missing(exercise: Exercise, loops: CompleteLoops, choices: List<Harmony>, answer: Harmony, tonic: Int): MissingChordQuestion {
        val pool = if (answer == loops.chord || random.nextBoolean()) loops.with else loops.without
        val (loop, missing) = pool.flatMap { loop -> (1..loop.lastIndex).filter { loop[it] == answer }.map { loop to it } }
            .let { all -> all.filter { it.first != last }.ifEmpty { all } }.random(random)
        last = loop
        return MissingChordQuestion(exercise, tonic, loops.mode, loop, missing, choices)
    }

    companion object {
        /** Nell'ordine dei gradi. */
        fun choices(exercise: Exercise, level: Int): List<Harmony> = when (exercise) {
            Exercise.THIRD_CHORD -> if (level == 1) listOf(Harmony.TONIC, Harmony.MEDIANT) else listOf(Harmony.TONIC, Harmony.MEDIANT, Harmony.SUBMEDIANT)
            Exercise.FLAT_SEVEN_CHORD -> if (level == 1) listOf(Harmony.DOMINANT, Harmony.SUBTONIC) else listOf(Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.SUBTONIC)
            else -> when (level) {
                1 -> listOf(Harmony.MEDIANT, Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.SUBMEDIANT)
                2 -> listOf(Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.SUBMEDIANT, Harmony.SUBTONIC)
                else -> listOf(Harmony.MINOR_MEDIANT, Harmony.DOMINANT, Harmony.MINOR_SUBMEDIANT, Harmony.MINOR_SUBTONIC)
            }
        }
    }
}

internal fun chordName(harmony: Harmony) = tr("Accordo ${harmony.label}", "${harmony.label} chord")
internal val Harmony.sentence get() = tr("L’accordo $label $effect.", "The $label chord $effect.")

/** «Il basso era il ♭7, non il 5.» */
private fun bassWas(right: Voicing, wrong: Voicing) = tr("Il basso era ${right.bassName}, non ${wrong.bassName}.", "The bass was ${right.bassName}, not ${wrong.bassName}.")

internal fun NewChordQuestion.checkNewChord(given: Harmony): Feedback {
    val inverted = chord.inversion > 0
    if (given == answer) {
        val text = if (inverted) tr("È il I con il 3 al basso: c’è l’1, non il 7.", "It’s the I with the 3 in the bass: there’s the 1, not the 7.") else answer.sentence
        return Feedback(true, tr("Giusto, è ${answer.withArticle}!", "Correct, it’s ${answer.withArticle}!"), text)
    }
    val rival = rival(given)
    val sameBass = rival.bassDegree == chord.bassDegree
    val alike = setOf(given, answer) == setOf(Harmony.TONIC, Harmony.MEDIANT)
    val text = when {
        alike && answer == Harmony.MEDIANT -> tr("C’era il 7 al posto dell’1.", "There was the 7 in place of the 1.") + if (sameBass) "" else " " + bassWas(chord, rival)
        alike -> tr("C’era l’1 al posto del 7.", "There was the 1 in place of the 7.") + if (sameBass) tr(" Il basso era il 3, come nel iii.", " The bass was the 3, as in the iii.") else " " + bassWas(chord, rival)
        inverted -> bassWas(chord, rival) + tr(" Era il I con il 3 al basso.", " It was the I with the 3 in the bass.")
        answer == Harmony.SUBTONIC && given == Harmony.DOMINANT -> bassWas(chord, rival) + tr(" Il ♭7 sale all’1 di un tono: è più morbido del V.", " The ♭7 rises to the 1 by a whole step: it’s softer than the V.")
        answer == Harmony.DOMINANT && given == Harmony.SUBTONIC -> bassWas(chord, rival) + tr(" Nel V c’è il 7, che sale all’1 di mezzo tono: tira di più.", " The V has the 7, which rises to the 1 by a half step: it pulls harder.")
        else -> bassWas(chord, rival) + " " + answer.sentence
    }
    fun play(chord: Voicing) = if (exercise == Exercise.FLAT_SEVEN_CHORD) goingHome(chord) else if (alike) withDifference(chord) else withBass(chord)
    return Feedback(false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"), text, play(rival), play(chord), chordName(given), chordName(answer))
}

internal fun MissingChordQuestion.checkMissingChord(given: Harmony): Feedback {
    if (given == answer) {
        return Feedback(true, tr("Giusto, è ${answer.withArticle}!", "Correct, it’s ${answer.withArticle}!"), loop.named(), song = Loops.SONGS[loop])
    }
    val (right, wrong) = Voicing.close(answer) to Voicing.close(given)
    return Feedback(
        false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"),
        if (answer.root == given.root) thirdText(answer)
        else tr("Il basso stava ${right.onBass}, non ${wrong.onBass}. ${answer.sentence}", "The bass was ${right.onBass}, not ${wrong.onBass}. ${answer.sentence}"),
        play(given), play(answer), MINE, THE_RIGHT_ONE, mineChords = with(given), rightChords = loop,
    )
}
