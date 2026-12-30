package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.exercise.Option
import app.recha.exercise.QuestionFactory
import app.recha.exercise.SusChords
import app.recha.exercise.SusQuestion
import app.recha.exercise.Track
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Examples
import app.recha.lesson.LessonPlan
import app.recha.lesson.LessonScreen
import app.recha.lesson.Progress
import app.recha.lesson.Study
import app.recha.lesson.Topic
import app.recha.music.Harmony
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
class SusTest {
    private var day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }
    private val factory = QuestionFactory(Random(7))
    private fun question(level: Int, forced: Any? = null) = factory.question(Exercise.SUS, level, forced) as SusQuestion
    private val others = Exercise.guitar - Exercise.SUS
    private val center = mapOf(Option.SUS2 to 2, Option.MAJOR to 4, Option.SUS4 to 5)
    private fun plan() = LessonPlan(progress.skills(), day, random = Random(1), extra = setOf(Track.GUITAR))

    @Test fun `tra una risposta e l'altra cambia una nota sola`() {
        for (level in 1..3) {
            var before: SusQuestion? = null
            repeat(600) {
                val q = question(level)
                assertEquals(if (level == 1) listOf(Option.MAJOR, Option.SUS4) else listOf(Option.SUS2, Option.MAJOR, Option.SUS4), q.options)
                val root = (q.tonic + if (level == 3) q.on.root.semitones else 0).mod(12)
                for (option in q.options) {
                    val notes = q.play(option).events.map { it.midi }
                    assertEquals(root, notes.min().mod(12))
                    assertEquals(setOf(0, center.getValue(option), 7), notes.map { (it - notes.min()).mod(12) }.toSet())
                    assertTrue(notes.all { it in 45..76 })
                }
                val (major, sus) = listOf(Option.MAJOR, Option.SUS4).map { option -> q.play(option).events.map { it.midi }.toSet() }
                assertEquals(1, (major - sus).size)
                assertNotEquals(before?.tonic, q.tonic)
                before = q
            }
        }
    }

    @Test fun `alla seconda difficoltà la cadenza finisce in un'altra posizione`() = repeat(200) {
        val q = question(2, Option.MAJOR)
        val home = q.key.events.filter { it.start >= q.key.events.maxOf { last -> last.start } - 0.1 }.map { it.midi }
        assertNotEquals(q.play(Option.MAJOR).events.map { it.midi }, home)
    }

    @Test fun `nel ritmo conta la terza battuta, e non ripete l'accordo prima`() {
        val asked = List(300) { question(3) }.onEach { q ->
            assertNotEquals(q.middle, q.on)
            assertEquals(listOf(0, 1, 2), q.sound.events.mapNotNull { it.cue }.distinct())
            // Le prime due battute sono sempre maggiori: cambia solo quella della domanda.
            fun opening(option: Option) = q.copy(answer = option).sound.events.filter { it.cue != 2 }
            assertEquals(opening(Option.MAJOR), opening(Option.SUS2))
        }.map { it.on }.toSet()
        assertEquals(setOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT), asked)
    }

    @Test fun `un errore fa risentire i due accordi`() {
        for (level in 1..3) repeat(100) {
            val q = question(level)
            for (given in q.options) {
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (feedback.correct) continue
                assertEquals(q.play(given), feedback.mine)
                assertEquals(q.play(q.answer), feedback.right)
            }
        }
        assertEquals("Giusto, è maggiore!", question(1, Option.MAJOR).check(Option.MAJOR).title)
        assertEquals("Era un sus4", question(1, Option.SUS4).check(Option.MAJOR).title)
        // Il sus2 non c'è alla prima difficoltà.
        repeat(20) { assertNotEquals(Option.SUS2, question(1, Option.SUS2).answer) }
    }

    @Test fun `gli accordi disegnati sono quelli che si sentono`() {
        for (option in listOf(Option.SUS2, Option.MAJOR, Option.SUS4)) assertEquals(SusChords.notes(50, option, inner = false), SusChords.open(option).notes())
    }

    @Test fun `prima di ogni difficoltà si ascolta un esempio per accordo`() {
        val model = AppViewModel(progress, QuestionFactory(Random(3))) { FakePlayer() }
        for (level in 1..3) {
            model.startPractice(Exercise.SUS, level)
            while ((model.screen as LessonScreen).content !is Examples) model.next()
            val names = ((model.screen as LessonScreen).content as Examples).items.map { it.first }
            assertEquals(listOf("sus2: 1, 2 e 5", "Maggiore: 1, 3 e 5", "sus4: 1, 4 e 5").takeLast(if (level == 1) 2 else 3), names)
        }
    }

    @Test fun `chi aveva cento punti extra scende a 94 e li riprende, i mille non cambiano`() {
        (Exercise.path + others).forEach { exercise -> repeat(80) { progress.record(exercise, true) } }
        assertEquals(94, progress.rating().extras[Track.GUITAR])
        assertEquals(1000, progress.rating().points)
        repeat(60) { progress.record(Exercise.SUS, true) }
        assertEquals(100, progress.rating().extras[Track.GUITAR])
        assertEquals(1000, progress.rating().points)
    }

    @Test fun `chi ha già cominciato lo incontra per primo, e le tappe raggiunte restano aperte`() {
        progress.startStages()
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 } + others.filter { it.stage <= 11 })
        progress.reach(Track.GUITAR, 12)
        progress.markIntroduced(Exercise.MODE_COLOR)
        fun guitar() = LessonPlan(progress.skills(), day, random = Random(1), extra = setOf(Track.GUITAR), last = Track.MAIN)
        assertEquals(Exercise.SUS, guitar().focus)
        assertEquals(listOf(Topic.SUS_CHORDS), guitar().lesson().filterIsInstance<Study>().map { it.topic })
        assertTrue(!progress.isAhead(Exercise.MODE_COLOR))
        // I modi mai incontrati aspettano la terza difficoltà.
        progress.markIntroduced(Exercise.SUS)
        progress.setLevel(Exercise.SUS, 2)
        progress.setLevel(Exercise.MODE_COLOR, 2)
        assertNotEquals(Exercise.MODES, guitar().focus)
        progress.setLevel(Exercise.SUS, 3)
        assertEquals(Exercise.MODES, guitar().focus)
    }

    @Test fun `chi è alle note va avanti dopo la prima difficoltà`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 } + others.filter { it.stage == 9 })
        fun focus() = LessonPlan(progress.skills(), day, random = Random(1), extra = setOf(Track.GUITAR), last = Track.MAIN).focus
        assertEquals(Exercise.SUS, focus())
        progress.markIntroduced(Exercise.SUS)
        progress.setLevel(Exercise.SUS, 2)
        assertEquals(Exercise.FIND_NOTE, focus())
    }

    @Test fun `chi ha finito il percorso chitarra lo incontra nella sessione quotidiana`() {
        repeat(2) { (Exercise.path + others).forEach { exercise -> repeat(40) { progress.record(exercise, true) } }; day = day.plusDays(1) }
        assertEquals(Exercise.SUS, plan().extraFocus)
        assertTrue(LessonPlan(progress.skills(), day).extraSteps().isEmpty())
    }
}
