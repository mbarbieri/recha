package app.recha.music

import app.recha.text.tr

/**
 * I dodici gradi come si chiamano nel blues. Quelli abbassati stanno tra due gradi della scala maggiore, [lower] e [upper].
 * A differenza di [Chromatic], qui la nota tra il 4 e il 5 si chiama ♭5; solo nel modo lidio è il ♯4.
 */
enum class BluesNote(val lower: Degree, val upper: Degree = lower) {
    ONE(Degree.ONE), FLAT_TWO(Degree.ONE, Degree.TWO), TWO(Degree.TWO), FLAT_THREE(Degree.TWO, Degree.THREE), THREE(Degree.THREE),
    FOUR(Degree.FOUR), FLAT_FIVE(Degree.FOUR, Degree.FIVE), FIVE(Degree.FIVE), FLAT_SIX(Degree.FIVE, Degree.SIX), SIX(Degree.SIX),
    FLAT_SEVEN(Degree.SIX, Degree.SEVEN), SEVEN(Degree.SEVEN), SHARP_FOUR(Degree.FOUR, Degree.FIVE);

    /** Sta tra due gradi della scala maggiore. */
    val altered get() = lower != upper
    val semitones get() = if (this == SHARP_FOUR) FLAT_FIVE.ordinal else ordinal
    val label
        get() = when {
            this == SHARP_FOUR -> "♯" + DegreeNames.current.short(lower)
            altered -> "♭" + DegreeNames.current.short(upper)
            else -> DegreeNames.current.short(upper)
        }
    val withArticle get() = if (altered) tr("il $label", "the $label") else DegreeNames.current.withArticle(upper)
    val from get() = if (altered) tr("dal $label", "from $label") else DegreeNames.current.from(upper)
    val to get() = if (altered) tr("al $label", "to $label") else DegreeNames.current.to(upper)

    /** «del ♭3», «dell’1» */
    val of get() = tr(if (altered) "del $label" else DegreeNames.current.from(upper).replaceFirst("da", "de"), withArticle)

    companion object {
        /** Il grado di una nota a questi semitoni da casa, in qualsiasi ottava. */
        fun at(semitones: Int) = entries[Math.floorMod(semitones, 12)]
        val MINOR_PENTATONIC = listOf(ONE, FLAT_THREE, FOUR, FIVE, FLAT_SEVEN)
        val MAJOR_PENTATONIC = listOf(ONE, TWO, THREE, FIVE, SIX)
        val BLUES = listOf(ONE, FLAT_THREE, FOUR, FLAT_FIVE, FIVE, FLAT_SEVEN)

        /** La scala blues maggiore: qui la blue note è il ♭3, che sale al 3. */
        val MAJOR_BLUES = listOf(ONE, TWO, FLAT_THREE, THREE, FIVE, SIX)
    }
}

/** Un punto della tastiera. La corda 0 è la più sottile. */
data class Position(val string: Int, val fret: Int) {
    val midi get() = OPEN_STRINGS[string] + fret

    /** Il numero con cui un suono accende questo punto. */
    val cue get() = string * 100 + fret

    companion object {
        val OPEN_STRINGS = listOf(64, 59, 55, 50, 45, 40)
    }
}

/**
 * La zona di quattro tasti dove sta la mano. [homeFret] è il tasto dell'1 sulla corda più grave: la forma della scala non cambia mai.
 * Con un [mode] si aggiunge il tasto sotto l'1: in cinque tasti ci sta tutto il modo, e una nota si trova in due punti.
 * Anche la scala blues [major] ne ha bisogno, perché il 3 e il 6 stanno lì.
 */
data class Fretboard(val homeFret: Int, val mode: GuitarMode? = null, val major: Boolean = false) {
    val tonic = Position.OPEN_STRINGS.last() + homeFret
    val frets = homeFret - (if (mode == null && !major) 0 else 1) until homeFret + 4

    /** Le note tra cui ci si muove: quelle del modo o, nel blues, la pentatonica minore o la scala blues maggiore. */
    val scale get() = mode?.notes ?: if (major) BluesNote.MAJOR_BLUES else BluesNote.MINOR_PENTATONIC

    fun semitones(position: Position) = position.midi - tonic
    fun note(position: Position) = note(semitones(position))

    /** Il nome di una nota; se è del modo, quello che ha nel modo. */
    fun note(semitones: Int) = BluesNote.at(semitones).let { note -> mode?.notes?.firstOrNull { it.semitones == note.semitones } ?: note }

    /** I punti dove sta una di queste note, dalla più grave, sulle [strings] corde più sottili. */
    fun positions(notes: Collection<BluesNote>, strings: Int = 6) =
        (0 until strings).flatMap { string -> frets.map { Position(string, it) } }.filter { note(it) in notes }.sortedBy { it.midi }

    /** Le stesse note, ognuna in un punto solo. */
    fun line(notes: Collection<BluesNote>, strings: Int = 6) = positions(notes, strings).distinctBy { it.midi }

    /** Il punto con questa altezza, sulla corda più sottile se ce ne sono due. */
    fun at(semitones: Int) = Position.OPEN_STRINGS.indices.firstNotNullOf { string ->
        Position(string, tonic + semitones - Position.OPEN_STRINGS[string]).takeIf { it.fret in frets }
    }

    /** Dalla nota si scende per la scala fino al primo 1. Sotto l'1 più grave si sale. */
    fun walkHome(from: Position): List<Position> {
        if (note(from) == BluesNote.ONE) return listOf(from)
        if (from.midi < tonic) return listOf(from, at(0))
        val below = line(scale).filter { it.midi < from.midi }.reversed()
        return listOf(from) + below.take(below.indexOfFirst { note(it) == BluesNote.ONE } + 1)
    }

    companion object {
        /** L'1 va dal sol al do: sotto, la nota grave si perderebbe nell'altoparlante di un telefono. */
        val HOME_FRETS = (3..8).toList()
    }
}

/** I tre accordi del blues, tutti di settima. [notes] sono semitoni sopra la casa grave, in posizioni comode sulla chitarra. */
enum class BluesChord(val label: String, val root: Degree, val notes: List<Int>) {
    ONE("I7", Degree.ONE, listOf(0, 7, 10, 16, 19)),
    FOUR("IV7", Degree.FOUR, listOf(5, 12, 15, 21)),
    FIVE("V7", Degree.FIVE, listOf(7, 11, 17, 19));

    /** «l’accordo IV7» */
    val withArticle get() = tr("l’accordo $label", "the $label chord")

    /** Il numero romano, senza la settima. */
    val roman get() = label.dropLast(1)
}

/** Il giro di 12 battute più comune, con il V alla fine per tornare all'inizio. */
val TWELVE_BARS = "I I I I IV IV I I V IV I V".split(" ").map { roman -> BluesChord.entries.first { it.roman == roman } }

private val GUITAR = Instrument.ELECTRIC_GUITAR

/** Le corde di un accordo, sfiorate una dopo l'altra. */
fun strum(notes: List<Int>, seconds: Double, gain: Float = 0.34f, cue: Int? = null) = Score(notes.mapIndexed { i, midi ->
    SoundEvent(i * 0.018, seconds - i * 0.018, midi, if (i == 0) gain * 1.25f else gain, cue, GUITAR)
})

/** Note di chitarra una alla volta; l'ultima dura di più. */
fun picked(notes: List<Int>, seconds: Double = 0.45, cues: List<Int?> = notes.map { null }, last: Double = 1.1) = Score(notes.mapIndexed { i, midi ->
    SoundEvent(i * seconds, if (i == notes.lastIndex) last else seconds, midi, 0.85f, cues[i], GUITAR)
})

/** Una nota tirata: prima si sente ferma, poi sale. */
fun bent(midi: Int, semitones: Int, seconds: Double = 1.6) =
    Score(listOf(SoundEvent(0.0, seconds, midi, 0.85f, instrument = GUITAR, bend = Bend(semitones))))

/** I7–IV7–V7–I7: fa sentire dov'è casa. */
fun bluesCadence(tonic: Int) = listOf(BluesChord.ONE, BluesChord.FOUR, BluesChord.FIVE, BluesChord.ONE)
    .mapIndexed { i, chord -> strum(chord.notes.map { tonic + it }, if (i == 3) 1.1 else 0.62) }
    .reduce { all, next -> all.then(next, 0.0) }

private const val SHUFFLE_BEAT = 0.46

/** Il secondo ottavo di ogni battito arriva in ritardo: è questo che fa lo shuffle. */
private const val SWING = 0.66

/** Una battuta di accompagnamento shuffle: la fondamentale con la quinta, la sesta e la settima. */
fun shuffleBar(root: Int, cue: Int? = null) = Score(listOf(7, 7, 9, 9, 10, 10, 9, 9).flatMapIndexed { i, top ->
    val long = i % 2 == 0
    val start = (i / 2 + if (long) 0.0 else SWING) * SHUFFLE_BEAT
    val length = (if (long) SWING else 1 - SWING) * SHUFFLE_BEAT
    listOf(root, root + top).map { SoundEvent(start, length, it, if (long) 0.55f else 0.38f, cue, GUITAR) }
})

/** Un accordo suonato a tempo di shuffle per una battuta e fermato sulla successiva. */
fun shuffleChord(notes: List<Int>): Score {
    val hits = (0 until 4).flatMap { listOf(it.toDouble() to SWING * 0.8, it + SWING to (1 - SWING) * 0.9) }
    return Score(hits.flatMap { (at, length) -> strum(notes, length * SHUFFLE_BEAT, 0.3f).events.map { it.copy(start = it.start + at * SHUFFLE_BEAT) } })
        .then(strum(notes, 1.2, 0.32f), 0.0)
}

/** Il giro dalla battuta [from] fino all'inizio della [stop], dove si ferma su un accordo. Il cue è il numero della battuta, da 1. */
fun twelveBars(tonic: Int, from: Int, stop: Int): Score {
    val end = TWELVE_BARS[stop - 1]
    val stopped = strum(listOf(0, 7, 10, 16).map { tonic + end.root.semitones + it }, 1.4, 0.36f, stop)
    return if (from == stop) stopped else barsOf(tonic, from until stop).then(stopped, 0.0)
}

/** Battute intere del giro. */
fun barsOf(tonic: Int, bars: IntRange) =
    bars.map { shuffleBar(tonic + TWELVE_BARS[it - 1].root.semitones, it) }.reduce { all, next -> all.then(next, 0.0) }
