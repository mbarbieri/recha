package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.ArrivalQuestion
import app.recha.exercise.DominantFactory
import app.recha.exercise.DominantQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.GuitarChordQuestion
import app.recha.exercise.GuitarLoopFactory
import app.recha.exercise.GuitarLoopQuestion
import app.recha.exercise.LoopQuestion
import app.recha.exercise.LoopStartQuestion
import app.recha.exercise.MissingChordQuestion
import app.recha.exercise.NewChordFactory
import app.recha.exercise.NewChordQuestion
import app.recha.exercise.PowerChordQuestion
import app.recha.exercise.Question
import app.recha.exercise.QuestionFactory
import app.recha.exercise.Track
import app.recha.exercise.WriteLoopQuestion
import app.recha.exercise.check
import app.recha.lesson.AndroidStore
import app.recha.lesson.Ask
import app.recha.lesson.GuidedListening
import app.recha.lesson.LessonPlan
import app.recha.lesson.Progress
import app.recha.lesson.SessionPlan
import app.recha.lesson.Theme
import app.recha.music.Chart
import app.recha.music.ChordType
import app.recha.music.CompleteLoops
import app.recha.music.Degree
import app.recha.music.DominantLoops
import app.recha.music.GuitarKey
import app.recha.music.Harmony
import app.recha.music.Loops
import app.recha.music.Mode
import app.recha.music.Position
import app.recha.music.PowerLoops
import app.recha.music.Voicing
import app.recha.music.cadence
import app.recha.music.from
import app.recha.music.scale
import kotlin.math.abs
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

/** I giri di accordi delle canzoni, le prime due tappe: quelli più comuni, poi gli accordi iii e ♭VII. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LoopsTest {
    private val day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { day }
    private val factory = QuestionFactory(Random(5))

    private inline fun <reified Q : Question> each(exercise: Exercise, check: (Int, Q) -> Unit) {
        for (level in 1..3) repeat(300) { check(level, factory.question(exercise, level) as Q) }
    }

    private fun starts(question: Question, tonic: Int) = question.sound.events.filter { it.start > cadence(tonic).duration }

    @Test fun `ogni giro ha accordi diversi uno dopo l'altro`() {
        for (loop in Loops.COMMON + Loops.THIRDS.flatten()) {
            assertEquals(4, loop.size)
            assertTrue("$loop", loop.zipWithNext().all { (a, b) -> a != b })
        }
        assertEquals(Loops.COMMON.size, Loops.COMMON.toSet().size)
        for (level in 1..3) {
            val charts = Chart.all(level)
            assertEquals(charts.size, charts.map { it.chords }.toSet().size)
            assertTrue(charts.size >= 12)
            for (chart in charts) {
                assertTrue("$chart", chart.chords.zipWithNext().all { (a, b) -> a != b })
                assertEquals(if (level == 3) 8 else 4, chart.bars.size)
                assertEquals(if (level == 2) 1 else 0, chart.bars.count { it.size == 2 })
            }
        }
        // Le canzoni si abbinano solo a giri che si possono sentire davvero.
        val heard = Loops.COMMON + CompleteLoops.THIRD.with + CompleteLoops.FLAT_SEVEN.with + CompleteLoops.MINOR_THIRD.without + (1..3).flatMap { DominantLoops.toWrite(it) }
        assertTrue(Loops.SONGS.keys.all { it in heard })
    }

    @Test fun `quale giro si riconosce dall'accordo del gradino`() {
        val answers = mutableMapOf<Int, MutableSet<List<Harmony>>>()
        var moved = 0
        each<LoopQuestion>(Exercise.LOOP) { level, q ->
            answers.getOrPut(level) { mutableSetOf() } += q.answer
            assertEquals(3, q.choices.toSet().size)
            assertTrue(q.answer in q.choices)
            val same = q.choices.map { it.first() }.toSet().size == 1
            when (level) {
                1 -> assertTrue(same && q.choices.map { it[1] }.toSet().size == 3)
                2 -> assertTrue(q.choices.map { it[2] }.toSet().size == 3 && q.choices.map { it.take(2) + it.last() }.toSet().size == 1)
                else -> if (!same) { moved++; assertTrue(q.choices.all { other -> (0..3).any { q.answer.from(it) == other } }) }
            }
            // Dopo la cadenza il giro passa due volte.
            assertEquals((0..3) + (0..3), starts(q, q.tonic).filter { it.cue != null }.groupBy { it.start }.toSortedMap().values.map { it.first().cue }.let { cues -> cues.filterIndexed { i, cue -> i == 0 || cues[i - 1] != cue } })
            q.choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (!feedback.correct) assertEquals(given to q.answer, feedback.mineChords to feedback.rightChords)
            }
            assertEquals(q.answer, factory.question(Exercise.LOOP, level, q.answer).answer)
        }
        assertTrue(moved in 90..210)
        assertTrue("$answers", answers.values.all { it.size >= 8 })
    }

    @Test fun `il basso resta udibile e in primo piano con l'aiuto`() = each<LoopQuestion>(Exercise.LOOP) { _, q ->
        assertTrue(q.sound.events.all { it.midi in QuestionFactory.LOWEST_BASS..81 })
        val loud = q.aidedSound.events.filter { it.cue != null }.groupBy { it.start }.values.mapNotNull { chord -> chord.minBy { it.midi }.takeIf { it.duration > 1.3 } }
        assertTrue(loud.all { it.gain > 0.6f })
    }

    @Test fun `il giro in cerchio parte da un accordo solo`() {
        val asked = mutableMapOf<Int, MutableSet<Harmony>>()
        each<LoopStartQuestion>(Exercise.LOOP_START) { level, q ->
            asked.getOrPut(level) { mutableSetOf() } += q.answer
            assertEquals(q.answer, q.loop.first())
            assertEquals(Loops.CIRCLE.toSet(), q.loop.toSet())
            q.choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                assertEquals(feedback.correct, feedback.song != null)
            }
            assertEquals(q.answer, factory.question(Exercise.LOOP_START, level, q.answer).answer)
        }
        assertEquals(listOf(2, 3, 4), asked.values.map { it.size })
    }

    @Test fun `il giro da scrivere va a tempo`() = each<WriteLoopQuestion>(Exercise.WRITE_LOOP) { level, q ->
        assertEquals(if (level == 3) 4 else 0, q.given.size)
        assertEquals(q.given, q.answer.take(q.given.size))
        val played = q.play(q.answer).events.groupBy { it.cue!! }
        assertEquals(q.answer.indices.toSet(), played.keys)
        // Ogni battuta dura uguale, anche quella con due accordi.
        val at = played.mapValues { (_, notes) -> notes.minOf { it.start } }
        var i = 0
        q.chart.bars.forEachIndexed { bar, chords -> assertTrue(abs(at.getValue(i) - bar * 1.6) < 1e-6); i += chords.size }
        assertTrue(q.check(q.answer).correct)
        assertNull(q.check(q.answer).mine)
        val wrong = q.answer.dropLast(1) + Harmony.MAJOR_KEY.first { it != q.answer.last() }
        val feedback = q.check(wrong)
        assertFalse(feedback.correct)
        // Si riascolta solo ciò che si è scritto.
        assertEquals(q.answer.drop(q.given.size), feedback.rightChords)
        assertEquals(q.given.size, feedback.right!!.events.minOf { it.cue!! })
        assertEquals(q.answer, factory.question(Exercise.WRITE_LOOP, level, q.answer).answer)
    }

    @Test fun `i commenti dicono dove e che cosa`() {
        val loop = LoopQuestion(60, Loops.of("I V vi IV"), emptyList(), strummed = false)
        assertEquals("Il giro è I–V–vi–IV.", loop.check(loop.answer).text)
        assertEquals("With or Without You", loop.check(loop.answer).song!!.title)
        assertEquals("Il secondo accordo era il V, non il vi. Segui il basso.", loop.check(Loops.of("I vi IV V")).text)
        assertEquals("Gli accordi sono gli stessi, ma il giro partiva dal I, non dal vi.", loop.check(Loops.of("vi IV I V")).text)
        assertEquals("Il giro è I–vi–ii–V. È il famoso «giro di do».", Loops.of("I vi ii V").let { loop.copy(answer = it).check(it).text })
        val start = LoopStartQuestion(60, Harmony.SUBMEDIANT, emptyList())
        assertEquals("Il giro è vi–IV–I–V. Il I arriva per terzo.", start.check(Harmony.SUBMEDIANT).text)
        assertEquals("Il I arrivava per terzo: il giro partiva dal vi.", start.check(Harmony.TONIC).text)
        val write = WriteLoopQuestion(60, Chart.of("I | vi | ii | V"), 0)
        assertEquals("Il terzo accordo era il ii, non il IV. Gli altri sono giusti.", write.check(Loops.of("I vi IV V")).text)
        val eight = WriteLoopQuestion(60, Chart(Loops.of("I V vi IV I V IV I").map(::listOf)), 4)
        assertEquals("L’ottavo accordo era il I, non il V. Gli altri sono giusti.", eight.check(Loops.of("I V vi IV I V IV V")).text)
    }

    /** La domanda ha tutte le risposte, ognuna si riconosce e può tornare dopo un errore. */
    private fun answers(exercise: Exercise, level: Int): Map<Any, List<Question>> {
        val questions = List(300) { factory.question(exercise, level) }
        for (q in questions) {
            assertEquals(exercise, q.exercise)
            assertTrue("$q", (q.sound.events + q.aidedSound.events).all { it.midi in QuestionFactory.LOWEST_BASS..81 })
            NewChordFactory.choices(exercise, level).forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                if (!feedback.correct) assertTrue((feedback.mine!!.events + feedback.right!!.events).all { it.midi in QuestionFactory.LOWEST_BASS..81 })
            }
            assertEquals(q.answer, factory.question(exercise, level, q.answer).answer)
        }
        return questions.groupBy { it.answer }.also { found ->
            assertEquals(NewChordFactory.choices(exercise, level).toSet(), found.keys)
            assertTrue(found.values.all { it.size >= 30 })
        }
    }

    @Test fun `il I e il iii all'ultimo gradino hanno spesso lo stesso basso`() {
        for (level in 1..2) assertTrue(answers(Exercise.THIRD_CHORD, level).values.flatten().all { (it as NewChordQuestion).chord.inversion == 0 })
        val tonics = answers(Exercise.THIRD_CHORD, 3).getValue(Harmony.TONIC).map { it as NewChordQuestion }
        val inverted = tonics.filter { it.chord.inversion == 1 }
        assertTrue(inverted.size > tonics.size / 3 && inverted.size < tonics.size)
        for (q in inverted) {
            // Accanto al iii più vicino cambia una nota sola.
            val rival = q.rival(Harmony.MEDIANT)
            assertEquals(q.chord.bass(q.tonic), rival.bass(q.tonic))
            assertEquals(1, q.chord.upper(q.tonic).zip(rival.upper(q.tonic)).count { (a, b) -> a != b })
            assertEquals("C’era l’1 al posto del 7. Il basso era il 3, come nel iii.", q.check(Harmony.MEDIANT).text)
        }
        val third = NewChordQuestion(Exercise.THIRD_CHORD, 60, Voicing.close(Harmony.MEDIANT), emptyList())
        assertEquals("C’era il 7 al posto dell’1. Il basso era il 3, non l’1.", third.check(Harmony.TONIC).text)
        assertEquals("C’era il 7 al posto dell’1.", third.copy(inversions = true).check(Harmony.TONIC).text)
        // Dopo l'accordo si sente da sola la nota che cambia.
        assertEquals(listOf(0, 11), third.check(Harmony.TONIC).let { listOf(it.mine!!, it.right!!) }.map { Math.floorMod(it.events.last().midi - 60, 12) })
    }

    @Test fun `il V e il ♭VII salgono al I`() {
        for (level in 1..2) for (q in answers(Exercise.FLAT_SEVEN_CHORD, level).values.flatten()) {
            q as NewChordQuestion
            assertEquals(mapOf(Harmony.SUBDOMINANT to 5, Harmony.DOMINANT to 7, Harmony.SUBTONIC to 10)[q.answer], q.chord.bass(q.tonic) - q.tonic + 12)
        }
        val q = NewChordQuestion(Exercise.FLAT_SEVEN_CHORD, 60, Voicing.close(Harmony.SUBTONIC), emptyList())
        val feedback = q.check(Harmony.DOMINANT)
        assertEquals("Il basso era il ♭7, non il 5. Il ♭7 sale all’1 di un tono: è più morbido del V.", feedback.text)
        val tops = listOf(feedback.mine!!, feedback.right!!).map { score -> score.events.groupBy { it.start }.toSortedMap().values.map { chord -> chord.maxOf { it.midi } } }
        assertEquals(listOf(listOf(71, 72), listOf(70, 72)), tops)
        assertEquals("L’accordo ♭VII è maggiore e sta un tono sotto il I: è comune nel rock.", q.check(Harmony.SUBTONIC).text)
        assertTrue(answers(Exercise.FLAT_SEVEN_CHORD, 3).values.flatten().all { it is MissingChordQuestion })
    }

    @Test fun `l'accordo nascosto non si indovina leggendo gli altri`() {
        for (loops in listOf(CompleteLoops.THIRD, CompleteLoops.FLAT_SEVEN, CompleteLoops.MINOR_THIRD)) {
            assertTrue(loops.with.all { loops.chord in it } && loops.without.none { loops.chord in it })
            for (loop in loops.with + loops.without) assertTrue("$loop", loop.size == 4 && loop.zipWithNext().all { (a, b) -> a != b })
        }
        for (level in 1..3) {
            val found = answers(Exercise.MISSING_CHORD, level)
            val new = CompleteLoops.newChord(level)
            assertTrue(found.keys.all { (it as Harmony).mode == Mode.MINOR || level < 3 || it == Harmony.DOMINANT })
            for ((answer, questions) in found) {
                val shown = questions.map { it as MissingChordQuestion }.onEach { q ->
                    assertEquals(answer, q.loop[q.missing])
                    assertTrue(q.missing > 0)
                }.count { q -> new in q.loop.filterIndexed { i, _ -> i != q.missing } }
                // L'accordo nuovo non c'è mai due volte; quando manca un altro, a volte si vede e a volte no.
                if (answer == new) assertEquals(0, shown) else assertTrue("$answer $shown", shown in questions.size / 5..questions.size * 4 / 5)
            }
        }
    }

    @Test fun `i commenti sull'accordo che manca`() {
        val q = MissingChordQuestion(Exercise.MISSING_CHORD, 60, Mode.MAJOR, Loops.of("I ♭VII IV I"), 1, emptyList())
        assertEquals("Hey Jude", q.check(Harmony.SUBTONIC).song!!.title)
        val wrong = q.check(Harmony.DOMINANT)
        assertEquals("Il basso stava sul ♭7, non sul 5. L’accordo ♭VII è maggiore e sta un tono sotto il I: è comune nel rock.", wrong.text)
        assertEquals(Loops.of("I V IV I") to q.loop, wrong.mineChords to wrong.rightChords)
        assertEquals(Degree.SEVEN, Harmony.SUBTONIC.root)
        assertEquals("♭7", Harmony.SUBTONIC.rootLabel)
    }

    @Test fun `la seconda tappa si apre dopo la prima e presenta ogni accordo nuovo`() {
        progress.acquireFromTest(Exercise.path)
        assertEquals(18, plan(Track.LOOPS).focus!!.stage)
        progress.acquireFromTest(Exercise.loops.filter { it.stage == 18 })
        // All'ultima difficoltà si apre già la tappa dopo.
        for (level in 1..2) {
            Exercise.loops.filter { it.stage == 19 }.forEach { if (level > 1) { progress.markIntroduced(it); progress.setLevel(it, level) } }
            val lesson = plan(Track.LOOPS).lesson()
            val focus = lesson.filterIsInstance<GuidedListening>().single().exercise
            assertEquals(19, focus.stage)
        }
    }

    /** Tutte le risposte escono, si riconoscono e possono tornare; i suoni restano nei limiti. */
    private fun dominants(exercise: Exercise, level: Int, expected: Collection<Harmony>): Map<Any, List<Question>> {
        val questions = List(400) { factory.question(exercise, level) }
        for (q in questions) {
            assertEquals(exercise, q.exercise)
            val choices = when (q) { is DominantQuestion -> q.choices; is ArrivalQuestion -> q.choices; else -> (q as MissingChordQuestion).choices }
            assertTrue(q.answer in choices)
            choices.forEach { given ->
                val feedback = q.check(given)
                assertEquals(given == q.answer, feedback.correct)
                val sounds = listOfNotNull(q.sound, q.aidedSound, feedback.mine, feedback.right, feedback.arrival)
                assertTrue("$q", sounds.flatMap { it.events }.all { it.midi in QuestionFactory.LOWEST_BASS..81 })
            }
            assertEquals(q.answer, factory.question(exercise, level, q.answer).answer)
        }
        return questions.groupBy { it.answer }.also { found ->
            assertEquals(expected.toSet(), found.keys)
            assertTrue(found.values.all { it.size >= 40 })
        }
    }

    @Test fun `la dominante e l'accordo minore si distinguono solo per la terza`() {
        for ((minor, dominant) in DominantFactory.pairs(3)) {
            assertEquals(minor.root to minor.tops, dominant.root to dominant.tops)
            for (top in minor.tops) {
                val changed = Voicing(minor, top).upper(60).zip(Voicing(dominant, top).upper(60)).filter { (a, b) -> a != b }
                assertEquals(1, changed.size)
                assertEquals(1, changed.single().let { (a, b) -> b - a })
                assertEquals(Voicing(minor, top).bass(60), Voicing(dominant, top).bass(60))
            }
        }
        for (level in 1..3) {
            val found = dominants(Exercise.MINOR_OR_DOMINANT, level, DominantFactory.pairs(level).flatten())
            assertTrue(found.values.flatten().all { if (level == 3) it is MissingChordQuestion else it is DominantQuestion })
        }
        val q = DominantQuestion(60, Voicing.close(Harmony.DOMINANT_OF_DOMINANT), DominantFactory.pairs(1).single())
        val feedback = q.check(Harmony.SUPERTONIC_SEVENTH)
        assertEquals("Era l’accordo V7/V", feedback.title)
        assertEquals("La terza era mezzo tono più alta, fuori dalla scala: è una dominante.", feedback.text)
        assertEquals(listOf(5, 6), listOf(feedback.mine!!, feedback.right!!).map { Math.floorMod(it.events.last().midi - 60, 12) })
        assertEquals("L’accordo V7/V tira verso il V, come il V tira verso casa.", q.check(q.answer).text)
        // Dentro un giro il commento parla ancora della terza: il basso è lo stesso.
        val missing = MissingChordQuestion(Exercise.MINOR_OR_DOMINANT, 60, Mode.MAJOR, Loops.of("I V7/V V I"), 1, q.choices)
        assertEquals(feedback.text, missing.check(Harmony.SUPERTONIC_SEVENTH).text)
    }

    @Test fun `la dominante si ferma prima dell'arrivo`() {
        for (level in 1..3) for (q in dominants(Exercise.DOMINANT_PULL, level, DominantFactory.arrivals(level)).values.flatten()) {
            q as ArrivalQuestion
            // Il basso della dominante sta una quinta sopra quello dell'arrivo.
            assertEquals(7, Math.floorMod(q.dominant.root.semitones - q.answer.root.semitones, 12))
            assertEquals(q.position, q.sound.events.mapNotNull { it.cue }.max())
            assertEquals(q.position + 1, q.aidedSound.events.mapNotNull { it.cue }.max())
            assertTrue(q.before.last() != q.answer && q.before.last().root != q.dominant.root)
        }
        val q = ArrivalQuestion(60, Loops.of("I IV"), Harmony.DOMINANT_OF_SUBMEDIANT, DominantFactory.arrivals(1))
        val right = q.check(Harmony.SUBMEDIANT)
        assertEquals("V7/vi tira verso il vi: ora lo senti arrivare.", right.text)
        assertEquals(setOf(2, 3), right.arrival!!.events.map { it.cue }.toSet())
        val wrong = q.check(Harmony.DOMINANT)
        assertEquals("Tirava verso il vi", wrong.title)
        assertEquals("Il basso va dal 3 al 6, come dal 5 all’1.", wrong.text)
        assertNull(wrong.arrival)
    }

    @Test fun `i giri da scrivere con le dominanti`() {
        for (level in 1..3) {
            val loops = DominantLoops.toWrite(level)
            assertEquals(loops.size, loops.toSet().size)
            for (loop in loops) {
                assertEquals(4, loop.size)
                assertEquals(if (level == 3) 2 else 1, loop.count { it.target != null })
                assertTrue("$loop", loop.zipWithNext().all { (a, b) -> a != b })
                // Due di fila: la prima tira verso la fondamentale della seconda.
                loop.zipWithNext().filter { (a, b) -> a.target != null && b.target != null }.let { pairs ->
                    if (level == 3) assertEquals(pairs.single().first.target!!.root, pairs.single().second.root)
                }
            }
        }
        each<WriteLoopQuestion>(Exercise.WRITE_DOMINANTS) { level, q ->
            assertEquals(if (level == 1) q.answer.indexOfFirst { it.target != null } else null, q.marked)
            assertTrue(q.answer.all { it in q.tiles.flatten() })
            assertTrue((q.sound.events + q.aidedSound.events).all { it.midi in QuestionFactory.LOWEST_BASS..81 })
            assertTrue(q.check(q.answer).correct)
            assertFalse(q.check(q.answer.reversed()).correct)
            assertEquals(q.answer, factory.question(Exercise.WRITE_DOMINANTS, level, q.answer).answer)
        }
        val alice = WriteLoopQuestion(60, Chart(Loops.of("V7/ii V7/V V I").map(::listOf)), 0, Exercise.WRITE_DOMINANTS)
        assertEquals("Alice’s Restaurant", alice.check(alice.answer).song!!.title)
        assertEquals("Il secondo accordo era il V7/V, non il ii. Gli altri sono giusti.", alice.check(Loops.of("V7/ii ii V I")).text)
    }

    @Test fun `la terza tappa si apre dopo la seconda`() {
        progress.acquireFromTest(Exercise.path + Exercise.loops.filter { it.stage < 20 })
        for (level in 1..3) {
            Exercise.loops.filter { it.stage == 20 }.forEach { if (level > 1) { progress.markIntroduced(it); progress.setLevel(it, level) } }
            assertEquals(20, plan(Track.LOOPS).lesson().filterIsInstance<GuidedListening>().single().exercise.stage)
        }
    }

    @Test fun `le forme alla chitarra hanno le note dell'accordo`() {
        for (key in GuitarKey.entries) for (harmony in key.harmonies) {
            val chord = key.chord(harmony)
            val root = if (harmony == Harmony.SUBTONIC) 10 else harmony.root.semitones
            val type = harmony.type ?: if (harmony in listOf(Harmony.SUPERTONIC, Harmony.SUBMEDIANT)) ChordType.MINOR else ChordType.MAJOR
            assertEquals("$key $harmony", type, chord.type)
            assertEquals("$key $harmony", type.notes.map { (it + root) % 12 }.toSet(), chord.notes().map { Math.floorMod(it - key.tonic, 12) }.toSet())
            // La corda più grave suona la fondamentale; le dita stanno nei primi quattro tasti.
            assertEquals("$key $harmony", root, Math.floorMod(chord.notes().first() - key.tonic, 12))
            assertEquals(6, chord.frets.size)
            assertTrue(chord.frets.filterNotNull().all { it in 0..4 })
            // Con il barré restano al massimo tre dita per gli altri tasti; senza, quattro.
            val lowest = chord.frets.filterNotNull().min()
            assertTrue("$key $harmony", chord.frets.filterNotNull().count { it > if (chord.barre == null) 0 else lowest } <= if (chord.barre == null) 4 else 3)
        }
        assertEquals(listOf("Sol", "La m", "Do", "Re", "Mi m"), Harmony.MAJOR_KEY.map { GuitarKey.G.chord(it).label })
        assertEquals(0..5, GuitarKey.C.chord(Harmony.SUBDOMINANT).barre)
        assertNull(GuitarKey.G.chord(Harmony.DOMINANT).barre)
        assertEquals("la", GuitarKey.G.label(capo = 2))
    }

    @Test fun `quale accordo suoni`() {
        for (level in 1..3) {
            val questions = List(300) { factory.question(Exercise.GUITAR_CHORD, level) as GuitarChordQuestion }
            assertEquals(GuitarLoopFactory.keys(level).toSet(), questions.map { it.key }.toSet())
            assertEquals(GuitarLoopFactory.choices(level).toSet(), questions.map { it.answer }.toSet())
            for (q in questions) {
                assertEquals(q.choices.size, q.choices.map { q.key.chord(it).label }.toSet().size)
                assertTrue(q.choices.all { q.check(it).correct == (it == q.answer) })
                assertEquals(q.answer, factory.question(Exercise.GUITAR_CHORD, level, q.answer).answer)
            }
        }
        val q = GuitarChordQuestion(GuitarKey.G, Harmony.SUBMEDIANT, Harmony.MAJOR_KEY)
        assertEquals("Era Mi minore", q.check(Harmony.SUBDOMINANT).title)
        assertEquals("In sol il vi è Mi minore, il IV è Do.", q.check(Harmony.SUBDOMINANT).text)
        assertEquals("In sol è il vi.", q.check(Harmony.SUBMEDIANT).text)
    }

    @Test fun `il giro alla chitarra e il capotasto`() {
        each<GuitarLoopQuestion>(Exercise.WRITE_GUITAR_LOOP) { level, q ->
            assertEquals(level > 1, q.strummed)
            assertTrue(if (level == 3) q.capo in 1..5 else q.capo == 0)
            // Le battute durano uguale e gli accordi si danno il cambio senza sovrapporsi.
            val bars = q.play(q.answer).events.groupBy { it.cue!! }.toSortedMap().values
            assertEquals(4, bars.size)
            bars.zipWithNext().forEach { (a, b) -> assertTrue(a.maxOf { it.end } <= b.minOf { it.start } + 1e-6) }
            assertTrue(q.sound.events.all { it.midi in 40..84 })
            assertTrue(q.check(q.answer).correct)
            assertEquals(q.answer, factory.question(Exercise.WRITE_GUITAR_LOOP, level, q.answer).answer)
        }
        val q = GuitarLoopQuestion(GuitarKey.G, Loops.of("I V vi IV"), strummed = false)
        assertEquals("Sol, Re, Mi minore, Do. Il giro è I–V–vi–IV.", q.check(q.answer).text)
        assertEquals("With or Without You", q.check(q.answer).song!!.title)
        assertEquals("Il terzo accordo era il vi: in sol è Mi minore, non La minore. Gli altri sono giusti.", q.check(Loops.of("I V ii IV")).text)
        assertEquals("Il terzo accordo era il vi: con le forme di sol è Mi minore, non La minore. Gli altri sono giusti.", q.copy(capo = 2).check(Loops.of("I V ii IV")).text)
        // Il capotasto alza tutto dello stesso intervallo.
        assertEquals(q.play(q.answer).events.map { it.midi + 2 }, q.copy(capo = 2).let { it.play(it.answer) }.events.map { it.midi })
    }

    @Test fun `le fondamentali dei power chord stanno tutte sulle due corde gravi`() {
        for (level in 1..3) assertEquals(PowerLoops.of(level).size, PowerLoops.of(level).toSet().size)
        assertEquals(listOf(0, 5, 7), PowerLoops.roots(1))
        assertEquals(listOf(-2, 0, 3, 5, 7), PowerLoops.roots(2))
        each<PowerChordQuestion>(Exercise.POWER_CHORDS) { level, q ->
            assertEquals(listOf(0), q.given)
            assertTrue(q.answer.size in 3..4 && q.answer.zipWithNext().all { (a, b) -> a != b })
            val points = PowerChordQuestion.STRINGS.flatMap { string -> q.frets.map { Position(string, it) } }
            assertTrue(points.all { it.fret > 0 })
            for (root in q.answer) assertEquals(if (root == 3) 2 else 1, points.count { q.canTouch(it) && q.board.semitones(it) == root })
            assertTrue(q.sound.events.all { it.midi in QuestionFactory.LOWEST_BASS..81 })
            assertTrue(q.check(q.answer).correct)
            assertEquals(q.answer, factory.question(Exercise.POWER_CHORDS, level, q.answer).answer)
        }
        val q = PowerChordQuestion(5, listOf(0, -2, 5, 0), 2)
        assertEquals("Hey Jude", q.check(q.answer).song!!.title)
        assertEquals("Le fondamentali sono 1–♭7–4–1.", q.check(q.answer).text)
        assertEquals("Il secondo accordo era sul ♭7, non sul 5: sta due tasti sotto l’1, sulla stessa corda. Gli altri sono giusti.", q.check(listOf(0, 7, 5, 0)).text)
        assertEquals("Il terzo accordo era sul 4, non sul 5: sta sulla corda la, allo stesso tasto dell’1. Gli altri sono giusti.", q.check(listOf(0, -2, 7, 0)).text)
    }

    @Test fun `la quarta tappa entra nelle lezioni solo con la chitarra`() {
        progress.acquireFromTest(Exercise.path + Exercise.loops.filter { !it.needsGuitar } + Exercise.guitar)
        assertNull(plan(Track.LOOPS).focus)
        assertEquals(21, plan(Track.LOOPS, Track.GUITAR).focus!!.stage)
        // Nemmeno il punteggio dei giri la conta, per chi non suona la chitarra.
        repeat(80) { Exercise.loops.filter { !it.needsGuitar }.forEach { exercise -> progress.record(exercise, true) } }
        progress.loops = true
        assertEquals(1000, progress.rating().extras[Track.LOOPS])
        progress.guitar = true
        assertEquals(750, progress.rating().extras[Track.LOOPS])
    }

    private fun plan(vararg extra: Track, last: Track = Track.MAIN, seed: Int = 1) =
        LessonPlan(progress.skills(), day, random = Random(seed), extra = extra.toSet(), last = last)

    @Test fun `i giri aspettano il loro turno`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 7 })
        fun turns(vararg extra: Track): List<Track> {
            var last = Track.MAIN
            return List(4) { plan(*extra, last = last).focus!!.track.also { last = it } }
        }
        assertEquals(listOf(Track.LOOPS, Track.MAIN, Track.LOOPS, Track.MAIN), turns(Track.LOOPS))
        assertEquals(listOf(Track.GUITAR, Track.RHYTHM, Track.LOOPS, Track.MAIN), turns(Track.GUITAR, Track.RHYTHM, Track.LOOPS))
        repeat(20) { seed -> assertTrue((plan(seed = seed).lesson() + plan(seed = seed).challenge()).none { (it as? Ask)?.exercise in Exercise.loops }) }
        val lesson = plan(Track.LOOPS).lesson()
        assertEquals(12, lesson.count { it is Ask })
        assertEquals(listOf(Exercise.LOOP), lesson.filterIsInstance<GuidedListening>().map { it.exercise })
    }

    @Test fun `nella sessione quotidiana ci sono quattro domande sui giri`() {
        progress.acquireFromTest(Exercise.path)
        for (seed in 1..10) for (theme in Theme.entries) {
            val extra = plan(Track.LOOPS, seed = seed).extraSteps()
            val steps = SessionPlan(progress.skills(), theme, day, random = Random(seed), extra = extra).steps().filterIsInstance<Ask>()
            assertEquals(12, steps.size)
            assertEquals(4, steps.count { it.exercise in Exercise.loops })
        }
    }

    @Test fun `il punteggio dei giri e a parte`() {
        repeat(80) { Exercise.loops.forEach { exercise -> progress.record(exercise, true) } }
        assertEquals(0, progress.rating().points)
        assertTrue(progress.rating().extras.isEmpty())
        progress.loops = true
        assertEquals(mapOf(Track.LOOPS to 1000), progress.rating().extras)
    }
}
