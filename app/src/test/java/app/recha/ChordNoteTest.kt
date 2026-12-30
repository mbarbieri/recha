package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.lesson.AndroidStore
import app.recha.exercise.ChordNoteQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.Option
import app.recha.exercise.QuestionFactory
import app.recha.exercise.Track
import app.recha.exercise.check
import app.recha.lesson.AppViewModel
import app.recha.lesson.Ask
import app.recha.lesson.Asking
import app.recha.lesson.Examples
import app.recha.lesson.GuidedListening
import app.recha.lesson.HomeScreen
import app.recha.lesson.LessonPlan
import app.recha.lesson.LessonScreen
import app.recha.lesson.Milestone
import app.recha.lesson.Progress
import app.recha.lesson.Study
import app.recha.lesson.Tab
import app.recha.lesson.Topic
import app.recha.music.Harmony
import app.recha.music.Instrument
import app.recha.music.Voicing
import app.recha.text.plusDays
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it")
class ChordNoteTest {
    private var day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }
    private val factory = QuestionFactory(Random(7))
    private fun question(level: Int, forced: Any? = null) = factory.question(Exercise.CHORD_NOTE, level, forced) as ChordNoteQuestion
    private val others = Exercise.path - Exercise.CHORD_NOTE
    private fun model() = AppViewModel(progress, QuestionFactory(Random(3))) { FakePlayer() }

    @Test fun `la nota è sempre la più acuta e la risposta è il suo ruolo`() {
        for (level in 1..4) {
            val answers = mutableMapOf<Option, Int>()
            repeat(1500) {
                val q = question(level)
                answers.merge(q.answer, 1, Int::plus)
                assertEquals(if (level < 3) listOf(Option.ROOT, Option.THIRD, Option.FIFTH) else listOf(Option.ROOT, Option.THIRD, Option.FIFTH, Option.FOREIGN), q.options)
                assertEquals(level == 4, q.before != null)
                val (guitar, piano) = q.sound.events.partition { it.instrument == Instrument.ELECTRIC_GUITAR }
                assertEquals(if (level == 4) 2 else 1, guitar.size)
                assertEquals(1, guitar.map { it.midi }.toSet().size)
                val note = guitar.first().midi
                // Gli accordi vengono dopo la cadenza.
                assertTrue(piano.filter { it.end > guitar.first().start }.all { it.midi < note })
                assertTrue("$note", note in 60..81)
                assertTrue(piano.all { it.midi >= 43 })
                // Prima della risposta niente si accende.
                assertTrue(q.sound.events.all { it.cue == null })
                val chord = q.chord.upper(q.tonic).map { it % 12 }
                assertEquals(q.answer != Option.FOREIGN, note % 12 in chord)
                if (level == 1) assertEquals(Harmony.TONIC, q.chord.harmony)
                if (level < 4) assertTrue(q.chord.harmony in Harmony.MAIN)
                q.before?.let {
                    assertTrue(it.harmony != q.chord.harmony)
                    assertTrue(note % 12 in it.upper(q.tonic).map { midi -> midi % 12 })
                }
            }
            // Le risposte escono in parti quasi uguali.
            assertTrue("$level $answers", answers.values.all { it in 1500 / answers.size - 20..1500 / answers.size + 20 })
        }
    }

    @Test fun `un errore fa risentire le due note sullo stesso accordo`() {
        for (level in 1..4) repeat(400) {
            val q = question(level)
            for (given in q.options) {
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (feedback.correct) continue
                val top = q.chord.upper(q.tonic).max()
                for ((score, role) in listOf(feedback.mine!! to given, feedback.right!! to q.answer)) {
                    val notes = score.events.filter { it.instrument == Instrument.ELECTRIC_GUITAR }
                    assertEquals(Option.of(Exercise.CHORD_NOTE)!!.indexOf(role), notes.first().cue)
                    assertTrue(notes.first().midi > top)
                    assertTrue(notes.all { it.midi in 55..88 })
                }
                assertEquals(q.answer, q.copy(step = q.stepOf(q.answer)).answer)
                assertEquals(given, q.copy(step = q.stepOf(given)).answer)
                // Una nota estranea scende su una dell'accordo.
                if (q.answer == Option.FOREIGN) assertTrue(feedback.right!!.events.last().cue in 0..2)
            }
        }
    }

    @Test fun `le spiegazioni nominano la nota e l'accordo`() {
        val q = ChordNoteQuestion(60, Voicing.close(Harmony.SUBDOMINANT), 7, Option.of(Exercise.CHORD_NOTE)!!)
        assertEquals("L’1 sul IV è la quinta.", q.check(Option.FIFTH).text)
        assertEquals("Era la quinta", q.check(Option.ROOT).title)
        assertEquals("Sotto c’era l’accordo IV, fatto di 4, 6 e 1. Hai sentito l’1: è la quinta.", q.check(Option.ROOT).text)
        val foreign = q.copy(chord = Voicing.close(Harmony.DOMINANT))
        assertEquals("L’1 non fa parte dell’accordo V.", foreign.check(Option.FOREIGN).text)
        assertEquals("Sotto c’era l’accordo V, fatto di 5, 7 e 2. L’1 non c’è: qui può scendere al 7.", foreign.check(Option.ROOT).text)
    }

    @Test fun `un errore ripropone la stessa risposta solo se a quella difficoltà esiste`() {
        repeat(50) {
            assertEquals(Option.FOREIGN, question(3, Option.FOREIGN).answer)
            assertTrue(question(2, Option.FOREIGN).answer != Option.FOREIGN)
            assertEquals(Option.THIRD, question(1, Option.THIRD).answer)
        }
    }

    @Test fun `prima di ogni difficoltà si ascolta un esempio per risposta`() {
        val model = model()
        for ((level, count) in listOf(1 to 3, 2 to 3, 3 to 4, 4 to 4)) {
            model.startPractice(Exercise.CHORD_NOTE, level)
            while ((model.screen as LessonScreen).content !is Examples) model.next()
            val names = ((model.screen as LessonScreen).content as Examples).items.map { it.first }
            assertEquals(count, names.size)
            if (level == 4) assertEquals(listOf("L’1 sul I: fondamentale", "L’1 sul IV: quinta", "L’1 sul vi: terza", "L’1 sul V: estranea"), names)
        }
    }

    /** Com'è chi ha finito tutto con una versione senza questo esercizio. */
    private fun finishedBefore() {
        progress.markWelcomed()
        repeat(2) { others.forEach { exercise -> repeat(40) { progress.record(exercise, true) } }; progress.markToday(); day = day.plusDays(1) }
        progress.pathFinished = true
    }

    @Test fun `chi aveva mille punti ne perde venti e li riprende imparando l'esercizio`() {
        others.forEach { exercise -> repeat(60) { progress.record(exercise, true) } }
        assertEquals(980, progress.rating().points)
        assertEquals(listOf(90, 100, 115, 125, 130, 120, 145, 155), progress.rating().stages.map { it.points })
        repeat(60) { progress.record(Exercise.CHORD_NOTE, true) }
        assertEquals(1000, progress.rating().points)
        assertEquals(Milestone.GOLDEN, progress.rating().milestone)
    }

    @Test fun `a percorso finito la sessione presenta l'esercizio nuovo e poi lo ripassa`() {
        finishedBefore()
        val model = model()
        model.show(Tab.PATH)
        val home = model.screen as HomeScreen
        assertTrue(home.daily != null)
        assertEquals(Exercise.CHORD_NOTE, home.focus)
        assertTrue(home.guitar.available && home.loops.available)
        val steps = LessonPlan(progress.skills(), day).extraSteps()
        assertEquals(listOf(Topic.CHORD_ROLES), steps.filterIsInstance<Study>().map { it.topic })
        assertEquals(1, steps.count { it is GuidedListening })
        fun session(): List<Exercise> {
            val asked = mutableListOf<Exercise>()
            model.startLesson()
            while (model.screen is LessonScreen) {
                val content = (model.screen as LessonScreen).content
                if (content is Asking) { asked += content.question.exercise; if (content.question.exercise.tapping) Unit else model.select(content.question.answer) }
                model.next()
            }
            day = day.plusDays(1)
            model.goHome()
            return asked
        }
        session().let { asked ->
            assertEquals(12, asked.size)
            assertEquals(4, asked.count { it == Exercise.CHORD_NOTE })
        }
        assertTrue(progress.pathFinished)
        // Finché non è imparato torna in ogni sessione.
        repeat(5) { assertTrue(Exercise.CHORD_NOTE in session()) }
        var days = 0
        while (!progress.skill(Exercise.CHORD_NOTE).acquired) { session(); assertTrue(++days < 12) }
        println("ESERCIZIO NUOVO imparato in ${days + 6} sessioni")
    }

    @Test fun `con un percorso facoltativo acceso l'esercizio nuovo si alterna`() {
        finishedBefore()
        progress.rhythm = true
        progress.acquireFromTest(Exercise.rhythm)
        val model = model()
        val tracks = List(4) {
            model.goHome()
            val today = (model.screen as HomeScreen).focus
            model.startLesson()
            while (model.screen is LessonScreen) {
                val content = (model.screen as LessonScreen).content
                if (content is Asking && !content.question.exercise.tapping) model.select(content.question.answer)
                model.next()
            }
            day = day.plusDays(1)
            today
        }
        assertEquals(listOf(Exercise.CHORD_NOTE, null, Exercise.CHORD_NOTE, null), tracks)
    }

    @Test fun `al livello 7 tocca all'esercizio nuovo ma non si richiude niente`() {
        progress.markWelcomed()
        progress.startStages()
        progress.acquireFromTest(others.filter { it.stage <= 6 })
        progress.reach(Track.MAIN, 7)
        progress.reach(Track.GUITAR, 9)
        val first = Exercise.path.first { it.stage == 7 }
        progress.markIntroduced(first)
        repeat(8) { progress.record(first, true) }
        val points = progress.rating().stages[6].points
        val model = model()
        val home = model.screen as HomeScreen
        assertEquals(Exercise.CHORD_NOTE, home.focus)
        assertEquals(6, home.testStage)
        assertTrue(home.guitar.available)
        assertFalse(home.loops.available)
        assertEquals(2, progress.level(first))
        assertEquals(points, progress.rating().stages[6].points)
        assertTrue((LessonPlan(progress.skills(), day).lesson()).filterIsInstance<Ask>().any { it.exercise == first })
        // Imparato quello, si riprende da dove si era.
        progress.markIntroduced(Exercise.CHORD_NOTE)
        progress.setLevel(Exercise.CHORD_NOTE, 3)
        assertTrue(LessonPlan(progress.skills(), day).focus!!.stage == 7)
    }
}
