package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.exercise.NumberQuestion
import app.recha.exercise.QuestionFactory
import app.recha.exercise.Track
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.lesson.GuidedListening
import app.recha.lesson.LessonPlan
import app.recha.lesson.LessonScreen
import app.recha.lesson.Progress
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Non si va avanti con troppi buchi, e nessuna novità si chiede prima di averla presentata. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it")
class GapsTest {
    private val day = LocalDate(2027, 1, 4)
    private val store = AndroidStore(ApplicationProvider.getApplicationContext<Context>())
    private val progress = Progress(store) { day }
    private val first = Exercise.path.filter { it.stage == 1 }

    private fun plan(seed: Int = 1) = LessonPlan(progress.skills(), day, random = Random(seed))
    private fun pass(exercise: Exercise) { progress.markIntroduced(exercise); progress.setLevel(exercise, exercise.required) }
    private fun stop(exercise: Exercise) { progress.markIntroduced(exercise); repeat(3) { progress.countLesson(exercise) } }

    @Test fun `con due esercizi fermi il livello dopo si apre, con tre no`() {
        first.drop(2).forEach(::pass)
        first.take(2).forEach(::stop)
        assertEquals(Exercise.RESOLVED, plan().focus)
        stop(first[2].also { progress.setLevel(it, 1) })
        assertEquals(1, plan().focus!!.stage)
        assertEquals(1, plan().openStages.values.single())
    }

    @Test fun `tra gli esercizi fermi si fa a turno`() {
        first.forEach(::stop)
        val focused = List(first.size) { plan().focus!!.also(progress::countLesson) }
        assertEquals(first.toSet(), focused.toSet())
        // Chi è fermo riascolta gli esempi, anche ai gradini dopo il primo.
        first.forEach { progress.setLevel(it, 2); stop(it) }
        assertTrue(plan().lesson().any { it is GuidedListening })
    }

    @Test fun `un livello già cominciato si continua`() {
        first.forEach(::stop)
        progress.markIntroduced(Exercise.RESOLVED)
        progress.setLevel(Exercise.RESOLVED, 2)
        assertEquals(Exercise.FIND_HOME, plan().focus)
    }

    private fun riseTo(exercise: Exercise) {
        progress.markIntroduced(exercise)
        repeat(8) { progress.record(exercise, true) }
        assertEquals(2, progress.level(exercise))
    }

    @Test fun `la novità del secondo gradino si presenta prima di chiederla`() {
        first.forEach(::pass)
        listOf(Exercise.RESOLVED, Exercise.FIND_HOME, Exercise.HOME_OR_NOT).forEach(::pass)
        riseTo(Exercise.NUMBER)
        assertTrue(progress.skill(Exercise.NUMBER).unheard)
        assertEquals(1, progress.askedLevel(Exercise.NUMBER))
        // Le risposte di adesso non contano per il secondo gradino.
        repeat(12) { progress.record(Exercise.NUMBER, false, asked = 1) }
        assertEquals(2, progress.level(Exercise.NUMBER))
        // Passa davanti all'esercizio mai incontrato.
        assertEquals(Exercise.NUMBER, plan().focus)

        val model = AppViewModel(progress, QuestionFactory(Random(3))) { FakePlayer() }
        model.startLesson()
        var heard = false
        while (model.screen is LessonScreen) {
            val content = (model.screen as LessonScreen).content
            if (content is Asking) {
                if (content.question.exercise == Exercise.NUMBER) assertEquals(if (heard) 3 else 2, (content.question as NumberQuestion).choices.size)
                model.select(content.question.answer)
            } else if (!progress.skill(Exercise.NUMBER).unheard) heard = true
            model.next()
        }
        assertTrue(heard)
        assertEquals(Exercise.REBUILD, plan().focus)
    }

    @Test fun `chi aveva già risposto al secondo gradino continua da lì`() {
        riseTo(Exercise.CHORDS)
        store.edit { putString("risposte_CHORDS", "101") }
        assertFalse(progress.skill(Exercise.CHORDS).unheard)
        assertEquals(2, progress.askedLevel(Exercise.CHORDS))
    }

    @Test fun `a percorso finito o scendendo dal terzo non si aspetta una presentazione`() {
        riseTo(Exercise.CHORDS)
        progress.pathFinished = true
        assertEquals(2, progress.askedLevel(Exercise.CHORDS))
        progress.pathFinished = false
        progress.setLevel(Exercise.DEGREES, 3)
        repeat(5) { progress.record(Exercise.DEGREES, false) }
        assertEquals(2, progress.level(Exercise.DEGREES))
        assertEquals(2, progress.askedLevel(Exercise.DEGREES))
    }

    @Test fun `scegliendo il secondo gradino dal Percorso si ascolta la novità e si resta lì`() {
        progress.startStages()
        progress.reach(Track.MAIN, 2)
        progress.markIntroduced(Exercise.NUMBER)
        val model = AppViewModel(progress, QuestionFactory(Random(3))) { FakePlayer() }
        model.startPractice(Exercise.NUMBER, 2)
        assertTrue((model.screen as LessonScreen).content !is Asking)
        model.next()
        repeat(3) {
            val asking = (model.screen as LessonScreen).content as Asking
            assertEquals(3, (asking.question as NumberQuestion).choices.size)
            model.select(asking.question.answer)
            model.next()
        }
        assertFalse(progress.skill(Exercise.NUMBER).unheard)
        assertTrue("presentato_NUMBER=true" in progress.backup().text)
    }

    @Test fun `l'ordine dei livelli 5 e 6`() {
        assertEquals(listOf(Exercise.WIDER, Exercise.INTERVALS_IN_KEY, Exercise.INTERVALS_UP), Exercise.path.filter { it.stage == 5 }.take(3))
        assertEquals(listOf(Exercise.CHORDS, Exercise.BASS_LINE, Exercise.PROGRESSION, Exercise.CHORD_NOTE), Exercise.path.filter { it.stage == 6 }.takeLast(4))
    }
}
