package app.recha.exercise

import app.recha.music.ChordType
import app.recha.music.Degree
import app.recha.music.GuitarChord
import app.recha.music.Harmony
import app.recha.music.Instrument
import app.recha.music.Score
import app.recha.music.SoundEvent
import app.recha.music.stroke
import app.recha.music.strummedBar
import app.recha.text.en
import app.recha.text.tr
import kotlin.random.Random

/**
 * Un accordo di chitarra: al centro c'è il 3, oppure al suo posto il 2 o il 4?
 * Alle prime due difficoltà l'accordo è il I, da solo. Alla terza è l'ultima di tre battute: I, [middle] e [on].
 * Con [inner] la nota che cambia sta su una corda in mezzo, altrimenti è la più acuta.
 */
data class SusQuestion(
    val tonic: Int, override val answer: Option, override val options: List<Option>, val inner: Boolean, val middle: Harmony, val on: Harmony, val level: Int,
) : OptionQuestion {
    override val exercise get() = Exercise.SUS
    val rhythm get() = level == 3

    private fun root(harmony: Harmony) = SusChords.root(tonic + harmony.root.semitones)
    private fun bar(harmony: Harmony, option: Option, cue: Int) = root(harmony).let { strummedBar(SusChords.notes(it, option, SusChords.innerAt(it)), cue) }

    /** L'accordo della domanda con un'altra nota al centro. Alla terza difficoltà è solo l'ultima battuta. */
    fun play(option: Option): Score = when (level) {
        1 -> SusChords.spelled(tonic, option, inner)
        2 -> Score(stroke(SusChords.notes(tonic, option, inner), 0.0, 2.6, 0.45f, SusChords.ALL))
        else -> bar(on, option, 2).let { bar -> bar.then(Score(stroke(SusChords.notes(root(on), option, SusChords.innerAt(root(on))), 0.0, 1.9, 0.42f, 2)), 0.0) }
    }

    /** I–IV–V–I. Alla seconda difficoltà usa l'altra posizione dell'accordo, così non basta confrontare due pennate uguali. */
    val key: Score
        get() = listOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.TONIC).mapIndexed { i, harmony ->
            val root = root(harmony)
            val inner = if (level == 2 && harmony == Harmony.TONIC) !inner else SusChords.innerAt(root)
            Score(stroke(SusChords.notes(root, Option.MAJOR, inner), 0.0, if (i == 3) 1.1 else 0.58, 0.34f, null))
        }.reduce { all, next -> all.then(next, 0.0) }

    override val sound
        get() = (if (rhythm) bar(Harmony.TONIC, Option.MAJOR, 0).then(bar(middle, Option.MAJOR, 1), 0.0).then(play(answer), 0.0) else play(answer)).let { key.then(it, 0.6) }

    /** Dopo l'accordo si sente quello maggiore sulla stessa nota. */
    override val aidedSound get() = sound.then(Score(stroke(SusChords.notes(tonic, Option.MAJOR, inner), 0.0, 1.8, 0.42f, null)), 0.5)
}

/** Due posizioni vere, quella di re e quella di la, spostate lungo il manico: tra un accordo e l'altro cambia una corda sola. */
object SusChords {
    /** Il cue di una pennata: suonano tutte le note. I primi tre sono l'1, la nota che cambia e il 5. */
    const val ALL = 3

    /** La fondamentale più grave di queste posizioni, il la a vuoto. */
    private const val LOWEST = 45

    fun root(midi: Int) = LOWEST + (midi - LOWEST).mod(12)

    /** Le fondamentali più gravi stanno comode nella posizione di la, le altre in quella di re. */
    fun innerAt(root: Int) = root < 50

    private fun changing(option: Option) = when (option) { Option.SUS2 -> 2; Option.SUS4 -> 5; else -> 4 }

    /** Le corde dalla più grave: 1, 5, 1 e la nota che cambia; nella posizione di la sopra c'è un altro 5. */
    fun notes(root: Int, option: Option, inner: Boolean) = (listOf(0, 7, 12, 12 + changing(option)) + if (inner) listOf(19) else emptyList()).map { root + it }

    /** Le corde una alla volta, poi insieme. */
    fun spelled(root: Int, option: Option, inner: Boolean): Score {
        val notes = notes(root, option, inner)
        val cues = listOf(0, 2, 0, 1, 2)
        return Score(notes.mapIndexed { i, midi -> SoundEvent(i * 0.45, 0.45, midi, 0.6f, cues[i], Instrument.GUITAR) })
            .then(Score(stroke(notes, 0.0, 2.2, 0.42f, ALL)), 0.1)
    }

    /** Re, Resus2 o Resus4, con le corde a vuoto. */
    fun open(option: Option) = GuitarChord(
        when (option) { Option.SUS2 -> "Resus2" en "Dsus2"; Option.SUS4 -> "Resus4" en "Dsus4"; else -> "Re maggiore" en "D major" },
        ChordType.MAJOR, listOf(null, null, 0, 2, 3, when (option) { Option.SUS2 -> 0; Option.SUS4 -> 3; else -> 2 }),
    )
}

/** La nota tra l'1 e il 5. */
internal val Option.center get() = when (this) { Option.SUS2 -> Degree.TWO; Option.SUS4 -> Degree.FOUR; else -> Degree.THREE }

internal class SusFactory(private val random: Random) {
    private val bags = mutableMapOf<List<Option>, Bag<Option>>()
    private var lastTonic: Int? = null

    fun question(level: Int, forced: Option?): SusQuestion {
        val options = options(level)
        val answer = forced?.takeIf { it in options } ?: bags.getOrPut(options) { Bag(random) { options } }.next()
        val tonic = TONICS.filter { it != lastTonic }.random(random).also { lastTonic = it }
        val middle = listOf(Harmony.SUBDOMINANT, Harmony.DOMINANT).random(random)
        val on = (listOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT) - middle).random(random)
        return SusQuestion(tonic, answer, options, inner = level == 2 && random.nextBoolean(), middle, on, level)
    }

    companion object {
        val TONICS = (50..55).toList()

        /** Prima maggiore o sus4, poi anche il sus2. */
        fun options(level: Int) = Option.of(Exercise.SUS)!!.filter { level > 1 || it != Option.SUS2 }
    }
}

internal fun SusQuestion.checkSus(given: Option): Feedback {
    val name = when (answer) { Option.MAJOR -> tr("maggiore", "major"); else -> tr("un ${answer.label}", "a ${answer.label}") }
    if (given == answer) {
        val text = when (answer) {
            Option.SUS2 -> tr("Al posto del 3 c’è il 2: l’accordo resta aperto.", "The 2 takes the place of the 3: the chord stays open.")
            Option.SUS4 -> tr("Al posto del 3 c’è il 4, e tira verso il 3.", "The 4 takes the place of the 3, and pulls toward it.")
            else -> tr("C’è il 3: l’accordo è completo.", "The 3 is there: the chord is complete.")
        }
        return Feedback(true, tr("Giusto, è $name!", "Correct, it’s $name!"), text)
    }
    val text = when (answer) {
        Option.MAJOR ->
            if (given == Option.SUS4) tr("Qui c’era il 3. Nel sus4 al suo posto c’è il 4, mezzo tono più su, e l’accordo resta teso.", "The 3 was there. In a sus4 its place is taken by the 4, a half step higher, and the chord stays tense.")
            else tr("Qui c’era il 3. Nel sus2 al suo posto c’è il 2, un tono più giù, e l’accordo suona più vuoto.", "The 3 was there. In a sus2 its place is taken by the 2, a whole step lower, and the chord sounds emptier.")
        Option.SUS4 ->
            if (given == Option.MAJOR) tr("Al posto del 3 c’era il 4, mezzo tono più su: senti che vorrebbe scendere.", "The 4 had taken the place of the 3, a half step higher: hear how it wants to come down.")
            else tr("Il 3 manca in tutti e due. Qui c’era il 4, che vuole scendere al 3; il 2 è più basso e più calmo.", "The 3 is missing in both. Here there was the 4, which wants to come down to the 3; the 2 is lower and calmer.")
        else ->
            if (given == Option.MAJOR) tr("Al posto del 3 c’era il 2, un tono più giù: l’accordo è più vuoto, né maggiore né minore.", "The 2 had taken the place of the 3, a whole step lower: the chord is emptier, neither major nor minor.")
            else tr("Il 3 manca in tutti e due. Qui c’era il 2, più basso e più calmo; il 4 è più teso e vuole scendere al 3.", "The 3 is missing in both. Here there was the 2, lower and calmer; the 4 is tenser and wants to come down to the 3.")
    }
    return Feedback(false, tr("Era $name", "It was $name"), text, play(given), play(answer), MINE, THE_RIGHT_ONE)
}

/** «sus4: 1, 4 e 5» */
internal fun SusQuestion.example(option: Option) = tr("${option.label}: 1, ${option.center.step + 1} e 5", "${option.label}: 1, ${option.center.step + 1} and 5") to play(option)
