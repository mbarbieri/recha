package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.lesson.AndroidStore
import app.recha.text.plusDays
import app.recha.text.minusDays
import app.recha.exercise.Exercise
import app.recha.exercise.Option
import app.recha.exercise.QuestionFactory
import app.recha.exercise.TileQuestion
import app.recha.lesson.Ask
import app.recha.lesson.Ladder
import app.recha.lesson.LessonPlan
import app.recha.lesson.Progress
import app.recha.lesson.SessionPlan
import app.recha.lesson.Skill
import app.recha.lesson.Theme
import app.recha.lesson.Variation
import app.recha.music.Instrument
import app.recha.music.cadence
import kotlinx.datetime.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DailySessionTest {
    /** Un lunedì. */
    private var day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }

    private fun plan(skills: List<Skill>, theme: Theme = Theme.BASS, seed: Int = 1, skipsTapping: Boolean = false) =
        SessionPlan(skills, theme, day, skipsTapping, Random(seed)).steps().map { it as Ask }

    @Test fun ogniSessioneHaRipassoTemaMisteEMusicaReale() {
        val skills = SessionPlan.trialSkills(day)
        for (theme in Theme.entries) for (seed in 1..20) for (skipsTapping in listOf(true, false)) {
            val steps = plan(skills, theme, seed, skipsTapping)
            assertEquals(12, steps.size)
            assertEquals(listOf(4, 4, 2, 2), steps.groupBy { it.phase }.values.map { it.size })
            assertTrue(steps.drop(4).take(4).all { Theme.of(it.exercise) == theme })
            assertTrue(steps.drop(8).take(2).none { Theme.of(it.exercise) == theme })
            assertEquals(SessionPlan.REAL_MUSIC, steps.takeLast(2).map { it.exercise })
            assertTrue(steps.count { it.exercise == Exercise.TAP } <= 1)
            assertFalse(skipsTapping && steps.any { it.exercise.tapping })
            assertTrue(steps.none { it.exercise.optional })
        }
    }

    @Test fun ilRipassoPartedaCioCheServeDiPiu() {
        val skills = SessionPlan.trialSkills(day).map {
            when (it.exercise) {
                Exercise.PULL -> it.copy(acquired = false, due = null, level = 2)
                Exercise.SAME -> it.copy(due = day.minusDays(1))
                Exercise.CHORDS -> it.copy(lastWrong = true, lastHeard = day)
                Exercise.STEP -> it.copy(lastHeard = day.minusDays(60))
                else -> it.copy(lastHeard = day.minusDays(2))
            }
        }
        repeat(10) { seed ->
            assertEquals(
                listOf(Exercise.PULL, Exercise.SAME, Exercise.CHORDS, Exercise.STEP),
                plan(skills, seed = seed).take(4).map { it.exercise },
            )
        }
    }

    @Test fun unErroreNonTogliLaMusicaReale() {
        val steps = plan(SessionPlan.trialSkills(day))
        val after = LessonPlan.requeue(steps, 0, steps[0].exercise, Option.UP)
        assertEquals(steps.takeLast(2), after.takeLast(2))
        assertEquals(1, after.count { (it as Ask).forced != null })
        // Alla fine non c'è più posto: la domanda sbagliata torna domani nei ripassi.
        assertEquals(steps, LessonPlan.requeue(steps, 9, steps[9].exercise, Option.UP))
    }

    @Test fun laDifficoltaSegueLeRisposte() {
        var ladder = Ladder()
        repeat(2) { ladder = ladder.after(true) }
        assertEquals(1, ladder.step)
        ladder = ladder.after(true)
        assertEquals(Ladder(2), ladder)
        repeat(20) { ladder = ladder.after(true) }
        assertEquals(4, ladder.step)
        assertEquals(Ladder(3), ladder.after(false))
        assertEquals(1, Ladder(1, 2).after(false).step)
        // Chi risponde bene quattro volte su cinque resta a metà scala, senza finire agli estremi.
        val random = Random(4)
        val steps = generateSequence(Ladder()) { it.after(random.nextDouble() < 0.79) }.take(5000).map { it.step }.toList()
        assertTrue(steps.average().toString(), steps.average() in 1.8..3.2)
    }

    @Test fun oltreIlPercorsoLeDomandeSiAllungano() {
        val factory = QuestionFactory(Random(2))
        for (exercise in Exercise.path) repeat(30) {
            for (step in 1..4) {
                val variation = Variation.of(exercise, step, Random(it))
                val question = factory.question(exercise, exercise.required, beyond = variation.beyond)
                assertTrue(question.sound.duration > 0)
                assertEquals(exercise.tapping || step == 1 || step == 3 && exercise.goesBeyond, variation.speed == 1.0)
                if (step == 1) assertFalse(variation.beyond)
            }
        }
        for (exercise in listOf(Exercise.REBUILD, Exercise.DEGREE_MELODY, Exercise.SCALE_MELODY, Exercise.BASS_LINE, Exercise.PROGRESSION)) {
            fun size(beyond: Boolean) = (factory.question(exercise, exercise.required, beyond = beyond) as TileQuestion).answer.size
            assertEquals(size(false) + 1, size(true))
        }
    }

    @Test fun cambiareStrumentoEVelocitaNonCambiaLeNote() {
        val score = cadence(60)
        val fast = score.played(Instrument.GUITAR, 1.25)
        assertEquals(score.events.map { it.midi }, fast.events.map { it.midi })
        assertEquals(score.duration / 1.25, fast.duration, 1e-9)
        assertTrue(fast.events.all { it.instrument == Instrument.GUITAR })
    }

    private fun acquireAll() = progress.acquireFromTest(Exercise.path)

    @Test fun unErroreOltreIlPercorsoNonFaPerdereLAbilita() {
        acquireAll()
        repeat(6) { progress.recordSession(Exercise.CHORDS, true) }
        assertEquals(3, progress.ladder(Theme.CHORDS).step)
        val before = progress.skill(Exercise.CHORDS)
        assertNull(progress.recordSession(Exercise.CHORDS, false))
        val after = progress.skill(Exercise.CHORDS)
        assertEquals(before.level to true, after.level to after.acquired)
        assertEquals(day.plusDays(1), after.due)
        assertFalse(after.lastWrong)
        assertEquals(2, progress.ladder(Theme.CHORDS).step)
        // Gli altri temi non si muovono.
        assertEquals(Ladder(), progress.ladder(Theme.INTERVALS))
    }

    @Test fun unAbilitaCheCalaSiRecuperaSenzaSpostareIlTema() {
        acquireAll()
        repeat(5) { progress.recordSession(Exercise.CHORDS, false) }
        val skill = progress.skill(Exercise.CHORDS)
        assertFalse(skill.acquired)
        assertEquals(Exercise.CHORDS.required - 1, skill.level)
        val ladder = progress.ladder(Theme.CHORDS)
        repeat(3) { progress.recordSession(Exercise.CHORDS, true) }
        assertEquals(ladder, progress.ladder(Theme.CHORDS))
        assertTrue(Exercise.CHORDS in plan(progress.skills()).take(4).map { it.exercise })
    }

    @Test fun ilTemaDuraUnaSettimanaESegueIPuntiDeboli() {
        acquireAll()
        repeat(4) { progress.recordSession(Exercise.CHORDS, it > 1) }
        val first = progress.weekTheme()
        assertFalse(first.chosen)
        day = day.plusDays(6)
        assertEquals(first, progress.weekTheme())
        progress.chooseTheme(Theme.RHYTHM)
        assertEquals(Theme.RHYTHM to true, progress.weekTheme().let { it.theme to it.chosen })
        // La settimana dopo si torna al suggerimento: gli accordi sono andati peggio.
        day = day.plusDays(1)
        assertEquals(Theme.CHORDS to false, progress.weekTheme().let { it.theme to it.chosen })
        // Un tema non torna prima di due settimane.
        day = day.plusDays(7)
        assertFalse(progress.weekTheme().theme in setOf(Theme.CHORDS, Theme.RHYTHM))
    }

    @Test fun ilConfrontoEConQuattroSettimaneFa() {
        acquireAll()
        progress.recordSession(Exercise.CHORDS, true)
        assertNull(progress.themes().getValue(Theme.CHORDS).before)
        day = day.plusDays(28)
        repeat(3) { progress.recordSession(Exercise.CHORDS, true) }
        val chords = progress.themes().getValue(Theme.CHORDS)
        assertEquals(2 to 1, chords.step to chords.before)
        assertNull(progress.themes().getValue(Theme.BASS).before)
    }

    /** Un anno di sessioni: tutto torna con regolarità e nessun tema resta fuori. */
    @Test fun unAnnoDiSessioni() {
        acquireAll()
        val random = Random(3)
        val asked = mutableMapOf<Exercise, MutableList<Int>>()
        val themes = mutableSetOf<Theme>()
        repeat(365) { n ->
            val theme = progress.weekTheme().theme.also(themes::add)
            val steps = SessionPlan(progress.skills(), theme, day, random = random).steps().map { it as Ask }
            assertEquals(12, steps.size)
            steps.forEach {
                asked.getOrPut(it.exercise) { mutableListOf() } += n
                progress.recordSession(it.exercise, random.nextDouble() < 0.85)
            }
            day = day.plusDays(1)
        }
        val longest = asked.mapValues { (_, days) -> (days + 365).zipWithNext { a, b -> b - a }.max() }
        println("ANNO attesa massima ${longest.maxBy { it.value }}, volte ${asked.minBy { it.value.size }.let { it.key to it.value.size }}, acquisite ${progress.skills().count { it.acquired }}")
        assertEquals(Exercise.path.toSet(), asked.keys)
        assertEquals(Theme.entries.toSet(), themes)
        assertTrue(longest.toString(), longest.values.max() <= 45)
    }
}
