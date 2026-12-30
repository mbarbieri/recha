package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.audio.SAMPLE_RATE
import app.recha.audio.loadSamples
import app.recha.exercise.BendingQuestion
import app.recha.exercise.BlueNoteQuestion
import app.recha.exercise.BluesChordQuestion
import app.recha.exercise.BluesScaleQuestion
import app.recha.exercise.BoardHelp
import app.recha.exercise.Exercise
import app.recha.exercise.FindNoteQuestion
import app.recha.exercise.GuitarModeQuestion
import app.recha.exercise.LickQuestion
import app.recha.exercise.Option
import app.recha.exercise.OptionQuestion
import app.recha.exercise.PentatonicQuestion
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.SeventhQuestion
import app.recha.exercise.Track
import app.recha.exercise.TwelveBarQuestion
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.Ask
import app.recha.lesson.GuidedListening
import app.recha.lesson.LessonPlan
import app.recha.lesson.Progress
import app.recha.lesson.SessionPlan
import app.recha.lesson.Study
import app.recha.lesson.Theme
import app.recha.music.BluesChord
import app.recha.music.BluesNote
import app.recha.music.Fretboard
import app.recha.music.Instrument
import app.recha.music.Position
import app.recha.music.TWELVE_BARS
import app.recha.music.bent
import app.recha.text.plusDays
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Il percorso chitarra, blues e parti comuni con i modi: musica, domande e lezioni. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BluesTest {
    private var day = LocalDate(2027, 1, 4)
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val progress = Progress(AndroidStore(context)) { day }
    private val factory = QuestionFactory(Random(5))

    private inline fun <reified Q : Question> each(exercise: Exercise, times: Int = 300, check: (Int, Q) -> Unit) {
        for (level in exercise.levels.indices.map { it + 1 }) repeat(times) { check(level, factory.question(exercise, level) as Q) }
    }

    @Test fun `la tastiera ha le note giuste ovunque stia la mano`() {
        val shape = Fretboard(5).positions(BluesNote.MINOR_PENTATONIC).map { it.string to it.fret - 5 }
        // La pentatonica minore di La al quinto tasto: 5-8, 5-7, 5-7, 5-7, 5-8, 5-8 dalla corda grave.
        assertEquals(listOf(5 to 0, 5 to 3, 4 to 0, 4 to 2, 3 to 0, 3 to 2, 2 to 0, 2 to 2, 1 to 0, 1 to 3, 0 to 0, 0 to 3), shape)
        for (home in Fretboard.HOME_FRETS) {
            val board = Fretboard(home)
            assertEquals(shape, board.positions(BluesNote.MINOR_PENTATONIC).map { it.string to it.fret - home })
            assertEquals(BluesNote.ONE, board.note(Position(5, home)))
            for (position in board.positions(BluesNote.BLUES)) {
                assertEquals(position.midi, board.at(board.semitones(position)).midi)
                val walk = board.walkHome(position)
                assertEquals(position, walk.first())
                assertEquals(BluesNote.ONE, board.note(walk.last()))
            }
        }
    }

    @Test fun `gli accordi sono di settima e il giro ha dodici battute`() {
        for (chord in BluesChord.entries) {
            val classes = chord.notes.map { (it - chord.notes.first()) % 12 }.toSet()
            assertTrue("$chord $classes", classes == setOf(0, 4, 7, 10) || classes == setOf(0, 4, 10))
        }
        assertEquals("I I I I IV IV I I V IV I V", TWELVE_BARS.joinToString(" ") { it.roman })
        for (option in listOf(Option.MAJOR, Option.SEVENTH)) for (inner in listOf(true, false)) {
            val classes = SeventhQuestion(45, option, inner, 1).notes(option).map { (it - 45) % 12 }.toSet()
            assertEquals(if (option == Option.MAJOR) setOf(0, 4, 7) else setOf(0, 4, 7, 10), classes)
        }
    }

    @Test fun `le risposte sono equilibrate, giuste e riproponibili`() {
        for (exercise in Exercise.guitar) for (level in exercise.levels.indices.map { it + 1 }) {
            val answers = List(240) {
                val q = factory.question(exercise, level)
                assertEquals(exercise, q.exercise)
                assertTrue("$q", (q.sound.events + q.aidedSound.events).all { it.instrument == (if (exercise == Exercise.SUS) Instrument.GUITAR else Instrument.ELECTRIC_GUITAR) && it.midi in 41..80 })
                assertTrue("$q", q.check((q as? FindNoteQuestion)?.target ?: (q as? LickQuestion)?.positions ?: q.answer).correct)
                assertEquals(q.answer, factory.question(exercise, level, q.answer).answer.takeIf { q !is LickQuestion } ?: q.answer)
                // In un modo le note sono quelle di quel modo: si contano a parte. Lo stesso per le coppie di modi.
                listOf((q as? FindNoteQuestion)?.board?.mode, (q as? GuitarModeQuestion)?.choices, q.answer)
            }
            val counts = answers.groupingBy { it }.eachCount()
            if (exercise !in listOf(Exercise.LICK, Exercise.MAJOR_LICK, Exercise.MODE_PHRASE)) assertTrue("$exercise $level: $counts", counts.values.max() - counts.values.min() <= 5)
        }
    }

    @Test fun `ogni frase della blue note ha il suo confronto`() = each<BlueNoteQuestion>(Exercise.BLUE_NOTE) { _, q ->
        assertEquals(q.answer == Option.BLUE, q.notes.any { it.semitones == 6 })
        assertEquals(1, q.with.count { it.semitones == 6 })
        assertTrue(q.without.none { it.semitones == 6 })
    }

    @Test fun `le due pentatoniche hanno la stessa forma e terze diverse`() = each<PentatonicQuestion>(Exercise.PENTATONIC) { _, q ->
        val (minor, major) = listOf(Option.MINOR, Option.MAJOR).map { q.notes(it) }
        assertEquals(minor.size, major.size)
        assertTrue(3 in minor && 4 !in minor && 4 in major && 3 !in major)
    }

    @Test fun `i lick stanno sulla tastiera e finiscono sull'1 o sul 5`() = each<LickQuestion>(Exercise.LICK) { level, q ->
        assertEquals(level + 2, q.answer.size)
        assertTrue(q.marked.containsAll(q.positions))
        assertEquals(q.positions.take(1), q.given)
        assertTrue(q.board.note(q.positions.last()) in listOf(BluesNote.ONE, BluesNote.FIVE))
        assertEquals(level == 3, q.positions.any { q.board.note(it) == BluesNote.FLAT_FIVE })
    }

    @Test fun `la scala blues maggiore sta tutta sulla tastiera, ogni nota in un punto solo`() {
        for (home in Fretboard.HOME_FRETS) {
            val board = Fretboard(home, major = true)
            val shape = board.positions(BluesNote.MAJOR_BLUES).map { it.string to it.fret - home }
            assertEquals(
                listOf(5 to 0, 5 to 2, 5 to 3, 4 to -1, 4 to 2, 3 to -1, 3 to 2, 2 to -1, 2 to 0, 2 to 1, 1 to 0, 1 to 2, 0 to 0, 0 to 2, 0 to 3), shape,
            )
            assertEquals(shape.size, board.line(BluesNote.MAJOR_BLUES).size)
            for (position in board.positions(BluesNote.entries)) assertEquals(BluesNote.ONE, board.note(board.walkHome(position).last()))
        }
    }

    @Test fun `le due scale blues hanno la stessa forma e solo la maggiore ha il 3 accanto al b3`() = each<BluesScaleQuestion>(Exercise.BLUES_SCALES) { _, q ->
        fun names(notes: List<Int>) = notes.map(BluesNote::at)
        assertEquals(q.minor.size, q.major.size)
        assertTrue(names(q.minor).all { it in BluesNote.BLUES } && BluesNote.FLAT_THREE in names(q.minor))
        assertTrue(names(q.major).all { it in BluesNote.MAJOR_BLUES })
        assertTrue(names(q.major).zipWithNext().any { it.toList().toSet() == setOf(BluesNote.FLAT_THREE, BluesNote.THREE) })
        assertTrue(BluesNote.ONE in listOf(names(q.minor).last(), names(q.major).last()))
    }

    @Test fun `ogni lick maggiore sale dal b3 al 3`() {
        val seen = List(3) { mutableSetOf<List<Int>>() }
        each<LickQuestion>(Exercise.MAJOR_LICK) { level, q ->
            val notes = q.positions.map(q.board::note)
            assertEquals(level + 2, notes.size)
            assertTrue(q.marked.containsAll(q.positions))
            assertEquals(1, notes.zipWithNext().count { it == BluesNote.FLAT_THREE to BluesNote.THREE })
            assertEquals(1, notes.count { it == BluesNote.FLAT_THREE })
            assertTrue(notes.last() in listOf(BluesNote.ONE, BluesNote.THREE, BluesNote.FIVE))
            seen[level - 1] += q.answer
        }
        println("LICK MAGGIORI ${seen.map { it.size }} ${seen[0]}")
        assertTrue(seen.zip(listOf(5, 15, 40)).all { (licks, least) -> licks.size >= least })
    }

    @Test fun `la scala blues maggiore viene prima dei modi, senza toccare quelli gia iniziati`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 } + Exercise.guitar.filter { it.stage <= 10 })
        progress.markIntroduced(Exercise.MODE_COLOR)
        progress.setLevel(Exercise.MODE_COLOR, 2)
        assertEquals(Exercise.BLUES_SCALES, plan(blues = true).focus)
        assertEquals(2, progress.skill(Exercise.MODE_COLOR).level)
        progress.acquireFromTest(Exercise.guitar.filter { it.stage == 11 })
        assertEquals(Exercise.MODES, plan(blues = true).focus)
    }

    @Test fun `una nota vale in ogni ottava, un lick no`() {
        val board = Fretboard(5)
        val find = FindNoteQuestion(board, Position(0, 5), BluesNote.MINOR_PENTATONIC, BoardHelp.EMPTY, 6)
        assertTrue(find.check(Position(3, 7)).correct)
        assertFalse(find.check(Position(3, 5)).correct)
        val low = listOf(12, 15, 12)
        val lick = LickQuestion(board, low, BoardHelp.NUMBERS, BluesNote.MINOR_PENTATONIC)
        assertFalse(lick.check(lick.positions.dropLast(1) + Position(0, 5)).correct)
    }

    @Test fun `ogni errore ha spiegazione e confronto`() {
        val seen = sortedSetOf<String>()
        for (exercise in Exercise.guitar) for (level in exercise.levels.indices.map { it + 1 }) repeat(60) {
            val q = factory.question(exercise, level)
            val choices: List<Any> = when (q) {
                is OptionQuestion -> q.options
                is BluesChordQuestion -> q.choices
                is TwelveBarQuestion -> (1..if (q.rows) 3 else 12).toList()
                is FindNoteQuestion -> q.marked ?: q.board.positions(BluesNote.entries)
                is GuitarModeQuestion -> q.choices
                is LickQuestion -> q.positions.indices.drop(1).flatMap { i -> q.marked.map { p -> q.positions.toMutableList().also { it[i] = p } } }
                else -> error("$q")
            }
            for (given in choices) {
                val feedback = q.check(given)
                assertTrue(feedback.text, "  " !in feedback.text && feedback.text.endsWith("."))
                if (feedback.correct) assertNull(feedback.mine)
                else {
                    val (mine, right) = listOf(feedback.mine!!, feedback.right!!)
                    assertTrue("$q $given", mine.events.isNotEmpty() && mine.events != right.events)
                    assertTrue((mine.events + right.events).all { it.midi in 41..80 })
                }
                seen += "${exercise.name} ${if (feedback.correct) "OK" else "NO"}: ${feedback.title} | ${feedback.text} | ${feedback.mineLabel} / ${feedback.rightLabel}"
            }
        }
        seen.groupBy { it.substringBefore(":") }.forEach { (_, texts) -> texts.shuffled(Random(1)).take(7).forEach(::println) }
    }

    private fun energy(audio: ShortArray, from: Int, count: Int, frequency: Double): Double {
        var (a, b) = 0.0 to 0.0
        for (i in from until from + count) {
            val phase = 2 * PI * frequency * i / SAMPLE_RATE
            a += audio[i] * cos(phase); b += audio[i] * sin(phase)
        }
        return a * a + b * b
    }

    @Test fun `la chitarra elettrica e intonata e il bending arriva alla nota giusta`() {
        val renderer = loadSamples { File("src/main/assets", it).inputStream() }
        fun pitch(audio: ShortArray, at: Double, around: Int): Double {
            fun hz(cents: Int) = 440 * 2.0.pow((around - 69 + cents / 100.0) / 12)
            val from = (at * SAMPLE_RATE).toInt()
            return around + (-300..300 step 5).maxBy { energy(audio, from, (0.25 * SAMPLE_RATE).toInt(), hz(it)) } / 100.0
        }
        for (midi in 43..76 step 3) assertEquals(midi.toDouble(), pitch(renderer.render(bent(midi, 0)), 0.9, midi), 0.1)
        for (midi in 58..65) for (size in 1..2) {
            val audio = renderer.render(bent(midi, size))
            assertEquals(midi.toDouble(), pitch(audio, 0.04, midi), 0.15)
            assertEquals(midi + size.toDouble(), pitch(audio, 0.9, midi), 0.1)
        }
        for (exercise in Exercise.guitar) for (level in exercise.levels.indices) repeat(4) {
            val peak = renderer.render(factory.question(exercise, level + 1).aidedSound).maxOf { abs(it.toInt()) }
            assertTrue("$exercise: picco $peak", peak in 8000..32000)
        }
    }

    private fun plan(blues: Boolean, guitar: Boolean = true) = LessonPlan(progress.skills(), day, random = Random(1), extra = extra(guitar), last = if (blues) Track.MAIN else Track.GUITAR)

    private fun extra(guitar: Boolean) = if (guitar) setOf(Track.GUITAR) else emptySet()

    @Test fun `le lezioni alternano percorso e blues, e spegnendolo i progressi restano`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 })
        val main = plan(blues = false).focus!!
        assertEquals(7, main.stage)
        assertEquals(Exercise.BLUES_SEVENTH, plan(blues = true).focus)
        val steps = plan(blues = true).lesson()
        assertEquals(12, steps.count { it is Ask })
        assertTrue(steps.any { it == GuidedListening(Exercise.BLUES_SEVENTH) })
        assertEquals(6, steps.count { (it as? Ask)?.exercise == Exercise.BLUES_SEVENTH })
        progress.markIntroduced(Exercise.BLUES_SEVENTH)
        progress.setLevel(Exercise.BLUES_SEVENTH, 3)
        repeat(20) { seed ->
            val off = LessonPlan(progress.skills(), day, random = Random(seed), last = Track.MAIN)
            assertEquals(main, off.focus)
            assertTrue(off.lesson().none { (it as? Ask)?.exercise in Exercise.guitar })
            assertTrue(off.challenge().none { (it as? Ask)?.exercise in Exercise.guitar })
        }
        assertEquals(3, progress.skill(Exercise.BLUES_SEVENTH).level)
    }

    @Test fun `la tastiera si apre quando si riconoscono gli accordi`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 })
        listOf(Exercise.BLUES_SEVENTH, Exercise.BLUES_CHORDS, Exercise.TWELVE_BARS, Exercise.SUS).forEach { progress.markIntroduced(it); progress.setLevel(it, 2) }
        assertEquals(9, plan(blues = true).focus!!.stage)
        progress.acquireFromTest(listOf(Exercise.BLUES_CHORDS))
        assertEquals(Exercise.FIND_NOTE, plan(blues = true).focus)
    }

    @Test fun `il blues entra nella sessione quotidiana senza allungarla`() {
        progress.acquireFromTest(Exercise.path)
        for (seed in 1..20) for (theme in Theme.entries) for (known in listOf(0, 1, 8)) {
            if (known > 0) progress.acquireFromTest(Exercise.guitar.take(known))
            val blues = LessonPlan(progress.skills(), day, random = Random(seed), extra = extra(true)).extraSteps()
            val steps = SessionPlan(progress.skills(), theme, day, random = Random(seed), extra = blues).steps().filterIsInstance<Ask>()
            assertEquals(12, steps.size)
            assertEquals(4, steps.count { it.exercise in Exercise.guitar })
            assertEquals(SessionPlan.REAL_MUSIC, steps.takeLast(2).map { it.exercise })
        }
        assertTrue(LessonPlan(progress.skills(), day).extraSteps().isEmpty())
    }

    /** Una lezione al giorno, alternata, con chi risponde bene quasi sempre: tutto il blues si acquisisce e il percorso non si ferma. */
    @Test fun `con una lezione al giorno si finisce tutto`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 })
        progress.guitar = true
        val random = Random(8)
        var bluesDone = 0
        var lessons = 0
        while (lessons < 400 && progress.skills().any { !it.acquired && !it.exercise.optional && it.exercise.track in setOf(Track.MAIN, Track.GUITAR) }) {
            lessons++
            val plan = LessonPlan(progress.skills(), day, random = random, extra = extra(true), last = if (lessons % 2 == 0) Track.MAIN else Track.GUITAR)
            for (step in plan.lesson()) when (step) {
                is Study -> {}
                is GuidedListening -> progress.markIntroduced(step.exercise)
                is Ask -> progress.record(step.exercise, random.nextDouble() < 0.9)
            }
            if (bluesDone == 0 && Exercise.guitar.all { progress.skill(it).acquired }) bluesDone = lessons
            day = day.plusDays(1)
        }
        println("CHITARRA blues acquisito dopo $bluesDone lezioni, tutto dopo $lessons")
        assertTrue("$bluesDone $lessons", bluesDone in 20..250 && lessons < 400)
    }
}
