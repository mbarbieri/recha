package app.recha

import app.recha.exercise.BeatQuestion
import app.recha.exercise.ChangedQuestion
import app.recha.exercise.ChordQualityQuestion
import app.recha.exercise.ChordQuestion
import app.recha.exercise.ComposeQuestion
import app.recha.exercise.DirectionQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.FindHomeQuestion
import app.recha.exercise.FindIntervalQuestion
import app.recha.exercise.HomeOrNotQuestion
import app.recha.exercise.IntervalQuestion
import app.recha.exercise.IsolatedIntervalQuestion
import app.recha.exercise.KeyIntervalQuestion
import app.recha.exercise.MelodyQuestion
import app.recha.exercise.MemoryQuestion
import app.recha.exercise.MissingQuestion
import app.recha.exercise.NumberQuestion
import app.recha.exercise.Option
import app.recha.exercise.OptionQuestion
import app.recha.exercise.ProgressionQuestion
import app.recha.exercise.PullQuestion
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RANGE
import app.recha.exercise.RebuildQuestion
import app.recha.exercise.ResolvedQuestion
import app.recha.exercise.RhythmQuestion
import app.recha.exercise.SameQuestion
import app.recha.exercise.Shape
import app.recha.exercise.SingDegreeQuestion
import app.recha.exercise.SingQuestion
import app.recha.exercise.StepQuestion
import app.recha.exercise.TapQuestion
import app.recha.exercise.TapRhythmQuestion
import app.recha.exercise.VoiceQuestion
import app.recha.exercise.WiderQuestion
import app.recha.exercise.check
import app.recha.lesson.Ask
import app.recha.lesson.LessonPlan
import app.recha.lesson.SessionPlan
import app.recha.lesson.Theme
import app.recha.music.Bar
import app.recha.music.Degree
import app.recha.music.Harmony
import app.recha.music.Instrument
import app.recha.music.Interval
import app.recha.music.MIXED_RHYTHMS
import app.recha.music.Rhythm
import app.recha.music.Voice
import app.recha.music.Voicing
import app.recha.music.onsets
import app.recha.music.scale
import app.recha.music.walkHome
import app.recha.text.en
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
        Degree.TRIAD.forEach { degree -> assertEquals(200, degrees.count { it == degree }) }
        assertFalse(degrees.windowed(4).any { it.toSet().size == 1 })
    }

    @Test fun `la nota da indovinare corrisponde al grado e resta nell'estensione`() {
        for (level in 1..3) repeat(400) {
            val question = factory.number(level)
            val note = question.sound.events.maxBy { it.start }.midi
            assertEquals(question.answer.semitones, (note - question.tonic) % 12)
            assertTrue(note in RANGE)
            if (level == 1) assertFalse(question.answer == Degree.THREE)
            if (level < 3) assertEquals(0, question.octave)
        }
        assertTrue(List(100) { factory.number(3) }.any { it.octave == 1 })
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
            Degree.TRIAD.forEach { given ->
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

    @Test fun `un errore non finisce sotto un'etichetta che non lo riguarda`() {
        val theme = SessionPlan.phase(Theme.CHORDS)
        val plan = List(4) { Ask(LessonPlan.REVIEW, Exercise.SAME) } + List(4) { Ask(theme, Exercise.CHORDS) } + List(2) { Ask(LessonPlan.MIXED, Exercise.NUMBER) }
        assertEquals(8, LessonPlan.requeue(plan, 0, Exercise.SAME, Option.SAME).indexOfFirst { (it as Ask).forced != null })
        val full = plan.dropLast(2)
        assertEquals(full, LessonPlan.requeue(full, 0, Exercise.SAME, Option.SAME))
        // Una domanda sullo stesso tema può prendere il posto di un'altra.
        assertEquals(6, LessonPlan.requeue(plan, 4, Exercise.PROGRESSION, Harmony.TONIC).indexOfFirst { (it as Ask).forced != null })
    }

    @Test fun `un giro di cinque accordi si corregge anche sull'ultimo`() {
        val right = listOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.SUBDOMINANT, Harmony.TONIC)
        for (exercise in listOf(Exercise.PROGRESSION, Exercise.BASS_LINE)) {
            val feedback = ProgressionQuestion(exercise, 60, right.map(Voicing::close)).check(right.dropLast(1) + Harmony.DOMINANT)
            assertFalse(feedback.correct)
            assertTrue(feedback.text, "quint" in feedback.text)
        }
    }

    @Test fun `togliendo un grado fuori dal frammento si sente comunque un vuoto`() {
        for (steps in listOf((2..7).toList(), (0..5).toList(), (2..7).reversed().toList())) for (degree in Degree.entries - Degree.ONE) {
            val whole = MissingQuestion(60, steps, Degree.FOUR).reaching(degree).steps
            assertTrue(whole.indexOf(degree.step) in 1 until whole.lastIndex)
            assertEquals(steps.first() < steps.last(), whole.first() < whole.last())
            assertTrue(whole.containsAll(steps))
        }
    }

    @Test fun `un errore torna piu avanti, mai subito`() {
        val plan = List(3) { Ask(LessonPlan.REVIEW, Exercise.SHAPE) } + List(3) { Ask("Novità" en "", Exercise.NUMBER, aidVisible = true) } +
            List(6) { Ask(LessonPlan.MIXED, if (it % 2 == 0) Exercise.SAME else Exercise.NUMBER) }
        val after = LessonPlan.requeue(plan, 3, Exercise.NUMBER, Degree.FIVE)
        assertEquals(plan.size, after.size)
        assertEquals(7, after.indexOfFirst { (it as Ask).forced == Degree.FIVE })
        assertEquals(plan, LessonPlan.requeue(plan, plan.lastIndex - 1, Exercise.NUMBER, Degree.ONE))
    }

    private fun each(times: Int, exercise: Exercise, test: (Int, Question) -> Unit) {
        for (level in exercise.levels.indices.map { it + 1 }) {
            val questions = List(times) { factory.question(exercise, level) }
            Option.of(exercise)?.let { all -> all.forEach { option -> assertEquals(times / all.size, questions.count { it.answer == option }) } }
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
                is SingDegreeQuestion -> (0..11).map { q.tonic + it + 0.0 } + (q.tonic + 12.4)
                is NumberQuestion -> q.choices
                is RhythmQuestion -> q.choices
                is ChangedQuestion -> q.first.indices.toList()
                is MissingQuestion -> q.choices
                is ComposeQuestion -> MIXED_RHYTHMS
                is TapRhythmQuestion -> MIXED_RHYTHMS.map { r -> r.onsets().map { (it * 700).toLong() } }
                else -> return@repeat
            }
            answers.forEach { given ->
                val f = q.check(given)
                assertEquals(f.correct, f.mine == null && f.right == null)
                listOfNotNull(f.mine, f.right).forEach { score ->
                    assertTrue("$q", score.events.isNotEmpty() && score.events.all { it.instrument == Instrument.CLICK || it.gain == 0f || it.midi in 41..87 })
                }
                seen += "$exercise: ${f.title} | ${f.text}" + if (f.correct) "" else " | ${f.mineLabel} / ${f.rightLabel}"
            }
        }
        seen.forEach(::println)
    }

    @Test fun `passi e salti hanno la distanza del gradino`() = each(200, Exercise.STEP) { level, q ->
        q as StepQuestion
        assertTrue(q.first in 0..4 && q.second in 0..4)
        assertEquals(if (q.answer == Option.STEP) 1 else listOf(4, 3, 2)[level - 1], abs(q.first - q.second))
    }

    @Test fun `i gradi nuovi arrivano uno alla volta`() {
        each(400, Exercise.DEGREES) { level, q ->
            q as NumberQuestion
            assertEquals(Exercise.DEGREES, q.exercise)
            assertEquals(QuestionFactory.degreeChoices(level), q.choices)
            assertTrue(q.answer in q.choices)
            if (level < 4) assertEquals(0, q.octave)
            val note = q.sound.events.maxBy { it.start }.midi
            assertEquals(q.answer.semitones, (note - q.tonic) % 12)
            assertTrue(note in RANGE)
        }
        assertEquals(Degree.FIRST_FIVE.toSet(), List(100) { (factory.question(Exercise.DEGREES, 3) as NumberQuestion).answer }.toSet())
        // Nel livello 2 il 2 e il 4 non compaiono mai.
        for (level in 1..3) repeat(100) {
            assertTrue((factory.question(Exercise.NUMBER, level) as NumberQuestion).choices.all { it in Degree.TRIAD })
            assertTrue((factory.question(Exercise.REBUILD, level) as RebuildQuestion).answer.all { it in Degree.TRIAD })
        }
    }

    @Test fun `le melodie da scrivere passano da note vicine a salti`() = each(200, Exercise.DEGREE_MELODY) { level, q ->
        q as RebuildQuestion
        val distances = q.answer.zipWithNext { a, b -> abs(a.step - b.step) }
        assertEquals(if (level == 3) 4 else 3, q.answer.size)
        assertTrue(0 !in distances)
        if (level == 1) assertTrue(distances.all { it == 1 })
        if (level == 2) assertTrue(distances.any { it > 1 })
    }

    @Test fun `i disegni dei ritmi si somigliano sempre di piu`() {
        val positions = mutableListOf<Int>()
        each(300, Exercise.RHYTHM) { level, q ->
            q as RhythmQuestion
            assertEquals(3, q.choices.toSet().size)
            positions += q.choices.indexOf(q.answer)
            val distances = listOf(0 to 1, 0 to 2, 1 to 2).map { (a, b) -> q.choices[a].zip(q.choices[b]).count { (x, y) -> x != y } }
            when (level) {
                1 -> assertTrue(distances.all { it >= 2 })
                2 -> assertEquals(listOf(1, 1, 2), distances.sorted())
                3 -> assertEquals(1, q.choices.map { it.onsets().size }.toSet().size)
            }
        }
        (0..2).forEach { i -> assertEquals(300, positions.count { it == i }) }
    }

    @Test fun `il ritmo suona dopo quattro clic e con le note al posto giusto`() {
        for (exercise in listOf(Exercise.RHYTHM, Exercise.COMPOSE, Exercise.TAP_RHYTHM)) each(100, exercise) { level, q ->
            val bar = when (q) { is RhythmQuestion -> q.bar; is ComposeQuestion -> q.bar; else -> (q as TapRhythmQuestion).bar }
            @Suppress("UNCHECKED_CAST") val rhythm = q.answer as Rhythm
            val notes = q.sound.events.filter { it.instrument == Instrument.PIANO && it.gain > 0 }
            assertEquals(rhythm.onsets().size, notes.size)
            notes.zip(rhythm.onsets()).forEach { (note, onset) -> assertEquals(4 + onset, note.start / bar.beat, 1e-6) }
            val clicked = exercise != Exercise.COMPOSE || level == 1
            assertEquals(if (clicked) 8 else 4, q.sound.events.count { it.instrument == Instrument.CLICK })
            assertEquals(exercise != Exercise.RHYTHM && level == 3, notes.map { it.midi }.toSet().size > 1)
        }
    }

    @Test fun `un errore torna con la stessa risposta, se il gradino la prevede ancora`() {
        for (exercise in listOf(Exercise.DEGREE_MELODY, Exercise.RHYTHM, Exercise.COMPOSE, Exercise.TAP_RHYTHM, Exercise.CHANGED, Exercise.MISSING, Exercise.SCALE_MELODY, Exercise.INTERVALS_UP, Exercise.INTERVALS_IN_KEY)) for (from in 1..3) for (to in 1..3) repeat(20) {
            val answer = factory.question(exercise, from).answer
            val again = factory.question(exercise, to, answer).answer
            if (from == to) assertEquals(answer, again)
        }
    }

    @Test fun `un ritmo battuto si riconosce a ogni velocita e non si confonde con un altro`() {
        val random = Random(4)
        for (answer in MIXED_RHYTHMS) for (tapped in MIXED_RHYTHMS) for (speed in listOf(0.7, 1.0, 1.4)) {
            val q = TapRhythmQuestion(Bar(80, List(8) { 60 }, true), answer)
            // Tocchi imprecisi, fino a 35 millesimi di secondo.
            val taps = tapped.onsets().map { (5000 + it * 750 * speed).toLong() + random.nextLong(-35, 36) }
            assertEquals("$answer $tapped $speed", answer == tapped, q.check(taps).correct)
        }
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

    @Test fun `gli intervalli si riascoltano nell'ottava della nota`() {
        val question = NumberQuestion(55, Degree.FIVE, 1, Degree.FIRST_FIVE)
        assertEquals(74, question.sound.events.last().midi)
        val feedback = question.check(Degree.THREE)
        assertEquals(listOf(67, 71, 67, 71), feedback.mine!!.events.map { it.midi })
        assertEquals(listOf(67, 74, 67, 74), feedback.right!!.events.map { it.midi })
        assertEquals(listOf(67), question.check(Degree.ONE).mine!!.events.map { it.midi })
        // L'aiuto fa sentire ogni distanza tra cui scegliere, accendendo il suo grado.
        val aided = question.copy(choices = Degree.TRIAD).let { it.aidedSound.events.drop(it.sound.events.size) }
        assertEquals(listOf(67, 71, 67, 71, 67, 74, 67, 74), aided.map { it.midi })
        assertEquals(setOf(0, 2, 4), aided.mapNotNull { it.cue }.toSet())
    }

    @Test fun `il 6 e il 7 arrivano uno alla volta e non prima del livello 4`() {
        each(700, Exercise.SCALE_DEGREES) { level, q ->
            q as NumberQuestion
            assertEquals(QuestionFactory.scaleChoices(level), q.choices)
            if (level < 4) assertEquals(0, q.octave)
            val note = q.sound.events.maxBy { it.start }.midi
            assertEquals(q.answer.semitones, (note - q.tonic).mod(12))
            assertTrue(note in RANGE)
        }
        val octaves = List(700) { factory.question(Exercise.SCALE_DEGREES, 4) as NumberQuestion }
        for (degree in listOf(Degree.SIX, Degree.SEVEN)) assertTrue(octaves.any { it.answer == degree && it.octave == -1 })
        for (exercise in listOf(Exercise.DEGREES, Exercise.DEGREE_MELODY)) for (level in 1..3) repeat(100) {
            val q = factory.question(exercise, level)
            val choices = (q as? NumberQuestion)?.choices ?: (q as RebuildQuestion).choices
            assertTrue(choices.all { it in Degree.FIRST_FIVE })
        }
    }

    @Test fun `dal 6 e dal 7 si torna a casa salendo`() {
        assertEquals(listOf(69, 71, 72), walkHome(60, Degree.SIX).events.map { it.midi })
        assertEquals(listOf(71, 72), walkHome(60, Degree.SEVEN).events.map { it.midi })
    }

    @Test fun `la correzione dice che intervallo era e che suono ha`() {
        fun check(answer: Degree, given: Degree) = NumberQuestion(60, answer, 0, Degree.entries).check(given)
        assertEquals("Era il 5, una quinta", check(Degree.FIVE, Degree.FOUR).title)
        assertEquals("Ha un suono aperto e solido.", check(Degree.FIVE, Degree.FOUR).text)
        assertEquals("La quarta" to "La quinta", check(Degree.FIVE, Degree.FOUR).let { it.mineLabel to it.rightLabel })
        assertEquals("Giusto, è una sesta!", check(Degree.SIX, Degree.SIX).title)
        assertEquals("Era l’1, la nota di casa", check(Degree.ONE, Degree.THREE).title)
        assertEquals("La nota di casa", check(Degree.THREE, Degree.ONE).mineLabel)
    }

    @Test fun `il 7 sale a casa, gli altri gradi instabili scendono`() = each(200, Exercise.PULL) { level, q ->
        q as PullQuestion
        val other = listOf(Degree.FOUR, Degree.TWO, Degree.SIX)[level - 1]
        assertEquals(if (q.answer == Option.UP) Degree.SEVEN else other, q.degree)
        assertEquals(if (q.answer == Option.UP) Degree.ONE else Degree.entries[other.ordinal - 1], Degree.at(q.goal))
        assertTrue(q.note.events.single().midi in RANGE)
    }

    @Test fun `tra le due melodie cambia una sola nota, in ogni posizione`() {
        val positions = mutableMapOf<Int, MutableList<Int>>()
        each(300, Exercise.CHANGED) { level, q ->
            q as ChangedQuestion
            assertEquals(level + 2, q.first.size)
            assertEquals(listOf(q.answer), q.first.indices.filter { q.first[it] != q.second[it] })
            assertTrue(abs(q.first[q.answer] - q.second[q.answer]) in 2..4)
            assertTrue(q.notes.all { it in RANGE })
            positions.getOrPut(level) { mutableListOf() } += q.answer
        }
        positions.forEach { (level, all) -> (0..level + 1).forEach { i -> assertEquals(300.0 / (level + 2), all.count { it == i }.toDouble(), 2.0) } }
    }

    @Test fun `nella scala manca solo il grado della risposta, mai agli estremi`() {
        val starts = mutableSetOf<Int>()
        each(300, Exercise.MISSING) { level, q ->
            q as MissingQuestion
            assertEquals(if (level == 3) 6 else 8, q.steps.size)
            if (level < 3) assertEquals(if (level == 1) (0..7).toList() else (7 downTo 0).toList(), q.steps)
            assertTrue(q.steps.indexOf(q.answer.step) in 1 until q.steps.lastIndex)
            val heard = q.sound.events.filter { it.cue != null }.map { it.midi }
            assertEquals(q.steps.filter { it != q.answer.step }.map { q.tonic + scale(it) }, heard)
            if (level == 3) starts += q.steps.first()
        }
        assertEquals(setOf(0, 1, 2, 5, 6, 7), starts)
    }

    @Test fun `le melodie su tutta la scala hanno da tre a cinque note cantabili`() = each(200, Exercise.SCALE_MELODY) { level, q ->
        q as RebuildQuestion
        assertEquals(level + 2, q.answer.size)
        assertEquals(Degree.entries, q.choices)
        assertTrue(q.answer.zipWithNext { a, b -> abs(a.step - b.step) }.all { it in 1..4 })
        if (level == 1) assertTrue(q.answer.any { it.step > 4 })
    }

    @Test fun `canzoni e gradi della scala corrispondono all'intervallo`() {
        for (interval in Interval.entries) {
            interval.upSong?.let { assertEquals(it.title, interval.semitones, it.semitones) }
            interval.downSong?.let { assertEquals(it.title, -interval.semitones, it.semitones) }
            val top = interval.from.step + interval.number - 1
            assertEquals(interval.to, Degree.at(top))
            assertEquals(interval.semitones, scale(top) - scale(interval.from.step))
            for (up in listOf(true, false)) assertTrue(interval.hint(up).isNotEmpty())
        }
        // La canzone comincia l'intervallo sulla nota chiesta.
        val saints = Interval.MAJOR_THIRD.upSong!!.score(60).events.map { it.midi }
        assertEquals(listOf(60, 64, 65, 67), saints)
        val brahms = Interval.MINOR_THIRD.upSong!!.score(60).events.map { it.midi }
        assertEquals(listOf(60, 60, 63), brahms)
    }

    @Test fun `gli intervalli si confrontano a toni`() {
        assertEquals("un tono più ampia della quarta", Interval.FIFTH.compare(Interval.FOURTH))
        assertEquals("mezzo tono più stretta della terza maggiore", Interval.MINOR_THIRD.compare(Interval.MAJOR_THIRD))
        assertEquals("mezzo tono più stretto della quinta", Interval.TRITONE.compare(Interval.FIFTH))
        assertEquals("due toni e mezzo più stretta dell’ottava", Interval.FIFTH.compare(Interval.OCTAVE))
        assertEquals("cinque toni e mezzo più ampia della seconda minore", Interval.OCTAVE.compare(Interval.MINOR_SECOND))
    }

    @Test fun `l'intervallo piu ampio e quello della risposta, sempre meno evidente`() = each(400, Exercise.WIDER) { level, q ->
        q as WiderQuestion
        val sizes = q.notes.chunked(2).map { (a, b) -> abs(b - a) }
        assertEquals(q.answer == Option.FIRST, sizes[0] > sizes[1])
        assertTrue(abs(sizes[0] - sizes[1]) in listOf(6..10, 3..5, 2..2)[level - 1])
        assertTrue(q.starts[0] != q.starts[1])
        assertTrue(q.notes.all { it in RANGE })
        q.check(q.options.first { it != q.answer }).let { feedback ->
            assertTrue((feedback.mine!!.events + feedback.right!!.events).all { it.midi in RANGE })
        }
    }

    @Test fun `gli intervalli suonati hanno l'ampiezza e la direzione giuste`() {
        for (exercise in listOf(Exercise.INTERVALS_UP, Exercise.INTERVALS_DOWN, Exercise.INTERVALS_TOGETHER)) {
            each(360, exercise) { level, q ->
                q as IsolatedIntervalQuestion
                assertEquals(Interval.GROUPS[level - 1], q.choices)
                val (first, second) = q.sound.events
                val direction = if (exercise == Exercise.INTERVALS_DOWN) -1 else 1
                assertEquals(direction * q.answer.semitones, second.midi - first.midi)
                assertEquals(exercise == Exercise.INTERVALS_TOGETHER, first.start == second.start)
                assertTrue(q.notes.all { it in RANGE })
            }
        }
    }

    @Test fun `nella scala gli intervalli usano solo note della tonalita`() {
        val starts = mutableMapOf<Int, MutableSet<Int>>()
        each(360, Exercise.INTERVALS_IN_KEY) { level, q ->
            q as KeyIntervalQuestion
            assertTrue(q.answer in q.choices)
            assertEquals(q.answer.semitones, abs(scale(q.to) - scale(q.from)))
            assertEquals(q.answer.number, abs(q.to - q.from) + 1)
            assertEquals(listOf(q.from, q.to), q.sound.events.mapNotNull { it.cue })
            if (level == 1) assertEquals(0, q.from)
            if (level < 3) assertTrue(q.to > q.from)
            starts.getOrPut(level) { mutableSetOf() } += q.from
        }
        assertTrue(starts.getValue(2).size == 7)
    }

    @Test fun `una sola coppia contiene l'intervallo chiesto`() {
        val nearest = mutableMapOf<Int, MutableSet<Int>>()
        each(360, Exercise.FIND_INTERVAL) { level, q ->
            q as FindIntervalQuestion
            assertEquals(3, q.candidates.toSet().size)
            nearest.getOrPut(level) { mutableSetOf() } += q.candidates.filter { it != q.target }.minOf { abs(it.semitones - q.target.semitones) }
            assertTrue((q.sound.events + q.reference.events).all { it.midi in RANGE })
            assertEquals(q.target.semitones, q.reference.events.let { abs(it[1].midi - it[0].midi) })
            assertEquals(listOf(0, 0, 1, 1, 2, 2), q.sound.events.map { it.cue })
        }
        assertTrue(nearest.getValue(1).all { it >= 5 })
        assertTrue(nearest.getValue(2).all { it >= 2 })
        assertEquals(setOf(1), nearest.getValue(3))
    }

    @Test fun `un intervallo sbagliato si confronta dalla stessa nota`() {
        val seen = sortedSetOf<String>()
        for (exercise in Exercise.entries.filter { it.stage == 5 }) for (level in exercise.levels.indices) repeat(60) {
            val q = factory.question(exercise, level + 1)
            val choices: List<Any> = when (q) {
                is IntervalQuestion -> q.choices
                is FindIntervalQuestion -> listOf(0, 1, 2)
                else -> (q as OptionQuestion).options
            }
            choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (!feedback.correct) assertEquals(feedback.mine!!.events.first().midi, feedback.right!!.events.first().midi)
                seen += "${exercise.name} ${if (feedback.correct) "OK" else "NO"}: ${feedback.title} | ${feedback.text}"
            }
        }
        seen.groupBy { it.substringBefore(":") }.forEach { (_, texts) -> texts.shuffled(Random(1)).take(7).forEach(::println) }
        val q = KeyIntervalQuestion(60, 1, 3, Interval.GROUPS[2])
        assertEquals(
            "Dal 2 al 4 si contano tre gradi, compresi i due estremi: è una terza. È mezzo tono più stretta della terza maggiore.",
            q.check(Interval.MAJOR_THIRD).text,
        )
    }

    private val bassRange = QuestionFactory.LOWEST_BASS..62

    @Test fun `gli accordi contengono le note giuste, con il basso sotto e il grado chiesto in alto`() {
        for (voicing in Voicing.ALL) for (tonic in QuestionFactory.CHORD_TONICS) {
            val upper = voicing.upper(tonic)
            val classes = listOf(0, 4, 7).map { (tonic + voicing.harmony.root.semitones + it) % 12 }.toSet()
            assertEquals("$voicing", classes, upper.map { it % 12 }.toSet())
            assertEquals(3, upper.size)
            assertEquals(upper.sorted(), upper)
            assertEquals(tonic + scale(voicing.top), upper.last())
            assertEquals((tonic + voicing.harmony.root.semitones) % 12, voicing.bass(tonic) % 12)
            assertTrue(voicing.bass(tonic) < upper.first())
            assertTrue(upper.last() <= RANGE.last)
        }
        assertEquals(Voicing.ALL.size, Voicing.ALL.toSet().size)
    }

    @Test fun `tra maggiore e minore cambia solo la terza`() {
        val positions = mutableSetOf<Int>()
        each(300, Exercise.CHORD_QUALITY) { level, q ->
            q as ChordQualityQuestion
            val (major, minor) = listOf(Option.MAJOR, Option.MINOR).map { q.notesFor(it) }
            assertEquals(listOf(1), major.zip(minor) { a, b -> a - b }.filter { it != 0 })
            assertEquals(if (level == 3) 4 else 3, q.notes.size)
            assertTrue(q.notes.last() in RANGE && q.notes.first() in bassRange.first..RANGE.last)
            assertEquals(level > 1, q.sound.events.all { it.start == 0.0 })
            if (level == 3) positions += q.position
        }
        assertEquals(setOf(0, 1, 2), positions)
    }

    @Test fun `la voce da seguire si muove come dice la risposta`() {
        for ((exercise, voice) in listOf(Exercise.TOP_VOICE to Voice.TOP, Exercise.BASS_VOICE to Voice.BASS)) {
            each(300, exercise) { level, q ->
                q as VoiceQuestion
                assertEquals(voice, q.voice)
                val (a, b) = q.notes
                val (c, d) = q.notes(if (voice == Voice.TOP) Voice.BASS else Voice.TOP)
                assertEquals(when (q.answer) { Option.UP -> 1; Option.DOWN -> -1; else -> 0 }, (b - a).compareTo(0))
                if (level == 1 && a != b) assertTrue(abs(b - a) >= 5)
                if (level == 2 && voice == Voice.TOP) assertTrue(abs(b - a) <= 2)
                if (level > 1 && a == b) assertTrue(c != d)
                if (level == 3 && a != b) assertTrue((b > a) != (d > c) && c != d)
                assertTrue(q.chords.all { it.bass(q.tonic) in bassRange && it.upper(q.tonic).last() in RANGE })
                assertEquals(voice == Voice.BASS && level == 1, q.strongBass)
            }
        }
    }

    @Test fun `l'accordo da riconoscere varia posizione solo all'ultimo gradino`() {
        val tops = mutableMapOf<Int, MutableSet<Voicing>>()
        each(300, Exercise.CHORDS) { level, q ->
            q as ChordQuestion
            assertEquals(if (level == 1) 2 else 3, q.choices.size)
            assertTrue(q.answer in q.choices)
            assertTrue(q.chord.bass(q.tonic) in bassRange)
            tops.getOrPut(level) { mutableSetOf() } += q.chord
        }
        assertEquals(listOf(2, 3, Voicing.ALL.size), (1..3).map { tops.getValue(it).size })
    }

    @Test fun `i giri non ripetono mai un accordo di seguito`() {
        for ((exercise, lengths) in listOf(Exercise.BASS_LINE to listOf(3, 3, 4), Exercise.PROGRESSION to listOf(3, 4, 4))) {
            each(200, exercise) { level, q ->
                q as ProgressionQuestion
                assertEquals(lengths[level - 1], q.answer.size)
                assertTrue(q.answer.zipWithNext().all { (a, b) -> a != b })
                assertEquals(q.answer.indices.toList(), q.sound.events.mapNotNull { it.cue }.distinct())
                val again = factory.question(exercise, level, q.answer) as ProgressionQuestion
                assertEquals(q.answer, again.answer)
            }
        }
    }

    @Test fun `gli errori sugli accordi si spiegano`() {
        val seen = sortedSetOf<String>()
        for (exercise in Exercise.entries.filter { it.stage == 6 }) for (level in exercise.levels.indices) repeat(60) {
            val q = factory.question(exercise, level + 1)
            val choices: List<Any> = when (q) {
                is ChordQuestion -> q.choices
                is ProgressionQuestion -> listOf(q.answer, q.answer.reversed(), q.answer.dropLast(1) + Harmony.MAIN.first { it != q.answer.last() })
                else -> (q as OptionQuestion).options
            }
            choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                assertEquals(feedback.correct, feedback.mine == null)
                seen += "${exercise.name} ${if (feedback.correct) "OK" else "NO"}: ${feedback.title} | ${feedback.text}"
            }
        }
        seen.groupBy { it.substringBefore(":") }.forEach { (_, texts) -> texts.shuffled(Random(1)).take(7).forEach(::println) }
        val q = ChordQuestion(60, Voicing.close(Harmony.SUBDOMINANT), Harmony.MAIN)
        assertEquals(
            "Il basso era il 4, non il 5. L’accordo IV si allontana da casa, senza fretta di tornarci.",
            q.check(Harmony.DOMINANT).text,
        )
    }
}
