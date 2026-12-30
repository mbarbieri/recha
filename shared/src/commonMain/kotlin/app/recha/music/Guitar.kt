package app.recha.music

import app.recha.text.Words
import app.recha.text.en
import app.recha.text.tr

/** Un accordo alla chitarra. [frets] va dalla corda più grave alla più sottile; null è una corda che non si suona, 0 una corda a vuoto. */
data class GuitarChord(val root: Words, val type: ChordType, val frets: List<Int?>) {
    /** «Sol», «Mi m», «Re7»: «G», «Em», «D7». */
    val label
        get() = root.text + when (type) {
            ChordType.MINOR -> tr(" m", "m")
            ChordType.SEVENTH -> "7"
            else -> ""
        }

    /** «Mi minore» */
    val name get() = if (type == ChordType.MINOR) root.text + tr(" minore", " minor") else label

    /** Le corde premute da un dito solo: dalla prima all'ultima che stanno al tasto più basso. Con una corda a vuoto non si può. */
    val barre: IntRange?
        get() {
            val lowest = frets.filterNotNull().min()
            return (frets.indexOf(lowest)..frets.lastIndexOf(lowest)).takeIf { lowest > 0 && it.first < it.last }
        }

    /** Le note, dalla più grave. Il capotasto le alza tutte. */
    fun notes(capo: Int = 0) = frets.mapIndexedNotNull { i, fret -> fret?.let { Position.OPEN_STRINGS[5 - i] + it + capo } }
}

/** Una tonalità comoda alla chitarra, con i suoi accordi. [tonic] è la casa, senza capotasto. */
enum class GuitarKey(val tonic: Int, chords: Map<Harmony, GuitarChord>) {
    G(43, mapOf(
        Harmony.TONIC to Shapes.G, Harmony.SUPERTONIC to Shapes.A_MINOR, Harmony.SUBDOMINANT to Shapes.C, Harmony.DOMINANT to Shapes.D, Harmony.SUBMEDIANT to Shapes.E_MINOR,
        Harmony.SUBTONIC to Shapes.F, Harmony.DOMINANT_OF_DOMINANT to Shapes.A_SEVENTH, Harmony.DOMINANT_OF_SUPERTONIC to Shapes.E_SEVENTH,
    )),
    C(48, mapOf(
        Harmony.TONIC to Shapes.C, Harmony.SUPERTONIC to Shapes.D_MINOR, Harmony.SUBDOMINANT to Shapes.F, Harmony.DOMINANT to Shapes.G, Harmony.SUBMEDIANT to Shapes.A_MINOR,
        Harmony.SUBTONIC to Shapes.B_FLAT, Harmony.DOMINANT_OF_DOMINANT to Shapes.D_SEVENTH, Harmony.DOMINANT_OF_SUPERTONIC to Shapes.A_SEVENTH,
    )),
    D(50, mapOf(
        Harmony.TONIC to Shapes.D, Harmony.SUPERTONIC to Shapes.E_MINOR, Harmony.SUBDOMINANT to Shapes.G, Harmony.DOMINANT to Shapes.A, Harmony.SUBMEDIANT to Shapes.B_MINOR,
        Harmony.SUBTONIC to Shapes.C, Harmony.DOMINANT_OF_DOMINANT to Shapes.E_SEVENTH, Harmony.DOMINANT_OF_SUPERTONIC to Shapes.B_SEVENTH,
    )),
    A(45, mapOf(
        Harmony.TONIC to Shapes.A, Harmony.SUPERTONIC to Shapes.B_MINOR, Harmony.SUBDOMINANT to Shapes.D, Harmony.DOMINANT to Shapes.E, Harmony.SUBMEDIANT to Shapes.F_SHARP_MINOR,
        Harmony.SUBTONIC to Shapes.G, Harmony.DOMINANT_OF_DOMINANT to Shapes.B_SEVENTH, Harmony.DOMINANT_OF_SUPERTONIC to Shapes.F_SHARP_SEVENTH,
    ));

    private val shapes = chords
    val harmonies get() = shapes.keys
    fun chord(harmony: Harmony) = shapes.getValue(harmony)

    /** «sol»; con il capotasto è la tonalità che si sente davvero. */
    fun label(capo: Int = 0) = NAMES[(tonic + capo) % 12].text

    private companion object {
        val NAMES = listOf(
            "do" en "C", "re♭" en "D♭", "re" en "D", "mi♭" en "E♭", "mi" en "E", "fa" en "F", "fa♯" en "F♯", "sol" en "G", "la♭" en "A♭", "la" en "A", "si♭" en "B♭", "si" en "B",
        )
    }
}

private object Shapes {
    private fun major(root: Words, vararg frets: Int?) = GuitarChord(root, ChordType.MAJOR, frets.toList())
    private fun minor(root: Words, vararg frets: Int?) = GuitarChord(root, ChordType.MINOR, frets.toList())
    private fun seventh(root: Words, vararg frets: Int?) = GuitarChord(root, ChordType.SEVENTH, frets.toList())

    val G = major("Sol" en "G", 3, 2, 0, 0, 0, 3)
    val C = major("Do" en "C", null, 3, 2, 0, 1, 0)
    val D = major("Re" en "D", null, null, 0, 2, 3, 2)
    val A = major("La" en "A", null, 0, 2, 2, 2, 0)
    val E = major("Mi" en "E", 0, 2, 2, 1, 0, 0)
    val F = major("Fa" en "F", 1, 3, 3, 2, 1, 1)
    val B_FLAT = major("Si♭" en "B♭", null, 1, 3, 3, 3, 1)
    val A_MINOR = minor("La" en "A", null, 0, 2, 2, 1, 0)
    val E_MINOR = minor("Mi" en "E", 0, 2, 2, 0, 0, 0)
    val D_MINOR = minor("Re" en "D", null, null, 0, 2, 3, 1)
    val B_MINOR = minor("Si" en "B", null, 2, 4, 4, 3, 2)
    val F_SHARP_MINOR = minor("Fa♯" en "F♯", 2, 4, 4, 2, 2, 2)
    val A_SEVENTH = seventh("La" en "A", null, 0, 2, 0, 2, 0)
    val E_SEVENTH = seventh("Mi" en "E", 0, 2, 0, 1, 0, 0)
    val D_SEVENTH = seventh("Re" en "D", null, null, 0, 2, 1, 2)
    val B_SEVENTH = seventh("Si" en "B", null, 2, 1, 2, 0, 2)
    val F_SHARP_SEVENTH = seventh("Fa♯" en "F♯", 2, 4, 2, 3, 2, 2)
}

private const val GUITAR_BEAT = 0.5

/** Una pennata: in giù sfiora le corde dalla più grave, in su dalla più sottile e solo le ultime tre. */
internal fun stroke(notes: List<Int>, at: Double, seconds: Double, gain: Float, cue: Int?, up: Boolean = false): List<SoundEvent> =
    (if (up) notes.takeLast(3).reversed() else notes).mapIndexed { i, midi ->
        val delay = i * 0.016
        SoundEvent(at + delay, seconds - delay, midi, gain, cue, Instrument.GUITAR)
    }

/** Una battuta: una pennata sola o, se [strummed], un ritmo da canzone. */
fun GuitarChord.bar(capo: Int, strummed: Boolean, cue: Int?): Score {
    val notes = notes(capo)
    return if (strummed) strummedBar(notes, cue) else Score(stroke(notes, 0.0, 3.4 * GUITAR_BEAT, 0.42f, cue))
}

/** Una battuta con un ritmo di pennate da canzone. */
internal fun strummedBar(notes: List<Int>, cue: Int?): Score {
    fun hit(beat: Double, beats: Double, gain: Float, up: Boolean = false) = stroke(notes, beat * GUITAR_BEAT, beats * GUITAR_BEAT, gain, cue, up)
    return Score(hit(0.0, 1.0, 0.42f) + hit(1.0, 0.5, 0.32f) + hit(1.5, 1.0, 0.24f, up = true) + hit(2.5, 0.5, 0.24f, up = true) + hit(3.0, 0.5, 0.34f) + hit(3.5, 0.5, 0.24f, up = true))
}

/** I–IV–V–I con gli accordi della tonalità, per dire dove si è. */
fun GuitarKey.cadence(capo: Int = 0) = listOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.TONIC)
    .mapIndexed { i, harmony -> Score(stroke(chord(harmony).notes(capo), 0.0, if (i == 3) 1.1 else 0.6, 0.36f, null)) }
    .reduce { a, b -> a.then(b, 0.0) }

/** La fondamentale, la quinta e l'ottava: senza la terza l'accordo non è né maggiore né minore. */
fun powerChord(root: Int, seconds: Double, cue: Int?) = Score(listOf(0, 7, 12).mapIndexed { i, above ->
    SoundEvent(i * 0.012, seconds - i * 0.012, root + above, if (i == 0) 0.8f else 0.55f, cue, Instrument.ELECTRIC_GUITAR)
})

/** I giri di power chord, in semitoni dall'1. */
object PowerLoops {
    private val BASIC = listOf(listOf(0, 5, 7), listOf(0, 7, 5), listOf(0, 5, 7, 0), listOf(0, 7, 5, 0), listOf(0, 5, 0, 7), listOf(0, 7, 0, 5), listOf(0, 5, 7, 5), listOf(0, 7, 5, 7))
    private val ROCK = listOf(
        listOf(0, -2, 5, 0), listOf(0, 3, 5, 0), listOf(0, 3, -2, 0), listOf(0, 5, -2, 0), listOf(0, 5, 3, 0), listOf(0, 3, 5, 3), listOf(0, -2, 3, 0), listOf(0, 3, -2, 5), listOf(0, -2, 5, 7), listOf(0, 7, -2, 5),
    )
    private val DARK = listOf(
        listOf(0, 8, -2, 0), listOf(0, -2, 8, 7), listOf(0, 8, 3, -2), listOf(0, 3, 8, -2), listOf(0, 8, 7, 0), listOf(0, 8, 5, 7), listOf(0, 5, 8, -2), listOf(0, 3, 8, 7), listOf(0, 7, 8, 5),
    )

    fun of(level: Int) = when (level) { 1 -> BASIC; 2 -> ROCK; else -> DARK }

    /** Le fondamentali tra cui scegliere. */
    fun roots(level: Int) = of(level).flatten().distinct().sorted()

    val SONGS = mapOf(
        listOf(0, -2, 5, 0) to Loops.SONGS.getValue(Loops.of("I ♭VII IV I")),
        listOf(0, -2, 8, 7) to Loops.SONGS.getValue(Loops.of("i ♭VII ♭VI V", Mode.MINOR)),
    )
}
