package app.recha.exercise

import app.recha.music.Chart
import app.recha.music.DominantLoops
import app.recha.music.Harmony
import app.recha.music.Loop
import app.recha.music.Mode
import app.recha.music.Score
import app.recha.music.Voicing
import app.recha.music.cadence
import app.recha.music.melody
import app.recha.text.tr
import kotlin.random.Random

private const val SEVENTH_SECONDS = 1.6

/** Cadenza, poi un accordo di settima con la stessa fondamentale in tutte le risposte: minore, dentro la scala, o dominante. */
data class DominantQuestion(val tonic: Int, val chord: Voicing, val choices: List<Harmony>) : Question {
    override val exercise get() = Exercise.MINOR_OR_DOMINANT
    override val answer get() = chord.harmony

    /** Un accordo, poi la sua fondamentale e la terza una alla volta: cambia solo la terza. */
    fun withThird(chord: Voicing): Score {
        val root = chord.bass(tonic) + 12
        return chord.score(tonic, SEVENTH_SECONDS, null).then(melody(listOf(root, root + chord.harmony.type!!.notes[1]), 0.7, listOf(null, null)), 0.3)
    }
    override val sound get() = cadence(tonic).then(chord.score(tonic, SEVENTH_SECONDS, null), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = cadence(tonic).then(withThird(chord), PAUSE_AFTER_CADENCE)
}

/** Cadenza, [before] e una dominante secondaria su cui il giro si ferma: verso quale accordo tira? Il cue è la posizione dell'accordo. */
data class ArrivalQuestion(val tonic: Int, val before: Loop, val dominant: Harmony, val choices: List<Harmony>) : Question {
    override val exercise get() = Exercise.DOMINANT_PULL
    override val answer get() = dominant.target!!

    /** La posizione della dominante; l'arrivo viene subito dopo. */
    val position get() = before.size
    private fun Score.from(first: Int) = Score(events.map { event -> event.copy(cue = event.cue?.plus(first)) })

    /** La dominante e un accordo in cui può arrivare. */
    fun arriving(harmony: Harmony) = listOf(dominant, harmony).play(tonic, strummed = true).from(position)
    override val sound get() = cadence(tonic).then((before + dominant).play(tonic, strummed = true), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(listOf(answer).play(tonic, strummed = false).from(position + 1), 0.8)
}

/** Le domande della terza tappa dei giri: le dominanti secondarie. */
class DominantFactory(private val random: Random) {
    private val bags = mutableMapOf<List<Harmony>, Bag<Harmony>>()
    private var last: Loop? = null

    private fun next(choices: List<Harmony>, answer: Harmony?) =
        answer?.takeIf { it in choices } ?: bags.getOrPut(choices) { Bag(random) { choices } }.next()

    /** «Minore o dominante?» Prima solo ii7 o V7/V, poi tutte le coppie, poi dentro un giro. */
    fun seventh(level: Int, answer: Harmony?, tonic: Int): Question {
        val pairs = pairs(level)
        val harmony = next(pairs.flatten(), answer)
        val choices = pairs.first { harmony in it }
        if (level < 3) return DominantQuestion(tonic, if (level == 1) Voicing.close(harmony) else Voicing(harmony, harmony.tops.random(random)), choices)
        // Gli stessi giri vanno bene per i due accordi: leggere gli altri non basta.
        val (loop, missing) = DominantLoops.gaps(choices.last()).filter { it.first != last }.random(random)
        last = loop
        return MissingChordQuestion(Exercise.MINOR_OR_DOMINANT, tonic, Mode.MAJOR, loop.toMutableList().also { it[missing] = harmony }, missing, choices)
    }

    fun arrival(level: Int, answer: Harmony?, tonic: Int): ArrivalQuestion {
        val choices = arrivals(level)
        val target = next(choices, answer)
        val dominant = Harmony.SECONDARY.first { it.target == target }
        val before = DominantLoops.BEFORE.filter { it != last && it.last() != target && it.last().root != dominant.root }.random(random)
        last = before
        return ArrivalQuestion(tonic, before, dominant, choices)
    }

    fun write(level: Int, answer: List<Harmony>?, tonic: Int): WriteLoopQuestion {
        val loops = DominantLoops.toWrite(level)
        val loop = loops.firstOrNull { it == answer } ?: loops.filter { it != last }.random(random)
        last = loop
        return WriteLoopQuestion(
            tonic, Chart(loop.map(::listOf)), givenBars = 0, exercise = Exercise.WRITE_DOMINANTS,
            marked = if (level == 1) loop.indexOfFirst { it.target != null } else null,
        )
    }

    companion object {
        /** L'accordo minore e la dominante con la stessa fondamentale. */
        fun pairs(level: Int) = listOf(
            listOf(Harmony.SUPERTONIC_SEVENTH, Harmony.DOMINANT_OF_DOMINANT),
            listOf(Harmony.MEDIANT_SEVENTH, Harmony.DOMINANT_OF_SUBMEDIANT),
            listOf(Harmony.SUBMEDIANT_SEVENTH, Harmony.DOMINANT_OF_SUPERTONIC),
        ).take(if (level == 1) 1 else 3)

        /** Nell'ordine dei gradi. */
        fun arrivals(level: Int) = when (level) {
            1 -> listOf(Harmony.DOMINANT, Harmony.SUBMEDIANT)
            2 -> listOf(Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.SUBMEDIANT)
            else -> listOf(Harmony.SUPERTONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.SUBMEDIANT)
        }
    }
}

/** Che cosa distingue la dominante dall'accordo minore con la stessa fondamentale. */
internal fun thirdText(answer: Harmony) = if (answer.target != null) {
    tr("La terza era mezzo tono più alta, fuori dalla scala: è una dominante.", "The third was a half step higher, outside the scale: it’s a dominant.")
} else {
    tr("La terza era mezzo tono più bassa, dentro la scala: è un accordo minore.", "The third was a half step lower, inside the scale: it’s a minor chord.")
}

internal fun DominantQuestion.checkDominant(given: Harmony): Feedback {
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.withArticle}!", "Correct, it’s ${answer.withArticle}!"), answer.sentence)
    return Feedback(
        false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"), thirdText(answer),
        withThird(Voicing(given, chord.top)), withThird(chord), chordName(given), chordName(answer),
    )
}

internal fun ArrivalQuestion.checkArrival(given: Harmony): Feedback {
    if (given == answer) {
        val text = tr("${dominant.label} tira verso il ${answer.label}: ora lo senti arrivare.", "${dominant.label} pulls toward the ${answer.label}: now you’ll hear it arrive.")
        return Feedback(true, RIGHT, text, arrival = arriving(answer))
    }
    val text = tr(
        "Il basso va ${names.from(dominant.root)} ${names.to(answer.root)}, come dal 5 all’1.",
        "The bass goes ${names.from(dominant.root)} ${names.to(answer.root)}, the way 5 goes to 1.",
    )
    return Feedback(
        false, tr("Tirava verso il ${answer.label}", "It pulled toward the ${answer.label}"), text, arriving(given), arriving(answer), MINE, THE_RIGHT_ONE,
        mineChords = listOf(dominant, given), rightChords = listOf(dominant, answer), chordsFrom = position,
    )
}
