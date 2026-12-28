package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.BoardHelp
import app.recha.exercise.Exercise
import app.recha.exercise.FindNoteQuestion
import app.recha.exercise.GuitarModeQuestion
import app.recha.exercise.LickQuestion
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.Track
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.LessonPlan
import app.recha.lesson.Progress
import app.recha.music.BluesNote
import app.recha.music.Fretboard
import app.recha.music.GuitarMode
import app.recha.music.Position
import app.recha.music.groundNote
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** I modi: note, tastiera, domande e posto nelle lezioni. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModesTest {
    private val day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }
    private val factory = QuestionFactory(Random(5))

    private inline fun <reified Q : Question> each(vararg exercises: Exercise, times: Int = 300, check: (Int, Q) -> Unit) {
        for (exercise in exercises) for (level in exercise.levels.indices.map { it + 1 }) repeat(times) { check(level, factory.question(exercise, level) as Q) }
    }

    @Test fun `i modi hanno le note giuste e la firma basta a riconoscerli`() {
        // Ogni modo è la scala maggiore cominciata da un altro grado.
        val major = listOf(0, 2, 4, 5, 7, 9, 11)
        val from = mapOf(
            GuitarMode.MAJOR to 0, GuitarMode.DORIAN to 1, GuitarMode.PHRYGIAN to 2, GuitarMode.LYDIAN to 3,
            GuitarMode.MIXOLYDIAN to 4, GuitarMode.MINOR to 5, GuitarMode.LOCRIAN to 6,
        )
        for ((mode, start) in from) {
            assertEquals(mode.name, major.map { Math.floorMod(it - major[start], 12) }.sorted(), mode.notes.map { it.semitones })
            assertEquals((1..7).map { "$it" }, mode.notes.map { it.label.takeLast(1) })
            assertEquals(listOf(mode), GuitarMode.entries.filter { it.notes.containsAll(mode.signature) })
        }
        GuitarMode.entries.zipWithNext().forEach { (bright, dark) ->
            val step = bright.differences(dark).single()
            assertEquals(1, bright.semitones(step) - dark.semitones(step))
        }
        assertEquals("♯4", Fretboard(5, GuitarMode.LYDIAN).note(6).label)
        assertEquals("♭5", Fretboard(5, GuitarMode.LOCRIAN).note(6).label)
    }

    @Test fun `in cinque tasti ogni modo e completo`() {
        for (home in Fretboard.HOME_FRETS) for (mode in GuitarMode.entries) {
            val board = Fretboard(home, mode)
            assertEquals(5, board.frets.count())
            val line = board.line(mode.notes).map(board::semitones)
            assertEquals((-1..27).filter { board.note(it) in mode.notes }, line)
            for (position in board.positions(BluesNote.entries)) {
                val walk = board.walkHome(position)
                assertEquals(BluesNote.ONE, board.note(walk.last()))
                assertEquals(walk.size, walk.map { it.midi }.toSet().size)
            }
        }
    }

    @Test fun `ogni domanda ha una sola risposta possibile`() =
        each<GuitarModeQuestion>(Exercise.MODE_COLOR, Exercise.MODES, Exercise.MORE_COLORS, Exercise.ALL_MODES) { _, q ->
            val heard = q.steps.map { q.answer.note(it) }
            assertEquals("$q", listOf(q.answer), q.choices.filter { it.notes.containsAll(heard) })
            assertTrue(q.answer in q.choices)
            if (q.byNote) {
                assertEquals(2, q.choices.map(q::note).toSet().size)
                assertTrue(q.steps.any { Math.floorMod(it, 7) == q.tell })
            }
            // La nota di fondo è solo casa: non suggerisce il modo.
            assertTrue(q.sound.events.filter { it.cue == null }.all { (it.midi - q.board.tonic) % 12 == 0 })
        }

    @Test fun `la nota di fondo non si interrompe`() {
        for (seconds in listOf(0.5, 1.8, 4.0, 9.3)) {
            val score = groundNote(45, seconds)
            assertEquals(seconds, score.duration, 1e-6)
            for (midi in listOf(45, 57)) {
                val string = score.events.filter { it.midi == midi }
                assertEquals(0.0, string.first().start, 0.0)
                string.zipWithNext().forEach { (a, b) -> assertEquals(a.end, b.start, 1e-9) }
                assertEquals(seconds, string.last().end, 1e-6)
            }
        }
    }

    @Test fun `le note da trovare sono del modo`() = each<FindNoteQuestion>(Exercise.MODE_NOTE) { level, q ->
        val mode = q.board.mode!!
        assertTrue(q.answer in mode.notes && mode.notes.containsAll(q.choices) && q.answer in q.choices)
        if (level < 3) assertEquals(if (level == 1) GuitarMode.DORIAN else GuitarMode.MIXOLYDIAN, mode)
        assertEquals(level == 4, q.help == BoardHelp.EMPTY)
    }

    @Test fun `le frasi contengono la nota caratteristica e valgono in tutti e due i punti`() {
        val seen = mutableSetOf<Pair<Int, GuitarMode>>()
        var doubled = 0
        each<LickQuestion>(Exercise.MODE_PHRASE) { level, q ->
            val mode = q.board.mode!!
            seen += level to mode
            assertEquals(level + 2, q.answer.size)
            assertTrue(q.answer.any { q.board.note(it) == mode.signature.first() })
            // Dove la stessa nota sta anche su un'altra corda, va bene lo stesso.
            val other = q.positions.map { p -> q.marked.first { it.midi == p.midi } to q.marked.last { it.midi == p.midi } }
            if (other.any { (a, b) -> a != b }) doubled++
            assertTrue(q.check(other.map { it.first }).correct && q.check(other.map { it.second }).correct)
        }
        assertEquals(2 + 2 + 7, seen.size)
        assertTrue(doubled > 0)
    }

    @Test fun `un errore torna nello stesso modo`() {
        val q = generateSequence { factory.question(Exercise.MODE_PHRASE, 3) as LickQuestion }.first { it.board.mode == GuitarMode.PHRYGIAN }
        repeat(20) {
            val again = factory.question(Exercise.MODE_PHRASE, 3, q.answer) as LickQuestion
            assertEquals(q.answer, again.answer)
        }
        val find = FindNoteQuestion(Fretboard(5, GuitarMode.DORIAN), Position(1, 7), GuitarMode.DORIAN.notes, BoardHelp.EMPTY, 6)
        assertEquals(BluesNote.SIX, find.answer)
        assertFalse(find.check(Position(1, 6)).correct)
    }

    @Test fun `i modi si aprono dopo il blues, e i piu scuri dopo i primi due`() {
        fun focus() = LessonPlan(progress.skills(), day, random = Random(1), extra = setOf(Track.GUITAR)).focus!!
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 })
        val blues = Exercise.guitar.filter { it.stage <= 11 }
        progress.acquireFromTest(blues - Exercise.MAJOR_LICK)
        assertEquals(Exercise.MAJOR_LICK, focus())
        progress.markIntroduced(Exercise.MAJOR_LICK)
        assertEquals(Exercise.MAJOR_LICK, focus())
        progress.setLevel(Exercise.MAJOR_LICK, Exercise.MAJOR_LICK.required)
        assertEquals(Exercise.MODE_COLOR, focus())
        progress.acquireFromTest(listOf(Exercise.MODE_COLOR, Exercise.MODES))
        assertEquals(Exercise.MODE_NOTE, focus())
        progress.acquireFromTest(listOf(Exercise.MODE_NOTE))
        assertEquals(Exercise.MORE_COLORS, focus())
    }
}
