package app.recia

import app.recia.exercise.BeatQuestion
import app.recia.exercise.DirectionQuestion
import app.recia.exercise.Exercise
import app.recia.exercise.FindHomeQuestion
import app.recia.exercise.HomeOrNotQuestion
import app.recia.exercise.MelodyQuestion
import app.recia.exercise.MemoryQuestion
import app.recia.exercise.NumberQuestion
import app.recia.exercise.Option
import app.recia.exercise.OptionQuestion
import app.recia.exercise.Question
import app.recia.exercise.QuestionFactory
import app.recia.exercise.RANGE
import app.recia.exercise.ResolvedQuestion
import app.recia.exercise.SameQuestion
import app.recia.exercise.Shape
import app.recia.exercise.SingQuestion
import app.recia.exercise.TapQuestion
import app.recia.exercise.check
import app.recia.lesson.Ask
import app.recia.lesson.LessonPlan
import app.recia.music.Degree
import app.recia.music.Instrument
import app.recia.music.walkHome
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionTest {
    private val factory = QuestionFactory(Random(7))

    @Test fun `le melodie hanno la forma dichiarata, salti giusti e note udibili`() {
        val jumps = listOf(5..7, 3..4, 1..2)
        for (level in 1..3) repeat(400) {
            val question = factory.shape(level)
            val (a, b, c) = question.notes
            assertEquals(question.answer, Shape.entries.single { (b - a) * it.first > 0 && (c - b) * it.second > 0 })
            assertTrue(abs(b - a) in jumps[level - 1] && abs(c - b) in jumps[level - 1])
            assertTrue(question.notes.all { it in RANGE })
        }
    }

    @Test fun `le risposte sono equilibrate e mai tre uguali di fila`() {
        val answers = List(800) { factory.shape(1).answer }
        Shape.entries.forEach { shape -> assertEquals(200, answers.count { it == shape }) }
        val degrees = List(600) { factory.number(2).answer }
        Degree.entries.forEach { degree -> assertEquals(200, degrees.count { it == degree }) }
        assertFalse(degrees.windowed(4).any { it.toSet().size == 1 })
    }

    @Test fun `la nota da indovinare corrisponde al grado e resta nell'estensione`() {
        for (level in 1..3) repeat(400) {
            val question = factory.number(level)
            val note = question.sound.events.maxBy { it.start }.midi
            assertEquals(question.answer.semitones, (note - question.tonic) % 12)
            assertTrue(note in RANGE)
            if (level == 1) assertFalse(question.answer == Degree.THREE)
            if (level < 3) assertFalse(question.upperOctave)
        }
        assertTrue(List(100) { factory.number(3) }.any { it.upperOctave })
    }

    @Test fun `la tonalita cambia ogni quattro domande, poi sempre`() {
        val first = QuestionFactory(Random(1))
        val slow = List(12) { first.number(1).tonic }
        assertTrue(slow.chunked(4).all { it.toSet().size == 1 })
        assertTrue(slow.chunked(4).map { it.first() }.zipWithNext().all { (a, b) -> a != b })
        assertTrue(List(50) { first.number(2).tonic }.zipWithNext().all { (a, b) -> a != b })
    }

    @Test fun `le sequenze hanno la lunghezza del gradino e nessuna nota ripetuta di seguito`() {
        for (level in 1..3) repeat(200) {
            val question = factory.rebuild(level)
            assertEquals(level + 1, question.answer.size)
            assertTrue(question.answer.zipWithNext().none { (a, b) -> a == b })
        }
        assertTrue(factory.rebuild(3, listOf(Degree.ONE, Degree.FIVE)).answer.none { it == Degree.THREE })
    }

    @Test fun `ogni risposta sbagliata ha una spiegazione e un confronto`() {
        val seen = mutableSetOf<String>()
        repeat(200) {
            val shape = factory.shape(1)
            Shape.entries.forEach { given ->
                val feedback = shape.check(given)
                assertEquals(given == shape.answer, feedback.correct)
                assertEquals(given == shape.answer, feedback.mine == null)
                seen += "FORMA ${shape.answer}<-$given: ${feedback.title} | ${feedback.text}"
            }
            val number = factory.number(2)
            Degree.entries.forEach { given ->
                val feedback = number.check(given)
                assertEquals(given == number.answer, feedback.correct)
                seen += "NUMERO ${number.answer}<-$given: ${feedback.title} | ${feedback.text}"
            }
        }
        val rebuild = factory.rebuild(2, answer = listOf(Degree.ONE, Degree.FIVE, Degree.THREE))
        listOf("1 5 3", "1 5 1", "3 5 3", "3 1 5").forEach { text ->
            val given = text.split(" ").map { mapOf("1" to Degree.ONE, "3" to Degree.THREE, "5" to Degree.FIVE).getValue(it) }
            rebuild.check(given).let { seen += "RICOSTRUISCI 1 5 3<-$text: ${it.title} | ${it.text}" }
        }
        seen.sorted().forEach(::println)
    }

    @Test fun `il cammino verso casa scende per la scala maggiore`() {
        assertEquals(listOf(67, 65, 64, 62, 60), walkHome(60, Degree.FIVE).events.map { it.midi })
        assertEquals(listOf(64, 62, 60), walkHome(60, Degree.THREE).events.map { it.midi })
    }

    @Test fun `un errore torna piu avanti, mai subito`() {
        val plan = List(3) { Ask(LessonPlan.REVIEW, Exercise.SHAPE) } + List(3) { Ask("Novità", Exercise.NUMBER, aidVisible = true) } +
            List(6) { Ask(LessonPlan.MIXED, if (it % 2 == 0) Exercise.SAME else Exercise.NUMBER) }
        val after = LessonPlan.requeue(plan, 3, Exercise.NUMBER, Degree.FIVE)
        assertEquals(plan.size, after.size)
        assertEquals(7, after.indexOfFirst { (it as Ask).forced == Degree.FIVE })
        assertEquals(plan, LessonPlan.requeue(plan, plan.lastIndex - 1, Exercise.NUMBER, Degree.ONE))
    }

    private fun each(times: Int, exercise: Exercise, test: (Int, Question) -> Unit) {
        for (level in exercise.levels.indices.map { it + 1 }) {
            val questions = List(times) { factory.question(exercise, level) }
            Option.of(exercise)?.forEach { option -> assertEquals(times / 2, questions.count { it.answer == option }) }
            questions.forEach { question ->
                assertTrue("$question", question.sound.events.filter { it.instrument == Instrument.PIANO && it.gain > 0 }.all { it.midi in 41..81 })
                test(level, question)
            }
        }
    }

    @Test fun `distanze e direzioni rispettano i gradini`() {
        each(200, Exercise.SAME) { level, q ->
            q as SameQuestion
            assertEquals(if (q.answer == Option.SAME) 0 else listOf(7, 4, 2, 1)[level - 1], abs(q.second - q.first))
            assertTrue(q.first in RANGE && q.second in RANGE)
        }
        each(200, Exercise.DIRECTION) { level, q ->
            q as DirectionQuestion
            assertEquals(listOf(12, 7, 4, 2, 1)[level - 1], (q.second - q.first) * if (q.answer == Option.UP) 1 else -1)
            assertTrue(q.first in RANGE && q.second in RANGE)
        }
    }

    @Test fun `la nota estranea e alla distanza del gradino`() = each(200, Exercise.MEMORY) { level, q ->
        q as MemoryQuestion
        assertEquals(level + 1, q.notes.size)
        assertEquals(if (q.answer == Option.YES) 0 else listOf(5, 3, 2)[level - 1], q.notes.minOf { abs(it - q.probe) })
        assertTrue((q.notes + q.probe).all { it in RANGE })
    }

    @Test fun `tra due melodie cambia al massimo una nota`() = each(200, Exercise.MELODY) { level, q ->
        q as MelodyQuestion
        assertEquals(level + 2, q.first.size)
        assertEquals(if (q.answer == Option.SAME_MELODY) 0 else 1, q.first.zip(q.second).count { (a, b) -> a != b })
        assertTrue((q.first + q.second).all { it in RANGE })
    }

    @Test fun `i clic cadono sui battiti o fuori di quanto dice il gradino`() {
        each(100, Exercise.ON_BEAT) { level, q ->
            q as BeatQuestion
            val clicks = q.sound.events.filter { it.instrument == Instrument.CLICK }
            assertEquals(8, clicks.size)
            clicks.forEach { click ->
                val beats = click.start / q.tune.beat
                val expected = if (q.answer == Option.ON_TIME) 0.0 else listOf(0.35, 0.24, 0.15)[level - 1]
                assertEquals(expected, abs(beats - Math.round(beats)), 1e-6)
            }
        }
        each(20, Exercise.TAP) { level, q -> assertEquals(listOf(32, 12, 0)[level - 1], q.sound.events.count { it.instrument == Instrument.CLICK }) }
    }

    @Test fun `le melodie finiscono a casa o sospese, mai sul 3 o sul 5`() {
        each(200, Exercise.RESOLVED) { level, q ->
            q as ResolvedQuestion
            assertTrue(q.steps.size in 5..8 && 0 in q.steps)
            assertEquals(if (q.answer == Option.RESOLVED) 0 else listOf(-1, 3, 1)[level - 1], q.steps.last())
            assertTrue(q.sound.events.all { it.midi in RANGE })
        }
        each(200, Exercise.FIND_HOME) { level, q ->
            q as FindHomeQuestion
            assertEquals(level == 1, q.steps.last() == 0)
            assertEquals(3, q.choices.toSet().size)
            assertEquals(0, q.choices[q.answer])
        }
    }

    @Test fun `casa o no usa le note del gradino`() = each(200, Exercise.HOME_OR_NOT) { level, q ->
        q as HomeOrNotQuestion
        val allowed = listOf(setOf(0, 6, 3), setOf(0, 1), setOf(0, 2, 4), setOf(0, 1, 2, 3, 4, 6))[level - 1]
        assertTrue(q.step.mod(7) in allowed)
        assertTrue(q.note.events.single().midi in RANGE)
        assertTrue((q.walkHome.events.last().midi - q.tonic) % 12 == 0)
    }

    @Test fun `ogni errore dei nuovi esercizi ha spiegazione e confronto`() {
        val seen = sortedSetOf<String>()
        for (exercise in Exercise.entries) for (level in exercise.levels.indices.map { it + 1 }) repeat(60) {
            val q = factory.question(exercise, level)
            val answers: List<Any> = when (q) {
                is OptionQuestion -> q.options
                is FindHomeQuestion -> listOf(0, 1, 2)
                is SingQuestion -> listOf(q.tonic + 0.0, q.tonic + 12.4, q.tonic - 1.0, q.tonic + 4.0)
                else -> return@repeat
            }
            answers.forEach { given ->
                val f = q.check(given)
                assertEquals(f.correct, f.mine == null && f.right == null)
                listOfNotNull(f.mine, f.right).forEach { score ->
                    assertTrue("$q", score.events.isNotEmpty() && score.events.all { it.instrument == Instrument.CLICK || it.gain == 0f || it.midi in 41..84 })
                }
                seen += "$exercise: ${f.title} | ${f.text}" + if (f.correct) "" else " | ${f.mineLabel} / ${f.rightLabel}"
            }
        }
        seen.forEach(::println)
    }

    @Test fun `nei tocchi conta la regolarita e la velocita`() {
        val q = factory.question(Exercise.TAP, 1) as TapQuestion
        fun taps(interval: (Int) -> Double) = (0 until 15).runningFold(1000.0) { t, i -> t + interval(i) * q.tune.beat * 1000 }.map { it.toLong() }
        fun text(interval: (Int) -> Double) = q.check(taps(interval)).let { if (it.correct) "ok" else it.text.substringBefore(".") }
        assertEquals("ok", text { 1.0 })
        assertEquals("ok", text { if (it % 2 == 0) 1.08 else 0.92 })
        assertEquals("Hai accelerato verso la fine", text { 1.2 - it * 0.03 })
        assertEquals("Hai rallentato verso la fine", text { 0.8 + it * 0.03 })
        assertEquals("I tocchi non erano regolari", text { if (it % 2 == 0) 1.25 else 0.75 })
        assertEquals("Hai battuto due volte per ogni pulsazione", text { 0.5 })
        assertEquals("Hai battuto una volta ogni due pulsazioni", text { 2.0 })
        assertEquals("Hai battuto più veloce della musica", text { 0.85 })
        assertEquals("Hai battuto più lento della musica", text { 1.2 })
    }

    @Test fun `una risposta in ottava alta torna alla casa piu vicina`() {
        val question = NumberQuestion(55, Degree.FIVE, true, Degree.entries)
        assertEquals(74, question.sound.events.last().midi)
        assertEquals(67, question.check(Degree.ONE).right!!.events.last().midi)
    }
}
