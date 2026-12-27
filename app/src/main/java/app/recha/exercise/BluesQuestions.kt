package app.recha.exercise

import app.recha.music.BluesChord
import app.recha.music.BluesNote
import app.recha.music.Fretboard
import app.recha.music.Position
import app.recha.music.Score
import app.recha.music.barsOf
import app.recha.music.bent
import app.recha.music.bluesCadence
import app.recha.music.overGround
import app.recha.music.picked
import app.recha.music.shuffleBar
import app.recha.music.shuffleChord
import app.recha.music.strum
import app.recha.music.twelveBars

/** Un accordo di chitarra con o senza il ♭7. Cambia una corda sola: quella più acuta oppure, con [inner], una in mezzo. */
data class SeventhQuestion(val root: Int, override val answer: Option, val inner: Boolean, val level: Int) : OptionQuestion {
    override val exercise get() = Exercise.BLUES_SEVENTH
    val seventh get() = root + if (inner) 10 else 22

    /** Le note dalla più grave. */
    fun notes(option: Option) = listOf(0, 7, 12, 16, 19).map { root + it }.toMutableList()
        .also { if (option == Option.SEVENTH) it[if (inner) 2 else 4] = seventh }
    fun together(option: Option) = strum(notes(option), 1.6)

    /** Il ♭7 da solo, dopo l'1 della stessa altezza. */
    val reference get() = picked(listOf(if (inner) root else root + 12, seventh), 0.7)
    override val sound
        get() = when (level) {
            1 -> picked(notes(answer), 0.45, last = 0.6).then(together(answer), 0.05)
            2 -> together(answer)
            else -> shuffleChord(notes(answer))
        }
    override val aidedSound get() = sound.then(reference, 0.4)
}

/** I7–IV7–V7–I7, poi un accordo, fermo o a ritmo di shuffle. Il cue è il gradino del basso. */
data class BluesChordQuestion(val tonic: Int, override val answer: BluesChord, val choices: List<BluesChord>, val shuffle: Boolean) : Question {
    override val exercise get() = Exercise.BLUES_CHORDS
    private fun chord(chord: BluesChord, cue: Int?) = strum(chord.notes.map { tonic + it }, 1.6, cue = cue)

    /** Un accordo e poi il suo basso da solo. */
    fun withBass(chord: BluesChord) = chord.root.step.let { step ->
        chord(chord, step).then(picked(listOf(tonic + chord.root.semitones), cues = listOf(step)), 0.3)
    }
    private val plain
        get() = if (shuffle) shuffleBar(tonic + answer.root.semitones).let { it.then(it, 0.0) } else chord(answer, null)
    override val sound get() = bluesCadence(tonic).then(plain, PAUSE_AFTER_CADENCE)
    override val aidedSound get() = bluesCadence(tonic).then(withBass(answer).withCue(null), PAUSE_AFTER_CADENCE)
}

/**
 * Un pezzo del giro di 12 battute. Con [rows] si sentono quattro battute intere e si risponde con la riga, da 1 a 3;
 * altrimenti si parte dalla battuta [from] e si risponde con quella in cui la musica si ferma.
 */
data class TwelveBarQuestion(val tonic: Int, val rows: Boolean, val from: Int, override val answer: Int) : Question {
    override val exercise get() = Exercise.TWELVE_BARS
    fun row(row: Int) = barsOf(tonic, row * 4 - 3..row * 4)

    /** Il pezzo che si sente; il cue è il numero della battuta. */
    val piece get() = if (rows) row(answer) else twelveBars(tonic, from, answer)

    /** Solo l'arrivo su una battuta, con quella prima. */
    fun arrival(bar: Int) = twelveBars(tonic, (bar - 1).coerceAtLeast(1), bar)
    override val sound get() = if (rows) bluesCadence(tonic).then(piece, 0.5) else piece
}

/** Quanto aiuta la tastiera. L'1 si vede sempre. */
enum class BoardHelp { NUMBERS, DOTS, EMPTY }

/** Che cosa fa sentire dov'è casa: nel blues la cadenza, nei modi la scala sopra la nota di fondo. */
private fun introduced(board: Fretboard, melody: Score): Score {
    val mode = board.mode ?: return bluesCadence(board.tonic).then(melody, PAUSE_AFTER_CADENCE)
    return overGround(board.tonic, picked((0..7).map { board.tonic + 12 + mode.semitones(it) }, 0.32, last = 0.6).then(melody, 0.5))
}

/** Una nota da trovare sulla tastiera, nel blues o in un modo. Il grado vale in ogni ottava; [target] è dove suonava. */
data class FindNoteQuestion(val board: Fretboard, val target: Position, val choices: List<BluesNote>, val help: BoardHelp, val strings: Int) : Question {
    override val exercise get() = if (board.mode != null) Exercise.MODE_NOTE else if (board.major) Exercise.MAJOR_NOTE else Exercise.FIND_NOTE
    override val answer get() = board.note(target)

    /** I punti segnati, gli unici da toccare. Null se la tastiera è vuota. */
    val marked get() = if (help == BoardHelp.EMPTY) null else board.positions(choices, strings)
    fun walk(from: Position) = board.walkHome(from).let { way -> picked(way.map { it.midi }, cues = way.map { it.cue }) }
    override val sound get() = introduced(board, picked(listOf(target.midi), last = if (board.mode == null) 1.1 else 1.6))
}

/** Una nota di una frase: semitoni sopra la casa di mezzo e durata, in ottavi. */
data class RiffNote(val semitones: Int, val length: Int = 1)

private const val EIGHTH = 0.4

private fun riff(tonic: Int, notes: List<RiffNote>): Score {
    var score = Score(emptyList())
    notes.forEachIndexed { i, note ->
        val seconds = EIGHTH * if (i == notes.lastIndex) maxOf(note.length, 3) else note.length
        val single = picked(listOf(tonic + 12 + note.semitones), last = seconds)
        score = if (i == 0) single else score.then(single, 0.0)
    }
    return score
}

/** L'accordo di casa, poi una frase che può passare dal ♭5. */
data class BlueNoteQuestion(val tonic: Int, val notes: List<RiffNote>) : OptionQuestion {
    override val exercise get() = Exercise.BLUE_NOTE
    override val answer get() = if (notes.any(::isBlue)) Option.BLUE else Option.NOT_BLUE
    private fun isBlue(note: RiffNote) = note.semitones == BluesNote.FLAT_FIVE.ordinal

    /** La stessa frase senza il ♭5. */
    val without get() = notes.filterNot(::isBlue)

    /** La stessa frase con il ♭5: se non c'era, passa tra il 4 e il 5. */
    val with: List<RiffNote>
        get() {
            if (answer == Option.BLUE) return notes
            val at = (0 until notes.lastIndex).first { setOf(notes[it].semitones, notes[it + 1].semitones) == setOf(5, 7) }
            return notes.toMutableList().also { it.add(at + 1, RiffNote(BluesNote.FLAT_FIVE.ordinal, 2)) }
        }
    fun play(notes: List<RiffNote>) = riff(tonic, notes)
    override val sound get() = homeChord(tonic).then(play(notes), 0.1)
    override val aidedSound get() = sound.then(play(without), 0.7)
}

private fun homeChord(tonic: Int, seconds: Double = 1.2, gain: Float = 0.28f) = strum(BluesChord.ONE.notes.map { tonic + it }, seconds, gain)

/** Una frase sulla pentatonica, sopra l'accordo di casa. [steps] sono posizioni nella scala di cinque note: le due versioni hanno la stessa forma. */
data class PentatonicQuestion(val tonic: Int, val steps: List<Int>, override val answer: Option) : OptionQuestion {
    override val exercise get() = Exercise.PENTATONIC
    fun scale(option: Option) = if (option == Option.MINOR) BluesNote.MINOR_PENTATONIC else BluesNote.MAJOR_PENTATONIC
    fun notes(option: Option) = steps.map { Math.floorDiv(it, 5) * 12 + scale(option)[Math.floorMod(it, 5)].ordinal }
    fun play(option: Option) = riff(tonic, notes(option).map { RiffNote(it) })

    /** Solo l'1 e la terza. */
    fun thirds(option: Option) = (if (option == Option.MINOR) 3 else 4).let { third -> picked(listOf(0, third, 0).map { tonic + 12 + it }, 0.6) }
    override val sound: Score
        get() {
            val phrase = play(answer)
            // L'accordo resta sotto a tutta la frase, più piano: insieme alle note non deve distorcere.
            return homeChord(tonic, 1.0).then(phrase.with(homeChord(tonic, phrase.duration, 0.14f)), 0.0)
        }
    override val aidedSound get() = sound.then(thirds(answer), 0.5)
}

/**
 * Una frase sulla scala blues, minore o maggiore, sopra l'accordo di casa. Il ♭3 c'è in tutte e due: solo nella maggiore ha accanto il 3.
 * Le due versioni [minor] e [major], in semitoni sopra la casa di mezzo, hanno la stessa forma.
 */
data class BluesScaleQuestion(val tonic: Int, val minor: List<Int>, val major: List<Int>, override val answer: Option) : OptionQuestion {
    override val exercise get() = Exercise.BLUES_SCALES
    fun notes(option: Option) = if (option == Option.MINOR) minor else major
    fun play(option: Option) = riff(tonic, notes(option).map { RiffNote(it) })

    /** Solo la terza: nella maggiore il ♭3 sale al 3, nella minore scende all'1. */
    private val third get() = picked((if (answer == Option.MINOR) listOf(3, 0) else listOf(3, 4)).map { tonic + 12 + it }, 0.6)
    override val sound: Score
        get() {
            val phrase = play(answer)
            return homeChord(tonic, 1.0).then(phrase.with(homeChord(tonic, phrase.duration, 0.14f)), 0.0)
        }
    override val aidedSound get() = sound.then(third, 0.5)
}

/** Una corda tirata di mezzo tono o di un tono. [start] è in semitoni sopra la casa di mezzo; [before] e [after] sono il lick attorno. */
data class BendingQuestion(
    val tonic: Int, val start: Int, override val answer: Option, val arrivalHeard: Boolean, val before: List<Int> = emptyList(), val after: List<Int> = emptyList(),
) : OptionQuestion {
    override val exercise get() = Exercise.BENDING
    fun size(option: Option) = if (option == Option.HALF_STEP) 1 else 2
    fun bend(option: Option) = bent(tonic + 12 + start, size(option))
    private fun notes(steps: List<Int>, last: Double = EIGHTH) = picked(steps.map { tonic + 12 + it }, EIGHTH, last = last)
    override val sound: Score
        get() {
            var score = homeChord(tonic, 1.0)
            if (before.isNotEmpty()) score = score.then(notes(before), 0.1)
            score = score.then(bend(answer), if (before.isEmpty()) 0.1 else 0.0)
            if (arrivalHeard) score = score.then(notes(listOf(start + size(answer)), 1.0), 0.3)
            return if (after.isEmpty()) score else score.then(notes(after, 1.0), 0.0)
        }
    override val aidedSound get() = sound.then(notes(listOf(start, start + size(answer)), 1.0), 0.5)
}

/** Un lick da ripetere sulla tastiera. [answer] sono semitoni sopra la casa grave: conta l'altezza esatta. La prima nota è data. */
data class LickQuestion(val board: Fretboard, override val answer: List<Int>, val help: BoardHelp, val scale: List<BluesNote>) : TileQuestion {
    override val exercise get() = if (board.mode != null) Exercise.MODE_PHRASE else if (board.major) Exercise.MAJOR_LICK else Exercise.LICK
    val positions get() = answer.map(board::at)
    override val given get() = positions.take(1)

    /** I punti da toccare: le quattro corde più sottili, che si sentono bene anche da un telefono. */
    val marked get() = board.positions(scale, 4)
    override fun tile(tile: Any) = (tile as Position).let { picked(listOf(it.midi), cues = listOf(it.cue)) }
    fun play(positions: List<Position>) = picked(positions.map { it.midi }, 0.5, positions.map { it.cue })
    override val sound get() = introduced(board, play(positions).withCue(null))
}
