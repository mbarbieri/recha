package app.recia.music

import app.recia.music.Degree.FIVE
import app.recia.music.Degree.FOUR
import app.recia.music.Degree.ONE
import app.recia.music.Degree.SEVEN
import app.recia.music.Degree.SIX
import app.recia.music.Degree.THREE
import app.recia.music.Degree.TWO

/**
 * L'inizio di una melodia nota, tutta di pubblico dominio. [notes] sono semitoni e durate in battiti;
 * l'intervallo di riferimento va dalla nota [at] a quella dopo.
 */
class Song(val title: String, private val at: Int, private vararg val notes: Pair<Int, Double>) {
    /** Trasposta in modo che l'intervallo cominci da [first]. */
    fun score(first: Int): Score {
        var time = 0.0
        return Score(notes.map { (pitch, beats) ->
            val length = beats * 0.45
            SoundEvent(time, length, first + pitch - notes[at].first).also { time += length }
        })
    }

    val semitones get() = notes[at + 1].first - notes[at].first
}

/**
 * Gli intervalli dalla seconda minore all'ottava. [from] e [to] sono due gradi della scala a quella distanza;
 * se [to] viene prima di [from], è quello dell'ottava sopra. [upTip] e [downTip] sostituiscono una canzone che manca.
 */
enum class Interval(
    val semitones: Int,
    val label: String,
    val from: Degree,
    val to: Degree,
    val upSong: Song? = null,
    val downSong: Song? = null,
    private val upTip: String = "",
    private val downTip: String = upTip,
) {
    MINOR_SECOND(
        1, "Seconda minore", THREE, FOUR,
        Song("Inno alla gioia", 1, 4 to 1.0, 4 to 1.0, 5 to 1.0, 7 to 1.0),
        Song("Per Elisa", 0, 4 to 0.6, 3 to 0.6, 4 to 0.6, 3 to 0.6, 4 to 0.6, -1 to 0.6, 2 to 0.6, 0 to 0.6, -3 to 1.5),
    ),
    MAJOR_SECOND(
        2, "Seconda maggiore", ONE, TWO,
        Song("Fra Martino", 0, 0 to 1.0, 2 to 1.0, 4 to 1.0, 0 to 1.0),
        Song("Deck the Halls", 0, 7 to 1.5, 5 to 0.5, 4 to 1.0, 2 to 1.0, 0 to 1.0, 2 to 1.0, 4 to 1.0, 0 to 1.0),
    ),
    MINOR_THIRD(
        3, "Terza minore", THREE, FIVE,
        Song("Ninna nanna di Brahms", 1, 4 to 0.7, 4 to 0.7, 7 to 2.4),
        Song("Astro del ciel", 2, 7 to 1.5, 9 to 0.5, 7 to 1.0, 4 to 2.5),
    ),
    MAJOR_THIRD(
        4, "Terza maggiore", ONE, THREE,
        Song("When the Saints", 0, 0 to 1.0, 4 to 1.0, 5 to 1.0, 7 to 2.5),
        Song("Quinta di Beethoven", 2, 7 to 0.5, 7 to 0.5, 7 to 0.5, 3 to 2.5),
    ),
    FOURTH(
        5, "Quarta", ONE, FOUR,
        Song("Marcia nuziale di Wagner", 0, 0 to 1.0, 5 to 1.2, 5 to 0.4, 5 to 2.0),
        Song("Nella vecchia fattoria", 2, 12 to 1.0, 12 to 1.0, 12 to 1.0, 7 to 1.0, 9 to 1.0, 9 to 1.0, 7 to 2.0),
    ),
    TRITONE(6, "Tritono", FOUR, SEVEN, upTip = "mezzo tono più della quarta"),
    FIFTH(
        7, "Quinta", ONE, FIVE,
        Song("Brilla brilla la stellina", 1, 0 to 1.0, 0 to 1.0, 7 to 1.0, 7 to 1.0, 9 to 1.0, 9 to 1.0, 7 to 2.0),
        Song("Minuetto in sol", 0, 7 to 1.2, 0 to 0.6, 2 to 0.6, 4 to 0.6, 5 to 0.6, 7 to 1.2, 0 to 1.2, 0 to 1.2),
    ),
    MINOR_SIXTH(
        8, "Sesta minore", THREE, ONE,
        Song("The Entertainer", 2, 2 to 0.5, 3 to 0.5, 4 to 0.5, 12 to 1.0, 4 to 0.5, 12 to 1.0, 4 to 0.5, 12 to 2.0),
        downTip = "mezzo tono più della quinta",
    ),
    MAJOR_SIXTH(
        9, "Sesta maggiore", ONE, SIX,
        Song("My Bonnie", 0, 7 to 1.0, 16 to 1.5, 14 to 0.5, 12 to 1.0, 14 to 1.0, 12 to 1.0, 9 to 1.0, 7 to 1.0, 4 to 2.0),
        downTip = "un tono più della quinta",
    ),
    MINOR_SEVENTH(10, "Settima minore", TWO, ONE, upTip = "un tono meno dell’ottava"),
    MAJOR_SEVENTH(11, "Settima maggiore", ONE, SEVEN, upTip = "mezzo tono meno dell’ottava"),
    OCTAVE(12, "Ottava", ONE, ONE, upTip = "la stessa nota, più in alto", downTip = "la stessa nota, più in basso"),
    ;

    private val lower = label.lowercase()
    private val masculine get() = this == TRITONE

    /** «la quinta», «l’ottava» */
    val definite get() = if (this == OCTAVE) "l’$lower" else if (masculine) "il $lower" else "la $lower"

    /** «una quinta», «un’ottava» */
    val indefinite get() = if (this == OCTAVE) "un’$lower" else if (masculine) "un $lower" else "una $lower"

    private val ofThis get() = if (this == OCTAVE) "dell’$lower" else if (masculine) "del $lower" else "della $lower"

    /** Quanti gradini si contano, estremi compresi: è il numero che dà il nome all'intervallo. */
    val number get() = Math.floorMod(to.step - from.step - 1, 7) + 2

    fun song(up: Boolean) = if (up) upSong else downSong

    /** A che cosa pensare per riconoscerlo: una canzone o l'intervallo vicino. */
    fun hint(up: Boolean) = song(up)?.let { "«${it.title}»" } ?: if (up) upTip else downTip

    /** «mezzo tono più ampia della terza maggiore» */
    fun compare(other: Interval): String {
        val distance = kotlin.math.abs(semitones - other.semitones)
        val tones = when (distance) {
            1 -> "mezzo tono"
            2 -> "un tono"
            3 -> "un tono e mezzo"
            else -> "${TONES[distance / 2]} toni" + if (distance % 2 == 1) " e mezzo" else ""
        }
        val end = if (masculine) "o" else "a"
        return "$tones più ${if (semitones > other.semitones) "ampi$end" else "strett$end"} ${other.ofThis}"
    }

    companion object {
        private val TONES = listOf("zero", "un", "due", "tre", "quattro", "cinque")
        fun of(semitones: Int) = entries[kotlin.math.abs(semitones) - 1]

        /** Prima ampiezze lontane, poi sempre più vicine. L'ultimo gruppo, facoltativo, li contiene tutti. */
        val GROUPS = listOf(
            listOf(MAJOR_SECOND, FIFTH, OCTAVE),
            listOf(MAJOR_SECOND, MAJOR_THIRD, FOURTH, FIFTH, OCTAVE),
            listOf(MINOR_SECOND, MAJOR_SECOND, MINOR_THIRD, MAJOR_THIRD, FOURTH, FIFTH),
            listOf(FIFTH, MINOR_SIXTH, MAJOR_SIXTH, MINOR_SEVENTH, MAJOR_SEVENTH, OCTAVE),
            entries.toList(),
        )
    }
}

/** Due note alla distanza [interval] da [first], una dopo l'altra oppure [together]. */
fun pair(first: Int, interval: Interval, up: Boolean, together: Boolean = false, cues: List<Int?> = listOf(0, 1)): Score {
    val notes = listOf(first, first + if (up) interval.semitones else -interval.semitones)
    return if (together) Score(notes.mapIndexed { i, midi -> SoundEvent(0.0, 1.6, midi, 0.7f, cues[i]) }) else melody(notes, cues = cues)
}
