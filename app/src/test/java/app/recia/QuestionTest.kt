package app.recia

import app.recia.exercise.Exercise
import app.recia.exercise.NumberQuestion
import app.recia.exercise.QuestionFactory
import app.recia.exercise.RANGE
import app.recia.exercise.Shape
import app.recia.exercise.check
import app.recia.lesson.Ask
import app.recia.lesson.LessonPlan
import app.recia.music.Degree
import app.recia.music.walkHome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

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

    @Test fun `la lezione ha 12 domande e un errore torna piu avanti, mai subito`() {
        repeat(200) {
            val plan = LessonPlan.lesson()
            assertEquals(12, plan.count { it is Ask })
            val mixed = plan.takeLast(6).map { (it as Ask).exercise }
            Exercise.entries.forEach { exercise -> assertEquals(2, mixed.count { it == exercise }) }
            assertTrue(mixed.zipWithNext().all { (a, b) -> a != b })
            val after = LessonPlan.requeue(plan, 4, Exercise.NUMBER, Degree.FIVE)
            assertEquals(plan.size, after.size)
            val slot = after.indexOfFirst { (it as? Ask)?.forced == Degree.FIVE }
            assertTrue(slot >= 7)
        }
        val end = LessonPlan.lesson()
        assertEquals(end, LessonPlan.requeue(end, end.lastIndex - 1, Exercise.NUMBER, Degree.ONE))
    }

    @Test fun `una risposta in ottava alta torna alla casa piu vicina`() {
        val question = NumberQuestion(55, Degree.FIVE, true, Degree.entries)
        assertEquals(74, question.sound.events.last().midi)
        assertEquals(67, question.check(Degree.ONE).right!!.events.last().midi)
    }
}
