package app.recia.music

/** Una nota da suonare. [cue] dice allo schermo che cosa evidenziare mentre si sente. */
data class SoundEvent(
    val start: Double,
    val duration: Double,
    val midi: Int,
    val gain: Float = 1f,
    val cue: Int? = null,
) {
    val end get() = start + duration
}

data class Score(val events: List<SoundEvent>) {
    val duration get() = events.maxOfOrNull { it.end } ?: 0.0

    fun then(next: Score, gap: Double): Score {
        val offset = duration + gap
        return Score(events + next.events.map { it.copy(start = it.start + offset) })
    }
}

const val NOTE_SECONDS = 0.7

/** Note in fila, tutte allo stesso volume. Il cue è la posizione della nota. */
fun melody(notes: List<Int>, noteSeconds: Double = NOTE_SECONDS, cues: List<Int?> = notes.indices.toList()): Score =
    Score(notes.mapIndexed { i, midi -> SoundEvent(i * noteSeconds, noteSeconds, midi, cue = cues[i]) })

/** Accordi I–IV–V–I nella tonalità di [tonic]. */
fun cadence(tonic: Int): Score {
    val chords = listOf(
        0 to listOf(0, 4, 7),
        5 to listOf(0, 5, 9),
        7 to listOf(-1, 2, 7),
        0 to listOf(0, 4, 7),
    )
    val beat = 0.55
    return Score(chords.flatMapIndexed { i, (root, voices) ->
        val length = if (i == chords.lastIndex) 0.95 else beat
        val bass = tonic + root - if (tonic + root - 12 > 54) 24 else 12
        val all = voices.map { tonic + it to 0.42f } + (bass to 0.55f)
        all.map { (midi, gain) -> SoundEvent(i * beat, length, midi, gain) }
    })
}

/** Dal grado indicato si scende la scala fino a casa. Il cue è il gradino, 0 = casa. */
fun walkHome(tonic: Int, from: Degree): Score {
    var time = 0.0
    val events = (from.step downTo 0).map { step ->
        val length = if (step == from.step || step == 0) 0.8 else 0.45
        SoundEvent(time, length, tonic + MAJOR_STEPS[step], cue = step).also { time += length }
    }
    return Score(events)
}
