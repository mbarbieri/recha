package app.recia.music

import app.recia.music.BluesNote.FLAT_FIVE
import app.recia.music.BluesNote.FLAT_SEVEN
import app.recia.music.BluesNote.FLAT_SIX
import app.recia.music.BluesNote.FLAT_THREE
import app.recia.music.BluesNote.FLAT_TWO
import app.recia.music.BluesNote.FIVE
import app.recia.music.BluesNote.FOUR
import app.recia.music.BluesNote.ONE
import app.recia.music.BluesNote.SEVEN
import app.recia.music.BluesNote.SHARP_FOUR
import app.recia.music.BluesNote.SIX
import app.recia.music.BluesNote.THREE
import app.recia.music.BluesNote.TWO
import app.recia.text.Words
import app.recia.text.en
import app.recia.text.joined
import app.recia.text.midSentence
import app.recia.text.tr

/**
 * I sette modi, dal più luminoso al più scuro: ognuno abbassa una nota sola di quello prima.
 * [signature] sono le note che, insieme, stanno solo in quel modo. La prima è la più caratteristica.
 */
enum class GuitarMode(private val words: Words, val notes: List<BluesNote>, val signature: List<BluesNote>, private val about: Words) {
    LYDIAN(
        "Lidio" en "Lydian", listOf(ONE, TWO, THREE, SHARP_FOUR, FIVE, SIX, SEVEN), listOf(SHARP_FOUR),
        "Il lidio è una scala maggiore con il ♯4, che la rende sospesa." en "Lydian is a major scale with a ♯4, which leaves it floating.",
    ),
    MAJOR(
        "Maggiore" en "Major", listOf(ONE, TWO, THREE, FOUR, FIVE, SIX, SEVEN), listOf(SEVEN, FOUR),
        "La scala maggiore ha il 7, mezzo tono sotto casa, e il 4 normale." en "The major scale has the 7, a half step below home, and the natural 4.",
    ),
    MIXOLYDIAN(
        "Misolidio" en "Mixolydian", listOf(ONE, TWO, THREE, FOUR, FIVE, SIX, FLAT_SEVEN), listOf(FLAT_SEVEN, THREE),
        "Il misolidio è una scala maggiore con il ♭7, come gli accordi del blues." en "Mixolydian is a major scale with a ♭7, like the chords of the blues.",
    ),
    DORIAN(
        "Dorico" en "Dorian", listOf(ONE, TWO, FLAT_THREE, FOUR, FIVE, SIX, FLAT_SEVEN), listOf(SIX, FLAT_THREE),
        "Il dorico è una scala minore con il 6, che la rende meno scura." en "Dorian is a minor scale with the natural 6, which makes it less dark.",
    ),
    MINOR(
        "Minore" en "Minor", listOf(ONE, TWO, FLAT_THREE, FOUR, FIVE, FLAT_SIX, FLAT_SEVEN), listOf(FLAT_SIX, TWO),
        "La scala minore ha il ♭6, mezzo tono sopra il 5, e il 2 normale." en "The minor scale has the ♭6, a half step above the 5, and the natural 2.",
    ),
    PHRYGIAN(
        "Frigio" en "Phrygian", listOf(ONE, FLAT_TWO, FLAT_THREE, FOUR, FIVE, FLAT_SIX, FLAT_SEVEN), listOf(FLAT_TWO, FIVE),
        "Il frigio è una scala minore con il ♭2, mezzo tono sopra casa: è il suono del flamenco." en "Phrygian is a minor scale with a ♭2, a half step above home: it’s the sound of flamenco.",
    ),
    LOCRIAN(
        "Locrio" en "Locrian", listOf(ONE, FLAT_TWO, FLAT_THREE, FOUR, FLAT_FIVE, FLAT_SIX, FLAT_SEVEN), listOf(FLAT_FIVE),
        "Il locrio ha il ♭5: senza il 5 non trova riposo." en "Locrian has the ♭5: without the 5 it never comes to rest.",
    );

    val label get() = words.text
    val description get() = about.text

    /** La firma dalla nota più bassa: «♭3 e 6». */
    fun signature(name: (BluesNote) -> String) = signature.sortedBy { it.semitones }.map(name).joined()

    /** «il dorico» */
    val withArticle get() = tr("il ${label.midSentence()}", label.midSentence())

    /** Semitoni sopra casa di un gradino: 0 = casa, 7 = l'ottava, -1 = la nota sotto casa. */
    fun semitones(step: Int) = Math.floorDiv(step, 7) * 12 + note(step).semitones
    fun note(step: Int) = notes[Math.floorMod(step, 7)]

    /** I gradini in cui questo modo è diverso da un altro. */
    fun differences(other: GuitarMode) = notes.indices.filter { notes[it] != other.notes[it] }

    companion object {
        /** Coppie di modi che differiscono per una nota sola. */
        val FIRST_PAIRS = listOf(DORIAN to MINOR, MAJOR to MIXOLYDIAN)
        val OTHER_PAIRS = listOf(MINOR to PHRYGIAN, LYDIAN to MAJOR, PHRYGIAN to LOCRIAN)
    }
}

private const val STRIKE = 1.8

/**
 * La nota di fondo: solo casa, in due ottave, senza accordo, così non dice in che modo si è.
 * Le due corde si ribattono a turno, e il suono non si interrompe mai.
 */
fun groundNote(tonic: Int, seconds: Double): Score {
    fun string(midi: Int, gain: Float, first: Double) = buildList {
        var at = 0.0
        var length = first
        while (at < seconds) {
            add(SoundEvent(at, minOf(length, seconds - at), midi, gain, instrument = Instrument.ELECTRIC_GUITAR))
            at += length
            length = STRIKE
        }
    }
    return Score(string(tonic, 0.32f, STRIKE) + string(tonic + 12, 0.2f, STRIKE / 2))
}

/** La nota di fondo da sola, poi insieme alla [melody]. */
fun overGround(tonic: Int, melody: Score, lead: Double = STRIKE / 2) =
    Score(melody.events.map { it.copy(start = it.start + lead) }).let { it.with(groundNote(tonic, it.duration)) }
