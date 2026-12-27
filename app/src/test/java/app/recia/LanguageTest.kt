package app.recia

import app.recia.exercise.BluesChordQuestion
import app.recia.exercise.ChangedBarQuestion
import app.recia.exercise.ChangedQuestion
import app.recia.exercise.ChordQuestion
import app.recia.exercise.ChordTypeQuestion
import app.recia.exercise.ChromaticQuestion
import app.recia.exercise.CompleteQuestion
import app.recia.exercise.ComposeQuestion
import app.recia.exercise.Exercise
import app.recia.exercise.FindHomeQuestion
import app.recia.exercise.FindIntervalQuestion
import app.recia.exercise.FindNoteQuestion
import app.recia.exercise.GuitarModeQuestion
import app.recia.exercise.IntervalQuestion
import app.recia.exercise.LickQuestion
import app.recia.exercise.MissingQuestion
import app.recia.exercise.NewKeyQuestion
import app.recia.exercise.NumberQuestion
import app.recia.exercise.OptionQuestion
import app.recia.exercise.ProgressionQuestion
import app.recia.exercise.Question
import app.recia.exercise.QuestionFactory
import app.recia.exercise.RebuildQuestion
import app.recia.exercise.RhythmQuestion
import app.recia.exercise.Shape
import app.recia.exercise.ShapeQuestion
import app.recia.exercise.SingQuestion
import app.recia.exercise.TapQuestion
import app.recia.exercise.TapRhythmQuestion
import app.recia.exercise.TranscribeQuestion
import app.recia.exercise.TwelveBarQuestion
import app.recia.exercise.check
import app.recia.lesson.Ladder
import app.recia.lesson.Theme
import app.recia.music.BluesNote
import app.recia.music.Degree
import app.recia.music.FamousTune
import app.recia.music.Harmony
import app.recia.music.Interval
import app.recia.music.MIXED_RHYTHMS
import app.recia.music.onsets
import app.recia.text.Language
import app.recia.text.joined
import app.recia.text.midSentence
import java.util.Locale
import kotlin.random.Random
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parole e segni che in un testo inglese dell'app non devono comparire. */
private val ITALIAN = Regex(
    "[àèéìòù«»]|\\b(il|lo|gli|un|una|di|del|della|che|non|con|sul|sulla|dal|dalla|nel|nella|al|da|tra|e|o|casa|nota|accordo|senti|ascolta|tocca|" +
        "due(?! for)|tre|quattro|giusto|era|sono|ci|mezzo|tono|terza|quinta|gradino|gradini|battuta|battito|lezione|oggi)\\b|(l|un|c|all|dell|dall|sull|nell)’[a-zè1]",
    RegexOption.IGNORE_CASE,
)

fun assertEnglish(text: String) {
    val found = ITALIAN.find(text.replace("Frère", "").replace(Regex("(high|low) E"), ""))
    assertTrue("«${found?.value}» in: $text", found == null)
}

class LanguageTest {
    private val factory = QuestionFactory(Random(5))

    @After fun italian() { Language.current = Language.ITALIAN }

    /** Molte risposte possibili, giuste e sbagliate. */
    private fun answers(q: Question): List<Any> = when (q) {
        is OptionQuestion -> q.options
        is ShapeQuestion -> Shape.entries
        is FindHomeQuestion, is FindIntervalQuestion -> listOf(0, 1, 2)
        is SingQuestion -> listOf(q.tonic + 0.0, q.tonic + 1.0, q.tonic - 4.0)
        is TapQuestion -> listOf(1.0, 1.3, 0.8, 2.0, 0.5).map { speed -> List(TapQuestion.TAPS) { (it * q.tune.beat * 1000 / speed).toLong() } } +
            listOf(1.06, 0.94).map { change -> (1 until TapQuestion.TAPS).runningFold(0.0) { at, i -> at + q.tune.beat * 1000 * Math.pow(change, i.toDouble()) }.map(Double::toLong) }
        is NumberQuestion -> q.choices
        is RhythmQuestion -> q.choices
        is ChangedQuestion -> q.first.indices.toList()
        is ChangedBarQuestion -> q.first.indices.toList()
        is MissingQuestion -> q.choices
        is ComposeQuestion -> MIXED_RHYTHMS
        is TapRhythmQuestion -> MIXED_RHYTHMS.map { r -> r.onsets().map { (it * 700).toLong() } }
        is IntervalQuestion -> q.choices
        is ChordQuestion -> q.choices
        is ChordTypeQuestion -> q.choices
        is CompleteQuestion -> q.choices
        is ChromaticQuestion -> q.choices
        is NewKeyQuestion -> q.choices
        is RebuildQuestion -> listOf(q.answer, q.answer.reversed(), q.answer.dropLast(1) + Degree.ONE)
        is TranscribeQuestion -> listOf(q.answer, q.answer.reversed(), q.answer.dropLast(1) + Degree.TWO)
        is ProgressionQuestion -> listOf(q.answer, q.answer.reversed(), q.answer.dropLast(1) + Harmony.SUBDOMINANT)
        is BluesChordQuestion -> q.choices
        is TwelveBarQuestion -> (1..if (q.rows) 3 else 12).toList()
        is FindNoteQuestion -> q.marked ?: q.board.positions(BluesNote.entries)
        is GuitarModeQuestion -> q.choices
        is LickQuestion -> q.positions.indices.drop(1).flatMap { i -> q.marked.map { p -> q.positions.toMutableList().also { it[i] = p } } }
    }

    @Test fun `in inglese ogni commento e inglese`() {
        Language.current = Language.ENGLISH
        val seen = sortedSetOf<String>()
        for (exercise in Exercise.entries) for (level in exercise.levels.indices.map { it + 1 }) repeat(40) {
            val q = factory.question(exercise, level)
            answers(q).forEach { given ->
                val f = q.check(given)
                val text = "${f.title} | ${f.text}" + if (f.correct) "" else " | ${f.mineLabel} / ${f.rightLabel}"
                assertEnglish(text)
                assertTrue(text, "  " !in text && f.text.last() in ".?")
                assertTrue(text, f.text.first().let { it.isUpperCase() || it.isDigit() })
                seen += "${exercise.name} ${if (f.correct) "OK" else "NO"}: $text"
            }
        }
        seen.groupBy { it.substringBefore(":") }.forEach { (_, texts) -> texts.shuffled(Random(1)).take(4).forEach(::println) }
    }

    @Test fun `in inglese ogni nome e inglese`() {
        Language.current = Language.ENGLISH
        val names = Exercise.entries.flatMap { it.levels + it.title } + Exercise.stages + Theme.entries.map { it.label } + Ladder.STEPS + FamousTune.ALL.map { it.title } +
            Interval.entries.flatMap { listOf(it.label, it.definite, it.indefinite, it.hint(true), it.hint(false)) }
        // Il titolo francese resta francese.
        (names - "Au clair de la lune").forEach(::assertEnglish)
    }

    @Test fun `la lingua del telefono sceglie quella dell'app`() {
        assertEquals(Language.ITALIAN, Language.of(listOf(Locale.ITALY)))
        assertEquals(Language.ENGLISH, Language.of(listOf(Locale.US, Locale.ITALY)))
        assertEquals(Language.ITALIAN, Language.of(listOf(Locale.GERMANY, Locale.ITALY)))
        assertEquals(Language.ENGLISH, Language.of(listOf(Locale.JAPAN)))
    }

    @Test fun `elenchi e nomi dentro una frase`() {
        assertEquals("1, 3 e 5", listOf("1", "3", "5").joined())
        assertEquals("due note", "Due note".midSentence())
        assertEquals("I7, IV7 o V7", "I7, IV7 o V7".midSentence())
        Language.current = Language.ENGLISH
        assertEquals("1, 3 and 5", listOf("1", "3", "5").joined())
        assertEquals("Dorian or Mixolydian", "Dorian or Mixolydian".midSentence())
        assertEquals("a half step narrower than the major third", Interval.MINOR_THIRD.compare(Interval.MAJOR_THIRD))
        assertEquals("three half steps wider than the major second", Interval.FOURTH.compare(Interval.MAJOR_SECOND))
    }
}
