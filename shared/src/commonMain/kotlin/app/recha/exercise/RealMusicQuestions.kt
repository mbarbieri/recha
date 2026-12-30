package app.recha.exercise

import app.recha.music.Chromatic
import app.recha.music.Degree
import app.recha.music.Fragment
import app.recha.music.Mode
import app.recha.music.PhraseNote
import app.recha.music.Score
import app.recha.music.Voicing
import app.recha.music.cadence
import app.recha.music.chords
import app.recha.music.melodicScale
import app.recha.music.melody
import app.recha.music.phrase
import app.recha.music.phraseScore
import app.recha.music.scale
import app.recha.music.walk

/**
 * Cadenza, poi una nota o una melodia. [inside] resta nella scala; [outside] è uguale, ma la nota in posizione [index]
 * è fuori. Le note sono in semitoni sopra [tonic].
 */
data class OutsideQuestion(
    val tonic: Int,
    val inside: List<Int>,
    val outside: List<Int>,
    val index: Int,
    override val answer: Option,
) : OptionQuestion {
    override val exercise get() = Exercise.OUTSIDE
    val stranger get() = Chromatic.of(outside[index])!!
    fun line(option: Option) = if (option == Option.INSIDE) inside else outside
    val notes get() = line(answer).map { tonic + it }
    fun play(option: Option) = melody(line(option).map { tonic + it }, if (inside.size == 1) 1.0 else 0.55)
    override val sound get() = cadence(tonic).then(play(answer), PAUSE_AFTER_CADENCE)

    /** Dopo si sente la scala intera, per cercarci la nota. */
    override val aidedSound get() = sound.then(walk(tonic, 0, 7).withCue(null), 0.6)
}

/** Cadenza, poi una nota fuori scala, da sola o dentro una melodia. [line] è in semitoni sopra [tonic]. */
data class ChromaticQuestion(val tonic: Int, val line: List<Int>, val index: Int, val choices: List<Chromatic>) : Question {
    override val exercise get() = Exercise.CHROMATIC
    override val answer get() = Chromatic.of(line[index])!!
    val note get() = tonic + line[index]

    /** Il gradino sotto, la nota e il gradino sopra. Si accendono solo i due gradini. */
    fun between(chromatic: Chromatic) = melody(
        listOf(chromatic.lower.semitones, chromatic.semitones, chromatic.upper.semitones).map { tonic + it }, 0.8,
        listOf(chromatic.lower.step, null, chromatic.upper.step),
    )
    override val sound
        get() = cadence(tonic).then(melody(line.map { tonic + it }, if (line.size == 1) 1.0 else 0.6, line.map { null }), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(between(answer), 0.5)
}

/**
 * Musica che comincia nella tonalità di [tonic] e finisce [shift] semitoni più in là, nel modo [mode]; con 0 non si è mossa.
 * Sono accordi, [start] ed [end], oppure le due [melodies], in gradini della tonalità di ciascuna.
 */
data class KeyPath(
    val tonic: Int,
    val shift: Int,
    val mode: Mode,
    val start: List<Voicing> = emptyList(),
    val end: List<Voicing> = emptyList(),
    val melodies: List<List<Int>> = emptyList(),
) {
    val sound: Score
        get() {
            if (melodies.isEmpty()) return (chords(start, tonic, BEAT).then(chords(end, tonic + shift, BEAT), 0.0)).withCue(null)
            val (first, second) = melodies
            return phrase(first.map { tonic + scale(it) }).then(phrase(second.map { tonic + shift + melodicScale(it, mode) }), 0.1)
        }
    val oldHome get() = melody(listOf(tonic), 1.2, listOf(null))
    val newHome get() = melody(listOf(tonic + shift), 1.2, listOf(null))

    companion object {
        private const val BEAT = 0.8
    }
}

/** La musica finisce nella tonalità in cui era cominciata? */
data class KeyChangeQuestion(val path: KeyPath) : OptionQuestion {
    override val exercise get() = Exercise.KEY_CHANGE
    override val answer get() = if (path.shift == 0) Option.SAME_KEY else Option.NEW_KEY
    override val sound get() = path.sound
    override val aidedSound get() = sound.then(path.oldHome, 0.6).then(path.newHome, 0.1)
}

/** La casa nuova è un grado della vecchia scala: quale? */
data class NewKeyQuestion(val path: KeyPath, override val answer: Degree, val choices: List<Degree>) : Question {
    override val exercise get() = Exercise.NEW_KEY

    /** Dalla casa vecchia si sale fino al grado scelto. */
    fun climb(degree: Degree) = walk(path.tonic, 0, degree.step)
    override val sound get() = path.sound
    override val aidedSound get() = sound.then(climb(answer), 0.7)
}

/** Due frasi uguali tranne la battuta in posizione [answer], in cui cambia una nota. */
data class ChangedBarQuestion(
    val tonic: Int,
    val first: List<List<PhraseNote>>,
    override val answer: Int,
    val changed: List<PhraseNote>,
) : Question {
    override val exercise get() = Exercise.CHANGED_BAR
    fun bars(version: Int) = if (version == 0) first else first.mapIndexed { i, bar -> if (i == answer) changed else bar }

    /** Le note della battuta che cambia, nella prima e nella seconda versione. */
    val notes get() = (first[answer] + changed).map { tonic + scale(it.step) }

    /** La frase intera: il cue è la battuta, che nella seconda versione continua a contare. */
    fun play(version: Int): Score {
        val bars = bars(version)
        val cues = bars.flatMapIndexed { i, bar -> bar.map { i + version * bars.size } }
        return Score(phraseScore(bars.flatten(), tonic, BEAT).events.mapIndexed { i, event -> event.copy(cue = cues[i]) })
    }

    /** Solo la battuta che cambia: il cue è la nota. */
    fun bar(version: Int): Score {
        val notes = if (version == 0) first[answer] else changed
        return Score(phraseScore(notes, tonic, BEAT).events.map { event -> event.copy(cue = event.cue!! + version * notes.size) })
    }
    override val sound get() = play(0).then(play(1), 0.9)

    companion object {
        private const val BEAT = 0.42
    }
}

/** Cadenza, poi un pezzo di una melodia celebre, in maggiore o in minore, da scrivere con i numeri. L'ottava non conta. */
data class TranscribeQuestion(val tonic: Int, val fragment: Fragment, val accompanied: Boolean) : TileQuestion {
    override val exercise get() = Exercise.TRANSCRIBE
    override val answer get() = fragment.notes.map { Degree.at(it.step) }
    val mode get() = fragment.tune.mode
    override fun tile(tile: Any) = melody(listOf(tonic + scale((tile as Degree).step, mode)), cues = listOf(null))
    val tune get() = fragment.score(tonic, BEAT, accompanied)

    /** Metà frammento per volta, come aiuto. */
    fun half(second: Boolean): Score {
        val middle = (fragment.size + 1) / 2
        val part = if (second) fragment.copy(from = fragment.from + middle, size = fragment.size - middle) else fragment.copy(size = middle)
        return part.score(tonic, BEAT, accompanied = false).withCue(null)
    }

    /** I gradi [given] con lo stesso ritmo, ognuno nell'ottava più vicina alla nota vera. */
    fun play(given: List<Degree>): Score {
        val steps = given.zip(fragment.notes) { degree, note ->
            val octave = (note.step - degree.step + 3).floorDiv(7)
            note.copy(step = degree.step + 7 * octave)
        }
        return phraseScore(steps, tonic, BEAT, mode)
    }
    override val sound get() = cadence(tonic, mode).then(tune, PAUSE_AFTER_CADENCE)

    companion object {
        private const val BEAT = 0.5
    }
}
