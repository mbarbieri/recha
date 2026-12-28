package app.recha.audio

import app.recha.Bridge
import kotlin.coroutines.resume
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import org.khronos.webgl.Float32Array
import org.khronos.webgl.get

class WebMicrophone : Microphone {
    override fun pitches(): Flow<Double?> = flow {
        try {
            if (!open()) return@flow
            val input = Float32Array(PitchDetector.SIZE)
            val window = ShortArray(PitchDetector.SIZE)
            while (currentCoroutineContext().isActive) {
                Bridge.readMicrophone(input)
                for (i in window.indices) window[i] = (input[i] * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                emit(PitchDetector.detect(window))
                delay(MEASURE_MILLIS)
            }
        } finally {
            Bridge.closeMicrophone()
        }
    }

    companion object {
        /** Circa 40 misure al secondo, come su Android. */
        private const val MEASURE_MILLIS = 20L

        /** Apre il microfono, chiedendo il permesso se serve. */
        suspend fun open(): Boolean = suspendCancellableCoroutine { waiting ->
            Bridge.openMicrophone { allowed -> if (waiting.isActive) waiting.resume(allowed) else Bridge.closeMicrophone() }
        }
    }
}
