package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.audio.SAMPLE_RATE
import app.recha.audio.loadSamples
import app.recha.exercise.BuildMetersQuestion
import app.recha.exercise.BuildSyncopationQuestion
import app.recha.exercise.CompoundQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.GroupQuestion
import app.recha.exercise.LengthQuestion
import app.recha.exercise.MeterQuestion
import app.recha.exercise.OffbeatQuestion
import app.recha.exercise.Option
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RANGE
import app.recha.exercise.RestsQuestion
import app.recha.exercise.Strip
import app.recha.exercise.SyncopationQuestion
import app.recha.exercise.TapGroupsQuestion
import app.recha.exercise.TapMetersQuestion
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
import app.recha.music.Meter
import app.recha.music.MeterBar
import app.recha.music.SplitBar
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

/** Il percorso ritmo: note lunghe e pause, le figure dentro il battito, le sincopi, 3/4 e 6/8. */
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

    @Test fun `le figure dentro il battito lo riempiono`() {
        for (cell in Cell.entries.filter { it.notes.isNotEmpty() }) {
            assertEquals(cell.name, cell.beats.toDouble(), cell.notes.sumOf { it.beats }, 1e-9)
            cell.notes.zipWithNext { a, b -> assertEquals(cell.name, a.at + a.beats, b.at, 1e-9) }
        }
    }

    @Test fun `il battito da riconoscere cambia da solo`() {
        for (exercise in listOf(Exercise.SPLIT, Exercise.GROUPS)) {
            val asked = mutableMapOf<Int, MutableSet<Cell>>()
            each<GroupQuestion>(exercise) { level, q ->
                asked.getOrPut(level) { mutableSetOf() } += q.answer
                val clicks = q.sound.events.filter { it.instrument == Instrument.CLICK }.map { it.start }
                assertEquals(4 + q.template.size, clicks.size)
                val notes = q.sound.events.filter { it.instrument == Instrument.PIANO && it.gain > 0 }
                // Le note del battito cominciano sul suo clic e finiscono prima del successivo.
                val beat = notes.filter { it.start >= clicks[4 + q.at] - 1e-9 && it.start < clicks[4 + q.at] + q.bar.beat - 1e-9 }
                assertEquals(q.answer.notes.size, beat.size)
                assertEquals(1, beat.map { it.midi }.toSet().size)
                assertEquals(exercise == Exercise.SPLIT && level == 3, notes.map { it.midi }.toSet().size > 1)
                assertTrue(notes.all { it.midi in RANGE.first - 1..RANGE.last })
                q.choices.forEach { given ->
                    val feedback = q.check(given)
                    assertEquals(given == q.answer, feedback.correct)
                    if (!feedback.correct) {
                        // Nel confronto cambia solo quello che si chiedeva.
                        assertEquals(q.cells(given).held(), feedback.mineStrip!!.notes)
                        assertEquals(q.cells(q.answer).held(), feedback.rightStrip!!.notes)
                    }
                }
            }
            val all = if (exercise == Exercise.SPLIT) List(3) { Cell.SPLITS } else List(3) { Cell.groups(it + 1) }
            assertEquals(all.map { it.toSet() }, (1..3).map { asked.getValue(it) })
        }
        val groups = GroupQuestion(Exercise.GROUPS, SplitBar(60, List(4) { 60 }), listOf(Cell.QUARTER, Cell.QUARTER, null, Cell.QUARTER), Cell.EIGHTH_SIXTEENTHS, Cell.groups(2))
        assertEquals(
            "Nel terzo battito c’erano una croma e due semicrome, non quattro semicrome. Prima la croma, poi due semicrome che portano al clic dopo.",
            groups.check(Cell.SIXTEENTHS).text,
        )
        // L'aiuto è la stessa battuta, più lenta.
        assertTrue(groups.aidedSound.duration > groups.sound.duration * 1.4)
        val split = GroupQuestion(Exercise.SPLIT, SplitBar(60, List(4) { 60 }), List(4) { null }, Cell.TRIPLET, Cell.SPLITS)
        assertEquals("Nel battito c’erano tre note uguali. Prova a dire «un-due-tre» su ogni clic.", split.check(Cell.SIXTEENTHS).text)
        assertEquals(listOf(0, 1, 2), split.aidedSound.events.mapNotNull { it.cue })
    }

    /** I tocchi di chi ripete [bar]: [jitter] è l'errore tipico in millisecondi, [speed] la velocità. */
    private fun taps(bar: List<Cell>, random: java.util.Random, jitter: Double, speed: Double = 1.0) =
        bar.held().map { (5000 + it.at * 940 / speed + random.nextGaussian() * jitter).toLong() }

    @Test fun `chi batte bene passa e chi batte un altro ritmo no`() {
        val random = java.util.Random(2)
        fun share(level: Int, tapped: (List<Cell>) -> List<Long>) = Cell.tapped(level).let { bars ->
            List(1500) { bars[random.nextInt(bars.size)] }.count { TapGroupsQuestion(SplitBar(64, List(4) { 60 }), it).check(tapped(it)).correct } / 1500.0
        }
        for (level in 1..3) {
            for (bar in Cell.tapped(level)) for (speed in listOf(0.7, 1.0, 1.4)) {
                assertTrue("$bar", TapGroupsQuestion(SplitBar(64, List(4) { 60 }), bar).check(taps(bar, random, 0.0, speed)).correct)
            }
            val good = share(level) { taps(it, random, 25.0) }
            // Una sola figura diversa, con lo stesso numero di note: è l'errore più difficile da vedere.
            val wrong = share(level) { bar ->
                val near = Cell.ONE_BEAT_BARS.filter { other -> other.held().size == bar.held().size && other.zip(bar).count { (a, b) -> a != b } in 1..2 }
                taps(near[random.nextInt(near.size)], random, 25.0)
            }
            println("Batti le note veloci $level: giusti accettati $good, sbagliati accettati $wrong")
            assertTrue("$level: $good", good > 0.93)
            assertTrue("$level: $wrong", wrong < 0.03)
        }
    }

    @Test fun `tocchi in piu, in meno o tutti insieme`() {
        val bar = listOf(Cell.QUARTER, Cell.SIXTEENTHS, Cell.QUARTER, Cell.QUARTER)
        val q = TapGroupsQuestion(SplitBar(60, List(4) { 60 }), bar)
        val right = bar.held().map { (it.at * 1000).toLong() }
        assertEquals("Nel secondo battito c’erano quattro semicrome.", q.check(right).text)
        assertEquals("Hai battuto 6 note, erano 7. Nel secondo battito c’erano quattro semicrome.", q.check(right.dropLast(1)).text)
        val even = q.check(right.indices.map { it * 500L })
        assertEquals("Il numero di note è giusto, ma non la loro distanza. Quattro semicrome uguali riempiono un battito.", even.text)
        // Le due strisce finiscono insieme, così le distanze si confrontano.
        assertEquals(even.rightStrip!!.notes.last().at, even.mineStrip!!.notes.last().at, 1e-9)
        assertFalse(q.check(List(7) { 0L }).correct)
        assertFalse(q.check(listOf(0L, 10L)).correct)
    }

    @Test fun `chi non batte il tempo salta le note veloci`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 } + Exercise.rhythm.filter { it.stage == 14 } + Exercise.SPLIT + Exercise.GROUPS)
        fun focus(skips: Boolean) = LessonPlan(progress.skills(), day, skips, Random(1), setOf(Track.RHYTHM)).focus
        assertEquals(Exercise.TAP_GROUPS, focus(false))
        assertEquals(Exercise.OFFBEAT, focus(true))
        repeat(20) { seed ->
            val lesson = LessonPlan(progress.skills(), day, true, Random(seed), setOf(Track.RHYTHM)).lesson()
            assertTrue(lesson.none { (it as? Ask)?.exercise == Exercise.TAP_GROUPS })
        }
    }

    @Test fun `in levare vuol dire a meta tra due clic`() = each<OffbeatQuestion>(Exercise.OFFBEAT) { level, q ->
        val clicks = q.sound.events.filter { it.instrument == Instrument.CLICK }.map { it.start }.sorted()
        val notes = q.sound.events.filter { it.instrument == Instrument.PIANO && it.gain > 0 }.map { it.start }.sorted()
        // Quattro clic di attesa, quattro battiti e uno dopo, uguale nei due casi.
        assertEquals(9, clicks.size)
        val asked = if (level == 1) notes.also { assertEquals(4, it.size) } else notes.takeLast(1)
        for (note in asked) {
            val before = clicks.last { it <= note + 1e-6 }
            assertEquals(if (q.answer == Option.ON_CLICK) 0.0 else q.bar.beat / 2, note - before, 1e-6)
            assertTrue(clicks.any { it > note })
        }
        // L'aiuto accende la luce a ogni clic e non a ogni nota.
        assertEquals(clicks, q.aidedSound.events.filter { it.cue != null }.map { it.start }.sorted())
        q.options.forEach { assertEquals(it == q.answer, q.check(it).correct) }
    }

    @Test fun `tre battute simili, una sola giusta`() {
        val asked = mutableMapOf<Int, MutableSet<Int>>()
        each<SyncopationQuestion>(Exercise.SYNCOPATIONS) { level, q ->
            assertEquals(3, q.choices.map { it.held() }.toSet().size)
            assertTrue(q.answer in q.choices && q.choices.all { it.beats == 4 })
            // Al primo gradino contare le note non basta.
            if (level == 1) assertEquals(1, q.choices.map { it.held().size }.toSet().size)
            asked.getOrPut(level) { mutableSetOf() } += q.choices.indexOf(q.answer)
            q.choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (!feedback.correct) assertEquals(Strip(4, given.held()), feedback.mineStrip)
            }
            // Un errore si ripropone con la stessa risposta.
            assertEquals(q.answer, factory.question(Exercise.SYNCOPATIONS, level, q.answer).answer)
        }
        assertEquals(List(3) { setOf(0, 1, 2) }, (1..3).map { asked.getValue(it) })
        val tied = listOf(Cell.QUARTER, Cell.TIED, Cell.QUARTER)
        val q = SyncopationQuestion(SplitBar(80, List(8) { 60 }), tied, Cell.syncopations(3).first())
        assertEquals(
            "Nel secondo battito c’erano crome legate, non due crome. La nota legata continua sul clic del terzo battito: lì non ne comincia un’altra.",
            q.check(listOf(Cell.QUARTER, Cell.EIGHTHS, Cell.EIGHTHS, Cell.QUARTER)).text,
        )
        assertTrue(q.copy(answer = q.choices.first { it[0] == Cell.SYNCOPATION }).check(tied).text.startsWith("Nel primo battito c’era una sincope, non una semiminima."))
        // Sul terzo clic davvero non comincia niente.
        assertTrue(tied.held().none { it.at == 2.0 })
    }

    @Test fun `la sincope si compone anche senza clic`() {
        assertEquals(10, Cell.SYNCOPATED.map { it.held() }.toSet().size)
        each<BuildSyncopationQuestion>(Exercise.BUILD_SYNCOPATION) { level, q ->
            assertEquals(4, q.answer.beats)
            assertEquals(1, q.answer.count { it == Cell.SYNCOPATION })
            assertTrue(q.answer.all { it in q.tiles })
            assertEquals(if (level == 2) 4 else 8, q.sound.events.count { it.instrument == Instrument.CLICK })
            // Nel confronto il clic c'è sempre.
            assertEquals(4, q.play(q.answer).events.count { it.instrument == Instrument.CLICK })
            assertTrue(q.sound.events.filter { it.gain > 0 && it.instrument == Instrument.PIANO }.all { it.midi in RANGE.first - 1..RANGE.last })
            for (other in Cell.SYNCOPATED) assertEquals(other == q.answer, q.check(other).correct)
        }
    }

    @Test fun `tre quarti e sei ottavi hanno le stesse crome`() = each<CompoundQuestion>(Exercise.COMPOUND) { level, q ->
        // Quattro battute da sei crome, qualunque sia il tempo.
        assertTrue(q.tune.melody.size == 4 && q.tune.melody.all { bar -> bar.sumOf { it.first } == 6 })
        val gains = if (level == 3) listOf(0.4f, 0.4f * 0.8f) else listOf(0.8f, 0.8f * 0.8f)
        val bass = q.sound.events.filter { it.gain in gains }.map { (it.start / q.tune.eighth).roundToInt() }.sorted()
        val stroke = if (q.answer == Option.THREE_FOUR) 2 else 3
        assertEquals(List(24 / stroke) { it * stroke }, bass)
        assertTrue(q.sound.events.all { it.cue == null })
        assertEquals(24 / stroke, q.aidedSound.events.count { it.cue != null })
        if (level < 3) {
            // La melodia da sola non dice il tempo: sono crome tutte uguali.
            assertTrue(q.tune.melody.dropLast(1).flatten().all { it.first == 1 })
        }
        q.options.forEach { assertEquals(it == q.answer, q.check(it).correct) }
    }

    @Test fun `i ritmi riempiono le loro battute`() {
        val asked = mutableMapOf<Int, MutableSet<Meter>>()
        each<BuildMetersQuestion>(Exercise.BUILD_METERS) { level, q ->
            val meter = q.bar.meter.also { asked.getOrPut(level) { mutableSetOf() } += it }
            assertEquals(meter.total, q.answer.beats)
            assertTrue(q.answer.toSet().size > 1 && q.answer.all { it in q.tiles })
            val clicks = q.sound.events.filter { it.instrument == Instrument.CLICK }.map { it.start }
            val first = q.sound.events.filter { it.instrument == Instrument.PIANO && it.gain > 0 }.minOf { it.start }
            // Una battuta di clic dà il tempo: tre battiti, oppure sei crome.
            assertEquals(if (meter == Meter.THREE_FOUR) 3 else 6, clicks.count { it < first - 1e-6 })
            assertEquals(6 * q.bar.eighth, first, 1e-6)
            assertTrue(q.sound.events.filter { it.gain > 0 && it.instrument == Instrument.PIANO }.all { it.midi in RANGE.first - 1..RANGE.last })
            for (other in meter.rhythms) {
                val feedback = q.check(other)
                assertEquals(other == q.answer, feedback.correct)
                if (!feedback.correct) assertEquals(Strip(meter.total, q.answer.held()), feedback.rightStrip)
            }
            assertEquals(q.answer, factory.question(Exercise.BUILD_METERS, level, q.answer).answer)
        }
        assertEquals(mapOf(1 to setOf(Meter.THREE_FOUR), 2 to setOf(Meter.SIX_EIGHT), 3 to Meter.entries.toSet()), asked)
        for (meter in Meter.entries) assertEquals(meter.rhythms.size, meter.rhythms.map { it.held() }.toSet().size)
        val q = BuildMetersQuestion(MeterBar(Meter.SIX_EIGHT, 0.33, List(12) { 60 }), listOf(Cell.DOTTED_QUARTER, Cell.THREE_EIGHTHS, Cell.DOTTED_QUARTER, Cell.DOTTED_QUARTER))
        assertEquals(
            "Nel secondo battito c’erano tre crome, non una semiminima e una croma. Le tre crome dividono il battito in tre note uguali.",
            q.check(listOf(Cell.DOTTED_QUARTER, Cell.QUARTER_EIGHTH, Cell.DOTTED_QUARTER, Cell.DOTTED_QUARTER)).text,
        )
    }

    @Test fun `i tocchi in tre quarti e in sei ottavi`() {
        val random = java.util.Random(4)
        for (meter in Meter.entries) {
            val bars = meter.tapped
            assertTrue("$meter: ${bars.size}", bars.size >= 8)
            fun question(bar: List<Cell>) = TapMetersQuestion(MeterBar(meter, 0.33, List(12) { 60 }), bar)
            for (bar in bars) for (speed in listOf(0.7, 1.0, 1.4)) assertTrue("$bar", question(bar).check(taps(bar, random, 0.0, speed)).correct)
            fun share(tapped: (List<Cell>) -> List<Long>) = List(1000) { bars[random.nextInt(bars.size)] }.count { question(it).check(tapped(it)).correct } / 1000.0
            val good = share { taps(it, random, 25.0) }
            val wrong = share { bar ->
                val near = meter.confusable.filter { other -> other.held().size == bar.held().size && other != bar && other.beats == bar.beats }
                taps(near[random.nextInt(near.size)], random, 25.0)
            }
            println("Batti in ${meter.label}: ${bars.size} ritmi, giusti accettati $good, sbagliati accettati $wrong")
            assertTrue("$meter: $good", good > 0.93)
            assertTrue("$meter: $wrong", wrong < 0.03)
        }
        // Dividere a metà il battito che va in tre è lo sbaglio più comune.
        val bar = listOf(Cell.QUARTER_EIGHTH, Cell.DOTTED_QUARTER, Cell.QUARTER_EIGHTH, Cell.DOTTED_QUARTER)
        val even = listOf(0.0, 0.5, 1.0, 2.0, 2.5, 3.0).map { (it * 1000).toLong() }
        val feedback = TapMetersQuestion(MeterBar(Meter.SIX_EIGHT, 0.33, List(12) { 60 }), bar).check(even)
        assertEquals("Il numero di note è giusto, ma non la loro distanza. La semiminima dura il doppio della croma, che porta al battito dopo.", feedback.text)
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
        progress.setLevel(Exercise.RESTS, 2)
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

    @Test fun `le tappe si imparano in poche settimane`() {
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
        println("Percorso ritmo dopo $lessons lezioni")
        assertTrue(Exercise.rhythm.all { progress.skill(it).acquired })
    }
}
