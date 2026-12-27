package app.recia

import app.recia.audio.PianoRenderer
import app.recia.audio.SAMPLE_RATE
import app.recia.exercise.QuestionFactory
import app.recia.exercise.RANGE
import app.recia.music.cadence
import app.recia.music.melody
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class PianoRendererTest {
    private val renderer = PianoRenderer.load { File("src/main/assets", it).inputStream() }

    private fun energy(audio: ShortArray, frequency: Double): Double {
        val from = SAMPLE_RATE / 10
        val size = SAMPLE_RATE
        var re = 0.0
        var im = 0.0
        for (i in 0 until size) {
            val window = 0.5 - 0.5 * cos(2 * PI * i / size)
            val angle = 2 * PI * frequency * i / SAMPLE_RATE
            re += audio[from + i] * window * cos(angle)
            im += audio[from + i] * window * sin(angle)
        }
        return hypot(re, im)
    }

    @Test fun `ogni nota e intonata e ha lo stesso volume`() {
        val levels = RANGE.map { midi ->
            val audio = renderer.render(melody(listOf(midi), noteSeconds = 1.4))
            val expected = 440 * 2.0.pow((midi - 69) / 12.0)
            // Il massimo tra -30 e +30 centesimi deve cadere entro 5 centesimi dalla nota.
            val best = (-30..30 step 5).maxBy { energy(audio, expected * 2.0.pow(it / 1200.0)) }
            assertTrue("nota $midi: scarto $best centesimi", abs(best) <= 5)
            val part = audio.take((0.7 * SAMPLE_RATE).toInt())
            20 * log10(sqrt(part.sumOf { it.toDouble() * it } / part.size) / 32768)
        }
        println("volume in dB: min ${levels.min()}, max ${levels.max()}")
        assertTrue(levels.max() - levels.min() < 1.5)
    }

    @Test fun `gli accordi non distorcono e l'audio finisce in silenzio`() {
        for (tonic in QuestionFactory.TONICS) {
            val audio = renderer.render(cadence(tonic))
            val peak = audio.maxOf { abs(it.toInt()) }
            assertTrue("tonica $tonic: picco $peak", peak in 8000..32000)
            assertTrue(audio.takeLast(500).all { abs(it.toInt()) < 40 })
        }
    }
}
