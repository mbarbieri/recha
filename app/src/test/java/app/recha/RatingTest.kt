package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.exercise.Track
import app.recha.lesson.AndroidStore
import app.recha.lesson.Backup
import app.recha.lesson.Milestone
import app.recha.lesson.Progress
import app.recha.lesson.Rating
import app.recha.lesson.Theme
import app.recha.text.plusDays
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RatingTest {
    private var day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }
    private val points get() = progress.rating().points

    private fun answer(exercises: List<Exercise>, times: Int, correct: Boolean = true) =
        exercises.forEach { exercise -> repeat(times) { progress.record(exercise, correct) } }

    private fun restore(vararg lines: String) = progress.restore(Backup.parse("Recha 1\n${lines.joinToString("\n")}\nfine")!!)

    @Test fun `si parte da zero e si arriva a mille solo senza errori`() {
        assertEquals(1000, Rating.STAGE_POINTS.sum())
        assertEquals(0, points)
        assertNull(progress.rating().milestone)
        answer(Exercise.path, 60)
        assertEquals(1000, points)
        assertEquals(Milestone.GOLDEN, progress.rating().milestone)
        progress.record(Exercise.SAME, false)
        assertTrue(points in 990..999)
        // Rispondere ancora bene non fa superare il massimo, ma fa dimenticare l'errore.
        answer(listOf(Exercise.SAME), 19)
        assertTrue(points in 990..999)
        answer(listOf(Exercise.SAME), 1)
        assertEquals(1000, points)
    }

    @Test fun `il minimo per superare tutto vale circa 850`() {
        progress.acquireFromTest(Exercise.path)
        assertEquals(17, Rating.PASSED.count { it == '1' })
        assertTrue("$points", points in 843..850)
    }

    @Test fun `una risposta giusta conta di più a una difficoltà più alta`() {
        assertEquals(1 / 80.0, Rating.share(Exercise.SAME, 1, "1"), 1e-9)
        assertEquals(1 / 20.0, Rating.share(Exercise.SAME, 4, "1"), 1e-9)
        // L'ultimo gradino facoltativo non dà punti in più.
        assertEquals(1.0, Rating.share(Exercise.DIRECTION, 5, "1".repeat(20)), 1e-9)
    }

    @Test fun `salire di difficoltà non fa perdere punti`() {
        var before = 0.0
        repeat(40) {
            progress.record(Exercise.SAME, true)
            val now = progress.rating().stages.first().points.toDouble()
            assertTrue(now >= before)
            before = now
        }
    }

    @Test fun `scegliere una difficoltà più alta non dà punti`() {
        progress.chooseLevel(Exercise.TRANSCRIBE, Exercise.TRANSCRIBE.required)
        assertEquals(0, points)
        answer(listOf(Exercise.SAME), 8)
        assertEquals(2, progress.level(Exercise.SAME))
        val before = points
        assertTrue(before > 0)
        progress.chooseLevel(Exercise.SAME, 4)
        assertTrue(points in 1..before)
    }

    @Test fun `saltare un livello con il test non toglie punti`() {
        answer(listOf(Exercise.SAME), 60)
        val before = points
        progress.acquireFromTest(listOf(Exercise.SAME))
        assertEquals(before, points)
    }

    @Test fun `nella sessione sbagliare una domanda più difficile del percorso non toglie punti`() {
        // Il tema diventa più difficile solo con le abilità imparate, che richiedono due giorni.
        repeat(2) { answer(Exercise.path, 50); day = day.plusDays(1) }
        val exercise = Exercise.CHORDS
        repeat(3) { progress.recordSession(exercise, true) }
        assertEquals(2, progress.ladder(Theme.of(exercise)!!).step)
        progress.recordSession(exercise, false)
        assertEquals(1000, points)
        // Il tema è tornato alla difficoltà del percorso: adesso un errore conta.
        progress.recordSession(exercise, false)
        assertTrue(points < 1000)
    }

    @Test fun `i giorni di pausa non tolgono punti`() {
        answer(Exercise.path.take(10), 30)
        val before = points
        day = day.plusDays(200)
        assertEquals(before, points)
    }

    @Test fun `chi non batte il tempo arriva a mille lo stesso`() {
        answer(Exercise.path.filter { !it.tapping }, 60)
        assertTrue(points < 1000)
        progress.skipsTapping = true
        assertEquals(1000, points)
    }

    @Test fun `ogni percorso facoltativo dà fino a cento punti extra, che non contano nei mille`() {
        assertTrue(progress.rating().extras.isEmpty())
        progress.rhythm = true
        assertEquals(mapOf(Track.RHYTHM to 0), progress.rating().extras)
        answer(Exercise.rhythm + Exercise.guitar, 80)
        assertEquals(0, points)
        assertNull(progress.saveRating())
        assertEquals(mapOf(Track.GUITAR to 100, Track.RHYTHM to 100), progress.rating().extras)
        assertEquals(200, progress.rating().extra)
    }

    @Test fun `accendere o spegnere un percorso non toglie punti extra`() {
        answer(Exercise.loops.filter { !it.needsGuitar }, 80)
        answer(Exercise.path.take(5), 60)
        val before = progress.rating()
        assertEquals(100, before.extra)
        progress.loops = true
        progress.guitar = true
        assertEquals(before.extra, progress.rating().extra)
        assertEquals(before.points, points)
        progress.loops = false
        progress.guitar = false
        assertEquals(before.extras, progress.rating().extras)
        // Gli esercizi dei giri alla chitarra compensano gli errori negli altri, ma non si passa il massimo.
        answer(Exercise.loops, 80)
        assertEquals(100, progress.rating().extras[Track.LOOPS])
    }

    @Test fun `un traguardo si festeggia una volta e resta`() {
        answer(Exercise.path.filter { it.stage == 1 }, 60)
        assertNull(progress.saveRating())
        answer(Exercise.path.filter { it.stage == 2 }, 60)
        assertEquals(190, points)
        assertEquals(Milestone.CURIOUS, progress.saveRating())
        assertNull(progress.saveRating())
        answer(Exercise.path.filter { it.stage <= 2 }, 40, correct = false)
        assertEquals(0, points)
        assertNull(progress.saveRating())
        assertEquals(Milestone.CURIOUS, progress.rating().milestone)
    }

    @Test fun `si confronta con l'ultimo giorno di esercizio e con un mese prima`() {
        answer(listOf(Exercise.SAME), 60)
        val first = points
        progress.saveRating()
        assertNull(progress.rating().previous)
        day = day.plusDays(31)
        assertEquals(first, progress.rating().monthAgo?.points)
        answer(listOf(Exercise.DIRECTION), 60)
        progress.saveRating()
        assertEquals(first, progress.rating().previous?.points)
        day = day.plusDays(1)
        assertTrue(progress.rating().previous!!.points > first)
    }

    @Test fun `chi aggiorna l'app ritrova i suoi punti`() {
        // Ultimo gradino, con 18 giuste su 20; poi un gradino intermedio e uno iniziale.
        val history = List(20) { "2027-01-0${1 + it % 3}:${if (it in listOf(4, 9)) 0 else 1}" }.joinToString(",")
        restore("giorni=2027-01-03", "gradino_SAME=4", "storico_SAME=$history", "ripasso_SAME=2027-01-09")
        assertEquals((90 / 7.0 * 18 / 20).toInt(), points)
        restore("giorni=2027-01-03", "gradino_SAME=2", "risposte_SAME=1111")
        // Delle 16 risposte che non si conoscono si suppone che 14 fossero giuste.
        assertEquals((90 / 7.0 * 2 / 4 * Rating.PASSED.drop(4).plus("1111").count { it == '1' } / 20).toInt(), points)
        restore("giorni=2027-01-03", "gradino_SAME=1", "risposte_SAME=1111")
        assertEquals(0, points)
        assertEquals(1, progress.skills().count { it.introduced })
    }

    @Test fun `i traguardi di chi aggiorna non si festeggiano`() {
        restore("giorni=2027-01-03", *Exercise.path.map { "gradino_${it.name}=${it.required}" }.toTypedArray())
        progress.startRating()
        assertEquals(Milestone.FINE, progress.rating().milestone)
        assertNull(progress.saveRating())
    }

    @Test fun `chi comincia adesso festeggia il primo traguardo`() {
        progress.startRating()
        answer(Exercise.path.filter { it.stage <= 2 }, 60)
        assertEquals(Milestone.CURIOUS, progress.saveRating())
    }
}
