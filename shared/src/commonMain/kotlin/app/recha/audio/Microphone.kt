package app.recha.audio

import kotlin.math.log2
import kotlin.math.sqrt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Ascolta la voce e ne dà l'altezza. L'audio non viene né salvato né inviato. */
fun interface Microphone {
    /** Altezza in semitoni MIDI circa 40 volte al secondo, null quando non si canta. */
    fun pitches(): Flow<Double?>

    companion object {
        val none = Microphone { emptyFlow() }
    }
}

/** Metodo YIN: cerca il periodo per cui il suono somiglia di più a sé stesso. */
object PitchDetector {
    const val SIZE = 2048
    private const val MAX_LAG = 640
    private const val MIN_LAG = 44
    private const val THRESHOLD = 0.15
    private const val QUIET = 150.0

    fun detect(samples: ShortArray): Double? {
        val length = SIZE - MAX_LAG
        if (sqrt(samples.sumOf { it.toDouble() * it } / samples.size) < QUIET) return null
        val difference = DoubleArray(MAX_LAG)
        var running = 0.0
        difference[0] = 1.0
        for (lag in 1 until MAX_LAG) {
            var sum = 0.0
            for (i in 0 until length) {
                val d = (samples[i] - samples[i + lag]).toDouble()
                sum += d * d
            }
            running += sum
            difference[lag] = if (running == 0.0) 1.0 else sum * lag / running
        }
        var lag = (MIN_LAG until MAX_LAG - 1).firstOrNull { difference[it] < THRESHOLD } ?: return null
        while (lag < MAX_LAG - 2 && difference[lag + 1] < difference[lag]) lag++
        // Una parabola tra i punti vicini dà una precisione migliore del singolo campione.
        val (a, b, c) = Triple(difference[lag - 1], difference[lag], difference[lag + 1])
        val shift = (a - 2 * b + c).let { if (it == 0.0) 0.0 else (a - c) / (2 * it) }
        return 69 + 12 * log2(SAMPLE_RATE / (lag + shift) / 440)
    }
}
