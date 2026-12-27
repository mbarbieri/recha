package app.recia.audio

import app.recia.music.Bend
import app.recia.music.Instrument
import app.recia.music.Score
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

const val SAMPLE_RATE = 44_100

/** Trasforma una [Score] in audio, usando le registrazioni dello strumento più vicine a ogni nota. */
class SampleRenderer(private val instruments: Map<Instrument, Map<Int, ShortArray>>) {

    fun render(score: Score): ShortArray {
        val total = ((score.duration + RELEASE + 0.05) * SAMPLE_RATE).roundToInt()
        val mix = FloatArray(total)
        for (event in score.events) {
            if (event.gain == 0f) continue
            if (event.instrument == Instrument.CLICK) {
                addClick(mix, (event.start * SAMPLE_RATE).roundToInt(), event.gain)
                continue
            }
            val samples = instruments.getValue(event.instrument)
            val base = samples.keys.minBy { abs(it - event.midi) }
            val sample = samples.getValue(base)
            val ratio = 2.0.pow((event.midi - base) / 12.0)
            val start = (event.start * SAMPLE_RATE).roundToInt()
            val hold = (event.duration * SAMPLE_RATE).roundToInt()
            val release = (RELEASE * SAMPLE_RATE).roundToInt()
            val length = min(hold + release, total - start)
            var position = 0.0
            for (i in 0 until length) {
                if (position >= sample.size - 2) break
                val index = position.toInt()
                val fraction = (position - index).toFloat()
                val value = sample[index] + (sample[index + 1] - sample[index]) * fraction
                val envelope = if (i < hold) 1f else 1f - (i - hold).toFloat() / release
                mix[start + i] += value * envelope * event.gain * VOLUME
                position += if (event.bend == null) ratio else ratio * 2.0.pow(event.bend.at(i.toDouble() / SAMPLE_RATE) / 12)
            }
        }
        // Se le voci sommate superano il massimo, si abbassa tutto il brano invece di tagliare i picchi.
        val volume = min(1f, PEAK / mix.maxOf { abs(it) })
        return ShortArray(total) { (mix[it] * volume).toInt().toShort() }
    }

    /** Di quanti semitoni la corda è già salita dopo [seconds]. Parte e arriva con dolcezza, come un dito che tira. */
    private fun Bend.at(seconds: Double) = semitones * (0.5 - 0.5 * cos(PI * ((seconds - after) / rise).coerceIn(0.0, 1.0)))

    /** Clic secco, simile a un blocchetto di legno. */
    private fun addClick(mix: FloatArray, start: Int, gain: Float) {
        for (i in 0 until min((CLICK_SECONDS * SAMPLE_RATE).toInt(), mix.size - start)) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = min(1.0, t / 0.001)
            val wave = sin(2 * PI * 1750 * t) + 0.5 * sin(2 * PI * 2630 * t)
            mix[start + i] += (wave * attack * exp(-t / 0.012) * 9000 * gain).toFloat()
        }
    }

    companion object {
        private const val CLICK_SECONDS = 0.08
        private const val RELEASE = 0.12
        private const val VOLUME = 1.6f
        private const val PEAK = 32_000f

        /** Le note registrate: per il pianoforte ogni tre semitoni, per la chitarra elettrica quelle disponibili, per gli altri ogni sei. */
        private fun notes(instrument: Instrument): Iterable<Int> = when (instrument) {
            Instrument.PIANO -> 42..81 step 3
            Instrument.ELECTRIC_GUITAR -> listOf(41, 45, 48, 52, 55, 59, 64, 67, 71, 74, 77)
            else -> 42..84 step 6
        }

        fun load(open: (String) -> InputStream) = SampleRenderer(
            Instrument.PITCHED.associateWith { instrument ->
                notes(instrument).associateWith { midi ->
                    val bytes = open("${instrument.folder}/$midi.pcm").use { it.readBytes() }
                    ShortArray(bytes.size / 2).also {
                        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(it)
                    }
                }
            },
        )
    }
}
