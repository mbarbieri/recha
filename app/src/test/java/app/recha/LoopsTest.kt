package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.exercise.LoopQuestion
import app.recha.exercise.LoopStartQuestion
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.Track
import app.recha.exercise.WriteLoopQuestion
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.Ask
import app.recha.lesson.GuidedListening
import app.recha.lesson.LessonPlan
import app.recha.lesson.Progress
import app.recha.lesson.SessionPlan
import app.recha.lesson.Theme
import app.recha.music.Chart
import app.recha.music.Harmony
import app.recha.music.Loops
import app.recha.music.cadence
import app.recha.music.from
import kotlin.math.abs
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

/** I giri di accordi delle canzoni, prima tappa: quelli più comuni. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LoopsTest {
    private val day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }
    private val factory = QuestionFactory(Random(5))

    private inline fun <reified Q : Question> each(exercise: Exercise, check: (Int, Q) -> Unit) {
        for (level in 1..3) repeat(300) { check(level, factory.question(exercise, level) as Q) }
    }

    private fun starts(question: Question, tonic: Int) = question.sound.events.filter { it.start > cadence(tonic).duration }

    @Test fun `ogni giro ha accordi diversi uno dopo l'altro`() {
        for (loop in Loops.COMMON + Loops.THIRDS.flatten()) {
            assertEquals(4, loop.size)
            assertTrue("$loop", loop.zipWithNext().all { (a, b) -> a != b })
        }
        assertEquals(Loops.COMMON.size, Loops.COMMON.toSet().size)
        for (level in 1..3) {
            val charts = Chart.all(level)
            assertEquals(charts.size, charts.map { it.chords }.toSet().size)
            assertTrue(charts.size >= 12)
            for (chart in charts) {
                assertTrue("$chart", chart.chords.zipWithNext().all { (a, b) -> a != b })
                assertEquals(if (level == 3) 8 else 4, chart.bars.size)
                assertEquals(if (level == 2) 1 else 0, chart.bars.count { it.size == 2 })
            }
        }
        // Le canzoni si abbinano solo a giri che si possono sentire davvero.
        assertTrue(Loops.SONGS.keys.all { it in Loops.COMMON })
    }

    @Test fun `quale giro si riconosce dall'accordo del gradino`() {
        val answers = mutableMapOf<Int, MutableSet<List<Harmony>>>()
        var moved = 0
        each<LoopQuestion>(Exercise.LOOP) { level, q ->
            answers.getOrPut(level) { mutableSetOf() } += q.answer
            assertEquals(3, q.choices.toSet().size)
            assertTrue(q.answer in q.choices)
            val same = q.choices.map { it.first() }.toSet().size == 1
            when (level) {
                1 -> assertTrue(same && q.choices.map { it[1] }.toSet().size == 3)
                2 -> assertTrue(q.choices.map { it[2] }.toSet().size == 3 && q.choices.map { it.take(2) + it.last() }.toSet().size == 1)
                else -> if (!same) { moved++; assertTrue(q.choices.all { other -> (0..3).any { q.answer.from(it) == other } }) }
            }
            // Dopo la cadenza il giro passa due volte.
            assertEquals((0..3) + (0..3), starts(q, q.tonic).filter { it.cue != null }.groupBy { it.start }.toSortedMap().values.map { it.first().cue }.let { cues -> cues.filterIndexed { i, cue -> i == 0 || cues[i - 1] != cue } })
            q.choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (!feedback.correct) assertEquals(given to q.answer, feedback.mineChords to feedback.rightChords)
            }
            assertEquals(q.answer, factory.question(Exercise.LOOP, level, q.answer).answer)
        }
        assertTrue(moved in 90..210)
        assertTrue("$answers", answers.values.all { it.size >= 8 })
    }

    @Test fun `il basso resta udibile e in primo piano con l'aiuto`() = each<LoopQuestion>(Exercise.LOOP) { _, q ->
        assertTrue(q.sound.events.all { it.midi in QuestionFactory.LOWEST_BASS..81 })
        val loud = q.aidedSound.events.filter { it.cue != null }.groupBy { it.start }.values.mapNotNull { chord -> chord.minBy { it.midi }.takeIf { it.duration > 1.3 } }
        assertTrue(loud.all { it.gain > 0.6f })
    }

    @Test fun `il giro in cerchio parte da un accordo solo`() {
        val asked = mutableMapOf<Int, MutableSet<Harmony>>()
        each<LoopStartQuestion>(Exercise.LOOP_START) { level, q ->
            asked.getOrPut(level) { mutableSetOf() } += q.answer
            assertEquals(q.answer, q.loop.first())
            assertEquals(Loops.CIRCLE.toSet(), q.loop.toSet())
            q.choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                assertEquals(feedback.correct, feedback.song != null)
            }
            assertEquals(q.answer, factory.question(Exercise.LOOP_START, level, q.answer).answer)
        }
        assertEquals(listOf(2, 3, 4), asked.values.map { it.size })
    }

    @Test fun `il giro da scrivere va a tempo`() = each<WriteLoopQuestion>(Exercise.WRITE_LOOP) { level, q ->
        assertEquals(if (level == 3) 4 else 0, q.given.size)
        assertEquals(q.given, q.answer.take(q.given.size))
        val played = q.play(q.answer).events.groupBy { it.cue!! }
        assertEquals(q.answer.indices.toSet(), played.keys)
        // Ogni battuta dura uguale, anche quella con due accordi.
        val at = played.mapValues { (_, notes) -> notes.minOf { it.start } }
        var i = 0
        q.chart.bars.forEachIndexed { bar, chords -> assertTrue(abs(at.getValue(i) - bar * 1.6) < 1e-6); i += chords.size }
        assertTrue(q.check(q.answer).correct)
        assertNull(q.check(q.answer).mine)
        val wrong = q.answer.dropLast(1) + Harmony.MAJOR_KEY.first { it != q.answer.last() }
        val feedback = q.check(wrong)
        assertFalse(feedback.correct)
        // Si riascolta solo ciò che si è scritto.
        assertEquals(q.answer.drop(q.given.size), feedback.rightChords)
        assertEquals(q.given.size, feedback.right!!.events.minOf { it.cue!! })
        assertEquals(q.answer, factory.question(Exercise.WRITE_LOOP, level, q.answer).answer)
    }

    @Test fun `i commenti dicono dove e che cosa`() {
        val loop = LoopQuestion(60, Loops.of("I V vi IV"), emptyList(), strummed = false)
        assertEquals("Il giro è I–V–vi–IV.", loop.check(loop.answer).text)
        assertEquals("With or Without You", loop.check(loop.answer).song!!.title)
        assertEquals("Il secondo accordo era il V, non il vi. Segui il basso.", loop.check(Loops.of("I vi IV V")).text)
        assertEquals("Gli accordi sono gli stessi, ma il giro partiva dal I, non dal vi.", loop.check(Loops.of("vi IV I V")).text)
        assertEquals("Il giro è I–vi–ii–V. È il famoso «giro di do».", Loops.of("I vi ii V").let { loop.copy(answer = it).check(it).text })
        val start = LoopStartQuestion(60, Harmony.SUBMEDIANT, emptyList())
        assertEquals("Il giro è vi–IV–I–V. Il I arriva per terzo.", start.check(Harmony.SUBMEDIANT).text)
        assertEquals("Il I arrivava per terzo: il giro partiva dal vi.", start.check(Harmony.TONIC).text)
        val write = WriteLoopQuestion(60, Chart.of("I | vi | ii | V"), 0)
        assertEquals("Il terzo accordo era il ii, non il IV. Gli altri sono giusti.", write.check(Loops.of("I vi IV V")).text)
        val eight = WriteLoopQuestion(60, Chart(Loops.of("I V vi IV I V IV I").map(::listOf)), 4)
        assertEquals("L’ottavo accordo era il I, non il V. Gli altri sono giusti.", eight.check(Loops.of("I V vi IV I V IV V")).text)
    }

    private fun plan(vararg extra: Track, last: Track = Track.MAIN, seed: Int = 1) =
        LessonPlan(progress.skills(), day, random = Random(seed), extra = extra.toSet(), last = last)

    @Test fun `i giri aspettano il loro turno`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 7 })
        fun turns(vararg extra: Track): List<Track> {
            var last = Track.MAIN
            return List(4) { plan(*extra, last = last).focus!!.track.also { last = it } }
        }
        assertEquals(listOf(Track.LOOPS, Track.MAIN, Track.LOOPS, Track.MAIN), turns(Track.LOOPS))
        assertEquals(listOf(Track.GUITAR, Track.RHYTHM, Track.LOOPS, Track.MAIN), turns(Track.GUITAR, Track.RHYTHM, Track.LOOPS))
        repeat(20) { seed -> assertTrue((plan(seed = seed).lesson() + plan(seed = seed).challenge()).none { (it as? Ask)?.exercise in Exercise.loops }) }
        val lesson = plan(Track.LOOPS).lesson()
        assertEquals(12, lesson.count { it is Ask })
        assertEquals(listOf(Exercise.LOOP), lesson.filterIsInstance<GuidedListening>().map { it.exercise })
    }

    @Test fun `nella sessione quotidiana ci sono quattro domande sui giri`() {
        progress.acquireFromTest(Exercise.path)
        for (seed in 1..10) for (theme in Theme.entries) {
            val extra = plan(Track.LOOPS, seed = seed).extraSteps()
            val steps = SessionPlan(progress.skills(), theme, day, random = Random(seed), extra = extra).steps().filterIsInstance<Ask>()
            assertEquals(12, steps.size)
            assertEquals(4, steps.count { it.exercise in Exercise.loops })
        }
    }

    @Test fun `il punteggio dei giri e a parte`() {
        repeat(80) { Exercise.loops.forEach { exercise -> progress.record(exercise, true) } }
        assertEquals(0, progress.rating().points)
        assertTrue(progress.rating().extras.isEmpty())
        progress.loops = true
        assertEquals(mapOf(Track.LOOPS to 1000), progress.rating().extras)
    }
}
