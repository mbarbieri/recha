package app.recha.music

/** [folder] contiene i campioni; il clic invece è calcolato. */
enum class Instrument(val folder: String?) {
    PIANO("piano"), GUITAR("guitar"), VIBRAPHONE("vibraphone"), CLARINET("clarinet"), ELECTRIC_GUITAR("electric"), CLICK(null);

    companion object {
        /** Quelli che suonano una nota. */
        val PITCHED = entries.filter { it.folder != null }

        /** Quelli tra cui varia la sessione quotidiana: la chitarra elettrica è del percorso blues. */
        val VARIED = PITCHED - ELECTRIC_GUITAR
    }
}

/** Una corda tirata: la nota resta ferma per [after] secondi, poi sale di [semitones] in [rise] secondi. */
data class Bend(val semitones: Int, val after: Double = 0.3, val rise: Double = 0.3)

/** Una nota da suonare. Con [gain] 0 è muta e serve solo a dare il [cue].
 * [cue] dice allo schermo che cosa evidenziare mentre si sente. */
data class SoundEvent(
    val start: Double,
    val duration: Double,
    val midi: Int,
    val gain: Float = 1f,
    val cue: Int? = null,
    val instrument: Instrument = Instrument.PIANO,
    val bend: Bend? = null,
    /** Di quanti centesimi di semitono è spostata: positiva è crescente, negativa calante. */
    val cents: Int = 0,
) {
    val end get() = start + duration
}

data class Score(val events: List<SoundEvent>) {
    val duration get() = events.maxOfOrNull { it.end } ?: 0.0

    fun then(next: Score, gap: Double): Score {
        val offset = duration + gap
        return Score(events + next.events.map { it.copy(start = it.start + offset) })
    }

    /** Due suoni insieme. */
    fun with(other: Score) = Score(events + other.events)

    /** Lo stesso brano con un altro strumento, [speed] volte più veloce. I clic restano clic. */
    fun played(instrument: Instrument, speed: Double) = Score(events.map {
        it.copy(
            start = it.start / speed, duration = it.duration / speed,
            instrument = if (it.instrument == Instrument.PIANO) instrument else it.instrument,
        )
    })

    /** Tutto il brano evidenzia la stessa cosa; con null non evidenzia nulla. */
    fun withCue(cue: Int?) = Score(events.map { it.copy(cue = cue) })
}

const val NOTE_SECONDS = 0.7

/** Note in fila, tutte allo stesso volume. Il cue è la posizione della nota. */
fun melody(notes: List<Int>, noteSeconds: Double = NOTE_SECONDS, cues: List<Int?> = notes.indices.toList()): Score =
    Score(notes.mapIndexed { i, midi -> SoundEvent(i * noteSeconds, noteSeconds, midi, cue = cues[i]) })

/** Accordi I–IV–V–I nella tonalità di [tonic]. In minore sono i–iv–V–i: il V resta maggiore e riporta a casa. */
fun cadence(tonic: Int, mode: Mode = Mode.MAJOR): Score {
    val (third, sixth) = listOf(2, 5).map { scale(it, mode) }
    val chords = listOf(
        0 to listOf(0, third, 7),
        5 to listOf(0, 5, sixth),
        7 to listOf(-1, 2, 7),
        0 to listOf(0, third, 7),
    )
    val beat = 0.55
    return Score(chords.flatMapIndexed { i, (root, voices) ->
        val length = if (i == chords.lastIndex) 0.95 else beat
        val bass = tonic + root - if (tonic + root - 12 > 54) 24 else 12
        val all = voices.map { tonic + it to 0.42f } + (bass to 0.55f)
        all.map { (midi, gain) -> SoundEvent(i * beat, length, midi, gain) }
    })
}

/** Una melodia tonale: note brevi, l'ultima più lunga. */
fun phrase(notes: List<Int>, cues: List<Int?> = notes.map { null }): Score =
    Score(notes.mapIndexed { i, midi ->
        SoundEvent(i * 0.5, if (i == notes.lastIndex) 1.0 else 0.5, midi, cue = cues[i])
    })

/** Nota tenuta in sottofondo per tutta la durata indicata, ribattuta prima che si spenga. */
fun drone(midi: Int, seconds: Double): Score {
    val length = 2.0
    val times = generateSequence(0.0) { it + length }.takeWhile { it < seconds }
    return Score(times.map { SoundEvent(it, minOf(length, seconds - it), midi, 0.25f) }.toList())
}

/** Cammina sulla scala da un gradino a un altro. Il cue è il gradino, 0 = casa. */
fun walk(tonic: Int, from: Int, to: Int, mode: Mode = Mode.MAJOR): Score {
    val steps = if (from >= to) (from downTo to).toList() else (from..to).toList()
    var time = 0.0
    return Score(steps.map { step ->
        val length = if (step == from || step == to) 0.8 else 0.45
        SoundEvent(time, length, tonic + scale(step, mode), cue = step).also { time += length }
    })
}

/** Dal grado indicato si segue la scala fino alla casa più vicina. */
fun walkHome(tonic: Int, from: Degree, mode: Mode = Mode.MAJOR): Score = walk(tonic, from.step, from.homeStep, mode)
