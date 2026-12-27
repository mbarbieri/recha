package app.recia.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.sqrt

/** Ascolta la voce e ne dà l'altezza. L'audio non viene né salvato né inviato. */
fun interface Microphone {
    /** Altezza in semitoni MIDI circa 40 volte al secondo, null quando non si canta. */
    fun pitches(): Flow<Double?>

    companion object {
        val none = Microphone { emptyFlow() }
    }
}

class AndroidMicrophone : Microphone {
    // Il permesso si chiede prima di aprire l'esercizio; senza, il flusso resta vuoto.
    @SuppressLint("MissingPermission")
    override fun pitches(): Flow<Double?> = flow {
        val channel = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val bytes = max(AudioRecord.getMinBufferSize(SAMPLE_RATE, channel, encoding), PitchDetector.SIZE * 4)
        val record = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE, channel, encoding, bytes)
        } catch (_: SecurityException) {
            return@flow
        } catch (_: IllegalArgumentException) {
            return@flow
        }
        try {
            if (record.state != AudioRecord.STATE_INITIALIZED) return@flow
            record.startRecording()
            val window = ShortArray(PitchDetector.SIZE)
            val hop = ShortArray(HOP)
            while (currentCoroutineContext().isActive) {
                var count = 0
                while (count < HOP) {
                    val read = record.read(hop, count, HOP - count)
                    if (read <= 0) return@flow
                    count += read
                }
                window.copyInto(window, 0, HOP)
                hop.copyInto(window, window.size - HOP)
                emit(PitchDetector.detect(window))
            }
        } finally {
            record.release()
        }
    }.flowOn(Dispatchers.IO)

    private companion object {
        const val HOP = 1024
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
