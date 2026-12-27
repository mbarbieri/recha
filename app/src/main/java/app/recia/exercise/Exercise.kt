package app.recia.exercise

import app.recia.music.BEATS_PER_BAR
import app.recia.music.Bar
import app.recia.music.Degree
import app.recia.music.Figure
import app.recia.music.Harmony
import app.recia.music.Instrument
import app.recia.music.Interval
import app.recia.music.Mode
import app.recia.music.Rhythm
import app.recia.music.Score
import app.recia.music.SoundEvent
import app.recia.music.Tune
import app.recia.music.Voice
import app.recia.music.Voicing
import app.recia.music.cadence
import app.recia.music.chords
import app.recia.music.drone
import app.recia.music.melody
import app.recia.music.pair
import app.recia.music.phrase
import app.recia.music.scale
import app.recia.music.walk
import kotlin.math.abs

/**
 * Gli esercizi nell'ordine del percorso, con i nomi dei loro gradini di difficoltà.
 * I progressi sono salvati con il nome della costante: non va cambiato.
 *
 * @param stage livello del percorso: 1 = Suoni, 2 = Casa, 3 = Primi gradi, 4 = Scala maggiore, 5 = Intervalli, 6 = Accordi, 7 = Minore e colori,
 * 8 = Musica reale.
 * @param required ultimo gradino richiesto; quelli dopo sono facoltativi.
 * Il percorso [Track.GUITAR] è facoltativo e ha quattro tappe: 9 = Il giro, 10 = Le note, 11 = Dorico e misolidio, 12 = Frigio, lidio e locrio.
 * @param optional non entra nelle lezioni e non serve a completare il livello.
 */
enum class Exercise(
    val stage: Int,
    val title: String,
    val levels: List<String>,
    val required: Int = levels.size,
    val optional: Boolean = false,
    val track: Track = Track.MAIN,
) {
    SAME(1, "Uguale o diverso?", listOf("Salto ampio", "Salto medio", "Un tono", "Mezzo tono")),
    DIRECTION(1, "Sale o scende?", listOf("Un’ottava", "Salto ampio", "Salto medio", "Un tono", "Mezzo tono (facoltativo)"), required = 4),
    SHAPE(1, "Che forma ha?", listOf("Salti ampi", "Salti medi", "Passi piccoli")),
    MEMORY(1, "C’era questa nota?", listOf("Due note", "Tre note", "Quattro note")),
    MELODY(1, "Stessa melodia?", listOf("Cambia la forma", "Una nota su quattro", "Una nota su cinque")),
    ON_BEAT(1, "A tempo o no?", listOf("Molto sfasato", "Meno sfasato", "Poco sfasato")),
    TAP(1, "Batti il tempo", listOf("Con il clic", "Il clic sparisce", "Solo musica")),
    RESOLVED(2, "È tornata a casa?", listOf("Sospesa sul 7", "Sospesa sul 4", "Sospesa sul 2")),
    FIND_HOME(2, "Trova casa", listOf("Finisce a casa", "Passa da casa")),
    HOME_OR_NOT(2, "Casa o no?", listOf("Contro 7 e 4", "Contro il 2", "Contro 3 e 5", "In due ottave")),
    NUMBER(2, "Che numero è?", listOf("1 o 5", "1, 3 o 5", "In due ottave")),
    REBUILD(2, "Ricostruisci", listOf("Due note", "Tre note", "Quattro note")),
    SING(2, "Canta casa", listOf("Con la nota data", "Senza la nota"), optional = true),
    STEP(3, "Passo o salto?", listOf("Salto ampio", "Salto medio", "Salto piccolo")),
    DEGREES(3, "Da 1 a 5", listOf("1, 2 o 3", "3, 4 o 5", "Da 1 a 5", "In due ottave")),
    RHYTHM(3, "Quale ritmo?", listOf("Ritmi molto diversi", "Cambia un battito", "Cambia solo l’ordine")),
    DEGREE_MELODY(3, "Scrivi la melodia", listOf("Tre note vicine", "Tre note con un salto", "Quattro note")),
    COMPOSE(3, "Componi il ritmo", listOf("Con il clic", "Senza clic", "Dentro una melodia")),
    TAP_RHYTHM(3, "Batti il ritmo", listOf("Una coppia di crome", "Due o tre coppie", "Dentro una melodia")),
    PULL(4, "Dove vuole andare?", listOf("7 o 4", "7 o 2", "7 o 6")),
    SCALE_DEGREES(4, "Da 1 a 7", listOf("4, 5 o 6", "5, 6 o 7", "Da 1 a 7", "In due ottave")),
    CHANGED(4, "Quale nota cambia?", listOf("Tre note", "Quattro note", "Cinque note")),
    MISSING(4, "Quale nota manca?", listOf("La scala sale", "La scala scende", "Solo un pezzo di scala")),
    SCALE_MELODY(4, "Ricostruisci la melodia", listOf("Tre note", "Quattro note", "Cinque note")),
    WIDER(5, "Qual è più ampio?", listOf("Differenza grande", "Differenza media", "Un tono di differenza")),
    INTERVALS_UP(5, "Intervalli in salita", INTERVAL_LEVELS + "Tutti e dodici (facoltativo)", required = 4),
    INTERVALS_DOWN(5, "Intervalli in discesa", INTERVAL_LEVELS + "Tutti e dodici (facoltativo)", required = 4),
    INTERVALS_IN_KEY(5, "Intervalli nella scala", listOf("Partendo da casa", "Da ogni gradino", "In salita e in discesa")),
    FIND_INTERVAL(5, "Trova l’intervallo", listOf("Ampiezze lontane", "Ampiezze vicine", "Mezzo tono di differenza")),
    INTERVALS_TOGETHER(
        5, "Due note insieme", INTERVAL_LEVELS.dropLast(1) + listOf("Intervalli ampi (facoltativo)", "Tutti e dodici (facoltativo)"), required = 3,
    ),
    CHORD_QUALITY(6, "Maggiore o minore?", listOf("Una nota alla volta", "Tutte insieme", "Con il basso")),
    TOP_VOICE(6, "Segui la voce alta", listOf("Salti ampi", "Passi piccoli", "Il basso va al contrario")),
    BASS_VOICE(6, "Segui il basso", listOf("Basso in primo piano", "Volume normale", "La voce alta va al contrario")),
    CHORDS(6, "Quale accordo è?", listOf("I o V", "I, IV o V", "Posizioni diverse")),
    BASS_LINE(6, "Scrivi il basso", listOf("Basso in primo piano", "Volume normale", "Quattro accordi")),
    PROGRESSION(6, "Ricostruisci il giro", listOf("Tre accordi", "Quattro accordi", "Posizioni diverse")),
    MODE(7, "Che colore ha?", listOf("Gli accordi", "Melodia e accordo", "Solo la melodia")),
    MINOR_DEGREES(7, "I gradi in minore", listOf("1, 3 o 5", "5, 6 o 7", "Da 1 a 7")),
    CHORD_TYPES(7, "Che tipo di accordo è?", listOf("Maggiore, minore, settima", "Tre settime", "Tutti e cinque")),
    INVERSIONS(7, "Chi sta al basso?", listOf("Basso in primo piano", "Volume normale", "Anche accordi minori")),
    COLOR_CHORDS(7, "Cinque accordi", listOf("I, V o vi", "ii, IV o V", "Tutti e cinque")),
    COMPLETE(7, "Completa il giro", listOf("In maggiore", "In minore", "Con i rivolti")),
    OUTSIDE(8, "Dentro o fuori?", listOf("Una nota", "Melodia di quattro note", "Melodia di sei note")),
    CHROMATIC(8, "Tra un grado e l’altro", listOf("♭3, ♯4 o ♭7", "Tutti e cinque", "Dentro una melodia")),
    KEY_CHANGE(8, "Cambia casa?", listOf("Casa lontana", "Casa vicina", "Solo la melodia")),
    NEW_KEY(8, "Dove va casa?", listOf("Sul 4 o sul 5", "Sul 4, sul 5 o sul 6", "Dal 2 al 6")),
    CHANGED_BAR(8, "Quale battuta cambia?", listOf("Due battute", "Tre battute", "Quattro battute")),
    TRANSCRIBE(8, "Trascrivi il frammento", listOf("Cinque o sei note", "Sette o otto note", "Con l’accompagnamento")),
    BLUES_SEVENTH(9, "Maggiore o settima?", listOf("Una nota alla volta", "Tutte insieme", "Dentro un ritmo shuffle"), track = Track.GUITAR),
    BLUES_CHORDS(9, "Quale accordo del blues?", listOf("I7 o IV7", "I7, IV7 o V7", "Dentro un ritmo shuffle"), track = Track.GUITAR),
    TWELVE_BARS(9, "A che punto sei?", listOf("Quale riga", "Partenza segnata", "Dall’inizio"), track = Track.GUITAR),
    FIND_NOTE(10, "Trova la nota", listOf("1, ♭3 o 4", "4, 5 o ♭7", "Tutte e cinque, senza numeri", "Tastiera vuota"), track = Track.GUITAR),
    BLUE_NOTE(10, "C’è la blue note?", listOf("Tenuta a lungo", "Di passaggio", "Frase di sei note"), track = Track.GUITAR),
    PENTATONIC(10, "Quale pentatonica?", listOf("La scala in fila", "Frase di sei note", "Frase di quattro note"), track = Track.GUITAR),
    BENDING(10, "Quanto sale il bending?", listOf("Si sente l’arrivo", "Solo il bending", "Dentro un lick"), track = Track.GUITAR),
    LICK(10, "Ripeti il lick", listOf("Tre note", "Quattro note", "Cinque note con il ♭5"), track = Track.GUITAR),
    MODE_COLOR(11, "La nota che cambia", listOf("6 o ♭6", "7 o ♭7", "Dentro una frase"), track = Track.GUITAR),
    MODES(11, "Che modo è?", listOf("Dorico o misolidio", "Anche maggiore e minore", "Una frase"), track = Track.GUITAR),
    MODE_NOTE(11, "Trova la nota del modo", listOf("Nel dorico", "Nel misolidio", "Tutti e due, senza numeri", "Tastiera vuota"), track = Track.GUITAR),
    MORE_COLORS(12, "Altre note che cambiano", listOf("2 o ♭2", "4 o ♯4", "5 o ♭5", "Dentro una frase"), track = Track.GUITAR),
    ALL_MODES(12, "Tutti i modi", listOf("Frigio o lidio", "Quattro modi", "Anche il locrio", "Tutti e sette (facoltativo)"), required = 3, track = Track.GUITAR),
    MODE_PHRASE(12, "Ripeti la frase", listOf("Tre note, dorico o misolidio", "Quattro note, frigio o lidio", "Cinque note, tutti i modi"), track = Track.GUITAR),
    ;

    /** Un altro modo di allenare la stessa abilità, per chi resta fermo. */
    val sibling: Exercise
        get() = when (this) {
            SAME -> DIRECTION
            DIRECTION -> SHAPE
            SHAPE -> DIRECTION
            MEMORY -> MELODY
            MELODY -> MEMORY
            ON_BEAT -> TAP
            TAP -> ON_BEAT
            RESOLVED -> FIND_HOME
            FIND_HOME -> RESOLVED
            HOME_OR_NOT -> RESOLVED
            NUMBER -> REBUILD
            REBUILD -> NUMBER
            SING -> FIND_HOME
            STEP -> DEGREES
            DEGREES -> DEGREE_MELODY
            RHYTHM -> COMPOSE
            DEGREE_MELODY -> DEGREES
            COMPOSE -> RHYTHM
            TAP_RHYTHM -> COMPOSE
            PULL -> SCALE_DEGREES
            SCALE_DEGREES -> MISSING
            CHANGED -> SCALE_MELODY
            MISSING -> SCALE_DEGREES
            SCALE_MELODY -> CHANGED
            WIDER -> INTERVALS_UP
            INTERVALS_UP -> FIND_INTERVAL
            INTERVALS_DOWN -> FIND_INTERVAL
            INTERVALS_IN_KEY -> INTERVALS_UP
            FIND_INTERVAL -> INTERVALS_UP
            INTERVALS_TOGETHER -> FIND_INTERVAL
            CHORD_QUALITY -> INTERVALS_TOGETHER
            TOP_VOICE -> BASS_VOICE
            BASS_VOICE -> TOP_VOICE
            CHORDS -> BASS_LINE
            BASS_LINE -> CHORDS
            PROGRESSION -> BASS_LINE
            MODE -> MINOR_DEGREES
            MINOR_DEGREES -> MODE
            CHORD_TYPES -> MODE
            INVERSIONS -> COLOR_CHORDS
            COLOR_CHORDS -> COMPLETE
            COMPLETE -> COLOR_CHORDS
            OUTSIDE -> CHROMATIC
            CHROMATIC -> OUTSIDE
            KEY_CHANGE -> NEW_KEY
            NEW_KEY -> KEY_CHANGE
            CHANGED_BAR -> TRANSCRIBE
            TRANSCRIBE -> CHANGED_BAR
            BLUES_SEVENTH -> BLUES_CHORDS
            BLUES_CHORDS -> TWELVE_BARS
            TWELVE_BARS -> BLUES_CHORDS
            FIND_NOTE -> LICK
            BLUE_NOTE -> PENTATONIC
            PENTATONIC -> BLUE_NOTE
            BENDING -> FIND_NOTE
            LICK -> FIND_NOTE
            MODE_COLOR -> MODES
            MODES -> MODE_COLOR
            MODE_NOTE -> MODE_COLOR
            MORE_COLORS -> ALL_MODES
            ALL_MODES -> MORE_COLORS
            MODE_PHRASE -> MODE_NOTE
        }

    /** Si risponde toccando a tempo: chi non può farlo usa il [sibling]. */
    val tapping get() = this == TAP || this == TAP_RHYTHM

    /** Dopo il percorso può farsi più lungo o più fine dell'ultimo gradino richiesto. */
    val goesBeyond
        get() = levels.size > required ||
            this in setOf(MEMORY, MELODY, REBUILD, DEGREE_MELODY, CHANGED, SCALE_MELODY, BASS_LINE, PROGRESSION, OUTSIDE)

    /** A ogni gradino arrivano intervalli o modi nuovi: prima di rispondere si riascoltano tutti. */
    val listensAtEveryLevel get() = stage == 5 && this != WIDER || stage > 10

    companion object {
        /** Gli esercizi degli otto livelli che entrano in lezioni, ripassi e sfide. */
        val path = entries.filter { !it.optional && it.track == Track.MAIN }

        /** Gli esercizi del percorso chitarra, che ci entrano solo se lo si accende. */
        val guitar = entries.filter { it.track == Track.GUITAR }
        val stages = listOf("Suoni", "Casa", "Primi gradi", "Scala maggiore", "Intervalli", "Accordi", "Minore e colori", "Musica reale")
    }
}

/** Il percorso di tutti e quello facoltativo per chi suona la chitarra. */
enum class Track { MAIN, GUITAR }

/** I gradini degli esercizi in cui si nominano gli intervalli, nell'ordine di [Interval.GROUPS]. */
private val INTERVAL_LEVELS = listOf("Tre intervalli", "Cinque intervalli", "Intervalli stretti", "Intervalli ampi")

enum class Shape(val label: String, val first: Int, val second: Int) {
    UP("Sale", 1, 1),
    DOWN("Scende", -1, -1),
    UP_DOWN("Sale e scende", 1, -1),
    DOWN_UP("Scende e sale", -1, 1),
}

/** Le risposte degli esercizi con due o tre scelte fisse. */
enum class Option(val label: String) {
    SAME("Uguale"), DIFFERENT("Diverso"),
    UP("Sale"), DOWN("Scende"),
    YES("Sì"), NO("No"),
    SAME_MELODY("Uguali"), DIFFERENT_MELODY("Diverse"),
    ON_TIME("A tempo"), OFF_TIME("Fuori tempo"),
    RESOLVED("A casa"), SUSPENDED("Sospesa"),
    HOME("Casa"), NOT_HOME("Non casa"),
    STEP("Passo"), LEAP("Salto"),
    FIRST("Il primo"), SECOND("Il secondo"),
    MAJOR("Maggiore"), MINOR("Minore"),
    STILL("Resta"),
    ROOT("Base"), THIRD("Terza"), FIFTH("Quinta"),
    INSIDE("Nella scala"), OUTSIDE("Fuori"),
    SAME_KEY("Stessa casa"), NEW_KEY("Casa nuova"),
    SEVENTH("Settima"),
    BLUE("C’è"), NOT_BLUE("Non c’è"),
    HALF_STEP("Mezzo tono"), WHOLE_STEP("Un tono"),
    ;

    companion object {
        /** Le scelte di un esercizio, o null se si risponde in un altro modo. */
        fun of(exercise: Exercise): List<Option>? = when (exercise) {
            Exercise.SAME -> listOf(SAME, DIFFERENT)
            Exercise.DIRECTION -> listOf(UP, DOWN)
            Exercise.MEMORY -> listOf(YES, NO)
            Exercise.MELODY -> listOf(SAME_MELODY, DIFFERENT_MELODY)
            Exercise.ON_BEAT -> listOf(ON_TIME, OFF_TIME)
            Exercise.RESOLVED -> listOf(RESOLVED, SUSPENDED)
            Exercise.HOME_OR_NOT -> listOf(HOME, NOT_HOME)
            Exercise.STEP -> listOf(STEP, LEAP)
            Exercise.PULL -> listOf(UP, DOWN)
            Exercise.WIDER -> listOf(FIRST, SECOND)
            Exercise.CHORD_QUALITY -> listOf(MAJOR, MINOR)
            Exercise.TOP_VOICE, Exercise.BASS_VOICE -> listOf(UP, STILL, DOWN)
            Exercise.MODE -> listOf(MAJOR, MINOR)
            Exercise.INVERSIONS -> listOf(ROOT, THIRD, FIFTH)
            Exercise.OUTSIDE -> listOf(INSIDE, OUTSIDE)
            Exercise.KEY_CHANGE -> listOf(SAME_KEY, NEW_KEY)
            Exercise.BLUES_SEVENTH -> listOf(MAJOR, SEVENTH)
            Exercise.BLUE_NOTE -> listOf(BLUE, NOT_BLUE)
            Exercise.PENTATONIC -> listOf(MINOR, MAJOR)
            Exercise.BENDING -> listOf(HALF_STEP, WHOLE_STEP)
            else -> null
        }
    }
}

/** Una domanda già generata. [answer] è la risposta giusta, del tipo previsto dall'esercizio. */
sealed interface Question {
    val exercise: Exercise
    val answer: Any
    val sound: Score

    /** Ciò che si sente quando l'aiuto è visibile. */
    val aidedSound: Score get() = sound
}

/** Domanda con due o tre scelte fisse. */
sealed interface OptionQuestion : Question {
    override val answer: Option
    val options get() = Option.of(exercise)!!
}

/** Si risponde mettendo in fila delle tessere. */
sealed interface TileQuestion : Question {
    override val answer: List<Any>

    /** Le prime tessere già al loro posto: non si possono togliere. */
    val given: List<Any> get() = emptyList()

    /** Come suona una tessera da sola. */
    fun tile(tile: Any): Score
}

data class SameQuestion(val first: Int, val second: Int, val distance: Int) : OptionQuestion {
    override val exercise get() = Exercise.SAME
    override val answer get() = if (first == second) Option.SAME else Option.DIFFERENT
    override val sound get() = melody(listOf(first, second))
}

data class DirectionQuestion(val first: Int, val second: Int) : OptionQuestion {
    override val exercise get() = Exercise.DIRECTION
    override val answer get() = if (second > first) Option.UP else Option.DOWN
    override val sound get() = melody(listOf(first, second))
}

data class ShapeQuestion(val start: Int, val firstJump: Int, val secondJump: Int, override val answer: Shape) : Question {
    override val exercise get() = Exercise.SHAPE
    val notes = notesFor(answer)
    override val sound get() = melody(notes)

    /** La stessa melodia con un'altra forma: serve a confrontare la risposta data con quella giusta. */
    fun notesFor(shape: Shape): List<Int> {
        val second = start + shape.first * firstJump
        return listOf(start, second, second + shape.second * secondJump)
    }
}

data class MemoryQuestion(val notes: List<Int>, val probe: Int) : OptionQuestion {
    override val exercise get() = Exercise.MEMORY
    override val answer get() = if (probe in notes) Option.YES else Option.NO
    override val sound get() = melody(notes).then(melody(listOf(probe), cues = listOf(notes.size)), 0.8)
}

data class MelodyQuestion(val first: List<Int>, val second: List<Int>) : OptionQuestion {
    override val exercise get() = Exercise.MELODY
    override val answer get() = if (first == second) Option.SAME_MELODY else Option.DIFFERENT_MELODY

    /** Il cue della seconda melodia continua dopo quello della prima. */
    fun play(version: Int, from: Int = 0, until: Int = first.size) =
        (if (version == 0) first else second).let { notes ->
            melody(notes.subList(from, until), 0.55, (from until until).map { it + version * notes.size })
        }
    override val sound get() = play(0).then(play(1), 0.9)
}

/** [offset] è lo spostamento del clic, in frazioni di battito: 0 = a tempo. */
data class BeatQuestion(val tune: Tune, val offset: Double, val levelOffset: Double) : OptionQuestion {
    override val exercise get() = Exercise.ON_BEAT
    override val answer get() = if (offset == 0.0) Option.ON_TIME else Option.OFF_TIME
    fun play(bars: Int, from: Int, offset: Double) =
        tune.score(bars).with(tune.clicks(from, bars * BEATS_PER_BAR, offset))

    /** La prima battuta è senza clic, per far sentire la pulsazione della musica. */
    override val sound get() = play(3, BEATS_PER_BAR, offset)
}

data class TapQuestion(val tune: Tune, val clicksUntil: Int) : Question {
    override val exercise get() = Exercise.TAP
    override val answer get() = TAPS
    override val sound get() = tune.score(BARS).let { if (clicksUntil > 0) it.with(tune.clicks(0, clicksUntil)) else it }

    companion object {
        const val TAPS = 16
        const val BARS = 8
    }
}

const val PAUSE_AFTER_CADENCE = 0.4

/** [steps] sono gradini della scala sopra [tonic]. */
data class ResolvedQuestion(val tonic: Int, val steps: List<Int>, val suspendedOn: Int) : OptionQuestion {
    override val exercise get() = Exercise.RESOLVED
    override val answer get() = if (steps.last() == 0) Option.RESOLVED else Option.SUSPENDED
    fun play(steps: List<Int>) = phrase(steps.map { tonic + scale(it) })
    override val sound get() = play(steps)
    override val aidedSound get() = sound.then(melody(listOf(tonic), 1.0, listOf(0)), 0.5)
}

/** [choices] sono tre gradini della scala, uno solo è casa. [answer] è la sua posizione. */
data class FindHomeQuestion(val tonic: Int, val steps: List<Int>, val choices: List<Int>) : Question {
    override val exercise get() = Exercise.FIND_HOME
    override val answer get() = choices.indexOf(0)
    fun choice(i: Int) = melody(listOf(tonic + scale(choices[i])), 0.9, listOf(i))
    override val sound: Score
        get() = choices.indices.fold(phrase(steps.map { tonic + scale(it) })) { score, i ->
            score.then(choice(i), if (i == 0) 0.7 else 0.2)
        }
    override val aidedSound get() = sound.let { it.with(drone(tonic - 12, it.duration)) }
}

/** [step] è il gradino della nota; dal 7 in su è nell'ottava alta. */
data class HomeOrNotQuestion(val tonic: Int, val step: Int) : OptionQuestion {
    override val exercise get() = Exercise.HOME_OR_NOT
    override val answer get() = if (step % 7 == 0) Option.HOME else Option.NOT_HOME

    /** Dal 7 si sale a casa, dagli altri gradi si scende. */
    private val home get() = Math.floorDiv(step + 1, 7) * 7
    val walkHome get() = walk(tonic, step, home).withCue(null)
    val note get() = melody(listOf(tonic + scale(step)), 1.0, listOf(null))
    val inKey get() = cadence(tonic).then(note, PAUSE_AFTER_CADENCE)
    override val sound get() = inKey
    override val aidedSound get() = inKey.then(walkHome, 0.5)
}

/** [octave] sposta la nota di un’ottava sopra (1) o sotto (-1). */
data class NumberQuestion(
    val tonic: Int,
    override val answer: Degree,
    val octave: Int,
    val choices: List<Degree>,
    override val exercise: Exercise = Exercise.NUMBER,
    val mode: Mode = Mode.MAJOR,
) : Question {

    /** La casa da cui comincia l’ottava della nota suonata. */
    val home get() = tonic + 12 * octave
    override val sound
        get() = cadence(tonic, mode).then(melody(listOf(home + scale(answer.step, mode)), 1.0, listOf(null)), PAUSE_AFTER_CADENCE)
}

data class RebuildQuestion(
    val tonic: Int,
    override val answer: List<Degree>,
    val choices: List<Degree>,
    override val exercise: Exercise = Exercise.REBUILD,
) : TileQuestion {
    override fun tile(tile: Any) = (tile as Degree).let { melody(listOf(tonic + it.semitones), cues = listOf(it.step)) }
    fun play(degrees: List<Degree>) = melody(degrees.map { tonic + it.semitones })
    override val sound get() = cadence(tonic).then(play(answer), PAUSE_AFTER_CADENCE)
}

/** Si risponde con l'altezza cantata, in semitoni MIDI. [answer] è la tonica: vale in ogni ottava. */
data class SingQuestion(val tonic: Int, val steps: List<Int>, val noteGiven: Boolean) : Question {
    override val exercise get() = Exercise.SING
    override val answer get() = tonic
    val home get() = melody(listOf(tonic), 1.2, listOf(null))
    override val sound
        get() = phrase(steps.map { tonic + scale(it) }).let { if (noteGiven) it.then(home, 0.6) else it }

    /** Distanza da casa in semitoni, da -6 a 6, ignorando l'ottava. */
    fun distance(midi: Double) = (midi - tonic + 6).mod(12.0) - 6
}

/** Due gradini della scala, da 0 a 4. [leap] è l'ampiezza dei salti di questo gradino di difficoltà. */
data class StepQuestion(val tonic: Int, val first: Int, val second: Int, val leap: Int) : OptionQuestion {
    override val exercise get() = Exercise.STEP
    override val answer get() = if (abs(second - first) == 1) Option.STEP else Option.LEAP
    fun note(step: Int) = tonic + scale(step)
    override val sound get() = cadence(tonic).then(melody(listOf(note(first), note(second))), PAUSE_AFTER_CADENCE)
}

/** Si sceglie il disegno del ritmo sentito. */
data class RhythmQuestion(val bar: Bar, override val answer: Rhythm, val choices: List<Rhythm>) : Question {
    override val exercise get() = Exercise.RHYTHM
    override val sound get() = bar.question(answer)
}

/** Si compone il ritmo sentito, un battito per tessera. */
data class ComposeQuestion(val bar: Bar, override val answer: Rhythm) : TileQuestion {
    override val exercise get() = Exercise.COMPOSE
    override val sound get() = bar.question(answer)
    override fun tile(tile: Any) = bar.single(tile as Figure)
}

/** Si ripete il ritmo toccando lo schermo; si risponde con gli istanti dei tocchi. */
data class TapRhythmQuestion(val bar: Bar, override val answer: Rhythm) : Question {
    override val exercise get() = Exercise.TAP_RHYTHM
    override val sound get() = bar.question(answer)
}

/** Una nota instabile: il 7 sale a casa, il 2, il 4 e il 6 scendono al gradino sotto. [step] può essere sotto casa. */
data class PullQuestion(val tonic: Int, val step: Int) : OptionQuestion {
    override val exercise get() = Exercise.PULL
    override val answer get() = if (degree == Degree.SEVEN) Option.UP else Option.DOWN
    val degree get() = Degree.at(step)
    val goal get() = if (answer == Option.UP) step + 1 else step - 1
    val note get() = melody(listOf(tonic + scale(step)), 1.0, listOf(null))
    val resolution get() = melody(listOf(step, goal).map { tonic + scale(it) }, 1.0, listOf(null, null))
    override val sound get() = cadence(tonic).then(note, PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(resolution, 0.5)
}

/** Due melodie uguali tranne una nota, in gradini della scala. [answer] è la posizione della nota che cambia. */
data class ChangedQuestion(val tonic: Int, val first: List<Int>, val second: List<Int>) : Question {
    override val exercise get() = Exercise.CHANGED
    override val answer get() = first.indices.first { first[it] != second[it] }
    val notes get() = (first + second).map { tonic + scale(it) }

    /** Il cue della seconda melodia continua dopo quello della prima. */
    fun play(version: Int) = (version * first.size).let { from ->
        melody(notes.subList(from, from + first.size), 0.6, first.indices.map { from + it })
    }
    override val sound get() = cadence(tonic).then(play(0), PAUSE_AFTER_CADENCE).then(play(1), 0.9)
}

/** Una scala a cui manca un grado. [steps] sono tutti i gradini, nell'ordine in cui si percorrono. */
data class MissingQuestion(val tonic: Int, val steps: List<Int>, override val answer: Degree) : Question {
    override val exercise get() = Exercise.MISSING
    val choices get() = Degree.entries - Degree.ONE
    fun without(degree: Degree) = (steps - degree.step).let { left -> melody(left.map { tonic + scale(it) }, 0.5, left) }
    override val sound get() = cadence(tonic).then(without(answer), PAUSE_AFTER_CADENCE)
}

/** Due intervalli nella stessa direzione, da due note di partenza diverse. */
data class WiderQuestion(val starts: List<Int>, val intervals: List<Interval>, val up: Boolean) : OptionQuestion {
    override val exercise get() = Exercise.WIDER
    override val answer get() = if (intervals[0].semitones > intervals[1].semitones) Option.FIRST else Option.SECOND
    val notes get() = starts.zip(intervals).flatMap { (start, interval) -> listOf(start, start + if (up) interval.semitones else -interval.semitones) }

    /** Il cue del secondo intervallo continua dopo quello del primo. */
    fun play(i: Int, start: Int = starts[i]) = pair(start, intervals[i], up, cues = listOf(i * 2, i * 2 + 1))
    override val sound get() = play(0).then(play(1), 0.7)
}

/** Si risponde con il nome dell'intervallo tra due note. */
sealed interface IntervalQuestion : Question {
    override val answer: Interval
    val choices: List<Interval>
}

/** Due note senza tonalità, in fila oppure insieme. */
data class IsolatedIntervalQuestion(
    override val exercise: Exercise,
    val first: Int,
    override val answer: Interval,
    val up: Boolean,
    override val choices: List<Interval>,
) : IntervalQuestion {
    val together get() = exercise == Exercise.INTERVALS_TOGETHER
    val notes get() = play(answer).events.map { it.midi }

    /** Un intervallo a partire dalla stessa nota della domanda. */
    fun play(interval: Interval, cues: List<Int?> = listOf(0, 1)) = pair(first, interval, up, together, cues)

    /** Le due note insieme e poi una alla volta. */
    fun split(interval: Interval, cues: List<Int?> = listOf(0, 1)) = play(interval, cues).then(pair(first, interval, up, cues = cues), 0.3)
    override val sound get() = play(answer)
    override val aidedSound get() = if (together) split(answer) else sound
}

/** Due note della scala, dopo la cadenza. [from] e [to] sono gradini da 0 a 7. */
data class KeyIntervalQuestion(val tonic: Int, val from: Int, val to: Int, override val choices: List<Interval>) : IntervalQuestion {
    override val exercise get() = Exercise.INTERVALS_IN_KEY
    override val answer get() = Interval.of(scale(to) - scale(from))
    override val sound
        get() = cadence(tonic).then(melody(listOf(from, to).map { tonic + scale(it) }, cues = listOf(from, to)), PAUSE_AFTER_CADENCE)
}

/** Tre coppie con la stessa prima nota. [answer] è la posizione di quella che contiene [target]. */
data class FindIntervalQuestion(
    val first: Int,
    val up: Boolean,
    val candidates: List<Interval>,
    override val answer: Int,
    /** Da dove si sente l'intervallo chiesto, come aiuto. */
    val referenceStart: Int,
) : Question {
    override val exercise get() = Exercise.FIND_INTERVAL
    val target get() = candidates[answer]
    val reference get() = pair(referenceStart, target, up, cues = listOf(null, null))
    fun candidate(i: Int) = pair(first, candidates[i], up, cues = listOf(i, i))
    override val sound get() = candidates.indices.map(::candidate).reduce { all, next -> all.then(next, 0.5) }
}

/**
 * Un accordo fuori tonalità. [position] dice quante note, a partire dalla fondamentale, salgono di un'ottava;
 * [bass] aggiunge la fondamentale un'ottava sotto.
 */
data class ChordQualityQuestion(
    val root: Int,
    override val answer: Option,
    val broken: Boolean,
    val position: Int = 0,
    val bass: Boolean = false,
) : OptionQuestion {
    override val exercise get() = Exercise.CHORD_QUALITY
    val notes get() = notesFor(answer)

    fun third(quality: Option) = if (quality == Option.MAJOR) 4 else 3

    /** Le note dalla più bassa. Cambiando [quality] si muove solo la terza. */
    fun notesFor(quality: Option): List<Int> {
        val triad = listOf(0, third(quality), 7).mapIndexed { i, note -> root + note + if (i < position) 12 else 0 }.sorted()
        return if (bass) listOf(root - 12) + triad else triad
    }

    fun together(quality: Option) = notesFor(quality).let { notes ->
        Score(notes.mapIndexed { i, midi -> SoundEvent(0.0, 1.6, midi, if (bass && i == 0) 0.55f else 0.45f) })
    }

    /** Le note una alla volta e poi insieme. Senza [lit] il disegno resta spento. */
    fun split(quality: Option, lit: Boolean = true) = notesFor(quality).let { notes ->
        melody(notes, 0.5, notes.indices.map { it.takeIf { lit } }).then(together(quality), 0.05)
    }

    /** Solo fondamentale e terza: è la distanza che distingue i due accordi. */
    fun thirds(quality: Option) = melody(listOf(root, root + third(quality)), 0.8, listOf(null, null))
    override val sound get() = if (broken) split(answer) else together(answer)
    override val aidedSound get() = sound.then(thirds(answer), 0.4)
}

const val CHORD_SECONDS = 1.2

/** Due accordi della stessa tonalità, di cui si segue una sola [voice]. Il cue è la posizione dell'accordo. */
data class VoiceQuestion(val tonic: Int, val chords: List<Voicing>, val voice: Voice, val strongBass: Boolean) : OptionQuestion {
    override val exercise get() = if (voice == Voice.TOP) Exercise.TOP_VOICE else Exercise.BASS_VOICE
    val notes get() = notes(voice)
    override val answer get() = notes.let { (a, b) -> if (b > a) Option.UP else if (b < a) Option.DOWN else Option.STILL }
    fun notes(voice: Voice) = chords.map { it.voice(voice, tonic) }

    /** Solo la voce da seguire. */
    val alone get() = melody(notes, 0.9)
    override val sound get() = chords(chords, tonic, CHORD_SECONDS, strongBass)
    override val aidedSound get() = sound.then(alone, 0.5)
}

/** Cadenza, poi un accordo della tonalità. Il cue è il gradino del basso. */
data class ChordQuestion(
    val tonic: Int,
    val chord: Voicing,
    val choices: List<Harmony>,
    override val exercise: Exercise = Exercise.CHORDS,
) : Question {
    override val answer get() = chord.harmony

    /** Un accordo e poi il suo basso da solo. */
    fun withBass(chord: Voicing) = chord.harmony.root.step.let { step ->
        chord.score(tonic, 1.6, step).then(melody(listOf(chord.bass(tonic)), 1.0, listOf(step)), 0.3)
    }
    override val sound get() = cadence(tonic).then(chord.score(tonic, 1.6, null), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = cadence(tonic).then(withBass(chord), PAUSE_AFTER_CADENCE)
}

/** Cadenza, poi tre o quattro accordi da rimettere in fila: solo il loro basso in «Scrivi il basso», interi nell'altro esercizio. */
data class ProgressionQuestion(
    override val exercise: Exercise,
    val tonic: Int,
    val chords: List<Voicing>,
    val strongBass: Boolean = false,
) : TileQuestion {
    override val answer get() = chords.map { it.harmony }
    val bassOnly get() = exercise == Exercise.BASS_LINE

    /** Una tessera suona come ciò che si scrive: una nota o un accordo. */
    override fun tile(tile: Any) = Voicing.close(tile as Harmony).let {
        if (bassOnly) melody(listOf(it.bass(tonic)), cues = listOf(null)) else it.score(tonic, 0.9, null)
    }
    fun play(chords: List<Voicing>) = chords(chords, tonic, CHORD_SECONDS, strongBass)
    fun bassLine(chords: List<Voicing>) = melody(chords.map { it.bass(tonic) })

    /** Gli accordi [given] messi al posto di quelli sentiti: dove sono giusti suonano identici. */
    fun replaced(given: List<Harmony>) = given.zip(chords) { harmony, chord -> if (harmony == chord.harmony) chord else Voicing.close(harmony) }
    override val sound get() = cadence(tonic).then(play(chords), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(bassLine(chords), 0.5)
}

/** I tocchi come clic, per riascoltarsi. */
fun tapsScore(millis: List<Long>): Score =
    Score(millis.map { SoundEvent((it - millis.first()) / 1000.0, 0.08, 0, instrument = Instrument.CLICK) })
