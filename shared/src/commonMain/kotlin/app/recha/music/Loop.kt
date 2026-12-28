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
    fun of(text: String): Loop = text.split(" ").map { label -> Harmony.MAJOR_KEY.first { it.label == label } }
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
    )

    /** I giri che hanno un nome. */
    val NAMES: Map<Loop, Words> = (("È il famoso «giro di do»." en "It’s the famous “’50s progression”.")).let { name ->
        mapOf(of("I vi IV V") to name, of("I vi ii V") to name)
    }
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
