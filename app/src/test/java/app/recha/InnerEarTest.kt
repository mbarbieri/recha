package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.audio.SAMPLE_RATE
import app.recha.audio.loadSamples
import app.recha.exercise.ContinueQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.InTuneQuestion
import app.recha.exercise.Option
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.SingDegreeQuestion
import app.recha.exercise.Track
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.Ask
import app.recha.lesson.GuidedListening
import app.recha.lesson.LessonPlan
import app.recha.lesson.Progress
import app.recha.lesson.SessionPlan
import app.recha.lesson.Theme
import app.recha.music.Degree
import app.recha.music.Instrument
import app.recha.music.cadence
import app.recha.text.plusDays
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** L'orecchio interiore: intonazione, canto dei gradi, melodie immaginate. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InnerEarTest {
    private var day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }
    private val factory = QuestionFactory(Random(5))

    private inline fun <reified Q : Question> each(exercise: Exercise, check: (Int, Q) -> Unit) {
        for (level in exercise.levels.indices.map { it + 1 }) repeat(300) { check(level, factory.question(exercise, level) as Q) }
    }

    @Test fun `la nota si sposta dei centesimi del gradino`() {
        val answers = mutableMapOf<Option, Int>()
        each<InTuneQuestion>(Exercise.IN_TUNE) { level, q ->
            answers[q.answer] = (answers[q.answer] ?: 0) + 1
            val size = listOf(50, 35, 20, 12)[level - 1]
            assertEquals(mapOf(Option.FLAT to -size, Option.TUNED to 0, Option.SHARP to size).getValue(q.answer), q.cents)
            val note = q.sound.events.last()
            assertEquals(Triple(q.tonic + q.degree.semitones, q.cents, Instrument.CLARINET), Triple(note.midi, note.cents, note.instrument))
            assertTrue(q.degree in if (level < 3) Degree.FIRST_FIVE else listOf(Degree.ONE, Degree.TWO, Degree.FOUR, Degree.FIVE))
            // Prima della risposta niente dice quanto è spostata.
            assertTrue(q.sound.events.all { it.cue == null })
            q.options.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (!feedback.correct) assertTrue(feedback.mine!!.events.single().cents != feedback.right!!.events.single().cents)
            }
            assertEquals(q.answer, factory.question(Exercise.IN_TUNE, level, q.answer).answer)
        }
        assertTrue("$answers", answers.values.all { it in 350..450 })
    }

    @Test fun `la differenza si sente davvero nel suono`() {
        val renderer = loadSamples { File("src/main/assets", it).inputStream() }
        fun energy(audio: ShortArray, frequency: Double): Double {
            var re = 0.0
            var im = 0.0
            for (i in 0 until SAMPLE_RATE) {
                val window = 0.5 - 0.5 * cos(2 * PI * i / SAMPLE_RATE)
                re += audio[8000 + i] * window * cos(2 * PI * frequency * i / SAMPLE_RATE)
                im += audio[8000 + i] * window * sin(2 * PI * frequency * i / SAMPLE_RATE)
            }
            return hypot(re, im)
        }
        for (size in listOf(50, 35, 20, 12)) for (option in listOf(Option.FLAT, Option.TUNED, Option.SHARP)) {
            val q = InTuneQuestion(60, Degree.FIVE, option, size)
            val audio = renderer.render(q.note(option))
            val best = (-70..70 step 2).maxBy { energy(audio, 440 * 2.0.pow((67 - 69 + it / 100.0) / 12)) }
            assertTrue("$option $size: $best", abs(best - q.cents) <= 3)
        }
    }

    @Test fun `si canta il grado in qualsiasi ottava`() {
        each<SingDegreeQuestion>(Exercise.SING_DEGREE) { level, q ->
            assertTrue(q.answer in listOf(listOf(Degree.THREE, Degree.FIVE), listOf(Degree.THREE, Degree.FIVE), Degree.FIRST_FIVE - Degree.ONE, Degree.entries - Degree.ONE)[level - 1])
            assertEquals(level == 1, q.shown)
            assertEquals(cadence(q.tonic).duration, q.sound.duration, 1e-9)
            val right = (q.tonic + q.answer.semitones).toDouble()
            for (octave in listOf(-24, -12, 0, 12)) for (off in listOf(-0.4, 0.0, 0.4)) assertTrue(q.check(right + octave + off).correct)
            for (off in listOf(-6.0, -2.0, -1.0, -0.6, 0.6, 1.0, 2.0, 5.0)) {
                val feedback = q.check(right - 12 + off)
                assertFalse(feedback.correct)
                assertEquals(q.answer.semitones, (feedback.right!!.events.last().midi - q.tonic).mod(12))
                assertEquals(0, (feedback.right!!.events.first().midi - q.tonic).mod(12))
            }
            for (midi in 40..76) assertTrue(q.height(midi.toDouble()) in -2.0..10.0)
        }
        val five = SingDegreeQuestion(60, Degree.FIVE, shown = false)
        assertEquals("Hai cantato l’1, la nota di casa.", five.check(48.1).text)
        assertEquals("Hai cantato il 4, che è più in basso.", five.check(53.0).text)
        assertEquals("Hai cantato il 6, che è più in alto.", five.check(57.0).text)
        assertEquals("Hai cantato un po’ più in alto.", five.check(56.0).text)
        // Nel disegno il 7 sta appena sotto l'1, quindi più in basso del 5.
        assertEquals("Hai cantato il 7, che è più in basso.", five.check(59.0).text)
        assertEquals("Dall’1 al 5", five.check(48.0).rightLabel)
    }

    @Test fun `la melodia tace dove va immaginata`() {
        var good = 0
        each<ContinueQuestion>(Exercise.CONTINUE) { level, q ->
            assertEquals(3 + (if (level == 1) 2 else 3) + 1, q.steps.size)
            assertTrue((q.steps + q.end).all { it in 0..7 })
            assertEquals(level < 3, q.numbered)
            val moves = q.steps.zipWithNext { a, b -> abs(b - a) }
            if (level == 1) assertTrue(moves.all { it == 1 })
            else {
                assertEquals(1, moves.count { it == 2 })
                assertTrue(moves.indexOf(2) >= 3 && moves.all { it in 1..2 })
            }
            val melody = q.sound.events.filter { it.cue != null }
            assertEquals(q.steps.indices.toList(), melody.map { it.cue })
            assertEquals(q.imagined.toList(), melody.filter { it.gain == 0f }.map { it.cue })
            if (q.answer == Option.YES) { good++; assertEquals(q.steps.last(), q.end) } else assertTrue(abs(q.end - q.steps.last()) in 1..2)
            q.options.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (!feedback.correct) assertTrue(feedback.right!!.events.all { it.gain > 0f } && feedback.right != feedback.mine)
            }
        }
        assertTrue("$good", good in 400..500)
    }

    private fun plan(seed: Int = 1, skipsSinging: Boolean = false, last: Track = Track.MAIN) =
        LessonPlan(progress.skills(), day, random = Random(seed), extra = setOf(Track.INNER_EAR), last = last, skipsSinging = skipsSinging)

    @Test fun `spento non entra da nessuna parte e acceso si alterna`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 } + Exercise.innerEar)
        repeat(20) { seed ->
            val off = LessonPlan(progress.skills(), day, random = Random(seed))
            assertTrue((off.lesson() + off.challenge()).none { (it as? Ask)?.exercise in Exercise.innerEar })
        }
        progress.reset()
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 })
        assertEquals(Exercise.IN_TUNE, plan().focus)
        assertEquals(Track.MAIN, plan(last = Track.INNER_EAR).focus!!.track)
        assertEquals(listOf(Exercise.IN_TUNE), plan().lesson().filterIsInstance<GuidedListening>().map { it.exercise })
        assertEquals(12, plan().lesson().count { it is Ask })
    }

    @Test fun `le melodie da immaginare aspettano il livello 4`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 } + Exercise.IN_TUNE + Exercise.SING_DEGREE)
        assertEquals(22, plan().openStages[Track.INNER_EAR])
        assertEquals(Track.MAIN, plan().focus!!.track)
        progress.acquireFromTest(Exercise.path.filter { it.stage == 4 })
        assertEquals(23, plan().openStages[Track.INNER_EAR])
        assertEquals(Exercise.CONTINUE, plan().focus)
    }

    @Test fun `chi non canta impara gli altri due e arriva a cento`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 4 })
        progress.innerEar = true
        val random = Random(3)
        var lessons = 0
        while (plan(skipsSinging = true).focus?.track == Track.INNER_EAR) {
            val plan = LessonPlan(progress.skills(), day, random = random, extra = setOf(Track.INNER_EAR), skipsSinging = true)
            val asked = plan.lesson().filterIsInstance<Ask>()
            assertTrue(asked.none { it.exercise.singing })
            asked.forEach { if (!it.aidVisible) progress.record(it.exercise, true); progress.markIntroduced(it.exercise) }
            day = day.plusDays(1)
            assertTrue("$lessons", ++lessons < 40)
        }
        println("Orecchio interiore senza canto dopo $lessons lezioni")
        assertTrue(progress.skill(Exercise.IN_TUNE).acquired && progress.skill(Exercise.CONTINUE).acquired)
        repeat(60) { progress.record(Exercise.IN_TUNE, true); progress.record(Exercise.CONTINUE, true) }
        assertTrue(progress.rating().extras.getValue(Track.INNER_EAR) < 100)
        progress.skipsSinging = true
        assertEquals(100, progress.rating().extras.getValue(Track.INNER_EAR))
    }

    @Test fun `nella sessione quotidiana quattro domande`() {
        progress.acquireFromTest(Exercise.path)
        val extra = plan()
        assertEquals(Track.INNER_EAR to Exercise.IN_TUNE, extra.extraTrack to extra.extraFocus)
        val asked = SessionPlan(progress.skills(), Theme.CHORDS, day, random = Random(1), extra = extra.extraSteps()).steps().filterIsInstance<Ask>()
        assertEquals(12, asked.size)
        assertEquals(4, asked.count { it.exercise in Exercise.innerEar })
    }

    @Test fun `chi aggiorna l'app comincia dalla prima tappa`() {
        progress.startStages()
        assertTrue(Exercise.innerEar.all(progress::isAhead))
        progress.reach(Track.INNER_EAR, 22)
        assertEquals(listOf(Exercise.CONTINUE), Exercise.innerEar.filter(progress::isAhead))
        assertEquals(emptySet<Track>(), progress.extraTracks)
        assertNull(progress.rating().extras[Track.INNER_EAR])
    }
}
