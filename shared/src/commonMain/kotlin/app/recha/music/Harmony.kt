package app.recha.music

import app.recha.text.Words
import app.recha.text.en
import app.recha.text.midSentence
import app.recha.text.tr

/**
 * Gli accordi di una tonalità. Quelli in cifre minuscole sono minori. [root] è il grado che dà il nome all'accordo,
 * [tops] i gradini che la nota più alta può avere e [closeTop] quello con cui le voci si muovono meno, come nella cadenza.
 * [mode] è la scala da cui vengono le note: il V è uguale in maggiore e in minore. Gli accordi di settima hanno anche un [type],
 * che ne dà le note: quelle delle dominanti secondarie escono dalla scala.
 */
enum class Harmony(val label: String, val root: Degree, val tops: List<Int>, val closeTop: Int, val mode: Mode = Mode.MAJOR, val type: ChordType? = null) {
    TONIC("I", Degree.ONE, listOf(2, 4, 7), 4),
    SUBDOMINANT("IV", Degree.FOUR, listOf(3, 5, 7), 5),
    DOMINANT("V", Degree.FIVE, listOf(4, 6, 8), 4),
    SUPERTONIC("ii", Degree.TWO, listOf(3, 5, 8), 3),
    SUBMEDIANT("vi", Degree.SIX, listOf(5, 7), 5),
    MINOR_TONIC("i", Degree.ONE, listOf(2, 4, 7), 4, Mode.MINOR),
    MINOR_SUBDOMINANT("iv", Degree.FOUR, listOf(3, 5, 7), 5, Mode.MINOR),
    MINOR_SUBMEDIANT("♭VI", Degree.SIX, listOf(5, 7), 5, Mode.MINOR),
    MINOR_SUBTONIC("♭VII", Degree.SEVEN, listOf(6, 8), 6, Mode.MINOR),
    MEDIANT("iii", Degree.THREE, listOf(4, 6), 4),

    /** Le stesse note di [MINOR_SUBTONIC], ma in una tonalità maggiore: la fondamentale è fuori dalla scala. */
    SUBTONIC("♭VII", Degree.SEVEN, listOf(6, 8), 6, Mode.MINOR),
    MINOR_MEDIANT("♭III", Degree.THREE, listOf(4, 6), 4, Mode.MINOR),

    /** Il V con le note della scala minore: di solito al suo posto c'è [DOMINANT], con il 7. */
    MINOR_DOMINANT("v", Degree.FIVE, listOf(4, 6, 8), 4, Mode.MINOR),
    SUPERTONIC_SEVENTH("ii7", Degree.TWO, listOf(5, 7), 5, type = ChordType.MINOR_SEVENTH),
    MEDIANT_SEVENTH("iii7", Degree.THREE, listOf(4, 6), 4, type = ChordType.MINOR_SEVENTH),
    SUBMEDIANT_SEVENTH("vi7", Degree.SIX, listOf(4, 7), 4, type = ChordType.MINOR_SEVENTH),

    /** Le dominanti secondarie: accordi di settima che tirano verso un accordo diverso dal I. */
    DOMINANT_OF_SUPERTONIC("V7/ii", Degree.SIX, listOf(4, 7), 4, type = ChordType.SEVENTH),
    DOMINANT_OF_SUBDOMINANT("V7/IV", Degree.ONE, listOf(4, 6), 4, type = ChordType.SEVENTH),
    DOMINANT_OF_DOMINANT("V7/V", Degree.TWO, listOf(5, 7), 5, type = ChordType.SEVENTH),
    DOMINANT_OF_SUBMEDIANT("V7/vi", Degree.THREE, listOf(4, 6), 4, type = ChordType.SEVENTH);

    /** L'accordo verso cui tira una dominante secondaria. */
    val target: Harmony?
        get() = when (this) {
            DOMINANT_OF_SUPERTONIC -> SUPERTONIC
            DOMINANT_OF_SUBDOMINANT -> SUBDOMINANT
            DOMINANT_OF_DOMINANT -> DOMINANT
            DOMINANT_OF_SUBMEDIANT -> SUBMEDIANT
            else -> null
        }

    /** La nota fuori dalla scala della tonalità su cui sta l'accordo, se c'è. */
    val chromaticRoot get() = Chromatic.FLAT_SEVEN.takeIf { this == SUBTONIC }

    /** La fondamentale in numeri: «4», «♭7». */
    val rootLabel get() = mode.names.short(root)

    /** «il 5», «il ♭6» */
    val rootName get() = mode.names.withArticle(root)

    /** «sul 5», «sul ♭6» */
    val onRoot get() = mode.names.on(root)

    /** «l’accordo IV» */
    val withArticle get() = tr("l’accordo $label", "the $label chord")

    companion object {
        /** I tre accordi del livello 6. */
        val MAIN = listOf(TONIC, SUBDOMINANT, DOMINANT)

        /** Con il ii e il vi, nell'ordine dei gradi. */
        val MAJOR_KEY = listOf(TONIC, SUPERTONIC, SUBDOMINANT, DOMINANT, SUBMEDIANT)

        /** Nell'ordine degli accordi verso cui tirano. */
        val SECONDARY = listOf(DOMINANT_OF_SUPERTONIC, DOMINANT_OF_SUBDOMINANT, DOMINANT_OF_DOMINANT, DOMINANT_OF_SUBMEDIANT)
        val MINOR_KEY = listOf(MINOR_TONIC, MINOR_SUBDOMINANT, DOMINANT, MINOR_SUBMEDIANT, MINOR_SUBTONIC)
    }
}

/** Le due voci esterne di un accordo, quelle che si seguono a orecchio. */
enum class Voice { TOP, BASS }

/**
 * Un accordo di pianoforte: il basso e tre voci vicine. [top] è il gradino della nota più alta e
 * [lowBass] porta il basso un'ottava sotto, [highBass] un'ottava sopra. Nei rivolti il basso non è la fondamentale: [inversion] 1 è la terza, 2 la quinta.
 */
data class Voicing(val harmony: Harmony, val top: Int, val lowBass: Boolean = false, val inversion: Int = 0, val highBass: Boolean = false) {
    private val bassStep get() = harmony.root.step + 2 * inversion

    /** Il grado che si sente al basso. */
    val bassDegree get() = Degree.at(bassStep)

    /** «il 5», «il ♭7» */
    val bassName get() = harmony.mode.names.withArticle(bassDegree)

    /** «sul 5», «sul ♭7» */
    val onBass get() = harmony.mode.names.on(bassDegree)

    /** Il basso parte dalla casa un'ottava sotto [tonic]. */
    fun bass(tonic: Int) = tonic - 12 + scale(bassStep, harmony.mode) - (if (lowBass) 12 else 0) + if (highBass) 12 else 0

    /** Le tre voci sopra il basso, dalla più bassa. */
    fun upper(tonic: Int): List<Int> {
        // Negli accordi di settima la fondamentale sta solo al basso: sopra ci sono la terza, la quinta e la settima.
        harmony.type?.let { type ->
            return (top - 6..top).map { it - harmony.root.step }.filter { it.mod(7) in listOf(2, 4, 6) }
                .map { tonic + harmony.root.semitones + it.floorDiv(7) * 12 + type.notes[it.mod(7) / 2] }
        }
        val steps = (top downTo top - 6).filter { (it - harmony.root.step).mod(7) in listOf(0, 2, 4) }
        return steps.take(3).reversed().map { tonic + scale(it, harmony.mode) }
    }

    fun voice(voice: Voice, tonic: Int) = if (voice == Voice.TOP) tonic + scale(top, harmony.mode) else bass(tonic)

    /** [strongBass] mette il basso in primo piano. Il [cue] è lo stesso per tutto l'accordo. */
    fun score(tonic: Int, seconds: Double, cue: Int?, strongBass: Boolean = false) = Score(
        upper(tonic).map { SoundEvent(0.0, seconds, it, if (strongBass) 0.22f else 0.35f, cue) } +
            SoundEvent(0.0, seconds, bass(tonic), if (strongBass) 0.7f else 0.46f, cue),
    )

    companion object {
        fun close(harmony: Harmony) = Voicing(harmony, harmony.closeTop)

        /** Le posizioni del livello 6. Solo il V ha anche il basso sotto casa: il IV sarebbe troppo grave per un telefono. */
        val ALL = Harmony.MAIN.flatMap { harmony -> harmony.tops.map { Voicing(harmony, it) } } +
            Harmony.DOMINANT.tops.map { Voicing(Harmony.DOMINANT, it, lowBass = true) }

        /** Il I e il V con la terza al basso: il 3 e il 7 non sono la fondamentale di nessun altro accordo del giro. */
        val INVERTED = listOf(Voicing(Harmony.TONIC, 4, inversion = 1), Voicing(Harmony.TONIC, 7, inversion = 1), Voicing(Harmony.DOMINANT, 6, inversion = 1), Voicing(Harmony.DOMINANT, 8, inversion = 1))
    }
}

/** Accordi in fila, ognuno lungo [seconds]. Il cue è la posizione dell'accordo. */
fun chords(voicings: List<Voicing>, tonic: Int, seconds: Double, strongBass: Boolean = false) =
    voicings.mapIndexed { i, chord -> chord.score(tonic, seconds, i, strongBass) }.reduce { a, b -> a.then(b, 0.0) }

/** I tipi di accordo del livello 7, con i semitoni sopra la nota di base. */
enum class ChordType(private val words: Words, val notes: List<Int>, private val about: Words) {
    MAJOR("Maggiore" en "Major", listOf(0, 4, 7), "ha tre note ed è stabile e luminoso" en "has three notes and is stable and bright"),
    MINOR("Minore" en "Minor", listOf(0, 3, 7), "ha tre note ed è stabile, ma più scuro" en "has three notes and is stable, but darker"),
    SEVENTH("Settima" en "Seventh", listOf(0, 4, 7, 10), "è maggiore, con una nota in più che lo rende teso" en "is a major chord with an extra note that makes it tense"),
    MINOR_SEVENTH("Minore settima" en "Minor seventh", listOf(0, 3, 7, 10), "è minore, con una nota in più: resta scuro, ma morbido" en "is a minor chord with an extra note: still dark, but softer"),
    MAJOR_SEVENTH("Settima maggiore" en "Major seventh", listOf(0, 4, 7, 11), "è maggiore, con una nota a mezzo tono dalla fondamentale: luminoso e sospeso" en "is a major chord with a note a half step below the root: bright and floating");

    val label get() = words.text
    val description get() = about.text

    /** «l’accordo di settima maggiore» */
    val withArticle
        get() = label.midSentence().let { name ->
            tr("l’accordo " + if (this == SEVENTH || this == MAJOR_SEVENTH) "di $name" else name, "the $name chord")
        }
}
