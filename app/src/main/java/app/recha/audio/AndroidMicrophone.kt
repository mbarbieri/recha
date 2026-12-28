package app.recha.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.math.max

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
