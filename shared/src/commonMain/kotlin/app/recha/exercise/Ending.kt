package app.recha.exercise

import app.recha.music.Harmony
import app.recha.music.Loop
import app.recha.music.Score
import app.recha.music.SoundEvent
import app.recha.music.cadence
import app.recha.music.label
import app.recha.music.melody
import app.recha.music.scale
import app.recha.text.tr
import kotlin.math.abs
import kotlin.random.Random

/**
 * Una frase di quattro accordi: come finisce? Comincia dal I, passa per [second] e arriva a uno dei finali.
 * [opening] sono i gradini delle tre voci del primo accordo. Con [shared] le voci vanno dal V al I come vanno dal V al vi: cambia solo il basso.
 */
data class EndingQuestion(
    val tonic: Int, val second: Harmony, override val answer: Option, override val options: List<Option>, val opening: List<Int>, val shared: Boolean,
) : OptionQuestion {
    override val exercise get() = Exercise.ENDING
    val chords get() = chords(answer)

    /** La stessa frase con un altro finale. Il secondo accordo cambia solo se si ripeterebbe subito dopo. */
    fun chords(option: Option): Loop = when (option) {
        Option.HALF -> listOf(Harmony.TONIC, second, if (second == Harmony.SUBDOMINANT) Harmony.SUPERTONIC else Harmony.SUBDOMINANT)
        Option.PLAGAL -> listOf(Harmony.TONIC, if (second == Harmony.SUBDOMINANT) Harmony.SUBMEDIANT else second)
        else -> listOf(Harmony.TONIC, second)
    } + option.lastChords

    fun play(option: Option) = play(chords(option), tonic, opening, shared)
    override val sound get() = cadence(tonic).then(play(answer), PAUSE_AFTER_PHRASE)

    /** Dopo la frase si sente l'1 da solo. */
    override val aidedSound get() = sound.then(melody(listOf(tonic), 1.2, listOf(null)), PAUSE_AFTER_CADENCE)

    companion object {
        private const val PAUSE_AFTER_PHRASE = 0.6
        private const val SECONDS = 0.95

        /** L'ultimo accordo dura il doppio: è quello che conta. */
        private const val LAST_SECONDS = 1.9

        /** Le posizioni in cui le tre voci sopra il basso stanno vicine, dalla più bassa. */
        fun positions(harmony: Harmony) = (-3..8).filter { (it - harmony.root.step).mod(7) in listOf(0, 2, 4) }.windowed(3).filter { it.last() in 2..8 }

        /** Le voci di ogni accordo, dalla più bassa: si muovono il meno possibile. */
        fun voices(chords: Loop, opening: List<Int>, shared: Boolean) = chords.drop(1).foldIndexed(listOf(opening)) { i, all, harmony ->
            val before = all.last()
            // Il 7 sale all'1 e le altre due scendono: la voce acuta da sola non dice se si arriva al vi o al I.
            val afterFive = chords[i] == Harmony.DOMINANT && (harmony == Harmony.SUBMEDIANT || harmony == Harmony.TONIC && shared)
            all.plusElement(
                if (afterFive) before.map { step -> when (step.mod(7)) { 6 -> step + 1; 1 -> step - 1; else -> step - 2 } }.distinct()
                else positions(harmony).minBy { steps -> steps.zip(before) { a, b -> abs(a - b) }.sum() },
            )
        }

        /** Accordi di pianoforte con la fondamentale al basso. Il cue è la posizione dell'accordo. */
        fun play(chords: Loop, tonic: Int, opening: List<Int>, shared: Boolean = false) = Score(
            voices(chords, opening, shared).flatMapIndexed { i, steps ->
                val length = if (i == chords.lastIndex) LAST_SECONDS else SECONDS
                val bass = (tonic + chords[i].root.semitones - 12).let { if (it > 54) it - 12 else it }
                steps.map { SoundEvent(i * SECONDS, length, tonic + scale(it), 0.35f, i) } + SoundEvent(i * SECONDS, length, bass, 0.5f, i)
            },
        )
    }
}

/** Gli accordi che fanno riconoscere un finale. */
internal val Option.lastChords: Loop
    get() = when (this) {
        Option.PERFECT -> listOf(Harmony.DOMINANT, Harmony.TONIC)
        Option.PLAGAL -> listOf(Harmony.SUBDOMINANT, Harmony.TONIC)
        Option.HALF -> listOf(Harmony.DOMINANT)
        Option.DECEPTIVE -> listOf(Harmony.DOMINANT, Harmony.SUBMEDIANT)
        else -> error("$this non è un finale")
    }

internal class EndingFactory(private val random: Random) {
    private val bags = mutableMapOf<List<Option>, Bag<Option>>()
    private var last: Loop? = null

    fun question(level: Int, forced: Option?, tonic: Int): EndingQuestion {
        val options = options(level)
        val answer = forced?.takeIf { it in options } ?: bags.getOrPut(options) { Bag(random) { options } }.next()
        val seconds = if (answer == Option.PLAGAL) SECONDS - Harmony.SUBDOMINANT else SECONDS
        fun candidate() = EndingQuestion(tonic, seconds.random(random), answer, options, EndingQuestion.positions(Harmony.TONIC).random(random), random.nextBoolean())
        return generateSequence(::candidate).first { it.chords != last }.also { last = it.chords }
    }

    companion object {
        /** Un po' più in basso degli altri esercizi sugli accordi: le voci arrivano al 2 dell'ottava sopra. */
        val TONICS = (55..62).toList()
        private val SECONDS = listOf(Harmony.SUPERTONIC, Harmony.SUBDOMINANT, Harmony.SUBMEDIANT)

        /** Prima due finali, poi quello a sorpresa, poi la plagale. */
        fun options(level: Int) = Option.of(Exercise.ENDING)!!.filter { level >= 3 || it != Option.PLAGAL }.filter { level >= 2 || it != Option.DECEPTIVE }
    }
}

/** «una cadenza perfetta» */
private val Option.asCadence get() = when (this) {
    Option.PERFECT -> tr("una cadenza perfetta", "a perfect cadence")
    Option.PLAGAL -> tr("una cadenza plagale", "a plagal cadence")
    Option.HALF -> tr("una cadenza sospesa", "a half cadence")
    else -> tr("una cadenza d’inganno", "a deceptive cadence")
}

internal fun EndingQuestion.checkEnding(given: Option): Feedback {
    if (given == answer) {
        val text = when (answer) {
            Option.PERFECT -> tr("Dal V al I: la tensione si scioglie e la frase è chiusa.", "From V to I: the tension resolves and the phrase is closed.")
            Option.PLAGAL -> tr("Dal IV al I: torna a casa senza passare dal V.", "From IV to I: it comes home without going through the V.")
            Option.HALF -> tr("Si è fermata sul V: manca il ritorno a casa.", "It stopped on the V: it still has to come home.")
            else -> tr("Dopo il V ti aspettavi il I, invece è arrivato il vi.", "After the V you expected the I, but the vi came instead.")
        }
        return Feedback(true, tr("Giusto, è ${answer.asCadence}!", "Correct, it’s ${answer.asCadence}!"), text)
    }
    val text = when (answer) {
        Option.PERFECT -> tr("Il basso va dal 5 all’1, e la musica può fermarsi lì.", "The bass goes from 5 to 1, and the music can stop there.")
        Option.PLAGAL -> tr("Si chiude sul I, ma ci arriva dal IV: il basso va dal 4 all’1 e non c’è la tensione del V.", "It closes on the I, but gets there from the IV: the bass goes from 4 to 1, without the tension of the V.")
        Option.HALF -> tr("L’ultimo accordo è il V: la musica si ferma prima di tornare a casa.", "The last chord is the V: the music stops before coming home.")
        else -> tr("L’ultimo accordo è il vi: il basso sale di un passo, dal 5 al 6, invece di andare all’1.", "The last chord is the vi: the bass goes up a step, from 5 to 6, instead of going to 1.")
    }
    return Feedback(
        false, tr("Era ${answer.asCadence}", "It was ${answer.asCadence}"), text, play(given), play(answer), MINE, THE_RIGHT_ONE,
        mineChords = chords(given), rightChords = chords,
    )
}

/** «Perfetta: I–IV–V–I» */
internal fun EndingQuestion.example(option: Option) = "${option.label}: ${chords(option).label}" to play(option)
