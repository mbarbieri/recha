package app.recha.audio

import app.recha.music.Bend
import app.recha.music.Instrument
import app.recha.music.Score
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
    private val loops = mutableMapOf<Int, Int>()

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
            val ratio = 2.0.pow((event.midi - base + event.cents / 100.0) / 12)
            val start = (event.start * SAMPLE_RATE).roundToInt()
            val hold = (event.duration * SAMPLE_RATE).roundToInt()
            val release = (RELEASE * SAMPLE_RATE).roundToInt()
            val length = min(hold + release, total - start)
            // Il suono del clarinetto è costante: se la nota dura più della registrazione se ne ripete un pezzo.
            val loop = if (event.instrument == Instrument.CLARINET && length * ratio > LOOP_END) loops.getOrPut(base) { loopLength(sample) } else 0
            var position = 0.0
            for (i in 0 until length) {
                if (loop > 0 && position >= LOOP_END) position -= loop
                if (position >= sample.size - 2) break
                var value = sample.at(position)
                if (loop > 0 && position > LOOP_END - LOOP_FADE) {
                    val next = ((position - (LOOP_END - LOOP_FADE)) / LOOP_FADE).toFloat()
                    value = value * (1 - next) + sample.at(position - loop) * next
                }
                val envelope = if (i < hold) 1f else 1f - (i - hold).toFloat() / release
                mix[start + i] += value * envelope * event.gain * VOLUME
                position += if (event.bend == null) ratio else ratio * 2.0.pow(event.bend.at(i.toDouble() / SAMPLE_RATE) / 12)
            }
        }
        // Se le voci sommate superano il massimo, si abbassa tutto il brano invece di tagliare i picchi.
        val volume = min(1f, PEAK / mix.maxOf { abs(it) })
        return ShortArray(total) { (mix[it] * volume).toInt().toShort() }
    }

    private fun ShortArray.at(position: Double): Float {
        val index = position.toInt()
        return this[index] + (this[index + 1] - this[index]) * (position - index).toFloat()
    }

    /** Quanto è lungo il pezzo da ripetere, circa un secondo: quello in cui l'onda torna più simile, così la giunta non si sente. */
    private fun loopLength(sample: ShortArray): Int = (LOOP_LENGTH - LOOP_SEARCH..LOOP_LENGTH + LOOP_SEARCH).minBy { length ->
        (LOOP_END - LOOP_FADE until LOOP_END step 3).sumOf { i -> (sample[i] - sample[i - length]).toDouble().pow(2) }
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

        /** In campioni: le registrazioni durano 2,8 secondi e si spengono nell'ultimo mezzo secondo. */
        private const val LOOP_END = 92_000
        private const val LOOP_FADE = 2_000
        private const val LOOP_LENGTH = 44_000
        private const val LOOP_SEARCH = 500

        /** Le note registrate: per il pianoforte ogni tre semitoni, per la chitarra elettrica quelle disponibili, per gli altri ogni sei. */
        fun notes(instrument: Instrument): Iterable<Int> = when (instrument) {
            Instrument.PIANO -> 42..81 step 3
            Instrument.ELECTRIC_GUITAR -> listOf(41, 45, 48, 52, 55, 59, 64, 67, 71, 74, 77)
            else -> 42..84 step 6
        }
    }
}
