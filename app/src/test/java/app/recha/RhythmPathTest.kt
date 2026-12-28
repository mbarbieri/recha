package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.audio.SAMPLE_RATE
import app.recha.audio.loadSamples
import app.recha.exercise.Exercise
import app.recha.exercise.LengthQuestion
import app.recha.exercise.MeterQuestion
import app.recha.exercise.Option
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RANGE
import app.recha.exercise.RestsQuestion
import app.recha.exercise.Strip
import app.recha.exercise.Track
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.Ask
import app.recha.lesson.GuidedListening
import app.recha.lesson.LessonPlan
import app.recha.lesson.Progress
import app.recha.lesson.SessionPlan
import app.recha.lesson.Theme
import app.recha.music.Cell
import app.recha.music.Held
import app.recha.music.HeldBar
import app.recha.music.Instrument
import app.recha.music.beats
import app.recha.music.held
import app.recha.text.plusDays
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Il percorso ritmo, prima tappa: note lunghe e pause. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RhythmPathTest {
    private var day = LocalDate(2027, 1, 4)
    private val store = AndroidStore(ApplicationProvider.getApplicationContext<Context>())
    private val progress = Progress(store) { day }
    private val factory = QuestionFactory(Random(5))

    private inline fun <reified Q : Question> each(exercise: Exercise, check: (Int, Q) -> Unit) {
        for (level in exercise.levels.indices.map { it + 1 }) repeat(300) { check(level, factory.question(exercise, level) as Q) }
    }

    @Test fun `ogni battuta riempie quattro battiti e contiene la figura nuova`() {
        val newest = listOf(Cell.HALF, Cell.REST, Cell.DOTTED)
        for (level in 1..3) {
            val bars = Cell.bars(level)
            assertTrue("$level: ${bars.size}", bars.size >= 8)
            assertEquals(bars.size, bars.map { it.held() }.toSet().size)
            for (bar in bars) {
                assertEquals(4, bar.beats)
                assertTrue(bar.all { it in Cell.tiles(level) } && newest[level - 1] in bar)
                // Niente sincopi: le figure da due battiti partono dal primo o dal terzo.
                bar.indices.filter { bar[it].beats == 2 }.forEach { assertEquals(0, bar.take(it).beats % 2) }
            }
        }
        assertEquals(
            listOf(Held(0.0, 1.5), Held(1.5, 0.5), Held(3.0, 0.5), Held(3.5, 0.5)),
            listOf(Cell.DOTTED, Cell.REST, Cell.EIGHTHS).held(),
        )
    }

    @Test fun `le tessere si correggono e si spiegano`() = each<RestsQuestion>(Exercise.RESTS) { level, q ->
        assertTrue(q.check(q.answer).correct)
        for (other in Cell.bars(level) - listOf(q.answer)) {
            val feedback = q.check(other)
            assertFalse(feedback.correct)
            assertEquals(Strip(4, other.held()), feedback.mineStrip)
            assertEquals(Strip(4, q.answer.held()), feedback.rightStrip)
        }
    }

    @Test fun `il commento dice dove e che cosa`() {
        val q = RestsQuestion(HeldBar(80, 60), listOf(Cell.EIGHTHS, Cell.QUARTER, Cell.HALF), Cell.tiles(2))
        val text = q.check(listOf(Cell.EIGHTHS, Cell.QUARTER, Cell.REST, Cell.QUARTER)).text
        assertEquals("Nel terzo battito c’era una minima, non una pausa. La minima continua a suonare anche sul clic dopo.", text)
        assertEquals(
            "Nel primo battito c’erano due crome, non una semiminima. Le due crome dividono il battito a metà.",
            q.check(listOf(Cell.QUARTER, Cell.QUARTER, Cell.HALF)).text,
        )
    }

    @Test fun `la durata si conta sul clic`() {
        val asked = mutableMapOf<Int, MutableSet<Int>>()
        each<LengthQuestion>(Exercise.LENGTH) { level, q ->
            asked.getOrPut(level) { mutableSetOf() } += q.answer
            assertTrue(q.answer in q.choices)
            val notes = q.sound.events.filter { it.instrument == Instrument.CLARINET }
            val clicks = q.sound.events.filter { it.instrument == Instrument.CLICK }.map { it.start }.sorted()
            assertEquals(if (level == 3) 5 else 1, notes.size)
            assertTrue(notes.all { it.midi in RANGE.first - 1..RANGE.last })
            val last = notes.last()
            // Comincia su un clic, smette subito prima di un altro e i clic non dicono quale.
            val start = clicks.indexOfFirst { abs(it - last.start) < 1e-6 }
            assertEquals(4 + q.before.size, start)
            assertEquals(5, clicks.size - start)
            assertTrue(clicks[start + q.answer] - last.end in 0.0..0.1)
            assertEquals((0 until q.answer).toList(), q.sound.events.mapNotNull { it.cue })
            q.choices.forEach { assertEquals(it == q.answer, q.check(it).correct) }
        }
        assertEquals(mapOf(1 to setOf(1, 2, 4), 2 to setOf(1, 2, 3, 4), 3 to setOf(1, 2, 3, 4)), asked)
        val q = LengthQuestion(HeldBar(80, 60), emptyList(), 3, listOf(1, 2, 3, 4))
        assertEquals("È durata tre battiti: ha smesso sul quarto clic.", q.check(2).text)
        assertEquals("Era una minima puntata.", q.check(3).text)
    }

    @Test fun `il basso segna l'1 di ogni battuta`() = each<MeterQuestion>(Exercise.METER) { level, q ->
        assertEquals(if (q.answer == Option.THREE) 3 else 4, q.tune.count)
        val beat = q.tune.beat
        val bass = q.sound.events.filter { it.instrument == Instrument.PIANO && it.gain == if (level == 3) 0.28f else 0.85f }
        assertEquals(List(4) { it * q.tune.count }, bass.map { (it.start / beat).roundToInt() })
        assertEquals(level == 1, q.sound.events.any { it.instrument == Instrument.CLICK })
        // La melodia riempie quattro battute esatte.
        assertEquals(4 * q.tune.count, q.tune.melody.sumOf { bar -> bar.sumOf { it.first } })
        // L'aiuto si accende solo sull'1, e senza aiuto nulla dice la risposta.
        assertTrue(q.sound.events.all { it.cue == null })
        assertEquals(4, q.aidedSound.events.count { it.cue != null })
        assertTrue(q.check(q.answer).correct)
        assertFalse(q.check(q.options.first { it != q.answer }).correct)
    }

    @Test fun `una nota lunga suona fino in fondo e le pause sono silenzio`() {
        val renderer = loadSamples { File("src/main/assets", it).inputStream() }
        fun loudness(audio: ShortArray, at: Double) = (at * SAMPLE_RATE).toInt().let { from ->
            sqrt((from until from + 2205).sumOf { audio[it].toDouble() * audio[it] } / 2205)
        }
        for (midi in 54..79) {
            val bar = HeldBar(72, midi)
            val audio = renderer.render(bar.single(Cell.WHOLE))
            val levels = (6..62).map { loudness(audio, it / 20.0) }
            assertTrue("$midi: ${levels.min()}–${levels.max()}", levels.min() > levels.max() * 0.7)
            // Il pezzo ripetuto non lascia scatti: tra due campioni vicini non c'è mai un salto più grande che all'inizio.
            fun jump(from: Double, to: Double) = ((from * SAMPLE_RATE).toInt() until (to * SAMPLE_RATE).toInt()).maxOf { abs(audio[it + 1] - audio[it]) }
            assertTrue("$midi: ${jump(1.6, 3.2)} contro ${jump(0.5, 1.6)}", jump(1.6, 3.2) < jump(0.5, 1.6) * 1.3)
            val rest = renderer.render(bar.play(listOf(Cell.QUARTER, Cell.REST, Cell.HALF)))
            assertTrue(loudness(rest, bar.beat * 1.5) < 5)
        }
    }

    private fun plan(vararg extra: Track, last: Track = Track.MAIN, seed: Int = 1) =
        LessonPlan(progress.skills(), day, random = Random(seed), extra = extra.toSet(), last = last)

    @Test fun `i percorsi si danno il turno`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 })
        fun turns(vararg extra: Track): List<Track> {
            var last = Track.MAIN
            return List(6) { plan(*extra, last = last).focus!!.track.also { last = it } }
        }
        val (main, guitar, rhythm) = Track.entries
        assertEquals(List(6) { main }, turns())
        assertEquals(listOf(rhythm, main, rhythm, main, rhythm, main), turns(rhythm))
        assertEquals(listOf(guitar, rhythm, main, guitar, rhythm, main), turns(guitar, rhythm))
        // Chi non ha più niente da imparare salta il turno.
        progress.acquireFromTest(Exercise.guitar)
        assertEquals(listOf(rhythm, main, rhythm, main, rhythm, main), turns(guitar, rhythm))
        progress.acquireFromTest(Exercise.rhythm)
        assertEquals(List(6) { main }, turns(guitar, rhythm))
    }

    @Test fun `spento non entra da nessuna parte e acceso si presenta con l'ascolto`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 } + Exercise.METER)
        repeat(20) { seed ->
            val off = plan(seed = seed)
            assertTrue((off.lesson() + off.challenge()).none { (it as? Ask)?.exercise in Exercise.rhythm })
        }
        val lesson = plan(Track.RHYTHM).lesson()
        assertEquals(12, lesson.count { it is Ask })
        assertEquals(listOf(Exercise.LENGTH), lesson.filterIsInstance<GuidedListening>().map { it.exercise })
        assertEquals(6, lesson.count { (it as? Ask)?.exercise == Exercise.LENGTH })
        // Una figura nuova arriva a ogni gradino di «Componi con le pause», e si ascolta prima.
        progress.acquireFromTest(listOf(Exercise.LENGTH))
        progress.markIntroduced(Exercise.RESTS)
        progress.setLevel(Exercise.RESTS, 3)
        assertTrue(GuidedListening(Exercise.RESTS) in plan(Track.RHYTHM).lesson())
    }

    @Test fun `nella sessione quotidiana chitarra e ritmo si alternano`() {
        progress.acquireFromTest(Exercise.path)
        assertNull(plan().extraTrack)
        assertTrue(plan().extraSteps().isEmpty())
        assertEquals(Track.GUITAR, plan(Track.GUITAR, Track.RHYTHM, last = Track.RHYTHM).extraTrack)
        repeat(20) { seed ->
            if (seed == 10) progress.acquireFromTest(Exercise.rhythm)
            val extra = plan(Track.GUITAR, Track.RHYTHM, last = Track.GUITAR, seed = seed)
            assertEquals(Track.RHYTHM, extra.extraTrack)
            assertEquals(if (seed < 10) Exercise.METER else null, extra.extraFocus)
            val asked = SessionPlan(progress.skills(), Theme.RHYTHM, day, random = Random(seed), extra = extra.extraSteps()).steps().filterIsInstance<Ask>()
            assertEquals(12, asked.size)
            assertEquals(4, asked.count { it.exercise in Exercise.rhythm })
        }
    }

    @Test fun `chi aggiorna l'app ritrova il turno della chitarra`() {
        assertEquals(Track.MAIN, progress.lastTrack)
        store.edit { putBoolean("ultima_blues", true) }
        assertEquals(Track.GUITAR, progress.lastTrack)
        progress.lastTrack = Track.RHYTHM
        assertEquals(Track.RHYTHM, progress.lastTrack)
        assertEquals(emptySet<Track>(), progress.extraTracks)
        progress.rhythm = true
        assertEquals(setOf(Track.RHYTHM), progress.extraTracks)
    }

    @Test fun `la tappa si impara in poche settimane`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 })
        val random = Random(3)
        var lessons = 0
        while (plan(Track.RHYTHM).focus?.track == Track.RHYTHM) {
            lessons++
            val plan = LessonPlan(progress.skills(), day, random = random, extra = setOf(Track.RHYTHM))
            assertNotNull(plan.focus)
            plan.lesson().filterIsInstance<Ask>().forEach { if (!it.aidVisible) progress.record(it.exercise, true); progress.markIntroduced(it.exercise) }
            day = day.plusDays(1)
            assertTrue("$lessons", lessons < 60)
        }
        println("Tappa 1 del ritmo dopo $lessons lezioni")
        assertTrue(Exercise.rhythm.all { progress.skill(it).acquired })
    }
}
