package app.recha.exercise

import app.recha.music.Chart
import app.recha.music.Harmony
import app.recha.music.Loop
import app.recha.music.Loops
import app.recha.music.NOTE_SECONDS
import app.recha.music.Score
import app.recha.music.Voicing
import app.recha.music.cadence
import app.recha.music.chords
import app.recha.music.from
import app.recha.music.label
import app.recha.music.melody
import app.recha.music.strummed
import app.recha.text.tr
import kotlin.random.Random

/** Quanto dura un accordo di un giro che si ripete. */
private const val LOOP_SECONDS = 1.35

/** Una battuta dei giri da scrivere. */
private const val BAR_SECONDS = 1.6

internal fun Loop.play(tonic: Int, strummed: Boolean, strongBass: Boolean = false): Score {
    val voicings = map(Voicing::close)
    if (!strummed) return chords(voicings, tonic, LOOP_SECONDS, strongBass)
    return voicings.mapIndexed { i, chord -> chord.strummed(tonic, LOOP_SECONDS, i, strongBass) }.reduce { a, b -> a.then(b, 0.0) }
}

/**
 * Cadenza e un giro suonato due volte: quale di quelli scritti è? La cadenza c'è sempre: senza, vi–IV–I–V suona come i–VI–III–VII in minore.
 * Il cue è la posizione dell'accordo.
 */
data class LoopQuestion(val tonic: Int, override val answer: Loop, val choices: List<Loop>, val strummed: Boolean) : Question {
    override val exercise get() = Exercise.LOOP

    /** Il giro una volta sola. */
    fun play(loop: Loop, strongBass: Boolean) = loop.play(tonic, strummed, strongBass)
    private fun twice(strongBass: Boolean) = cadence(tonic).then(play(answer, strongBass), PAUSE_AFTER_CADENCE).then(play(answer, strongBass), 0.0)
    override val sound get() = twice(strongBass = false)
    override val aidedSound get() = twice(strongBass = true)
}

/** Cadenza, poi i quattro accordi di [Loops.CIRCLE] in cerchio per due volte: da quale si parte? Il cue è la posizione dell'accordo. */
data class LoopStartQuestion(val tonic: Int, override val answer: Harmony, val choices: List<Harmony>) : Question {
    override val exercise get() = Exercise.LOOP_START
    val loop get() = starting(answer)
    fun starting(harmony: Harmony) = Loops.CIRCLE.from(Loops.CIRCLE.indexOf(harmony))
    fun play(harmony: Harmony, strongBass: Boolean = false) = starting(harmony).play(tonic, strummed = true, strongBass)
    override val sound get() = cadence(tonic).then(play(answer), PAUSE_AFTER_CADENCE).then(play(answer), 0.0)
}

/** Cadenza e un giro da scrivere, con le prime [givenBars] battute già al loro posto. Il cue è la posizione dell'accordo. */
data class WriteLoopQuestion(
    val tonic: Int, val chart: Chart, val givenBars: Int, override val exercise: Exercise = Exercise.WRITE_LOOP,
    /** La posizione della dominante secondaria, quando la si dice. */
    val marked: Int? = null,
) : TileQuestion {
    /** Le tessere, una riga per volta. */
    val tiles get() = listOfNotNull(Harmony.MAJOR_KEY, Harmony.SECONDARY.takeIf { exercise == Exercise.WRITE_DOMINANTS })
    override val answer get() = chart.chords
    override val given get() = chart.bars.take(givenBars).flatten()
    override fun tile(tile: Any) = Voicing.close(tile as Harmony).score(tonic, 0.9, null)

    /** Il giro con gli accordi [chords] al posto di quelli sentiti, dalla posizione [from] in poi. */
    fun play(chords: List<Harmony>, from: Int = 0): Score {
        var i = 0
        return chart.bars.flatMap { bar -> bar.map { _ -> i.also { i++ } to (bar.size == 2) } }.drop(from)
            .map { (at, half) -> Voicing.close(chords[at]).strummed(tonic, if (half) BAR_SECONDS / 2 else BAR_SECONDS, at, half = half) }
            .reduce { a, b -> a.then(b, 0.0) }
    }

    /** Solo il basso di ciò che resta da scrivere. */
    val bassLine get() = answer.withIndex().drop(given.size).let { rest -> melody(rest.map { Voicing.close(it.value).bass(tonic) }, NOTE_SECONDS, rest.map { it.index }) }
    override val sound get() = cadence(tonic).then(play(answer), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(bassLine, 0.5)
}

/** Le domande della prima tappa dei giri di accordi. */
class LoopFactory(private val random: Random) {
    private val starts = mutableMapOf<List<Harmony>, Bag<Harmony>>()
    private var last: List<Harmony>? = null

    fun loop(level: Int, answer: Loop?, tonic: Int): LoopQuestion {
        val groups = when (level) {
            1 -> firstLevel(answer)
            2 -> Loops.THIRDS
            // Anche lo stesso giro che parte da un altro accordo.
            else -> if (random.nextBoolean()) Loops.STARTS else Loops.THIRDS
        }
        // Con [answer] torna un giro sbagliato poco prima, se a questo gradino c'è ancora.
        val again = (if (level == 3) Loops.THIRDS + Loops.STARTS else groups).filter { answer in it }
        val group = again.ifEmpty { groups }.random(random)
        val right = answer?.takeIf { it in group } ?: group.filter { it != last }.random(random)
        last = right
        return LoopQuestion(tonic, right, (listOf(right) + (group - listOf(right)).shuffled(random).take(2)).shuffled(random), strummed = level == 3)
    }

    /** Tre giri con lo stesso inizio, ma il secondo accordo è sempre diverso. */
    private fun firstLevel(answer: Loop?): List<List<Loop>> = Loops.COMMON.groupBy { it.first() }.values.map { same ->
        same.groupBy { it[1] }.values.map { loops -> answer?.takeIf { it in loops } ?: loops.random(random) }
    }.filter { it.size >= 3 }

    fun start(level: Int, answer: Harmony?, tonic: Int): LoopStartQuestion {
        val choices = startChoices(level)
        return LoopStartQuestion(tonic, answer?.takeIf { it in choices } ?: starts.getOrPut(choices) { Bag(random) { choices } }.next(), choices)
    }

    fun write(level: Int, answer: List<Harmony>?, tonic: Int): WriteLoopQuestion {
        val charts = Chart.all(level)
        val chart = charts.firstOrNull { it.chords == answer } ?: charts.filter { it.chords != last }.random(random)
        last = chart.chords
        return WriteLoopQuestion(tonic, chart, givenBars = if (level == 3) 4 else 0)
    }

    companion object {
        /** Nell'ordine dei gradi. */
        fun startChoices(level: Int) = when (level) {
            1 -> listOf(Harmony.TONIC, Harmony.SUBMEDIANT)
            2 -> listOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.SUBMEDIANT)
            else -> listOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.SUBMEDIANT)
        }
    }
}

private val NTH get() = listOf(tr("primo", "first"), tr("secondo", "second"), tr("terzo", "third"), tr("quarto", "fourth"), tr("quinto", "fifth"), tr("sesto", "sixth"), tr("settimo", "seventh"), tr("ottavo", "eighth"))

/** «Il terzo accordo», «L’ottavo accordo» */
internal fun nthChord(i: Int) = tr(if (i == 7) "L’ottavo accordo" else "Il ${NTH[i]} accordo", "The ${NTH[i]} chord")

internal val MINE get() = tr("Il tuo", "Yours")
internal val THE_RIGHT_ONE get() = tr("Giusto", "Right")

/** Il nome del giro, se ne ha uno. */
internal fun Loop.named() = listOfNotNull(tr("Il giro è $label.", "The loop is $label."), Loops.NAMES[this]?.text).joinToString(" ")

internal fun LoopQuestion.checkLoop(given: Loop): Feedback {
    if (given == answer) return Feedback(true, RIGHT, answer.named(), song = Loops.SONGS[answer])
    val i = answer.indices.first { given[it] != answer[it] }
    val (right, wrong) = answer[i].label to given[i].label
    val text = if (answer.indices.any { answer.from(it) == given }) {
        tr("Gli accordi sono gli stessi, ma il giro partiva dal $right, non dal $wrong.", "The chords are the same, but the loop started from the $right, not the $wrong.")
    } else {
        nthChord(i) + tr(" era il $right, non il $wrong.", " was the $right, not the $wrong.") + tr(" Segui il basso.", " Follow the bass.")
    }
    return Feedback(false, tr("Riascolta la differenza", "Listen to the difference"), text, play(given, true), play(answer, true), MINE, THE_RIGHT_ONE, mineChords = given, rightChords = answer)
}

internal fun LoopStartQuestion.checkStart(given: Harmony): Feedback {
    val home = loop.indexOf(Harmony.TONIC)
    if (given == answer) {
        val text = if (home == 0) loop.named() else tr("${loop.named()} Il I arriva per ${NTH[home]}.", "${loop.named()} The I comes ${NTH[home]}.")
        return Feedback(true, RIGHT, text, song = Loops.SONGS[loop])
    }
    val text = if (home == 0) tr("Il giro partiva dal I, l’accordo di riposo.", "The loop started from the I, the chord of rest.")
    else tr("Il I arrivava per ${NTH[home]}: il giro partiva dal ${answer.label}.", "The I came ${NTH[home]}: the loop started from the ${answer.label}.")
    return Feedback(
        false, tr("Partiva dal ${answer.label}", "It started from the ${answer.label}"), text, play(given, true), play(answer, true), MINE, THE_RIGHT_ONE,
        mineChords = starting(given), rightChords = loop,
    )
}

/** Che cosa si dice degli altri accordi quando [wrong] sono sbagliati e si è spiegato il primo. */
internal fun othersText(wrong: Int) = when (wrong) {
    1 -> tr(" Gli altri sono giusti.", " The others are right.")
    2 -> tr(" C’è un altro errore più avanti.", " There’s another mistake further on.")
    else -> tr(" Ci sono altri errori più avanti.", " There are more mistakes further on.")
}

internal fun almostOr(wrong: Int) = if (wrong == 1) tr("Quasi", "Almost") else tr("Riascolta la differenza", "Listen to the difference")

internal fun WriteLoopQuestion.checkWritten(chords: List<Harmony>): Feedback {
    val from = given.size
    val wrong = answer.indices.filter { chords[it] != answer[it] }
    if (wrong.isEmpty()) {
        val text = if (from > 0) tr("Le ultime quattro battute sono ${answer.drop(from).label}.", "The last four bars are ${answer.drop(from).label}.") else answer.named()
        return Feedback(true, RIGHT, text, song = Loops.SONGS[answer])
    }
    val i = wrong.first()
    return Feedback(
        false, almostOr(wrong.size),
        nthChord(i) + tr(" era il ${answer[i].label}, non il ${chords[i].label}.", " was the ${answer[i].label}, not the ${chords[i].label}.") + othersText(wrong.size),
        play(chords, from), play(answer, from), MINE, THE_RIGHT_ONE, mineChords = chords.drop(from), rightChords = answer.drop(from), chordsFrom = from,
    )
}
