package app.recha.exercise

import app.recha.music.Degree
import app.recha.music.Instrument
import app.recha.music.Score
import app.recha.music.SoundEvent
import app.recha.music.cadence
import app.recha.music.melody
import app.recha.music.scale
import app.recha.music.walk
import app.recha.text.tr
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.random.Random

// Il percorso facoltativo dell'orecchio interiore: intonazione, canto dei gradi, melodie immaginate.

/** Si risponde cantando: vale una nota tenuta, in qualsiasi ottava. L'altezza cantata è in semitoni MIDI. */
sealed interface SungQuestion : Question {
    /** Distanza dalla nota da cantare in semitoni, da -6 a 6, ignorando l'ottava. */
    fun distance(midi: Double): Double

    /** A che altezza si disegna la voce, in semitoni dalla nota di casa. */
    fun height(midi: Double): Double
}

private fun Double.nearestOctave() = (this + 6).mod(12.0) - 6

/** Dopo la tonalità si canta un grado. Con [shown] si vede da subito la riga da raggiungere. */
data class SingDegreeQuestion(val tonic: Int, override val answer: Degree, val shown: Boolean) : SungQuestion {
    override val exercise get() = Exercise.SING_DEGREE
    override val sound get() = cadence(tonic).withCue(null)
    override fun distance(midi: Double) = (midi - tonic - answer.semitones).nearestOctave()
    override fun height(midi: Double) = fold(midi - tonic)

    companion object {
        const val LOWEST = -2.0

        /** Il disegno mostra un'ottava sola, da un tono sotto la nota di casa: il 7 sta appena sotto, dove di solito lo si canta. */
        fun fold(semitones: Double) = (semitones - LOWEST).mod(12.0) + LOWEST
    }
}

/** Una nota tenuta, spostata di [cents] centesimi di semitono dal punto giusto. [size] è lo spostamento di questo gradino. */
data class InTuneQuestion(val tonic: Int, val degree: Degree, override val answer: Option, val size: Int) : OptionQuestion {
    override val exercise get() = Exercise.IN_TUNE
    val cents get() = cents(answer)

    fun cents(option: Option) = when (option) {
        Option.FLAT -> -size
        Option.SHARP -> size
        else -> 0
    }

    /** Il clarinetto tiene la nota ferma, e i suoi campioni sono i più intonati. */
    fun note(option: Option) = Score(listOf(SoundEvent(0.0, 1.7, tonic + degree.semitones, 0.7f, instrument = Instrument.CLARINET, cents = cents(option))))
    override val sound get() = cadence(tonic).then(note(answer), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(note(Option.TUNED), 0.6)
}

/**
 * Una melodia di cui si sentono le prime [HEARD] note e l'ultima: le [imagined] in mezzo restano mute.
 * [steps] sono i gradini della scala fino alla fine giusta, [end] è quella che si sente.
 */
data class ContinueQuestion(val tonic: Int, val steps: List<Int>, val end: Int, val numbered: Boolean) : OptionQuestion {
    override val exercise get() = Exercise.CONTINUE
    override val answer get() = if (end == steps.last()) Option.YES else Option.NO
    val imagined get() = HEARD until steps.lastIndex

    /** Il cue è la posizione della nota, anche quando è muta. Con [whole] si sentono tutte. */
    fun line(end: Int, whole: Boolean) = Score((steps.dropLast(1) + end).mapIndexed { i, step ->
        SoundEvent(i * BEAT, if (i == steps.lastIndex) 1.1 else BEAT, tonic + scale(step), if (whole || i !in imagined) 1f else 0f, cue = i)
    })
    override val sound get() = cadence(tonic).withCue(null).then(line(end, whole = false), PAUSE_AFTER_CADENCE)

    companion object {
        const val HEARD = 3
        const val BEAT = 0.62
    }
}

internal class InnerEarFactory(private val random: Random) {
    private val degrees = mutableMapOf<List<Degree>, Bag<Degree>>()

    private fun degree(choices: List<Degree>, answer: Degree? = null) =
        answer?.takeIf { it in choices } ?: degrees.getOrPut(choices) { Bag(random) { choices } }.next()

    fun inTune(level: Int, answer: Option, tonic: Int) =
        // Il 3 e il 6 del pianoforte non sono quelli che si cantano d'istinto: con differenze piccole confonderebbero.
        InTuneQuestion(tonic, degree(if (level < 3) Degree.FIRST_FIVE else listOf(Degree.ONE, Degree.TWO, Degree.FOUR, Degree.FIVE)), answer, CENTS[level - 1])

    fun singDegree(level: Int, answer: Degree?, tonic: Int) = SingDegreeQuestion(tonic, degree(toSing(level), answer), shown = level == 1)

    /** Al primo gradino solo passi e due note da immaginare; poi tre, con un salto di terza dopo la parte che si sente. */
    fun continued(level: Int, answer: Option, tonic: Int): ContinueQuestion {
        val steps = generateSequence { melody(level) }.first { it.isGood(level) }
        val end = if (answer == Option.YES) steps.last() else listOf(-2, -1, 1, 2).map { steps.last() + it }.filter { it in 0..7 }.random(random)
        return ContinueQuestion(tonic, steps, end, numbered = level < 3)
    }

    private fun melody(level: Int): List<Int> {
        val moves = if (level == 1) listOf(-1, 1) else listOf(-2, -1, -1, 1, 1, 2)
        val length = ContinueQuestion.HEARD + (if (level == 1) 2 else 3) + 1
        return (1 until length).runningFold(listOf(0, 2, 4, 7).random(random)) { step, _ -> step + moves.random(random) }
    }

    private fun List<Int>.isGood(level: Int): Boolean {
        if (any { it !in 0..7 }) return false
        if (level == 1) return true
        val moves = zipWithNext { a, b -> b - a }
        val leap = moves.indices.filter { abs(moves[it]) > 1 }.singleOrNull() ?: return false
        return leap >= ContinueQuestion.HEARD && moves.zipWithNext().any { (a, b) -> a.sign != b.sign }
    }

    companion object {
        /** Quanto è spostata la nota a ogni gradino di «È intonata?», in centesimi di semitono. */
        val CENTS = listOf(50, 35, 20, 12)

        fun toSing(level: Int) = when (level) {
            1, 2 -> listOf(Degree.THREE, Degree.FIVE)
            3 -> Degree.FIRST_FIVE - Degree.ONE
            else -> Degree.entries - Degree.ONE
        }
    }
}

internal fun InTuneQuestion.checkTuning(given: Any): Feedback {
    val quarter = if (size == 50) tr(", un quarto di tono", ", a quarter tone") else ""
    val how = when (answer) {
        Option.FLAT -> tr("Stava $size centesimi sotto$quarter.", "It was $size cents too low$quarter.")
        Option.SHARP -> tr("Stava $size centesimi sopra$quarter.", "It was $size cents too high$quarter.")
        else -> tr("Era nel punto giusto.", "It was right on pitch.")
    }
    if (given == answer) return Feedback(true, RIGHT, how)
    val title = when (answer) {
        Option.FLAT -> tr("Era calante", "It was flat")
        Option.SHARP -> tr("Era crescente", "It was sharp")
        else -> tr("Era intonata", "It was in tune")
    }
    val other = if (answer == Option.TUNED) given as Option else Option.TUNED
    val listen = when (other) {
        Option.FLAT -> tr("Senti com’è quando è calante.", "Hear what flat sounds like.")
        Option.SHARP -> tr("Senti com’è quando è crescente.", "Hear what sharp sounds like.")
        else -> tr("Senti la differenza.", "Hear the difference.")
    }
    return Feedback(false, title, "$how $listen", note(answer), note(other), tr("Quella sentita", "What you heard"), other.label)
}

internal fun SingDegreeQuestion.checkSung(given: Double): Feedback {
    val distance = distance(given)
    if (abs(distance) <= 0.5) return Feedback(true, RIGHT, tr("Hai cantato ${names.withArticle(answer)}.", "You sang ${names.withArticle(answer)}."))
    val sung = Degree.entries.firstOrNull { abs((given - tonic - it.semitones).nearestOctave()) <= 0.5 }
    // La direzione è quella che si vede nel disegno.
    val higher = height(given) > SingDegreeQuestion.fold(answer.semitones.toDouble())
    val much = if (abs(distance) < 1.5) tr("un po’ ", "a little ") else ""
    val text = when {
        sung == Degree.ONE -> tr("Hai cantato ${names.withArticle(sung)}, la nota di casa.", "You sang ${names.withArticle(sung)}, the home note.")
        sung != null -> tr("Hai cantato ${names.withArticle(sung)}, che è più in ${if (higher) "alto" else "basso"}.", "You sang ${names.withArticle(sung)}, which is ${if (higher) "higher" else "lower"}.")
        else -> tr("Hai cantato ${much}più in ${if (distance > 0) "alto" else "basso"}.", "You sang ${much}too ${if (distance > 0) "high" else "low"}.")
    }
    return Feedback(
        false, tr("Non era ${names.withArticle(answer)}", "That wasn’t ${names.withArticle(answer)}"), text,
        melody(listOf(tonic + (answer.semitones + distance).roundToInt()), 1.2, listOf(null)),
        // Dalla nota di casa più vicina: al 6 e al 7 si arriva scendendo.
        walk(tonic, answer.homeStep, answer.step).withCue(null),
        tr("La tua", "Yours"), tr("${names.from(Degree.ONE).replaceFirstChar { it.uppercase() }} ${names.to(answer)}", "${names.from(Degree.ONE).replaceFirstChar { it.uppercase() }} ${names.to(answer)}"),
    )
}

internal fun ContinueQuestion.checkEnd(given: Any): Feedback {
    val right = Degree.at(steps.last())
    val heard = Degree.at(end)
    if (given == answer) {
        val text = if (answer == Option.YES) tr("La melodia finiva proprio ${names.on(right)}.", "The melody did end ${names.on(right)}.")
        else tr("Doveva finire ${names.on(right)}, invece era ${names.withArticle(heard)}.", "It should have ended ${names.on(right)}, but it was ${names.withArticle(heard)}.")
        return Feedback(true, RIGHT, text)
    }
    return if (answer == Option.YES) Feedback(
        false, tr("Era la fine giusta", "It was the right ending"),
        tr("La melodia arrivava ${names.to(right)}, e ${names.withArticle(right)} hai sentito. Riascoltala tutta, senza silenzi.", "The melody was going ${names.to(right)}, and that’s what you heard. Listen to it whole, without the silence."),
        line(end, whole = false), line(end, whole = true), tr("Con il silenzio", "With the silence"), tr("Tutta intera", "All of it"),
    ) else Feedback(
        false, tr("Non era la fine giusta", "It wasn’t the right ending"),
        tr("Doveva arrivare ${names.withArticle(right)}, hai sentito ${names.withArticle(heard)}.", "It should have been ${names.withArticle(right)}, you heard ${names.withArticle(heard)}."),
        line(end, whole = true), line(steps.last(), whole = true), tr("Quella sentita", "What you heard"),
    )
}
