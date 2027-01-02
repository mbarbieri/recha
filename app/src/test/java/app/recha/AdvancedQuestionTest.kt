package app.recha

import app.recha.exercise.ChangedBarQuestion
import app.recha.exercise.ChordQuestion
import app.recha.exercise.ChordTypeQuestion
import app.recha.exercise.ChromaticQuestion
import app.recha.exercise.CompleteQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.InversionQuestion
import app.recha.exercise.KeyChangeQuestion
import app.recha.exercise.ModeQuestion
import app.recha.exercise.NewKeyQuestion
import app.recha.exercise.NumberQuestion
import app.recha.exercise.Option
import app.recha.exercise.OptionQuestion
import app.recha.exercise.OutsideQuestion
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RANGE
import app.recha.exercise.TranscribeQuestion
import app.recha.exercise.RebuildQuestion
import app.recha.exercise.check
import app.recha.music.ChordType
import app.recha.music.Chromatic
import app.recha.music.Degree
import app.recha.music.FamousTune
import app.recha.music.Fragment
import app.recha.music.Harmony
import app.recha.music.Mode
import app.recha.music.Voicing
import app.recha.music.scale
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le domande dei livelli 7 e 8. */
class AdvancedQuestionTest {
    private val factory = QuestionFactory(Random(11))
    private val stages = Exercise.path.filter { it.stage >= 7 }

    private inline fun <reified Q : Question> each(exercise: Exercise, times: Int = 300, check: (Int, Q) -> Unit) {
        for (level in exercise.levels.indices.map { it + 1 }) repeat(times) { check(level, factory.question(exercise, level) as Q) }
    }

    /** Le classi di altezza rispetto a casa. */
    private fun classes(notes: List<Int>, tonic: Int) = notes.map { Math.floorMod(it - tonic, 12) }.toSet()

    @Test fun `gli accordi della tonalita maggiore e minore hanno le note giuste`() {
        val expected = mapOf(
            Harmony.TONIC to setOf(0, 4, 7), Harmony.SUPERTONIC to setOf(2, 5, 9), Harmony.SUBDOMINANT to setOf(5, 9, 0),
            Harmony.DOMINANT to setOf(7, 11, 2), Harmony.SUBMEDIANT to setOf(9, 0, 4), Harmony.MINOR_TONIC to setOf(0, 3, 7),
            Harmony.MINOR_SUBDOMINANT to setOf(5, 8, 0), Harmony.MINOR_SUBMEDIANT to setOf(8, 0, 3), Harmony.MINOR_SUBTONIC to setOf(10, 2, 5),
            Harmony.MEDIANT to setOf(4, 7, 11), Harmony.SUBTONIC to setOf(10, 2, 5), Harmony.MINOR_MEDIANT to setOf(3, 7, 10), Harmony.MINOR_DOMINANT to setOf(7, 10, 2),
            Harmony.SUPERTONIC_SEVENTH to setOf(2, 5, 9, 0), Harmony.MEDIANT_SEVENTH to setOf(4, 7, 11, 2), Harmony.SUBMEDIANT_SEVENTH to setOf(9, 0, 4, 7),
            Harmony.DOMINANT_OF_DOMINANT to setOf(2, 6, 9, 0), Harmony.DOMINANT_OF_SUBMEDIANT to setOf(4, 8, 11, 2),
            Harmony.DOMINANT_OF_SUPERTONIC to setOf(9, 1, 4, 7), Harmony.DOMINANT_OF_SUBDOMINANT to setOf(0, 4, 7, 10),
        )
        assertEquals(Harmony.entries.toSet(), expected.keys)
        for (harmony in Harmony.entries) for (tonic in QuestionFactory.CHORD_TONICS) {
            val voicings = harmony.tops.map { Voicing(harmony, it) } + Voicing.close(harmony) + Voicing.INVERTED.filter { it.harmony == harmony }
            for (voicing in voicings) {
                val upper = voicing.upper(tonic)
                assertEquals("$voicing", expected[harmony], classes(upper + voicing.bass(tonic), tonic))
                assertEquals(3, upper.size)
                assertEquals(upper.sorted(), upper)
                if (harmony.type == null) assertEquals(tonic + scale(voicing.top, harmony.mode), upper.last())
                assertTrue("$voicing", voicing.bass(tonic) < upper.first() && voicing.bass(tonic) >= QuestionFactory.LOWEST_BASS && upper.last() <= RANGE.last)
                val degree = Math.floorMod(voicing.bass(tonic) - tonic, 12)
                assertTrue(degree in expected.getValue(harmony))
                assertEquals(voicing.inversion == 0, voicing.bassDegree == harmony.root)
            }
        }
    }

    @Test fun `una risposta giusta si puo sempre dare e tutte le note si sentono`() {
        for (exercise in stages) for (level in 1..3) {
            val answers = List(240) {
                val q = factory.question(exercise, level)
                assertEquals(exercise, q.exercise)
                assertTrue("$q", (q.sound.events + q.aidedSound.events).all { it.midi in QuestionFactory.LOWEST_BASS..81 })
                assertTrue(q.check(q.answer).correct)
                q.answer
            }
            val counts = answers.groupingBy { it }.eachCount()
            if (exercise != Exercise.TRANSCRIBE && exercise != Exercise.MINOR_MELODY) {
                assertTrue("$exercise $level: $counts", counts.values.max() - counts.values.min() <= 4)
                assertEquals(answers.first(), factory.question(exercise, level, answers.first()).answer)
            }
        }
    }

    @Test fun `tra i due modi cambiano solo i gradi abbassati`() = each<ModeQuestion>(Exercise.MODE) { level, q ->
        val (major, minor) = listOf(Option.MAJOR, Option.MINOR).map { q.play(it).events.map { event -> event.midi } }
        val differences = major.zip(minor).filter { (a, b) -> a != b }
        assertTrue(differences.isNotEmpty() && differences.all { (a, b) -> a - b == 1 && Math.floorMod(a - q.tonic, 12) in listOf(4, 9) })
        assertEquals(level == 1, q.steps.isEmpty())
        assertEquals(level == 3, q.sound.events.map { it.start }.let { it.size == it.toSet().size })
    }

    @Test fun `i gradi in minore suonano nella scala minore`() = each<NumberQuestion>(Exercise.MINOR_DEGREES) { _, q ->
        val note = q.sound.events.last().midi
        assertEquals(listOf(0, 2, 3, 5, 7, 8, 10)[q.answer.step], note - q.home)
        for (given in q.choices - q.answer) {
            val feedback = q.check(given)
            assertEquals(0, Math.floorMod(feedback.right!!.events.first().midi - q.tonic, 12))
            assertEquals(0, Math.floorMod(feedback.right!!.events.last().midi - note, 12))
        }
    }

    @Test fun `ogni tipo di accordo ha le sue note`() = each<ChordTypeQuestion>(Exercise.CHORD_TYPES) { level, q ->
        assertEquals(listOf(3, 3, 5)[level - 1], q.choices.size)
        assertEquals(q.answer.notes.size, q.sound.events.size)
        assertTrue(q.choices.all { type -> q.notes(type).all { it in RANGE } })
    }

    @Test fun `nei rivolti cambia solo il basso`() = each<InversionQuestion>(Exercise.INVERSIONS) { level, q ->
        val third = if (q.minor) 3 else 4
        assertEquals(mapOf(Option.ROOT to 0, Option.THIRD to third, Option.FIFTH to 7)[q.answer], Math.floorMod(q.bass(q.answer) - q.root, 12))
        assertEquals(setOf(0, third, 7), classes(q.upper, q.root))
        assertTrue(q.options.all { q.bass(it) < q.upper.first() && q.bass(it) >= QuestionFactory.LOWEST_BASS })
        assertTrue(level == 3 || !q.minor)
    }

    @Test fun `il giro nasconde un accordo solo e i rivolti arrivano alla fine`() {
        val inversions = mutableMapOf<Int, Int>()
        each<CompleteQuestion>(Exercise.COMPLETE) { level, q ->
            assertEquals(4, q.chords.size)
            assertTrue(q.missing in 1..3)
            assertTrue(q.chords.zipWithNext().all { (a, b) -> a.harmony != b.harmony })
            assertEquals(if (level == 2) Mode.MINOR else Mode.MAJOR, q.mode)
            assertTrue(q.chords.all { it.harmony in q.choices })
            assertTrue(q.chords.filterIndexed { i, _ -> i != q.missing }.all { it.inversion == 0 })
            if (q.chords[q.missing].inversion > 0) inversions.merge(level, 1, Int::plus)
            assertEquals((0..3).toList(), q.sound.events.mapNotNull { it.cue }.distinct())
        }
        assertEquals(setOf(3), inversions.keys)
        // Ogni accordo può mancare in più giri, altrimenti basterebbe ricordarli.
        for ((giri, key) in listOf(CompleteQuestion.MAJOR to Harmony.MAJOR_KEY, CompleteQuestion.MINOR to Harmony.MINOR_KEY)) {
            for (harmony in key) assertTrue("$harmony", giri.count { harmony in it.drop(1) } >= 2)
        }
    }

    @Test fun `una sola nota sta fuori dalla scala`() = each<OutsideQuestion>(Exercise.OUTSIDE) { level, q ->
        assertEquals(listOf(1, 4, 6)[level - 1], q.inside.size)
        val outside = q.outside.filter { Chromatic.of(it) != null }
        assertEquals(1, outside.size)
        assertTrue(q.inside.none { Chromatic.of(it) != null })
        assertEquals(listOf(q.index), q.inside.indices.filter { q.inside[it] != q.outside[it] })
        assertEquals(1, abs(q.inside[q.index] - q.outside[q.index]))
        assertTrue(q.outside.zipWithNext().all { (a, b) -> a != b })
        if (level > 1) assertEquals(1, abs(q.outside[q.index + 1] - q.outside[q.index]))
    }

    @Test fun `la nota fuori scala sta tra i due gradi detti`() = each<ChromaticQuestion>(Exercise.CHROMATIC) { level, q ->
        assertEquals(if (level == 1) 3 else 5, q.choices.size)
        assertEquals(q.answer.semitones, Math.floorMod(q.note - q.tonic, 12))
        assertEquals(1, q.answer.semitones - q.answer.lower.semitones)
        assertEquals(1, q.answer.upper.semitones - q.answer.semitones)
        assertEquals(1, q.line.count { Chromatic.of(it) != null })
    }

    @Test fun `la musica finisce nella casa dichiarata`() {
        each<KeyChangeQuestion>(Exercise.KEY_CHANGE) { level, q ->
            assertEquals(q.path.shift != 0, q.answer == Option.NEW_KEY)
            if (q.path.shift != 0) assertEquals(level > 1, abs(q.path.shift) == 5)
            val last = q.sound.events.filter { it.start == q.sound.events.last().start }.minBy { it.midi }.midi
            assertEquals(Math.floorMod(q.path.tonic + q.path.shift, 12), Math.floorMod(last, 12))
            if (level == 3) {
                // La seconda melodia esce dalla prima tonalità solo se la casa cambia.
                val second = q.sound.events.drop(q.path.melodies[0].size).map { Chromatic.of(it.midi - q.path.tonic) }
                assertEquals(q.answer == Option.NEW_KEY, second.any { it != null })
            }
        }
        each<NewKeyQuestion>(Exercise.NEW_KEY) { _, q ->
            assertEquals(q.answer.semitones, Math.floorMod(q.path.shift, 12))
            // L'accordo di arrivo è uno di quelli della vecchia tonalità.
            val home = q.sound.events.takeLast(4).map { it.midi }
            assertTrue(classes(home, q.path.tonic).none { Chromatic.of(it) != null })
        }
    }

    @Test fun `cambia una nota sola, nella battuta della risposta`() = each<ChangedBarQuestion>(Exercise.CHANGED_BAR) { level, q ->
        assertEquals(level + 1, q.first.size)
        assertTrue(q.first.all { bar -> bar.sumOf { it.beats } == 4.0 })
        val (a, b) = listOf(0, 1).map { q.bars(it).flatten() }
        assertEquals(a.map { it.beats }, b.map { it.beats })
        assertEquals(1, a.zip(b).count { (x, y) -> x != y })
        assertNotEquals(q.first[q.answer], q.changed)
        assertEquals((0..level * 2 + 1).toList(), q.sound.events.mapNotNull { it.cue }.distinct())
    }

    @Test fun `le melodie celebri tornano con le battute`() {
        for (tune in FamousTune.ALL) {
            assertEquals(tune.title, tune.totalBeats, tune.beatOf(tune.notes.size), 0.001)
            assertTrue(tune.title, tune.notes.all { it.step in -4..9 })
        }
        assertEquals(FamousTune.ALL.size, FamousTune.ALL.map { it.title }.toSet().size)
        assertEquals(9, FamousTune.ALL.count { it.mode == Mode.MINOR })
        // Ogni melodia esce al primo gradino, tranne quelle troppo corte.
        println("BRANI IN MINORE: " + QuestionFactory.FRAGMENTS.map { all -> all.filter { it.tune.mode == Mode.MINOR }.groupBy { it.tune.title }.mapValues { it.value.size } })
    }

    @Test fun `le melodie in minore si scrivono con i bemolli e il V resta maggiore`() {
        val minor = FamousTune.ALL.filter { it.mode == Mode.MINOR }
        for (tune in minor) {
            // Nell'accordo di V c'è il 7 alzato: la melodia non deve scontrarsi con il ♭7.
            tune.notes.forEachIndexed { i, note -> if (tune.chordAt(tune.beatOf(i)) == 4) assertNotEquals(tune.title, 6, note.step.mod(7)) }
            assertTrue(tune.title, QuestionFactory.FRAGMENTS.flatten().any { it.tune == tune })
        }
        // Nessun brano prevale sugli altri, anche se ha più pezzi.
        for (level in 1..3) {
            val drawn = List(3000) { (factory.question(Exercise.TRANSCRIBE, level) as TranscribeQuestion).fragment.tune }.groupingBy { it.title }.eachCount()
            assertEquals(30, drawn.size)
            assertTrue("$drawn", drawn.values.all { it in 50..160 })
        }
        val korobeiniki = minor.single { "Korobeiniki" in it.title }
        val question = TranscribeQuestion(57, Fragment(korobeiniki, 0, 6), accompanied = true)
        assertEquals(listOf(64, 59, 60, 62, 60, 59), question.sound.events.filter { it.cue != null }.map { it.midi })
        // Sotto, mi maggiore: mi, sol diesis e si.
        assertEquals(setOf(4, 8, 11), question.tune.events.filter { it.cue == null }.map { it.midi % 12 }.toSet())
        assertEquals(listOf(60), question.tile(Degree.THREE).events.map { it.midi })
        val feedback = question.check(question.answer.dropLast(1) + Degree.SEVEN)
        assertEquals("L’ultima nota era il 2, non il ♭7. Le altre sono giuste. Il brano è «Korobeiniki, la musica di Tetris».", feedback.text)
    }

    @Test fun `i frammenti da trascrivere sono vari, udibili e cantabili in ogni ottava`() {
        println("FRAMMENTI: ${QuestionFactory.FRAGMENTS.map { it.size }}, brani ${QuestionFactory.FRAGMENTS.map { all -> all.map { it.tune }.toSet().size }}")
        assertTrue(QuestionFactory.FRAGMENTS.all { it.size >= 40 })
        each<TranscribeQuestion>(Exercise.TRANSCRIBE) { level, q ->
            assertTrue(q.answer.size in if (level == 1) 5..6 else 7..8)
            val melody = q.fragment.notes.map { q.tonic + scale(it.step, q.mode) }
            assertTrue(melody.all { it in RANGE })
            assertEquals(melody, q.play(q.answer).events.map { it.midi })
            assertEquals(melody, q.sound.events.filter { it.cue != null }.map { it.midi })
            // Basso e accordi solo all'ultimo gradino.
            assertEquals(level == 3, q.tune.events.any { it.cue == null })
            val again = factory.question(Exercise.TRANSCRIBE, level, q.answer) as TranscribeQuestion
            assertEquals(q.answer, again.answer)
        }
    }

    @Test fun `gli errori dei livelli 7 e 8 si spiegano`() {
        val seen = sortedSetOf<String>()
        for (exercise in stages) for (level in 1..3) repeat(60) {
            val q = factory.question(exercise, level)
            val choices: List<Any> = when (q) {
                is OptionQuestion -> q.options
                is NumberQuestion -> q.choices
                is ChordQuestion -> q.choices
                is ChordTypeQuestion -> q.choices
                is CompleteQuestion -> q.choices
                is ChromaticQuestion -> q.choices
                is NewKeyQuestion -> q.choices
                is ChangedBarQuestion -> q.first.indices.toList()
                is RebuildQuestion -> listOf(q.answer, q.answer.dropLast(1) + Degree.entries.first { it != q.answer.last() }, q.answer.map { Degree.entries[(it.step + 1) % 7] })
                is TranscribeQuestion -> listOf(q.answer, q.answer.dropLast(1) + Degree.entries.first { it != q.answer.last() }, q.answer.map { Degree.entries[(it.step + 1) % 7] })
                else -> error("$q")
            }
            choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (feedback.correct) assertNull(feedback.mine)
                else {
                    val (mine, right) = listOf(feedback.mine!!, feedback.right!!)
                    val same = q is KeyChangeQuestion && q.answer == Option.SAME_KEY
                    assertEquals("$q", same, mine.events.map { it.midi } == right.events.map { it.midi })
                    assertTrue((mine.events + right.events).all { it.midi in QuestionFactory.LOWEST_BASS..84 })
                }
                assertTrue(feedback.text, "  " !in feedback.text && feedback.text.endsWith("."))
                seen += "${exercise.name} ${if (feedback.correct) "OK" else "NO"}: ${feedback.title} | ${feedback.text}"
            }
        }
        seen.groupBy { it.substringBefore(":") }.forEach { (_, texts) -> texts.shuffled(Random(1)).take(5).forEach(::println) }
        val q = ChordTypeQuestion(60, ChordType.SEVENTH, QuestionFactory.chordTypes(2))
        assertEquals(
            "L’accordo di settima è maggiore, con una nota in più che lo rende teso. Cambia una nota sola.",
            q.check(ChordType.MAJOR_SEVENTH).text,
        )
    }
}
