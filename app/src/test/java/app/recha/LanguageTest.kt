package app.recha

import app.recha.exercise.ArrivalQuestion
import app.recha.exercise.BluesChordQuestion
import app.recha.exercise.BuildMetersQuestion
import app.recha.exercise.BuildSyncopationQuestion
import app.recha.exercise.ChangedBarQuestion
import app.recha.exercise.ChangedQuestion
import app.recha.exercise.ChordQuestion
import app.recha.exercise.ChordTypeQuestion
import app.recha.exercise.ChromaticQuestion
import app.recha.exercise.CompleteQuestion
import app.recha.exercise.ComposeQuestion
import app.recha.exercise.DominantQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.FindHomeQuestion
import app.recha.exercise.FindIntervalQuestion
import app.recha.exercise.FindNoteQuestion
import app.recha.exercise.GroupQuestion
import app.recha.exercise.GuitarChordQuestion
import app.recha.exercise.GuitarLoopQuestion
import app.recha.exercise.GuitarModeQuestion
import app.recha.exercise.IntervalQuestion
import app.recha.exercise.LengthQuestion
import app.recha.exercise.LickQuestion
import app.recha.exercise.LoopQuestion
import app.recha.exercise.LoopStartQuestion
import app.recha.exercise.MissingChordQuestion
import app.recha.exercise.MissingQuestion
import app.recha.exercise.NewChordQuestion
import app.recha.exercise.NewKeyQuestion
import app.recha.exercise.NumberQuestion
import app.recha.exercise.OptionQuestion
import app.recha.exercise.PowerChordQuestion
import app.recha.exercise.ProgressionQuestion
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RebuildQuestion
import app.recha.exercise.RestsQuestion
import app.recha.exercise.RhythmQuestion
import app.recha.exercise.Shape
import app.recha.exercise.ShapeQuestion
import app.recha.exercise.SingDegreeQuestion
import app.recha.exercise.SingQuestion
import app.recha.exercise.SyncopationQuestion
import app.recha.exercise.TapGroupsQuestion
import app.recha.exercise.TapMetersQuestion
import app.recha.exercise.TapQuestion
import app.recha.exercise.TapRhythmQuestion
import app.recha.exercise.TranscribeQuestion
import app.recha.exercise.TwelveBarQuestion
import app.recha.exercise.WriteLoopQuestion
import app.recha.exercise.check
import app.recha.lesson.Curiosity
import app.recha.lesson.Ladder
import app.recha.lesson.Theme
import app.recha.music.BluesNote
import app.recha.music.Cell
import app.recha.music.Degree
import app.recha.music.FamousTune
import app.recha.music.Harmony
import app.recha.music.Interval
import app.recha.music.MIXED_RHYTHMS
import app.recha.music.held
import app.recha.music.onsets
import app.recha.text.Language
import app.recha.text.joined
import app.recha.text.midSentence
import kotlin.random.Random
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parole e segni che in un testo inglese dell'app non devono comparire. */
private val ITALIAN = Regex(
    "[àèéìòù«»]|\\b(il|lo|gli|un|una|di|del|della|che|non|con|sul|sulla|dal|dalla|nel|nella|al|da|tra|e|o|casa|nota|accordo|senti|ascolta|tocca|" +
        "due(?! for)|tre|quattro|giusto|era|sono|ci|mezzo|tono|terza|quinta|gradino|gradini|battuta|battito|lezione|oggi)\\b|\\b(l|un|c|all|dell|dall|sull|nell)’[a-zè1]",
    RegexOption.IGNORE_CASE,
)

/** «E» maiuscola è l'accordo o la corda. */
fun assertEnglish(text: String) {
    val found = ITALIAN.find(text.replace("Frère", "").replace("Boléro", "").replace("Sweet Child o’ Mine", "").replace("O Come, O Come", "").replace(Regex("\\bE\\b"), ""))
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
        is SingDegreeQuestion -> (0..11).map { q.tonic + it + 0.0 } + (q.tonic + 1.3)
        is TapQuestion -> listOf(1.0, 1.3, 0.8, 2.0, 0.5).map { speed -> List(TapQuestion.TAPS) { (it * q.tune.beat * 1000 / speed).toLong() } } +
            listOf(1.06, 0.94).map { change -> (1 until TapQuestion.TAPS).runningFold(0.0) { at, i -> at + q.tune.beat * 1000 * Math.pow(change, i.toDouble()) }.map(Double::toLong) }
        is NumberQuestion -> q.choices
        is RhythmQuestion -> q.choices
        is ChangedQuestion -> q.first.indices.toList()
        is ChangedBarQuestion -> q.first.indices.toList()
        is MissingQuestion -> q.choices
        is ComposeQuestion -> MIXED_RHYTHMS
        is TapRhythmQuestion -> MIXED_RHYTHMS.map { r -> r.onsets().map { (it * 700).toLong() } }
        is GroupQuestion -> q.choices
        is TapGroupsQuestion -> (Cell.tapped(1) + Cell.tapped(3) + listOf(q.answer)).map { bar -> bar.held().map { (it.at * 900).toLong() } }
        is LengthQuestion -> q.choices
        is SyncopationQuestion -> q.choices
        is BuildSyncopationQuestion -> Cell.SYNCOPATED
        is BuildMetersQuestion -> q.bar.meter.rhythms
        is TapMetersQuestion -> q.bar.meter.tapped.map { bar -> bar.held().map { (it.at * 900).toLong() } }
        is RestsQuestion -> Cell.bars(q.tiles.size - 2)
        is IntervalQuestion -> q.choices
        is ChordQuestion -> q.choices
        is ChordTypeQuestion -> q.choices
        is CompleteQuestion -> q.choices
        is ChromaticQuestion -> q.choices
        is NewKeyQuestion -> q.choices
        is RebuildQuestion -> listOf(q.answer, q.answer.reversed(), q.answer.dropLast(1) + Degree.ONE)
        is TranscribeQuestion -> listOf(q.answer, q.answer.reversed(), q.answer.dropLast(1) + Degree.TWO)
        is ProgressionQuestion -> listOf(q.answer, q.answer.reversed(), q.answer.dropLast(1) + Harmony.SUBDOMINANT)
        is LoopQuestion -> q.choices
        is LoopStartQuestion -> q.choices
        is WriteLoopQuestion -> listOf(q.answer, q.answer.dropLast(1) + Harmony.SUPERTONIC, q.given + q.answer.drop(q.given.size).map { Harmony.SUBDOMINANT })
        is NewChordQuestion -> q.choices
        is MissingChordQuestion -> q.choices
        is DominantQuestion -> q.choices
        is GuitarChordQuestion -> q.choices
        is GuitarLoopQuestion -> listOf(q.answer, q.answer.dropLast(1) + Harmony.SUPERTONIC, q.answer.map { Harmony.SUBDOMINANT })
        is PowerChordQuestion -> listOf(q.answer, q.answer.dropLast(1) + 7, q.answer.dropLast(1) + 3, q.answer.map { 0 })
        is ArrivalQuestion -> q.choices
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

    @Test fun `le curiosita sono nelle due lingue`() {
        val italian = Curiosity.entries.map { it.text }
        Language.current = Language.ENGLISH
        val english = Curiosity.entries.map { it.text }
        assertEquals(italian.size, (italian + english).toSet().size / 2)
        english.forEach(::assertEnglish)
        // Devono stare in poche righe.
        (italian + english).forEach { assertTrue(it, it.length <= 175 && it.last() == '.' && "  " !in it) }
    }

    @Test fun `la lingua del telefono sceglie quella dell'app`() {
        assertEquals(Language.ITALIAN, Language.of(listOf("it-IT")))
        assertEquals(Language.ENGLISH, Language.of(listOf("en-US", "it-IT")))
        assertEquals(Language.ITALIAN, Language.of(listOf("de-DE", "it-IT")))
        assertEquals(Language.ENGLISH, Language.of(listOf("ja-JP")))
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
