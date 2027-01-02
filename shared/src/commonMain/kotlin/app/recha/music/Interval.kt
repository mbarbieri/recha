package app.recha.music

import app.recha.music.Degree.FIVE
import app.recha.music.Degree.FOUR
import app.recha.music.Degree.ONE
import app.recha.music.Degree.SEVEN
import app.recha.music.Degree.SIX
import app.recha.music.Degree.THREE
import app.recha.music.Degree.TWO
import app.recha.text.Language
import app.recha.text.Words
import app.recha.text.en
import app.recha.text.midSentence
import app.recha.text.quoted
import app.recha.text.tr

/**
 * L'inizio di una melodia nota, tutta di pubblico dominio. [notes] sono semitoni e durate in battiti;
 * l'intervallo di riferimento va dalla nota [at] a quella dopo.
 */
class Song(private val name: Words, private val at: Int, private vararg val notes: Pair<Int, Double>) {
    val title get() = name.text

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
    private val words: Words,
    val from: Degree,
    val to: Degree,
    val upSong: Song? = null,
    val downSong: Song? = null,
    private val upTip: Words = "" en "",
    private val downTip: Words = upTip,
) {
    MINOR_SECOND(
        1, "Seconda minore" en "Minor second", THREE, FOUR,
        Song("Inno alla gioia" en "Ode to Joy", 1, 4 to 1.0, 4 to 1.0, 5 to 1.0, 7 to 1.0),
        Song("Per Elisa" en "Für Elise", 0, 4 to 0.6, 3 to 0.6, 4 to 0.6, 3 to 0.6, 4 to 0.6, -1 to 0.6, 2 to 0.6, 0 to 0.6, -3 to 1.5),
    ),
    MAJOR_SECOND(
        2, "Seconda maggiore" en "Major second", ONE, TWO,
        Song("Fra Martino" en "Frère Jacques", 0, 0 to 1.0, 2 to 1.0, 4 to 1.0, 0 to 1.0),
        Song("Deck the Halls" en "Deck the Halls", 0, 7 to 1.5, 5 to 0.5, 4 to 1.0, 2 to 1.0, 0 to 1.0, 2 to 1.0, 4 to 1.0, 0 to 1.0),
    ),
    MINOR_THIRD(
        3, "Terza minore" en "Minor third", THREE, FIVE,
        Song("Ninna nanna di Brahms" en "Brahms’ Lullaby", 1, 4 to 0.7, 4 to 0.7, 7 to 2.4),
        Song("Astro del ciel" en "Silent Night", 2, 7 to 1.5, 9 to 0.5, 7 to 1.0, 4 to 2.5),
    ),
    MAJOR_THIRD(
        4, "Terza maggiore" en "Major third", ONE, THREE,
        Song("When the Saints" en "When the Saints", 0, 0 to 1.0, 4 to 1.0, 5 to 1.0, 7 to 2.5),
        Song("Quinta di Beethoven" en "Beethoven’s Fifth", 2, 7 to 0.5, 7 to 0.5, 7 to 0.5, 3 to 2.5),
    ),
    FOURTH(
        5, "Quarta" en "Fourth", ONE, FOUR,
        Song("Marcia nuziale di Wagner" en "Here Comes the Bride", 0, 0 to 1.0, 5 to 1.2, 5 to 0.4, 5 to 2.0),
        Song("Nella vecchia fattoria" en "Old MacDonald", 2, 12 to 1.0, 12 to 1.0, 12 to 1.0, 7 to 1.0, 9 to 1.0, 9 to 1.0, 7 to 2.0),
    ),
    TRITONE(6, "Tritono" en "Tritone", FOUR, SEVEN, upTip = "mezzo tono più della quarta" en "a half step more than the fourth"),
    FIFTH(
        7, "Quinta" en "Fifth", ONE, FIVE,
        Song("Brilla brilla la stellina" en "Twinkle, Twinkle, Little Star", 1, 0 to 1.0, 0 to 1.0, 7 to 1.0, 7 to 1.0, 9 to 1.0, 9 to 1.0, 7 to 2.0),
        Song("Minuetto in sol" en "Minuet in G", 0, 7 to 1.2, 0 to 0.6, 2 to 0.6, 4 to 0.6, 5 to 0.6, 7 to 1.2, 0 to 1.2, 0 to 1.2),
    ),
    MINOR_SIXTH(
        8, "Sesta minore" en "Minor sixth", THREE, ONE,
        Song("The Entertainer" en "The Entertainer", 2, 2 to 0.5, 3 to 0.5, 4 to 0.5, 12 to 1.0, 4 to 0.5, 12 to 1.0, 4 to 0.5, 12 to 2.0),
        downTip = "mezzo tono più della quinta" en "a half step more than the fifth",
    ),
    MAJOR_SIXTH(
        9, "Sesta maggiore" en "Major sixth", ONE, SIX,
        Song("My Bonnie" en "My Bonnie", 0, 7 to 1.0, 16 to 1.5, 14 to 0.5, 12 to 1.0, 14 to 1.0, 12 to 1.0, 9 to 1.0, 7 to 1.0, 4 to 2.0),
        downTip = "un tono più della quinta" en "a whole step more than the fifth",
    ),
    MINOR_SEVENTH(10, "Settima minore" en "Minor seventh", TWO, ONE, upTip = "un tono meno dell’ottava" en "a whole step less than the octave"),
    MAJOR_SEVENTH(11, "Settima maggiore" en "Major seventh", ONE, SEVEN, upTip = "mezzo tono meno dell’ottava" en "a half step less than the octave"),
    OCTAVE(12, "Ottava" en "Octave", ONE, ONE, upTip = "la stessa nota, più in alto" en "the same note, higher up", downTip = "la stessa nota, più in basso" en "the same note, lower down"),
    ;

    val label get() = words.text

    /** Che suono ha, al maschile: «aperto e solido». È lo stesso in ogni tonalità. */
    val sound get() = when (this) {
        MINOR_SECOND -> tr("stretto e pungente", "tight and biting")
        MAJOR_SECOND -> tr("stretto, come un solo passo", "close, like a single step")
        MINOR_THIRD -> tr("scuro e dolce", "dark and sweet")
        MAJOR_THIRD -> tr("luminoso e dolce", "bright and sweet")
        FOURTH -> tr("sospeso, come in attesa", "suspended, as if waiting")
        TRITONE -> tr("instabile", "unstable")
        FIFTH -> tr("aperto e solido", "open and solid")
        MINOR_SIXTH -> tr("ampio e malinconico", "wide and wistful")
        MAJOR_SIXTH -> tr("ampio e caldo", "wide and warm")
        MINOR_SEVENTH -> tr("ampio e un po’ ruvido", "wide and a little rough")
        MAJOR_SEVENTH -> tr("teso, a un soffio dall’ottava", "tense, a hair short of the octave")
        OCTAVE -> tr("pieno, come una nota sola", "full, like a single note")
    }
    private val lower get() = label.midSentence()
    private val masculine get() = this == TRITONE

    /** «la quinta», «l’ottava» */
    val definite get() = tr(if (this == OCTAVE) "l’$lower" else if (masculine) "il $lower" else "la $lower", "the $lower")

    /** «una quinta», «un’ottava» */
    val indefinite get() = tr(if (this == OCTAVE) "un’$lower" else if (masculine) "un $lower" else "una $lower", if (this == OCTAVE) "an $lower" else "a $lower")

    private val ofThis get() = if (this == OCTAVE) "dell’$lower" else if (masculine) "del $lower" else "della $lower"

    /** Quanti gradini si contano, estremi compresi: è il numero che dà il nome all'intervallo. */
    val number get() = (to.step - from.step - 1).mod(7) + 2

    fun song(up: Boolean) = if (up) upSong else downSong

    /** A che cosa pensare per riconoscerlo: una canzone o l'intervallo vicino. */
    fun hint(up: Boolean) = song(up)?.let { quoted(it.title) } ?: (if (up) upTip else downTip).text

    /** «mezzo tono più ampia della terza maggiore» */
    fun compare(other: Interval): String {
        val distance = kotlin.math.abs(semitones - other.semitones)
        if (Language.current == Language.ENGLISH) {
            val size = if (distance == 1) "a half step" else if (distance == 2) "a whole step" else "${HALF_STEPS[distance - 3]} half steps"
            return "$size ${if (semitones > other.semitones) "wider" else "narrower"} than ${other.definite}"
        }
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
        private val HALF_STEPS = listOf("three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven")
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

/** La nota di casa, quella [step] gradi più in su e poi le due insieme: così si sente il suono della loro distanza. Il cue è il gradino. */
fun fromHome(home: Int, step: Int, mode: Mode = Mode.MAJOR): Score {
    if (step == 0) return melody(listOf(home), 1.2, listOf(0))
    val note = home + scale(step, mode)
    return melody(listOf(home, note), 0.6, listOf(0, step)).then(Score(listOf(SoundEvent(0.0, 1.1, home, 0.6f), SoundEvent(0.0, 1.1, note, 0.6f, step))), 0.0)
}
