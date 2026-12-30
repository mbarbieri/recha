package app.recha.music

import app.recha.text.Words
import app.recha.text.en

/** Quattro accordi che nelle canzoni tornano uguali, uno per battuta. */
typealias Loop = List<Harmony>

/** «I–V–vi–IV» */
val Loop.label get() = joinToString("–") { it.label }

/** Lo stesso giro, che parte da un altro accordo. */
fun Loop.from(start: Int): Loop = drop(start) + take(start)

/** Una canzone in cui si sente un giro: si dice solo il titolo, la melodia non si suona mai. */
data class LoopSong(val title: String, val artist: String)

object Loops {
    private val MAJOR = Harmony.MAJOR_KEY + Harmony.MEDIANT + Harmony.SUBTONIC + Harmony.SECONDARY
    private val MINOR = Harmony.MINOR_KEY + Harmony.MINOR_MEDIANT + Harmony.MINOR_DOMINANT

    fun of(text: String, mode: Mode = Mode.MAJOR): Loop =
        text.split(" ").map { label -> (if (mode == Mode.MAJOR) MAJOR else MINOR).first { it.label == label } }
    private fun all(vararg loops: String) = loops.map(::of)

    /** I giri più comuni con gli accordi del livello 7. */
    val COMMON = all(
        "I V vi IV", "vi IV I V", "IV I V vi", "V vi IV I", "I vi IV V", "I vi ii V", "I IV vi V", "I IV ii V", "I ii IV V",
        "I V ii IV", "I V IV V", "I IV I V", "vi V IV V", "vi ii V I", "IV V I vi",
    )

    /** In ogni gruppo cambia solo il terzo accordo. */
    val THIRDS = listOf(
        all("I vi IV V", "I vi ii V", "I vi I V"), all("I V vi IV", "I V ii IV", "I V I IV"), all("I IV vi V", "I IV ii V", "I IV I V"),
        all("I ii IV V", "I ii vi V", "I ii I V"), all("vi IV I V", "vi IV ii V", "vi IV vi V"), all("vi V IV V", "vi V I V", "vi V ii V"),
    )

    /** Quattro accordi che girano in cerchio: ognuno può essere il primo. */
    val CIRCLE = of("I V vi IV")
    private val OTHER_CIRCLE = of("I vi IV V")

    /** In ogni gruppo gli accordi e il loro ordine sono gli stessi: cambia il primo. */
    val STARTS = listOf(CIRCLE, OTHER_CIRCLE).map { circle -> circle.indices.map(circle::from) }

    val SONGS = mapOf(
        of("I V vi IV") to LoopSong("With or Without You", "U2"),
        of("vi IV I V") to LoopSong("Zombie", "The Cranberries"),
        of("IV I V vi") to LoopSong("Umbrella", "Rihanna"),
        of("V vi IV I") to LoopSong("Wannabe", "Spice Girls"),
        of("I vi IV V") to LoopSong("Stand by Me", "Ben E. King"),
        of("I vi ii V") to LoopSong("Il cielo in una stanza", "Gino Paoli"),
        of("I iii IV I") to LoopSong("Puff, the Magic Dragon", "Peter, Paul and Mary"),
        of("I ♭VII IV I") to LoopSong("Hey Jude", "The Beatles"),
        of("I V7/V IV I") to LoopSong("Eight Days a Week", "The Beatles"),
        of("V7/ii V7/V V I") to LoopSong("Alice’s Restaurant", "Arlo Guthrie"),
        of("i ♭VII ♭VI V", Mode.MINOR) to LoopSong("Hit the Road Jack", "Ray Charles"),
    )

    /** I giri che hanno un nome. */
    val NAMES: Map<Loop, Words> = (("È il famoso «giro di do»." en "It’s the famous “’50s progression”.")).let { name ->
        mapOf(of("I vi IV V") to name, of("I vi ii V") to name)
    }
}

/** I giri a cui manca un accordo, [with] e [without] l'accordo nuovo [chord]. */
class CompleteLoops private constructor(val chord: Harmony, val mode: Mode, with: List<String>, without: List<String>) {
    val with = with.map { Loops.of(it, mode) }
    val without = without.map { Loops.of(it, mode) }

    companion object {
        private val KNOWN = listOf(
            "I V vi IV", "I vi IV V", "I vi ii V", "I IV vi V", "I ii IV V", "I V ii IV", "I V IV V", "vi IV I V", "I IV ii V", "I ii vi IV",
        )
        val THIRD = CompleteLoops(
            Harmony.MEDIANT, Mode.MAJOR,
            listOf("I iii IV I", "I iii IV V", "I iii vi IV", "I iii vi V", "I iii ii V", "I V iii IV", "I vi iii IV", "I IV iii vi", "vi iii IV V", "I V vi iii"), KNOWN,
        )
        val FLAT_SEVEN = CompleteLoops(
            Harmony.SUBTONIC, Mode.MAJOR,
            listOf("I ♭VII IV I", "I V ♭VII IV", "I ♭VII IV V", "I IV ♭VII IV", "I IV ♭VII I", "I vi ♭VII IV", "I ♭VII vi IV", "I V IV ♭VII", "I ♭VII I V", "vi ♭VII I V"), KNOWN,
        )
        val MINOR_THIRD = CompleteLoops(
            Harmony.MINOR_MEDIANT, Mode.MINOR,
            listOf("i ♭VI ♭III ♭VII", "i ♭III ♭VII iv", "i ♭VII ♭III ♭VI", "i ♭III ♭VI V", "i ♭III iv V", "i iv ♭III ♭VII", "i ♭VI ♭VII ♭III", "i ♭III ♭VI ♭VII", "i V ♭III ♭VI"),
            listOf("i ♭VII ♭VI V", "i ♭VI ♭VII i", "i iv V i", "i ♭VI iv V", "i iv ♭VII i", "i ♭VII iv V", "i V ♭VI iv", "i iv ♭VI V", "i iv ♭VI ♭VII"),
        )

        fun of(level: Int) = when (level) { 1 -> THIRD; 2 -> FLAT_SEVEN; else -> MINOR_THIRD }
        fun newChord(level: Int) = of(level).chord
    }
}

/** I giri con le dominanti secondarie. */
object DominantLoops {
    private fun all(vararg loops: String) = loops.map { Loops.of(it) }

    /** I due accordi che precedono la dominante in «Dove tira?». */
    val BEFORE = all("I vi", "I IV", "I V", "I ii", "I iii", "vi IV", "IV I", "vi V")

    /** I giri in cui una dominante o l'accordo minore con la stessa fondamentale vanno bene tutti e due, con la posizione dell'accordo. */
    fun gaps(dominant: Harmony): List<Pair<Loop, Int>> = GAPS.getValue(dominant)

    private val GAPS = mapOf(
        "V7/V" to all("I V7/V V I", "I vi V7/V V", "I IV V7/V V", "vi V7/V V I"),
        "V7/ii" to all("I V7/ii ii V", "I V V7/ii ii", "IV V7/ii ii V", "I iii V7/ii ii"),
        "V7/vi" to all("I V7/vi vi IV", "I IV V7/vi vi", "I V V7/vi vi", "IV V7/vi vi V"),
    ).entries.associate { (label, loops) ->
        val dominant = Harmony.SECONDARY.first { it.label == label }
        dominant to loops.map { it to it.indexOf(dominant) }
    }

    /** Una dominante sola. */
    private val ONE = all(
        "I V7/vi vi IV", "I V7/ii ii V", "I V7/IV IV V", "I V7/V V I", "I V7/V IV I", "vi V7/V V I", "I IV V7/V V", "I vi V7/V V",
        "IV V7/V V I", "I V V7/vi vi", "I V7/IV IV I", "I V7/vi IV V", "V7/ii ii V I", "vi IV V7/V V",
    )

    /** Due di fila: la prima tira verso la fondamentale della seconda. */
    private val TWO = all(
        "V7/ii V7/V V I", "I V7/ii V7/V V", "vi V7/ii V7/V V", "IV V7/ii V7/V V", "V7/vi V7/ii ii V", "I V7/vi V7/ii ii",
        "V V7/vi V7/ii ii", "V7/ii V7/V V vi", "IV V7/vi V7/ii ii", "V7/ii V7/V IV I",
    )

    fun toWrite(level: Int) = if (level == 3) TWO else ONE
}

/** Un giro scritto battuta per battuta: una battuta ha un accordo, o due che se la dividono a metà. */
data class Chart(val bars: List<List<Harmony>>) {
    val chords get() = bars.flatten()

    companion object {
        /** Le battute sono separate da «|». */
        fun of(text: String) = Chart(text.split("|").map { Loops.of(it.trim()) })

        val SINGLE = Loops.COMMON.map { loop -> Chart(loop.map(::listOf)) }

        val SPLIT = listOf(
            "I | V | vi | IV V", "I | vi | IV | ii V", "I | IV | ii V | I", "vi | IV | I | ii V", "I | vi | ii V | I", "I vi | IV | V | I",
            "I | V vi | ii | V", "vi | V IV | I | V", "I V | vi | IV | I", "I | IV | I vi | V", "I | ii | IV V | I", "IV | I V | vi | V",
        ).map(::of)

        /** Le ultime quattro battute somigliano alle prime, ma finiscono in un altro modo. */
        val EIGHT_BARS = listOf(
            "I V vi IV I V IV I", "I vi IV V I vi V I", "I vi ii V I IV V I", "vi IV I V vi IV V I", "I IV vi V I IV V I", "I V vi IV ii IV V I",
            "vi V IV V vi IV V I", "IV I V vi IV I ii V", "I ii IV V I ii V I", "I V vi IV I V ii V", "I vi IV V I vi ii V", "vi IV I V vi IV ii V",
        ).map { text -> Chart(Loops.of(text).map(::listOf)) }

        fun all(level: Int) = when (level) { 1 -> SINGLE; 2 -> SPLIT; else -> EIGHT_BARS }
    }
}

/**
 * Un accordo con il ritmo di una canzone: il basso resta tenuto e le altre note tornano sul terzo e sul quarto battito.
 * Un accordo di mezza battuta, [half], ha due battiti e li suona tutti e due.
 */
fun Voicing.strummed(tonic: Int, seconds: Double, cue: Int?, strongBass: Boolean = false, half: Boolean = false): Score {
    val hits = if (half) listOf(0.0 to 0.5, 0.5 to 0.5) else listOf(0.0 to 0.5, 0.5 to 0.25, 0.75 to 0.25)
    return score(tonic, seconds, cue, strongBass).events.let { events ->
        val bass = events.last()
        Score(hits.flatMapIndexed { i, (start, length) ->
            (events - bass).map { it.copy(start = start * seconds, duration = length * seconds, gain = if (i == 0) it.gain else it.gain * 0.7f) }
        } + bass)
    }
}
