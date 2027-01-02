package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.ChordQuestion
import app.recha.exercise.CompleteQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.NumberQuestion
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RebuildQuestion
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Examples
import app.recha.lesson.Guided
import app.recha.lesson.LessonScreen
import app.recha.lesson.Progress
import app.recha.lesson.Topic
import app.recha.music.Degree
import app.recha.music.DegreeNames
import app.recha.music.Harmony
import app.recha.music.Loops
import app.recha.music.Mode
import app.recha.music.Voicing
import app.recha.music.cadence
import app.recha.music.label
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Il minore: i gradi con il bemolle, le melodie e gli accordi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it")
class MinorTest {
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { LocalDate(2027, 1, 4) }
    private val factory = QuestionFactory(Random(7))

    @Test fun `in minore il 3, il 6 e il 7 hanno il bemolle`() {
        assertEquals(listOf("1", "2", "♭3", "4", "5", "♭6", "♭7"), Degree.entries.map(Mode.MINOR.names::short))
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7"), Degree.entries.map(Mode.MAJOR.names::short))
        assertEquals(listOf("il ♭3", "dal ♭3", "al ♭3", "sul ♭3"), Degree.THREE.let { d -> with(DegreeNames.minor) { listOf(withArticle(d), from(d), to(d), on(d)) } })
        assertEquals("l’1", DegreeNames.minor.withArticle(Degree.ONE))
    }

    @Test fun `gli accordi in minore hanno il bemolle come nei giri in maggiore`() {
        assertEquals(listOf("i", "iv", "V", "♭VI", "♭VII"), Harmony.MINOR_KEY.map { it.label })
        assertEquals("♭III", Harmony.MINOR_MEDIANT.label)
        assertEquals(listOf("1", "4", "5", "♭6", "♭7"), Harmony.MINOR_KEY.map { it.rootLabel })
        assertEquals("sul ♭7", Harmony.SUBTONIC.onRoot)
        assertTrue(CompleteQuestion.MINOR.any { it.label == "i–♭VII–♭VI–V" })
        assertEquals("i–iv–v–i", Loops.of("i iv v i", Mode.MINOR).label)
    }

    @Test fun `il v ha il settimo grado della scala, il V lo alza`() {
        fun notes(harmony: Harmony) = Voicing.close(harmony).upper(60).map { it.mod(12) }.toSet()
        assertEquals(setOf(7, 10, 2), notes(Harmony.MINOR_DOMINANT))
        assertEquals(setOf(7, 11, 2), notes(Harmony.DOMINANT))
    }

    @Test fun `la correzione dei gradi nomina il bemolle`() {
        val q = NumberQuestion(60, Degree.THREE, 0, Degree.TRIAD, Exercise.MINOR_DEGREES, Mode.MINOR)
        assertEquals("Giusto, è una terza minore!", q.check(Degree.THREE).title)
        assertEquals("Ha un suono scuro e dolce. È mezzo tono più stretta della terza maggiore.", q.check(Degree.THREE).text)
        assertEquals("Era il ♭3, una terza minore", q.check(Degree.FIVE).title)
        assertEquals("La quinta" to "La terza minore", q.check(Degree.FIVE).let { it.mineLabel to it.rightLabel })
        assertEquals(listOf(60, 63, 60, 63), q.check(Degree.FIVE).right!!.events.map { it.midi })
    }

    @Test fun `le melodie sono nella scala minore e con tre note c'è sempre un grado nuovo`() {
        val new = setOf(Degree.THREE, Degree.SIX, Degree.SEVEN)
        for (level in 1..3) repeat(200) {
            val q = factory.question(Exercise.MINOR_MELODY, level) as RebuildQuestion
            assertEquals(Exercise.MINOR_MELODY, q.exercise)
            assertEquals(level + 2, q.answer.size)
            if (level == 1) assertTrue(q.answer.any { it in new })
            assertEquals(q.answer.map { q.tonic + Mode.MINOR.semitones[it.step] }, q.play(q.answer).events.map { it.midi })
            assertEquals(q.tonic + Mode.MINOR.semitones[6], q.tile(Degree.SEVEN).events.single().midi)
            val opening = cadence(q.tonic, Mode.MINOR).events
            assertEquals(opening.map { it.midi }, q.sound.events.take(opening.size).map { it.midi })
        }
    }

    @Test fun `la correzione delle melodie nomina il bemolle`() {
        val q = RebuildQuestion(60, listOf(Degree.ONE, Degree.THREE, Degree.FIVE), Degree.entries, Exercise.MINOR_MELODY, Mode.MINOR)
        assertEquals("Hai ricostruito 1–♭3–5.", q.check(q.answer).text)
        assertEquals("La seconda nota era il ♭3, non il 2. Le altre sono giuste.", q.check(listOf(Degree.ONE, Degree.TWO, Degree.FIVE)).text)
    }

    @Test fun `gli accordi arrivano dopo la cadenza in minore, tre alla volta e poi tutti`() {
        val expected = listOf(listOf("i", "V", "♭VI"), listOf("iv", "V", "♭VII"), listOf("i", "iv", "V", "♭VI", "♭VII"))
        for (level in 1..3) {
            val heard = List(60) {
                val q = factory.question(Exercise.MINOR_CHORDS, level) as ChordQuestion
                assertEquals(expected[level - 1], q.choices.map { it.label })
                val opening = cadence(q.tonic, Mode.MINOR).events
                assertEquals(opening.map { it.midi }, q.sound.events.take(opening.size).map { it.midi })
                assertTrue(q.sound.events.all { it.midi >= QuestionFactory.LOWEST_BASS })
                q.answer
            }
            assertEquals(expected[level - 1].size, heard.toSet().size)
        }
    }

    @Test fun `la correzione degli accordi dice il basso e l'effetto`() {
        val q = ChordQuestion(60, Voicing.close(Harmony.MINOR_SUBMEDIANT), Harmony.MINOR_KEY, Exercise.MINOR_CHORDS)
        val wrong = q.check(Harmony.MINOR_SUBDOMINANT)
        assertEquals("Era l’accordo ♭VI", wrong.title)
        assertEquals("Il basso era il ♭6, non il 4. L’accordo ♭VI è maggiore: porta luce in una tonalità minore.", wrong.text)
    }

    @Test fun `stanno al livello 7 dopo ciò che serve, con la loro teoria`() {
        val level = Exercise.path.filter { it.stage == 7 }
        assertEquals(level.indexOf(Exercise.MINOR_DEGREES) + 1, level.indexOf(Exercise.MINOR_MELODY))
        assertEquals(level.indexOf(Exercise.COMPLETE) - 1, level.indexOf(Exercise.MINOR_CHORDS))
        assertEquals(Topic.MINOR_HARMONY, Topic.introducing(Exercise.MINOR_CHORDS))
        assertEquals(Topic.MINOR_IN_MAJOR, Topic.introducing(Exercise.COLOR_CHORDS))
    }

    @Test fun `chi aveva mille punti li riprende imparando i due esercizi nuovi`() {
        val new = listOf(Exercise.MINOR_MELODY, Exercise.MINOR_CHORDS)
        (Exercise.path - new).forEach { exercise -> repeat(60) { progress.record(exercise, true) } }
        assertEquals(967, progress.rating().points)
        new.forEach { exercise -> repeat(60) { progress.record(exercise, true) } }
        assertEquals(1000, progress.rating().points)
    }

    @Test fun `prima di ogni difficoltà si ascoltano gli accordi in minore`() {
        val model = AppViewModel(progress, QuestionFactory(Random(3))) { FakePlayer() }
        for (level in 1..3) {
            model.startPractice(Exercise.MINOR_CHORDS, level)
            while ((model.screen as LessonScreen).content !is Examples) model.next()
            val names = ((model.screen as LessonScreen).content as Examples).items.map { it.first }
            assertEquals(QuestionFactory.harmonies(Exercise.MINOR_CHORDS, level).map { "${it.label}: il basso è ${it.rootName}" }, names)
        }
        assertEquals("♭VII: il basso è il ♭7", ((model.screen as LessonScreen).content as Examples).items.last().first)
        model.startPractice(Exercise.MINOR_MELODY, 1)
        while ((model.screen as LessonScreen).content !is Guided) model.next()
        assertEquals(Mode.MINOR, ((model.screen as LessonScreen).content as Guided).mode)
    }
}
