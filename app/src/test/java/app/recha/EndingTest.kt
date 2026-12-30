package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.EndingQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.Option
import app.recha.exercise.QuestionFactory
import app.recha.exercise.Track
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Examples
import app.recha.lesson.GuidedListening
import app.recha.lesson.HomeScreen
import app.recha.lesson.LessonPlan
import app.recha.lesson.LessonScreen
import app.recha.lesson.Progress
import app.recha.lesson.Study
import app.recha.lesson.Tab
import app.recha.lesson.Topic
import app.recha.music.Harmony
import app.recha.music.label
import app.recha.music.scale
import app.recha.text.plusDays
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it")
class EndingTest {
    private var day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }
    private val factory = QuestionFactory(Random(7))
    private fun question(level: Int, forced: Any? = null) = factory.question(Exercise.ENDING, level, forced) as EndingQuestion
    private val others = Exercise.path - Exercise.ENDING
    private fun model() = AppViewModel(progress, QuestionFactory(Random(3))) { FakePlayer() }
    private val last = mapOf(Option.PERFECT to "V–I", Option.PLAGAL to "IV–I", Option.HALF to "V", Option.DECEPTIVE to "V–vi")

    /** Le note di un accordo della frase, dalla più bassa. */
    private fun EndingQuestion.notes(i: Int, option: Option = answer) = play(option).events.filter { it.cue == i }.map { it.midi }.sorted()

    @Test fun `ogni frase ha quattro accordi e il finale della risposta`() {
        val expected = listOf(listOf(Option.PERFECT, Option.HALF), listOf(Option.PERFECT, Option.HALF, Option.DECEPTIVE), listOf(Option.PERFECT, Option.PLAGAL, Option.HALF, Option.DECEPTIVE))
        for (level in 1..3) {
            val answers = mutableMapOf<Option, Int>()
            var before: EndingQuestion? = null
            repeat(1200) {
                val q = question(level)
                answers.merge(q.answer, 1, Int::plus)
                assertEquals(expected[level - 1], q.options)
                for (option in q.options) {
                    val chords = q.chords(option)
                    assertEquals(4, chords.size)
                    assertEquals(Harmony.TONIC, chords.first())
                    assertTrue(chords.label, chords.label.endsWith("–" + last.getValue(option)))
                    // Nessun accordo si ripete subito, altrimenti sembrerebbero tre.
                    assertTrue(chords.label, chords.zipWithNext().all { (a, b) -> a != b })
                    chords.forEachIndexed { i, harmony ->
                        val notes = q.notes(i, option)
                        assertTrue("$notes", notes.all { it in 43..76 })
                        // La fondamentale è al basso, sotto le altre voci, e c'è sempre la terza.
                        val root = harmony.root
                        assertEquals((q.tonic + root.semitones).mod(12), notes.first().mod(12))
                        val members = listOf(0, 2, 4).map { (q.tonic + scale(root.step + it)).mod(12) }
                        assertTrue(notes.all { it.mod(12) in members })
                        assertTrue(members[1] in notes.map { it.mod(12) })
                        assertTrue(notes.size >= 3)
                    }
                }
                assertNotEquals(before?.chords, q.chords)
                before = q
            }
            assertTrue("$level $answers", answers.values.all { it in 1200 / answers.size - 20..1200 / answers.size + 20 })
        }
    }

    @Test fun `la voce acuta da sola non svela il finale`() {
        val tops = List(4000) { question(3) }.groupBy({ it.answer }, { q -> q.notes(3).last() - q.tonic }).mapValues { (_, all) -> all.groupingBy { it }.eachCount() }
        for (option in listOf(Option.PERFECT, Option.PLAGAL, Option.DECEPTIVE)) {
            assertTrue("$tops", tops.getValue(option).getValue(12) > 100)
            assertTrue("$tops", tops.getValue(option).getValue(4) > 100)
        }
        // Con le stesse voci, tra il I e il vi cambia solo il basso.
        val q = generateSequence { question(3, Option.PERFECT) }.first { it.shared }
        assertEquals(q.notes(3).drop(1), q.notes(3, Option.DECEPTIVE).drop(1))
        assertNotEquals(q.notes(3).first(), q.notes(3, Option.DECEPTIVE).first())
    }

    @Test fun `un errore fa risentire la frase con i due finali`() {
        for (level in 1..3) repeat(200) {
            val q = question(level)
            for (given in q.options) {
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (feedback.correct) continue
                assertEquals(q.play(given), feedback.mine)
                assertEquals(q.play(q.answer), feedback.right)
                assertEquals(q.chords, feedback.rightChords)
                assertEquals(q.chords(given), feedback.mineChords)
            }
        }
        val q = EndingQuestion(60, Harmony.SUBDOMINANT, Option.DECEPTIVE, Option.of(Exercise.ENDING)!!, listOf(0, 2, 4), false)
        assertEquals("Giusto, è una cadenza d’inganno!", q.check(Option.DECEPTIVE).title)
        assertEquals("Era una cadenza d’inganno", q.check(Option.PERFECT).title)
        assertEquals("I–vi–IV–I", q.chords(Option.PLAGAL).label)
        assertEquals("I–IV–ii–V", q.chords(Option.HALF).label)
    }

    @Test fun `un errore ripropone lo stesso finale solo se a quella difficoltà esiste`() {
        repeat(50) {
            assertEquals(Option.PLAGAL, question(3, Option.PLAGAL).answer)
            assertTrue(question(2, Option.PLAGAL).answer != Option.PLAGAL)
        }
    }

    @Test fun `prima di ogni difficoltà si ascolta un esempio per finale`() {
        val model = model()
        for (level in 1..3) {
            model.startPractice(Exercise.ENDING, level)
            while ((model.screen as LessonScreen).content !is Examples) model.next()
            val names = ((model.screen as LessonScreen).content as Examples).items.map { it.first }
            assertEquals(level + 1, names.size)
            assertTrue("$names", names.first().startsWith("Perfetta: I–"))
        }
    }

    @Test fun `chi aveva mille punti scende a 983 e li riprende imparando l'esercizio`() {
        others.forEach { exercise -> repeat(60) { progress.record(exercise, true) } }
        assertEquals(983, progress.rating().points)
        assertEquals(listOf(90, 100, 115, 125, 130, 140, 128, 155), progress.rating().stages.map { it.points })
        repeat(60) { progress.record(Exercise.ENDING, true) }
        assertEquals(1000, progress.rating().points)
    }

    @Test fun `a percorso finito lo presenta la sessione`() {
        progress.markWelcomed()
        repeat(2) { others.forEach { exercise -> repeat(40) { progress.record(exercise, true) } }; progress.markToday(); day = day.plusDays(1) }
        progress.pathFinished = true
        val model = model()
        model.show(Tab.PATH)
        val home = model.screen as HomeScreen
        assertEquals(Exercise.ENDING, home.focus)
        assertTrue(home.loops.available)
        val steps = LessonPlan(progress.skills(), day).extraSteps()
        assertEquals(listOf(Topic.CADENCES), steps.filterIsInstance<Study>().map { it.topic })
        assertEquals(1, steps.count { it is GuidedListening })
    }

    @Test fun `al livello 8 tocca all'esercizio nuovo e i giri restano aperti`() {
        progress.markWelcomed()
        progress.startStages()
        progress.acquireFromTest(others.filter { it.stage <= 7 })
        progress.reach(Track.MAIN, 8)
        progress.reach(Track.LOOPS, Track.LOOPS.stages.first)
        val home = model().screen as HomeScreen
        assertEquals(Exercise.ENDING, home.focus)
        assertTrue(home.loops.available)
        progress.markIntroduced(Exercise.ENDING)
        progress.setLevel(Exercise.ENDING, 3)
        assertEquals(8, LessonPlan(progress.skills(), day).focus!!.stage)
    }
}
