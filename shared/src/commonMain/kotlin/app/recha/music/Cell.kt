package app.recha.music

import app.recha.text.Words
import app.recha.text.en
import kotlin.random.Random

/** Una nota tenuta: comincia [at] battiti dopo l'inizio e dura [beats] battiti. */
data class Held(val at: Double, val beats: Double)

/**
 * Le figure del percorso ritmo, larghe quanto durano: a differenza di [Figure] contano anche la durata delle note e il silenzio.
 * [words] è il nome vero, [some] lo stesso nome dentro una frase, [plain] la spiegazione della prima volta e [hint] come la si riconosce.
 */
enum class Cell(val beats: Int, val notes: List<Held>, private val words: Words, private val some: Words, private val plain: Words, private val hint: Words) {
    QUARTER(
        1, listOf(Held(0.0, 1.0)), "Semiminima" en "Quarter note", "una semiminima" en "a quarter note",
        "Una nota che dura un battito." en "A note that lasts one beat.", "La semiminima riempie un battito." en "A quarter note fills one beat.",
    ),
    EIGHTHS(
        1, listOf(Held(0.0, 0.5), Held(0.5, 0.5)), "Due crome" en "Two eighth notes", "due crome" en "two eighth notes",
        "Due note veloci: ognuna dura mezzo battito." en "Two fast notes: each lasts half a beat.", "Le due crome dividono il battito a metà." en "Two eighth notes split the beat in half.",
    ),
    REST(
        1, emptyList(), "Pausa" en "Rest", "una pausa" en "a rest",
        "Un battito di silenzio: si sente solo il clic." en "One beat of silence: you only hear the click.", "Nella pausa si sente solo il clic." en "During a rest you only hear the click.",
    ),
    HALF(
        2, listOf(Held(0.0, 2.0)), "Minima" en "Half note", "una minima" en "a half note",
        "Una nota lunga: dura due battiti." en "A long note: it lasts two beats.", "La minima continua a suonare anche sul clic dopo." en "A half note keeps sounding through the next click.",
    ),
    DOTTED(
        2, listOf(Held(0.0, 1.5), Held(1.5, 0.5)), "Semiminima puntata e croma" en "Dotted quarter and eighth",
        "una semiminima puntata e una croma" en "a dotted quarter and an eighth note",
        "Il punto allunga la nota di metà: un battito e mezzo, poi una nota veloce." en "The dot makes a note half as long again: a beat and a half, then a fast note.",
        "La semiminima puntata dura un battito e mezzo, la croma arriva subito prima del clic." en "The dotted quarter lasts a beat and a half, and the eighth note comes just before the click.",
    ),
    DOTTED_HALF(
        3, listOf(Held(0.0, 3.0)), "Minima puntata" en "Dotted half note", "una minima puntata" en "a dotted half note",
        "Il punto aggiunge metà della durata: tre battiti." en "The dot adds half its length: three beats.", "La minima puntata dura tre battiti." en "A dotted half note lasts three beats.",
    ),
    WHOLE(
        4, listOf(Held(0.0, 4.0)), "Semibreve" en "Whole note", "una semibreve" en "a whole note",
        "Una nota lunghissima: quattro battiti." en "A very long note: four beats.", "La semibreve dura quattro battiti." en "A whole note lasts four beats.",
    ),
    TRIPLET(
        1, List(3) { Held(it / 3.0, 1 / 3.0) }, "Terzina" en "Triplet", "una terzina" en "a triplet",
        "Tre note uguali in un battito." en "Three equal notes in one beat.", "La terzina divide il battito in tre note uguali." en "A triplet splits the beat into three equal notes.",
    ),
    SIXTEENTHS(
        1, List(4) { Held(it / 4.0, 0.25) }, "Quattro semicrome" en "Four sixteenth notes", "quattro semicrome" en "four sixteenth notes",
        "Quattro note uguali in un battito." en "Four equal notes in one beat.", "Quattro semicrome uguali riempiono un battito." en "Four equal sixteenth notes fill one beat.",
    ),
    EIGHTH_SIXTEENTHS(
        1, listOf(Held(0.0, 0.5), Held(0.5, 0.25), Held(0.75, 0.25)), "Croma e due semicrome" en "Eighth and two sixteenths",
        "una croma e due semicrome" en "an eighth note and two sixteenths",
        "Una nota da mezzo battito, poi due note ancora più veloci." en "A note that lasts half a beat, then two even faster ones.",
        "Prima la croma, poi due semicrome che portano al clic dopo." en "First the eighth note, then two sixteenths that lead to the next click.",
    ),
    SIXTEENTHS_EIGHTH(
        1, listOf(Held(0.0, 0.25), Held(0.25, 0.25), Held(0.5, 0.5)), "Due semicrome e croma" en "Two sixteenths and eighth",
        "due semicrome e una croma" en "two sixteenths and an eighth note",
        "Due note velocissime, poi una da mezzo battito." en "Two very fast notes, then one that lasts half a beat.",
        "Le due semicrome partono sul clic, poi la croma dura di più." en "The two sixteenths start on the click, then the eighth note lasts longer.",
    ),
    DOTTED_EIGHTH(
        1, listOf(Held(0.0, 0.75), Held(0.75, 0.25)), "Croma puntata e semicroma" en "Dotted eighth and sixteenth",
        "una croma puntata e una semicroma" en "a dotted eighth and a sixteenth note",
        "Il punto allunga la croma: riempie quasi tutto il battito, poi arriva una nota brevissima." en "The dot makes the eighth note longer: it fills most of the beat, then comes a very short note.",
        "La croma puntata occupa quasi tutto il battito, la semicroma arriva appena prima del clic." en "The dotted eighth fills most of the beat, and the sixteenth comes just before the click.",
    ),
    SYNCOPATION(
        2, listOf(Held(0.0, 0.5), Held(0.5, 1.0), Held(1.5, 0.5)), "Sincope" en "Syncopation", "una sincope" en "a syncopation",
        "Croma, semiminima, croma: la nota di mezzo parte tra due clic e scavalca il secondo." en "Eighth, quarter, eighth: the middle note starts between two clicks and carries over the second.",
        "La nota di mezzo parte tra due clic e continua durante il secondo." en "The middle note starts between two clicks and keeps sounding through the second.",
    ),
    TIED(
        2, listOf(Held(0.0, 0.5), Held(0.5, 1.0), Held(1.5, 0.5)), "Crome legate" en "Tied eighth notes", "crome legate" en "tied eighth notes",
        "L’arco unisce due note: si suona solo la prima, che dura quanto tutte e due." en "The curved line joins two notes: you only play the first, and it lasts as long as both.",
        "La nota legata continua sul clic del terzo battito: lì non ne comincia un’altra." en "The tied note keeps sounding through the click of the third beat: no new note starts there.",
    ),
    DOTTED_QUARTER(
        1, listOf(Held(0.0, 1.0)), "Semiminima puntata" en "Dotted quarter", "una semiminima puntata" en "a dotted quarter",
        "In 6/8 riempie tutto il battito: dura tre crome." en "In 6/8 it fills the whole beat: it lasts three eighth notes.",
        "La semiminima puntata riempie da sola tutto il battito." en "The dotted quarter fills the whole beat on its own.",
    ),
    QUARTER_EIGHTH(
        1, listOf(Held(0.0, 2 / 3.0), Held(2 / 3.0, 1 / 3.0)), "Semiminima e croma" en "Quarter and eighth", "una semiminima e una croma" en "a quarter and an eighth note",
        "Una nota lunga e una corta: la prima dura il doppio." en "A long note and a short one: the first lasts twice as long.",
        "La semiminima dura il doppio della croma, che porta al battito dopo." en "The quarter lasts twice as long as the eighth, which leads to the next beat.",
    ),
    THREE_EIGHTHS(
        1, List(3) { Held(it / 3.0, 1 / 3.0) }, "Tre crome" en "Three eighth notes", "tre crome" en "three eighth notes",
        "In 6/8 il battito si divide in tre: qui c’è una nota per ogni parte." en "In 6/8 the beat splits into three: here there’s one note for each part.",
        "Le tre crome dividono il battito in tre note uguali." en "Three eighth notes split the beat into three equal notes.",
    ),
    ;

    val label get() = words.text
    val inSentence get() = some.text
    val explanation get() = plain.text
    val clue get() = hint.text

    /** Più note da nominare insieme: «c’erano», non «c’era». */
    val several get() = notes.size > 1 && this != TRIPLET && this != SYNCOPATION

    companion object {
        /** La nota sola che dura [beats] battiti. */
        fun lasting(beats: Int) = when (beats) {
            1 -> QUARTER
            2 -> HALF
            3 -> DOTTED_HALF
            else -> WHOLE
        }

        /** Le tessere di ogni gradino: ne arriva una nuova alla volta, sempre in fondo. */
        fun tiles(level: Int) = when (level) {
            1 -> listOf(QUARTER, EIGHTHS, HALF)
            2 -> listOf(QUARTER, EIGHTHS, HALF, REST)
            else -> listOf(QUARTER, EIGHTHS, HALF, REST, DOTTED)
        }

        /**
         * Le battute di un gradino. Contengono sempre la figura nuova, e una pausa al massimo.
         * Le figure da due battiti partono dal primo o dal terzo: più in là sarebbero sincopi, che vengono dopo.
         */
        fun bars(level: Int): List<List<Cell>> {
            val tiles = tiles(level)
            val halves = tiles.filter { it.beats == 2 }.map { listOf(it) } +
                tiles.filter { it.beats == 1 }.let { ones -> ones.flatMap { a -> ones.map { b -> listOf(a, b) } } }
            return halves.flatMap { a -> halves.map { b -> a + b } }.filter { bar ->
                bar.count { it == tiles.last() } == 1 && bar.count { it == REST } <= 1 && bar.count { it == HALF } <= 1 && bar.toSet().size > 1
            }
        }

        /** I modi di dividere un battito in parti uguali: due, tre o quattro. */
        val SPLITS = listOf(EIGHTHS, TRIPLET, SIXTEENTHS)

        /** I gruppi con le semicrome di ogni gradino. Anche qui ne arriva uno nuovo alla volta, sempre in fondo. */
        fun groups(level: Int) = listOf(SIXTEENTHS, EIGHTH_SIXTEENTHS, SIXTEENTHS_EIGHTH, DOTTED_EIGHTH).take(level + 1)

        /** Le tessere per comporre una battuta con la sincope, che è l'ultima. */
        val SYNCOPATED_TILES = listOf(QUARTER, EIGHTHS, DOTTED, SYNCOPATION)

        /** Metà battuta senza sincopi e senza note più lunghe di un battito. */
        private val PLAIN_HALVES = listOf(listOf(QUARTER, QUARTER), listOf(EIGHTHS, QUARTER), listOf(QUARTER, EIGHTHS))

        /** Le battute da comporre: una sincope, nella prima o nella seconda metà. */
        val SYNCOPATED: List<List<Cell>> by lazy {
            (PLAIN_HALVES + listOf(listOf(EIGHTHS, EIGHTHS), listOf(DOTTED))).flatMap { listOf(it + SYNCOPATION, listOf(SYNCOPATION) + it) }
        }

        /**
         * I tre ritmi tra cui scegliere, in ogni combinazione: con o senza sincope; la sincope in un punto o nell'altro; una nota legata oltre il terzo battito.
         * All'inizio hanno le stesse note in numero, così contarle non basta.
         */
        fun syncopations(level: Int): List<List<List<Cell>>> = when (level) {
            1 -> PLAIN_HALVES.flatMap { half ->
                val halves = listOf(listOf(SYNCOPATION), listOf(EIGHTHS, QUARTER), listOf(QUARTER, EIGHTHS))
                listOf(halves.map { it + half }, halves.map { half + it })
            }
            2 -> PLAIN_HALVES.map { half -> listOf(listOf(SYNCOPATION) + half, half + SYNCOPATION, listOf(SYNCOPATION, SYNCOPATION)) }
            else -> listOf(listOf(SYNCOPATION, QUARTER, QUARTER), listOf(QUARTER, QUARTER, SYNCOPATION)).map {
                listOf(listOf(QUARTER, TIED, QUARTER), listOf(QUARTER, EIGHTHS, EIGHTHS, QUARTER), it)
            }
        }

        /** Tutte le battute in 4/4 fatte di figure da un battito, senza pause. */
        val ONE_BEAT_BARS: List<List<Cell>> by lazy {
            val ones = entries.filter { it.beats == 1 && it != REST && it !in Meter.SIX_EIGHT.tiles }
            ones.flatMap { a -> ones.flatMap { b -> ones.flatMap { c -> ones.map { d -> listOf(a, b, c, d) } } } }
        }

        /** Le battute da ripetere battendo: un gruppo veloce tra semiminime e crome; all'ultimo gradino due gruppi diversi, uno almeno di note disuguali. */
        fun tapped(level: Int): List<List<Cell>> = ONE_BEAT_BARS.filter { bar ->
            if (level < 3) {
                val fast = if (level == 1) SIXTEENTHS else TRIPLET
                bar.count { it == fast } == 1 && bar.count { it == EIGHTHS } <= 1 && (bar - fast).all { it == QUARTER || it == EIGHTHS }
            } else {
                val fast = bar.filter { it != QUARTER }
                fast.size == 2 && fast.toSet().size == 2 && EIGHTHS !in fast && DOTTED_EIGHTH !in fast && fast.any { it == EIGHTH_SIXTEENTHS || it == SIXTEENTHS_EIGHTH }
            }
        }
    }
}

val List<Cell>.beats get() = sumOf { it.beats }

/** Le note di una battuta, contate dal suo inizio. */
fun List<Cell>.held(): List<Held> {
    var start = 0
    return flatMap { cell -> cell.notes.map { it.copy(at = it.at + start) }.also { start += cell.beats } }
}

/** Le note di un gruppo. Le suona il clarinetto, che le tiene fino in fondo: il pianoforte si spegne e una nota lunga somiglia a una pausa. */
data class HeldBar(val bpm: Int, val midi: Int) {
    val beat get() = 60.0 / bpm

    /** Quattro clic danno il tempo, poi arrivano le note. Il clic continua, così la pausa si sente. */
    fun question(cells: List<Cell>) = score(cells, BEATS_PER_BAR)

    /** Senza attesa, per confrontare due ritmi. */
    fun play(cells: List<Cell>) = score(cells, 0)

    /** Una tessera sola. La pausa è solo un clic. */
    fun single(cell: Cell) = Score(sung(listOf(cell), 0) + if (cell.notes.isEmpty()) listOf(click(0)) else emptyList())

    private fun click(at: Int) = SoundEvent(at * beat, 0.08, 0, CLICK_GAIN, instrument = Instrument.CLICK)

    private fun sung(cells: List<Cell>, from: Int) = cells.held().map {
        SoundEvent((from + it.at) * beat, it.beats * beat - GAP, midi, instrument = Instrument.CLARINET)
    }

    private fun score(cells: List<Cell>, countIn: Int): Score {
        val beats = List(cells.beats) { SoundEvent((countIn + it) * beat, beat, midi, gain = 0f, cue = it) }
        return Score(List(countIn + cells.beats, ::click) + sung(cells, countIn) + beats)
    }

    companion object {
        /** Uno stacco tra le note, per sentire dove ne comincia un'altra. */
        const val GAP = 0.07
        const val CLICK_GAIN = 0.6f

        fun random(random: Random, tonic: Int) = HeldBar((72..88).random(random), tonic)
    }
}

/**
 * Le figure dentro il battito e le sincopi. Le suona il pianoforte, che ha l'attacco netto: con note così corte conta dove cominciano.
 * [pitches] ha una nota per battito, o una ogni mezzo, così due ritmi sulla stessa battuta differiscono solo nel ritmo.
 * Senza [clicked] il clic dà il tempo e poi tace.
 */
data class SplitBar(val bpm: Int, val pitches: List<Int>, val clicked: Boolean = true) {
    val beat get() = 60.0 / bpm

    /** Quattro clic danno il tempo, poi arrivano le note. */
    fun question(cells: List<Cell>) = score(cells.held(), cells.beats, BEATS_PER_BAR, if (clicked) cells.beats else 0)

    /** Senza attesa e sempre con il clic, per confrontare due ritmi. */
    fun play(cells: List<Cell>) = score(cells.held(), cells.beats, 0, cells.beats)

    /** Una tessera sola. */
    fun single(cell: Cell) = score(cell.notes, cell.beats, 0, 0)

    /** Note che non formano figure, in una battuta. C'è un clic in più, così anche l'ultima nota sta tra due clic. */
    fun loose(notes: List<Held>, countIn: Int) = score(notes, BEATS_PER_BAR, countIn, BEATS_PER_BAR + 1)

    /** Come [question], ma si accendono le note del battito [at], una per una. */
    fun counted(cells: List<Cell>, at: Int): Score {
        val notes = cells[at].notes.mapIndexed { i, it -> SoundEvent((BEATS_PER_BAR + at + it.at) * beat, it.beats * beat, pitches.first(), gain = 0f, cue = i) }
        return Score(question(cells).events.map { it.copy(cue = null) } + notes)
    }

    private fun score(held: List<Held>, beats: Int, countIn: Int, clicked: Int): Score {
        val clicks = List(countIn + clicked) { SoundEvent(it * beat, 0.08, 0, HeldBar.CLICK_GAIN, instrument = Instrument.CLICK) }
        val notes = held.map { SoundEvent((countIn + it.at) * beat, it.beats * beat * 0.9, pitches[(it.at * pitches.size / BEATS_PER_BAR).toInt()]) }
        // Il cue è il battito; quello finale dice che la battuta è finita e tocca a chi ascolta.
        val cues = List(beats) { SoundEvent((countIn + it) * beat, beat, pitches.first(), gain = 0f, cue = it) } +
            SoundEvent((countIn + beats - 0.2) * beat, 0.2 * beat + 0.3, pitches.first(), gain = 0f, cue = Bar.OVER)
        return Score(clicks + notes + cues)
    }

    companion object {
        /** Con le semicrome si va piano: così si riescono a contare, e a battere con un dito. */
        private val SLOW = 56..68

        /** Con le sincopi le note più corte sono crome. */
        private val STEADY = 70..86

        /** Con [melodic] ogni battito ha una nota sua, sui primi cinque gradi; altrimenti è sempre la stessa. */
        fun random(random: Random, tonic: Int, melodic: Boolean = false) = SplitBar(SLOW.random(random), pitches(random, tonic, BEATS_PER_BAR, melodic))

        /** Per le sincopi: più svelta, e in una melodia la nota può cambiare a ogni croma. */
        fun steady(random: Random, tonic: Int, melodic: Boolean = false, clicked: Boolean = true) =
            SplitBar(STEADY.random(random), pitches(random, tonic, BEATS_PER_BAR * 2, melodic), clicked)

        private fun pitches(random: Random, tonic: Int, count: Int, melodic: Boolean): List<Int> {
            if (!melodic) return List(count) { tonic }
            val steps = generateSequence(listOf(0, 2, 4).random(random)) { step -> listOf(step - 1, step + 1).filter { it in 0..4 }.random(random) }
            return steps.take(count).map { tonic + scale(it) }.toList()
        }
    }
}

/**
 * Musica da contare in [count]: il basso segna l'1 di ogni battuta, gli accordi gli altri battiti e sopra c'è una melodia.
 * [chords] sono i gradi su cui stanno le battute; [melody] ha per ogni battuta le durate in battiti e la nota dell'accordo.
 */
data class CountedTune(val count: Int, val bpm: Int, val tonic: Int, val chords: List<Int>, val melody: List<List<Pair<Int, Int>>>, val lightBass: Boolean) {
    val beat get() = 60.0 / bpm
    private val total get() = chords.size * count

    val score: Score
        get() = Score(chords.flatMapIndexed { bar, root ->
            val from = bar * count
            val triad = listOf(root, root + 2, root + 4)
            val low = (tonic + scale(root) - 12).let { if (it > 60) it - 12 else it }
            var start = from
            listOf(SoundEvent(from * beat, beat * (count - 0.2), low, if (lightBass) 0.28f else 0.85f)) +
                (1 until count).flatMap { i -> triad.map { SoundEvent((from + i) * beat, beat * 0.5, tonic + scale(it), 0.26f) } } +
                melody[bar].map { (length, voice) ->
                    val midi = (tonic + scale(triad[voice] + 7)).let { if (it > 79) it - 12 else it }
                    SoundEvent(start * beat, length * beat * 0.95, midi, 0.5f).also { start += length }
                }
        })

    /** Un clic uguale a ogni battito: aiuta a contare senza dire dov'è l'1. */
    val clicks get() = Score(List(total) { SoundEvent(it * beat, 0.08, 0, 0.6f, instrument = Instrument.CLICK) })

    /** Una luce sull'1 di ogni battuta. */
    val ones get() = Score(chords.indices.map { SoundEvent(it * count * beat, beat * 0.8, tonic, gain = 0f, cue = 0) })

    /** La stessa musica contata fino a [other], con il basso ben presente e il clic più forte quando si ricomincia. Se il conto è sbagliato non torna con il basso. */
    fun counted(other: Int) = copy(lightBass = false).score.with(
        Score(List(total) { SoundEvent(it * beat, 0.08, 0, if (it % other == 0) 1.4f else 0.3f, instrument = Instrument.CLICK) }),
    ).with(Score(List(total) { SoundEvent(it * beat, beat * 0.9, tonic, gain = 0f, cue = it % other) }))

    companion object {
        private val PROGRESSIONS = listOf(listOf(0, 3, 4, 0), listOf(0, 5, 4, 0), listOf(0, 4, 3, 0))
        private val LENGTHS = mapOf(
            3 to listOf(listOf(2, 1), listOf(1, 1, 1), listOf(3)),
            4 to listOf(listOf(2, 1, 1), listOf(1, 1, 1, 1), listOf(3, 1), listOf(4)),
        )

        fun random(random: Random, count: Int, tonic: Int, lightBass: Boolean): CountedTune {
            val lengths = LENGTHS.getValue(count)
            // L'ultima nota riposa per tutta la battuta.
            val melody = List(4) { bar -> (if (bar == 3) lengths.last() else lengths.dropLast(1).random(random)).map { it to (0..2).random(random) } }
            return CountedTune(count, (104..126).random(random), tonic, PROGRESSIONS.random(random), melody, lightBass)
        }
    }
}
