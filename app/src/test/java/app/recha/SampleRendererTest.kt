package app.recha

import app.recha.audio.SampleRenderer
import app.recha.audio.PitchDetector
import app.recha.audio.SAMPLE_RATE
import app.recha.exercise.Exercise
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RANGE
import app.recha.music.Instrument
import app.recha.music.cadence
import app.recha.music.melody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
import kotlin.random.Random

class SampleRendererTest {
    private val renderer = SampleRenderer.load { File("src/main/assets", it).inputStream() }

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

    @Test fun `i brani di ritmo e le melodie con sottofondo non distorcono`() {
        val factory = QuestionFactory(Random(2))
        repeat(12) {
            for (exercise in listOf(Exercise.ON_BEAT, Exercise.FIND_HOME)) {
                val peak = renderer.render(factory.question(exercise, 1).aidedSound).maxOf { abs(it.toInt()) }
                assertTrue("$exercise: picco $peak", peak in 8000..32000)
            }
        }
    }

    @Test fun `gli accordi e la musica dei livelli 6, 7 e 8 e del blues non distorcono`() {
        val factory = QuestionFactory(Random(2))
        for (exercise in Exercise.entries.filter { it.stage >= 6 }) for (level in 1..3) repeat(6) {
            val peak = renderer.render(factory.question(exercise, level).aidedSound).maxOf { abs(it.toInt()) }
            assertTrue("$exercise $level: picco $peak", peak in 8000..32000)
        }
    }

    @Test fun `anche gli altri strumenti sono intonati e non distorcono`() {
        val factory = QuestionFactory(Random(2))
        for (instrument in Instrument.PITCHED - Instrument.PIANO) {
            for (midi in RANGE.first..RANGE.last step 3) {
                val audio = renderer.render(melody(listOf(midi), noteSeconds = 1.4).played(instrument, 1.0))
                val expected = 440 * 2.0.pow((midi - 69) / 12.0)
                val best = (-30..30 step 5).maxBy { energy(audio, expected * 2.0.pow(it / 1200.0)) }
                assertTrue("$instrument $midi: scarto $best centesimi", abs(best) <= 5)
            }
            for (exercise in Exercise.path.filter { it.stage >= 6 || it.stage == 2 }) repeat(3) {
                val score = factory.question(exercise, exercise.required, beyond = true).sound
                val peak = renderer.render(score.played(instrument, 1.0)).maxOf { abs(it.toInt()) }
                assertTrue("$instrument $exercise: picco $peak", peak in 5000..32500)
            }
        }
    }

    @Test fun `il microfono riconosce l'altezza delle note e il silenzio`() {
        for (midi in 45..76) {
            val audio = renderer.render(melody(listOf(midi), noteSeconds = 1.0))
            val window = audio.copyOfRange(8000, 8000 + PitchDetector.SIZE)
            assertEquals(midi.toDouble(), PitchDetector.detect(window)!!, 0.2)
        }
        assertNull(PitchDetector.detect(ShortArray(PitchDetector.SIZE)))
        val noise = Random(1)
        assertNull(PitchDetector.detect(ShortArray(PitchDetector.SIZE) { noise.nextInt(-8000, 8000).toShort() }))
    }
}
