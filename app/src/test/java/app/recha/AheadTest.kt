package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.exercise.NumberQuestion
import app.recha.exercise.QuestionFactory
import app.recha.exercise.Track
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Ask
import app.recha.lesson.Asking
import app.recha.lesson.EndScreen
import app.recha.lesson.GuidedListening
import app.recha.lesson.HomeScreen
import app.recha.lesson.LessonPlan
import app.recha.lesson.LessonScreen
import app.recha.lesson.Progress
import app.recha.lesson.Tab
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gli esercizi oltre il livello a cui si è arrivati: si provano, ma non cambiano niente. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it")
class AheadTest {
    private val day = LocalDate(2027, 1, 4)
    private val store = AndroidStore(ApplicationProvider.getApplicationContext<Context>())
    private val progress = Progress(store) { day }

    private fun model() = AppViewModel(progress, QuestionFactory(Random(3))) { FakePlayer() }
    private fun stage(n: Int) = Exercise.path.filter { it.stage == n }
    /** Ciò che si è già incontrato, com'è salvato. */
    private fun known() = progress.skills().filter { it.introduced }
    private fun introduced() = progress.skills().filter { it.introduced }.map { it.exercise }.toSet()

    /** I primi due livelli finiti, due esercizi del terzo cominciati. */
    private fun atLevelThree() {
        progress.markWelcomed()
        progress.markToday()
        (stage(1) + stage(2)).forEach { progress.markIntroduced(it); progress.setLevel(it, it.required); repeat(20) { _ -> progress.record(it, true) } }
        stage(3).take(2).forEach { progress.markIntroduced(it); repeat(3) { _ -> progress.record(it, true) } }
    }

    /** Come salvava una prova la versione 0.44. */
    private fun oldTry(exercise: Exercise) {
        progress.markIntroduced(exercise)
        repeat(7) { progress.record(exercise, it != 2) }
    }

    private fun answerAll(model: AppViewModel) {
        while (model.screen is LessonScreen) {
            val asking = (model.screen as LessonScreen).content as? Asking
            if (asking != null) model.select(asking.question.answer)
            model.next()
        }
    }

    private fun lessons() = (1..40).flatMap { seed ->
        LessonPlan(progress.skills(), day, random = Random(seed), extra = progress.extraTracks).let { it.lesson() + it.challenge() }
    }

    private fun asked() = lessons().mapNotNull { (it as? Ask)?.exercise ?: (it as? GuidedListening)?.exercise }.toSet()

    @Test fun `una prova oltre il livello non cambia niente`() {
        atLevelThree()
        val model = model()
        val before = progress.skills() to progress.rating().points
        val keys = store.keys().filter { it.endsWith("_CHORDS") }
        model.startPractice(Exercise.CHORDS, 2)
        assertTrue((model.screen as LessonScreen).leavingNote.startsWith("È solo una prova"))
        answerAll(model)
        assertTrue((model.screen as EndScreen).notes.any { it.startsWith("È oltre il tuo livello") })
        model.goHome()
        assertEquals(before, progress.skills() to progress.rating().points)
        assertEquals(keys, store.keys().filter { it.endsWith("_CHORDS") })
        assertTrue(asked().all { it.stage <= 3 })
    }

    @Test fun `una prova salvata dalla versione precedente esce da lezioni sfide e punti e resta nei dati`() {
        atLevelThree()
        val clean = progress.rating().points
        oldTry(Exercise.CHORDS)
        assertTrue(Exercise.CHORDS in asked())
        assertTrue(progress.rating().points > clean)
        val saved = store.getString("ultime_CHORDS", null)
        model()
        assertFalse(Exercise.CHORDS in asked())
        assertEquals(clean, progress.rating().points)
        assertEquals(saved, store.getString("ultime_CHORDS", null))
        // Quando ci si arriva torna a valere.
        progress.reach(Track.MAIN, 6)
        assertTrue(Exercise.CHORDS in introduced())
    }

    @Test fun `chi ha saltato livelli con il test non perde niente`() {
        (1..5).forEach { progress.acquireFromTest(stage(it)) }
        progress.markToday()
        oldTry(Exercise.CHORDS)
        val before = known() to progress.rating().points
        model()
        assertEquals(before, known() to progress.rating().points)
        assertTrue(Exercise.CHORDS in introduced())
    }

    @Test fun `il test apre i livelli anche dopo l'aggiornamento`() {
        atLevelThree()
        val model = model()
        (3..4).forEach { progress.acquireFromTest(stage(it)) }
        assertTrue(stage(4).all { progress.skill(it).acquired })
        model.show(Tab.PATH)
        assertFalse(progress.isAhead(stage(5).first()))
        assertTrue(progress.isAhead(stage(6).first()))
    }

    @Test fun `se un'abilità cala i livelli aperti restano aperti`() {
        atLevelThree()
        repeat(10) { progress.record(Exercise.SAME, false) }
        assertFalse(progress.skill(Exercise.SAME).level >= Exercise.SAME.required)
        val before = known()
        val model = model()
        assertEquals(before, known())
        repeat(5) { progress.record(Exercise.DIRECTION, false) }
        model.show(Tab.PATH)
        assertTrue(introduced().containsAll(stage(3).take(2)))
    }

    @Test fun `le lezioni aprono da sole il livello dopo`() {
        progress.markWelcomed()
        val model = model()
        assertTrue(progress.isAhead(Exercise.NUMBER))
        stage(1).forEach { progress.markIntroduced(it); progress.setLevel(it, it.required) }
        model.show(Tab.PATH)
        assertFalse(progress.isAhead(Exercise.NUMBER))
        assertEquals(2, (model.screen as HomeScreen).focus!!.stage)
        assertTrue(progress.isAhead(stage(3).first()))
    }

    @Test fun `le prove oltre il livello non entrano nelle statistiche dei gradi`() {
        progress.markWelcomed()
        val model = model()
        model.startPractice(Exercise.NUMBER, 2)
        while ((model.screen as LessonScreen).content !is Asking) model.next()
        val question = ((model.screen as LessonScreen).content as Asking).question as NumberQuestion
        model.select(question.answer)
        assertTrue(progress.stats().degrees.isEmpty())
    }

    @Test fun `i percorsi facoltativi hanno la stessa regola tappa per tappa`() {
        atLevelThree()
        // Il ritmo si apre dopo il livello 3, la chitarra dopo il 6.
        model()
        assertTrue(progress.isAhead(Exercise.METER))
        (1..3).forEach { progress.acquireFromTest(stage(it)) }
        val model = model()
        assertFalse(progress.isAhead(Exercise.METER))
        assertTrue(progress.isAhead(Exercise.SPLIT))
        assertTrue(progress.isAhead(Exercise.BLUES_SEVENTH))
        model.setRhythm(true)
        model.show(Tab.PATH)
        assertFalse(progress.isAhead(Exercise.METER))
        assertTrue(asked().none { it.stage > 14 })
    }

    @Test fun `a percorso finito niente è oltre il livello`() {
        progress.pathFinished = true
        progress.acquireFromTest(Exercise.path)
        progress.setLevel(Exercise.CHORDS, 1)
        model()
        assertTrue(Exercise.path.none(progress::isAhead))
    }
}
