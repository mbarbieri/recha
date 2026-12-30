package app.recha.exercise

import app.recha.music.ChordType
import app.recha.music.Harmony
import app.recha.music.Mode
import app.recha.music.NOTE_SECONDS
import app.recha.music.Score
import app.recha.music.SoundEvent
import app.recha.music.Voicing
import app.recha.music.cadence
import app.recha.music.chords
import app.recha.music.melodicScale
import app.recha.music.melody
import app.recha.music.phrase

/** La stessa musica in maggiore o in minore: gli accordi della cadenza, una melodia che finisce a casa, o entrambe le cose. */
data class ModeQuestion(val tonic: Int, override val answer: Option, val steps: List<Int>, val chord: Boolean) : OptionQuestion {
    override val exercise get() = Exercise.MODE
    private fun mode(option: Option) = if (option == Option.MAJOR) Mode.MAJOR else Mode.MINOR

    /** L'accordo di casa. */
    private fun home(mode: Mode) =
        Voicing.close(if (mode == Mode.MAJOR) Harmony.TONIC else Harmony.MINOR_TONIC).score(tonic, 1.4, null)

    /** Cambiando [option] si spostano solo il 3 e il 6. */
    fun play(option: Option): Score {
        val mode = mode(option)
        if (steps.isEmpty()) return cadence(tonic, mode)
        val melody = phrase(steps.map { tonic + melodicScale(it, mode) })
        return if (chord) melody.then(home(mode), 0.2) else melody
    }

    /** L'1, il 3 e di nuovo l'1: la distanza che dà il colore. */
    fun thirds(option: Option) = melody(listOf(0, 2, 0).map { tonic + melodicScale(it, mode(option)) }, 0.7, listOf(null, null, null))
    override val sound get() = play(answer)
    override val aidedSound get() = sound.then(thirds(answer), 0.5)
}

/** Un accordo isolato di tre o quattro note, sopra [root]. */
data class ChordTypeQuestion(val root: Int, override val answer: ChordType, val choices: List<ChordType>) : Question {
    override val exercise get() = Exercise.CHORD_TYPES
    fun notes(type: ChordType) = type.notes.map { root + it }
    fun together(type: ChordType) = Score(notes(type).map { SoundEvent(0.0, 1.8, it, 0.42f) })

    /** Le note una alla volta e poi insieme. */
    fun split(type: ChordType) = melody(notes(type), 0.45, notes(type).map { null }).then(together(type), 0.05)
    override val sound get() = together(answer)
    override val aidedSound get() = sound.then(split(answer), 0.4)
}

/**
 * Un accordo con la fondamentale, la terza o la quinta al basso. Le tre voci sopra restano ferme: [position] dice quante,
 * a partire dalla fondamentale [root], salgono di un'ottava.
 */
data class InversionQuestion(val root: Int, val minor: Boolean, val position: Int, override val answer: Option, val strongBass: Boolean) : OptionQuestion {
    override val exercise get() = Exercise.INVERSIONS
    private val triad get() = listOf(0, if (minor) 3 else 4, 7)
    val upper get() = triad.mapIndexed { i, note -> root + note + if (i < position) 12 else 0 }.sorted()
    fun bass(option: Option) = root - 12 + triad[options.indexOf(option)]

    fun play(option: Option) = Score(
        upper.map { SoundEvent(0.0, 1.6, it, if (strongBass) 0.24f else 0.36f) } + SoundEvent(0.0, 1.6, bass(option), if (strongBass) 0.7f else 0.5f),
    )

    /** L'accordo e poi il suo basso da solo. */
    fun withBass(option: Option) = play(option).then(melody(listOf(bass(option)), 1.0, listOf(null)), 0.2)
    override val sound get() = play(answer)

    /** Per confronto, lo stesso accordo con la fondamentale al basso. */
    override val aidedSound get() = sound.then(play(Option.ROOT), 0.5)
}

/** Cadenza e un giro di quattro accordi: si vedono tutti tranne quello in posizione [missing]. */
data class CompleteQuestion(val tonic: Int, val mode: Mode, val chords: List<Voicing>, val missing: Int, val choices: List<Harmony>) : Question {
    override val exercise get() = Exercise.COMPLETE
    override val answer get() = chords[missing].harmony

    /** Il giro con [harmony] al posto dell'accordo mancante; se è quello giusto resta com'era. */
    fun play(harmony: Harmony) =
        chords(chords.mapIndexed { i, chord -> if (i == missing && harmony != answer) Voicing.close(harmony) else chord }, tonic, CHORD_SECONDS)
    val bassLine get() = melody(chords.map { it.bass(tonic) }, NOTE_SECONDS)
    override val sound get() = cadence(tonic, mode).then(play(answer), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(bassLine, 0.5)

    companion object {
        private fun giri(vararg giri: String, key: List<Harmony>) = giri.map { giro -> giro.split(" ").map { label -> key.first { it.label == label } } }

        /** Giri comuni nelle canzoni. */
        val MAJOR = giri(
            "I V vi IV", "I vi IV V", "I vi ii V", "I IV ii V", "I ii IV I", "I ii V I", "I IV V I", "I V IV I",
            "vi IV I V", "I IV vi V", "I V ii IV", "ii V I vi", "IV I ii V", "I vi V IV", "I V I vi",
            key = Harmony.MAJOR_KEY,
        )
        val MINOR = giri(
            "i ♭VII ♭VI V", "i ♭VI ♭VII i", "i iv V i", "i ♭VI iv V", "i ♭VII i V", "i iv ♭VII i", "i ♭VI V i", "i ♭VII iv V",
            "i V ♭VI iv", "i V i iv", "i iv i ♭VII", "i iv ♭VI V",
            key = Harmony.MINOR_KEY,
        )
    }
}
