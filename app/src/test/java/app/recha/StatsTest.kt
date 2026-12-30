package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.lesson.AndroidStore
import app.recha.lesson.Backup
import app.recha.lesson.MixUp
import app.recha.lesson.PastRating
import app.recha.lesson.Progress
import app.recha.lesson.Stats
import app.recha.music.Degree
import app.recha.text.plusDays
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StatsTest {
    private val monday = LocalDate(2027, 1, 4)
    private var day = monday
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }

    private fun days(vararg offsets: Int) = offsets.map(monday::plusDays).toSet()

    @Test fun `la serie più lunga ammette un riposo ogni sette giorni`() {
        assertEquals(0, Stats.longestStreak(emptySet()))
        assertEquals(1, Stats.longestStreak(days(0)))
        assertEquals(3, Stats.longestStreak(days(0, 1, 3)))
        // Due giorni saltati di fila interrompono.
        assertEquals(2, Stats.longestStreak(days(0, 1, 4)))
        // Due riposi a meno di sette giorni: la serie riparte dopo il primo.
        assertEquals(4, Stats.longestStreak(days(0, 1, 3, 4, 6, 7)))
        // A sette giorni esatti vanno bene tutti e due.
        assertEquals(9, Stats.longestStreak(days(0, 1, 3, 4, 5, 6, 7, 8, 10)))
    }

    @Test fun `la serie più lunga è la massima tra quelle di ogni giorno`() {
        val random = Random(5)
        repeat(20) {
            progress.reset()
            var longest = 0
            repeat(60) { i ->
                day = monday.plusDays(i)
                if (random.nextInt(6) > 0) progress.markToday()
                longest = maxOf(longest, progress.streak())
                assertEquals(longest, progress.stats().longestStreak)
            }
        }
    }

    @Test fun `le lezioni partono dai giorni di esercizio e poi si contano`() {
        assertEquals(0, progress.stats().lessons)
        progress.restore(Backup.parse("Recha 1\ngiorni=2027-01-01,2027-01-02,2027-01-03\nfine")!!)
        assertEquals(3, progress.stats().lessons)
        repeat(2) { progress.markToday(); progress.countFinished() }
        assertEquals(5, progress.stats().lessons)
        // Una sfida segna la giornata, ma non è una lezione.
        day = day.plusDays(1)
        progress.markToday()
        assertEquals(5, progress.stats().lessons)
        assertEquals(5, progress.stats().days)
    }

    @Test fun `i punteggi dei giorni passati ci sono già`() {
        progress.restore(Backup.parse("Recha 1\nbravura_2027-01-02=120\nbravura_2026-12-28=90\nbravura_massima=120\nfine")!!)
        assertEquals(listOf(PastRating(LocalDate(2026, 12, 28), 90), PastRating(LocalDate(2027, 1, 2), 120)), progress.stats().ratings)
    }

    @Test fun `di ogni grado contano le ultime venti risposte`() {
        repeat(5) { progress.recordDegree(Degree.FOUR, Degree.THREE) }
        repeat(18) { progress.recordDegree(Degree.FOUR, Degree.FOUR) }
        repeat(2) { progress.recordDegree(Degree.THREE, Degree.FOUR) }
        progress.recordDegree(Degree.ONE, Degree.FIVE)
        val stats = progress.stats()
        assertEquals(listOf(Degree.ONE to 0, Degree.THREE to 0, Degree.FOUR to 18), stats.degrees.map { it.degree to it.right })
        // Contano nei due versi; uno scambio solo no.
        assertEquals(listOf(MixUp(Degree.THREE, Degree.FOUR, 4)), stats.mixUps)
    }

    @Test fun `si sa con quale livello arrivano i gradi che mancano`() {
        progress.markIntroduced(Exercise.NUMBER)
        assertEquals(mapOf(3 to listOf(Degree.TWO, Degree.FOUR), 4 to listOf(Degree.SIX, Degree.SEVEN)), progress.stats().later)
        progress.acquireFromTest(Exercise.path)
        assertTrue(progress.stats().later.isEmpty())
    }
}
