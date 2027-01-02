package app.recha

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import app.recha.audio.Clip
import app.recha.audio.Player
import app.recha.audio.Playing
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
import app.recha.exercise.IsolatedIntervalQuestion
import app.recha.exercise.LengthQuestion
import app.recha.exercise.LickQuestion
import app.recha.exercise.LoopQuestion
import app.recha.exercise.LoopStartQuestion
import app.recha.exercise.MissingChordQuestion
import app.recha.exercise.MissingQuestion
import app.recha.exercise.NewChordQuestion
import app.recha.exercise.NewKeyQuestion
import app.recha.exercise.NumberQuestion
import app.recha.exercise.Option
import app.recha.exercise.OptionQuestion
import app.recha.exercise.PowerChordQuestion
import app.recha.exercise.ProgressionQuestion
import app.recha.exercise.QuestionFactory
import app.recha.exercise.RebuildQuestion
import app.recha.exercise.RepeatQuestion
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
import app.recha.exercise.TileQuestion
import app.recha.exercise.Track
import app.recha.exercise.TranscribeQuestion
import app.recha.exercise.TwelveBarQuestion
import app.recha.exercise.WriteLoopQuestion
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Appearance
import app.recha.lesson.Ask
import app.recha.lesson.Asking
import app.recha.lesson.Backup
import app.recha.lesson.DayState
import app.recha.lesson.EndScreen
import app.recha.lesson.Examples
import app.recha.lesson.Guided
import app.recha.lesson.GuidedBoard
import app.recha.lesson.HomeScreen
import app.recha.lesson.LessonPlan
import app.recha.lesson.LessonScreen
import app.recha.lesson.LevelChange
import app.recha.lesson.Milestone
import app.recha.lesson.Progress
import app.recha.lesson.Reading
import app.recha.lesson.Tab
import app.recha.lesson.Topic
import app.recha.lesson.Theme
import app.recha.lesson.TrackRating
import app.recha.music.Bar
import app.recha.music.BluesNote
import app.recha.music.Cell
import app.recha.music.Degree
import app.recha.music.Figure
import app.recha.music.Harmony
import app.recha.music.Instrument
import app.recha.music.Interval
import app.recha.music.Mode
import app.recha.music.Position
import app.recha.music.Score
import app.recha.music.held
import app.recha.music.onsets
import app.recha.text.LanguageChoice
import app.recha.text.minusDays
import app.recha.text.plusDays
import app.recha.ui.Palette
import app.recha.ui.RechaApp
import app.recha.ui.RechaTheme
import java.io.File
import java.time.Duration
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class FakePlayer : Player {
    override val playing = MutableStateFlow<Playing?>(null)
    val played = mutableListOf<Pair<Clip, Score>>()
    override fun play(vararg clips: Pair<Clip, Score>, delayMillis: Long) { played += clips }
    override fun stop() { playing.value = null }
    override fun isMuted() = false
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w390dp-h844dp-420dpi")
class AppTest {
    @get:Rule val compose = createComposeRule()

    private var day = LocalDate(2027, 1, 4)
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val progress = Progress(AndroidStore(context)) { day }
    private val player = FakePlayer()
    private var voice = listOf<Double?>()
    private val model = AppViewModel(progress, QuestionFactory(Random(3)), { voice.asFlow() }) { player }

    private fun shot(name: String) {
        compose.waitForIdle()
        val view = (compose.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root as ViewRootForTest).view.rootView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(image)) }
        File("build/schermate").apply { mkdirs() }.resolve("$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Comincia un esercizio dal Percorso, saltando la teoria se è la prima volta. */
    private fun practice(exercise: Exercise, level: Int) {
        model.startPractice(exercise, level)
        if ((model.screen as LessonScreen).content is Reading) model.skipTheory()
    }

    /** Le pagine che dicono che cosa fare vengono dopo l'ascolto, la prima volta. */
    private fun skipTask() {
        if ((model.screen as LessonScreen).content is Reading) model.skipTheory()
    }

    /** Tutti i livelli aperti: ogni esercizio si salva. */
    private fun openAll() {
        progress.startStages()
        Track.entries.forEach { progress.reach(it, it.stages.last) }
    }

    private fun asking() = (model.screen as LessonScreen).content as Asking
    private fun wrong(asking: Asking): Any = when (val question = asking.question) {
        is OptionQuestion -> question.options.first { it != question.answer }
        is ShapeQuestion -> Shape.entries.first { it != question.answer }
        is NumberQuestion -> question.choices.first { it != question.answer }
        is RhythmQuestion -> question.choices.first { it != question.answer }
        is ChangedQuestion -> (question.answer + 1) % question.first.size
        is MissingQuestion -> question.choices.first { it != question.answer }
        is IntervalQuestion -> question.choices.first { it != question.answer }
        is FindIntervalQuestion -> (question.answer + 1) % 3
        is ChordQuestion -> question.choices.first { it != question.answer }
        is ProgressionQuestion -> question.answer.map { Harmony.MAIN[(it.ordinal + 1) % 3] }
        is ChordTypeQuestion -> question.choices.first { it != question.answer }
        is CompleteQuestion -> question.choices.first { it != question.answer }
        is ChromaticQuestion -> question.choices.first { it != question.answer }
        is NewKeyQuestion -> question.choices.first { it != question.answer }
        is ChangedBarQuestion -> (question.answer + 1) % question.first.size
        is TranscribeQuestion -> question.answer.dropLast(1) + question.answer.last().let { last -> Degree.entries.first { it != last } }
        is ComposeQuestion -> question.answer.map { if (it == Figure.QUARTER) Figure.EIGHTHS else Figure.QUARTER }
        is RepeatQuestion -> taps(question).dropLast(1)
        is GroupQuestion -> question.choices.first { it != question.answer }
        is RebuildQuestion -> question.answer.reversed().let { if (it == question.answer) question.answer.map { Degree.ONE } else it }
        is FindHomeQuestion -> (question.answer + 1) % 3
        is TapQuestion -> taps(question, 1.3)
        is SingQuestion -> question.tonic + 2.0
        is SingDegreeQuestion -> question.tonic + 0.0
        is LoopQuestion -> question.choices.first { it != question.answer }
        is LoopStartQuestion -> question.choices.first { it != question.answer }
        is WriteLoopQuestion -> question.answer.dropLast(1) + Harmony.MAJOR_KEY.first { it != question.answer.last() }
        is NewChordQuestion -> question.choices.first { it != question.answer }
        is MissingChordQuestion -> question.choices.first { it != question.answer }
        is DominantQuestion -> question.choices.first { it != question.answer }
        is GuitarChordQuestion -> question.choices.first { it != question.answer }
        is GuitarLoopQuestion -> question.answer.dropLast(1) + Harmony.MAJOR_KEY.first { it != question.answer.last() }
        is PowerChordQuestion -> question.answer.dropLast(1) + question.numbered.plus(5).first { it != question.answer.last() }
        is ArrivalQuestion -> question.choices.first { it != question.answer }
        is BluesChordQuestion -> question.choices.first { it != question.answer }
        is TwelveBarQuestion -> question.answer % (if (question.rows) 3 else 12) + 1
        is FindNoteQuestion -> (question.marked ?: question.board.positions(BluesNote.entries)).first { question.board.note(it) != question.answer }
        is GuitarModeQuestion -> question.choices.first { it != question.answer }
        is LickQuestion -> question.positions.dropLast(1) + question.marked.first { it.midi != question.positions.last().midi }
        is LengthQuestion -> question.choices.first { it != question.answer }
        is SyncopationQuestion -> question.choices.first { it != question.answer }
        is BuildSyncopationQuestion -> Cell.SYNCOPATED.first { it != question.answer }
        is BuildMetersQuestion -> question.bar.meter.rhythms.last { it != question.answer }
        is RestsQuestion -> Cell.bars(question.tiles.size - 2).first { it != question.answer }
    }

    private fun right(asking: Asking): Any = when (val question = asking.question) {
        is TapQuestion -> taps(question, 1.0)
        is SingQuestion -> question.tonic - 12.2
        is SingDegreeQuestion -> question.tonic + question.answer.semitones - 12.2
        is RepeatQuestion -> taps(question)
        is FindNoteQuestion -> question.target
        is LickQuestion -> question.positions
        else -> question.answer
    }

    private fun taps(question: TapQuestion, speed: Double) = List(TapQuestion.TAPS) { (5000 + it * question.tune.beat * 1000 / speed).toLong() }

    private fun taps(question: RepeatQuestion) = when (question) {
        is TapRhythmQuestion -> question.answer.onsets()
        is TapGroupsQuestion -> question.answer.held().map { it.at }
        is TapMetersQuestion -> question.answer.held().map { it.at }
    }.map { (5000 + it * question.beat * 1000).toLong() }

    private fun passTime(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    private fun answer(choice: Any) {
        val question = asking().question
        if (question is RepeatQuestion) {
            (choice as List<*>).forEach { model.tap(it as Long) }
            assertNull(asking().feedback)
            passTime((question.beat * 1800).toLong() + 20)
        } else if (question is TapQuestion) {
            player.playing.value = Playing(Clip.QUESTION, 1)
            (choice as List<*>).forEach { model.tap(it as Long) }
        } else if (question is TileQuestion) {
            // La prima nota di un lick è già al suo posto.
            (choice as List<*>).drop(question.given.size).forEach { model.addTile(it!!) }
            assertNull(asking().feedback)
            passTime(AppViewModel.LAST_TILE_MILLIS)
        } else {
            model.select(choice)
        }
    }

    private fun lesson(prefix: String) {
        compose.setContent { RechaTheme { RechaApp(model) } }
        if (progress.isNew()) {
            shot("${prefix}_00_benvenuto")
            compose.onNodeWithText("Parto da zero").performClick()
        }
        shot("${prefix}_00_casa")
        compose.onNodeWithText("Lezione di oggi, 5 minuti").performClick()
        var i = 0
        var questions = 0
        while (model.screen is LessonScreen) {
            i++
            val n = i.toString().padStart(2, '0')
            val content = (model.screen as LessonScreen).content
            if (content is Asking) {
                questions++
                if (content.aidVisible) player.playing.value = Playing(Clip.QUESTION, 1)
                shot("${prefix}_${n}_a")
                player.playing.value = null
                val mistake = i % 4 == 0
                answer(if (mistake) wrong(content) else right(content))
                compose.waitForIdle()
                assertEquals(!mistake, asking().feedback!!.correct)
                if (mistake) player.playing.value = Playing(Clip.RIGHT, 1)
                shot("${prefix}_${n}_b")
                if (!mistake) {
                    // Risposta giusta: nessun pulsante, si avanza da soli.
                    compose.onNodeWithText("Continua").assertDoesNotExist()
                    val before = model.screen
                    passTime(AppViewModel.CONFIRMATION_MILLIS - 100)
                    assertEquals(before, model.screen)
                    passTime(200)
                    assertTrue(before != model.screen)
                    continue
                }
            } else {
                shot("${prefix}_$n")
                if (content is Reading) {
                    compose.onNodeWithText(if (content.next != null) "Avanti" else "Agli esercizi").performClick()
                    continue
                }
            }
            // Errore o ascolto: si resta finché l'utente non continua.
            passTime(10_000)
            compose.onNodeWithText("Continua").performClick()
            compose.waitForIdle()
        }
        assertEquals(12, questions)
        assertTrue(model.screen is EndScreen)
        shot("${prefix}_99_fine")
        assertEquals(1, progress.streak())
        compose.onNodeWithText("Fine").performClick()
        // Finito il livello 3, la prima volta si propone il ritmo.
        if (progress.rhythmOffered) compose.onNodeWithText("No, grazie").performClick()
        assertTrue(model.screen is HomeScreen)
    }

    @Test fun primaLezione() {
        lesson("prima")
        assertEquals(setOf(Exercise.SAME, Exercise.DIRECTION), progress.skills().filter { it.introduced }.map { it.exercise }.toSet())
    }

    @Test fun ilLivelloRestaInAltoNelPercorso() {
        progress.markWelcomed()
        model.show(Tab.PATH)
        compose.setContent { RechaTheme { RechaApp(model) } }
        fun top(level: Int) = compose.onNodeWithText("Livello $level di 8").fetchSemanticsNode().positionInRoot.y
        val list = compose.onNode(hasScrollAction())
        fun scrollBy(dp: Int) {
            list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, dp * context.resources.displayMetrics.density) }
            compose.waitForIdle()
        }
        val pinned = top(1)
        scrollBy(200)
        assertEquals(pinned, top(1), 1f)
        shot("percorso_livello_1_fermo")
        // Il riquadro fermo copre gli esercizi: toccarlo non ne apre uno.
        compose.onNodeWithText("Livello 1 di 8").performClick()
        compose.onNodeWithText("Annulla").assertDoesNotExist()
        // Il riquadro del livello 2 spinge via il primo, poi prende il suo posto.
        val distance = (top(2) - pinned) / context.resources.displayMetrics.density
        scrollBy(distance.toInt() - 40)
        assertTrue(top(1) < pinned)
        assertTrue(top(2) > pinned)
        shot("percorso_livello_2_arriva")
        scrollBy(140)
        assertEquals(pinned, top(2), 1f)
        shot("percorso_livello_2_fermo")
    }

    /** Con un percorso facoltativo acceso la lezione dopo può essere molto più avanti, oltre il livello 8: si torna comunque a quella appena fatta. */
    @Test fun dopoLaLezioneIlPercorsoTornaDoveSiEra() {
        progress.markWelcomed()
        openAll()
        progress.rhythm = true
        progress.rhythmOffered = true
        // Dopo una lezione di ritmo tocca a una degli otto livelli.
        progress.lastTrack = Track.RHYTHM
        model.show(Tab.PATH)
        compose.setContent { RechaTheme { RechaApp(model) } }
        val done = (model.screen as HomeScreen).focus!!
        assertEquals(Track.MAIN, done.track)
        compose.onNodeWithText("Lezione di oggi, 5 minuti").performClick()
        var i = 0
        while (model.screen is LessonScreen) {
            val content = (model.screen as LessonScreen).content
            if (content is Asking) answer(right(content))
            model.next()
            check(i++ < 50)
        }
        assertTrue(model.screen is EndScreen)
        compose.onNodeWithText("Fine").performClick()
        assertEquals(Track.RHYTHM, (model.screen as HomeScreen).focus!!.track)
        compose.onNodeWithText(done.title).assertIsDisplayed()
        shot("percorso_dopo_la_lezione")
        // Anche dopo una lettura, le Impostazioni o un'altra scheda si resta dove si era.
        val list = compose.onNode(hasScrollAction())
        list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 2000f) }
        compose.waitForIdle()
        fun offset() = compose.onNode(hasScrollAction()).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        val before = offset()
        assertTrue(before > 1000)
        for (leave in listOf({ model.openTheory(Topic.entries.first()) }, { model.openSettings() }, { model.startPractice(Exercise.SAME, 1) }, { model.show(Tab.PROGRESS) })) {
            compose.runOnUiThread { leave() }
            compose.waitForIdle()
            compose.runOnUiThread { if (model.screen is HomeScreen) model.show(Tab.PATH) else model.goHome() }
            compose.waitForIdle()
            assertEquals(before, offset(), 1f)
        }
    }

    /** I progressi salvati dalla 0.2 restano validi. */
    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun lezioneSuSchermoPiccoloDopoLaVersione02() {
        context.getSharedPreferences("progressi", Context.MODE_PRIVATE).edit()
            .putInt("gradino_NUMBER", 2).putInt("gradino_REBUILD", 3).putString("risposte_SHAPE", "1101").commit()
        assertEquals(
            setOf(Exercise.SHAPE, Exercise.NUMBER, Exercise.REBUILD),
            progress.skills().filter { it.introduced }.map { it.exercise }.toSet(),
        )
        model.show(Tab.PATH)
        assertEquals(Exercise.SAME, (model.screen as HomeScreen).focus)
        lesson("piccolo")
        // Il livello 2 torna com'era quando ci si arriva.
        progress.reach(Track.MAIN, 2)
        assertEquals(2, progress.level(Exercise.NUMBER))
    }

    /** Ogni esercizio, a ogni gradino, con risposta giusta e sbagliata. */
    @Test fun tuttiGliEsercizi() {
        openAll()
        compose.setContent { RechaTheme { RechaApp(model) } }
        for (exercise in Exercise.entries) for (level in exercise.levels.indices.map { it + 1 }) {
            val name = "es_${exercise.ordinal.toString().padStart(2, '0')}_${exercise.name}_$level"
            practice(exercise, level)
            if ((model.screen as LessonScreen).content !is Asking) {
                assertTrue(level == 1 || exercise.listensAtEveryLevel || level == 2 && exercise.newAtTwo)
                shot("${name}_0_ascolto")
                model.next()
                skipTask()
            }
            if (level == 1) player.playing.value = Playing(Clip.QUESTION, 1)
            shot("${name}_1")
            player.playing.value = null
            answer(wrong(asking()))
            assertFalse(asking().feedback!!.correct)
            passTime(5_000)
            if (level == 1) shot("${name}_2_errore")
            model.next()
            answer(right(asking()))
            assertTrue("$exercise $level: ${asking().feedback}", asking().feedback!!.correct)
            if (level == 1) shot("${name}_3_giusto")
            model.goHome()
        }
    }

    @Test fun nelPercorsoLoStatoInutileLoSentonoSoloILettoriDiSchermo() {
        progress.markWelcomed()
        val (learned, today, started) = Exercise.path
        progress.acquireFromTest(listOf(learned))
        progress.markIntroduced(today)
        progress.markIntroduced(started)
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.show(Tab.PATH)
        compose.onNodeWithText("Dopo").assertDoesNotExist()
        compose.onNodeWithText("Imparata").assertDoesNotExist()
        compose.onNodeWithContentDescription("Quale accordo è?, Dopo").assertExists()
        compose.onNodeWithContentDescription("${learned.title}, Imparata").assertExists()
        compose.onNodeWithText("Oggi: ", substring = true).assertExists()
        compose.onNodeWithText("Difficoltà 1 di ${started.levels.size}").assertExists()
    }

    @Test fun provaOltreIlLivello() {
        progress.markWelcomed()
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.show(Tab.PATH)
        compose.onNodeWithText("Uguale o diverso?").performScrollTo().performClick()
        compose.onNodeWithText("È oltre il tuo livello.", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Annulla").performClick()
        compose.onNodeWithText("Quale accordo è?").performScrollTo().performClick()
        compose.onNodeWithText("È oltre il tuo livello.", substring = true).assertExists()
        shot("oltre_il_livello_scelta")
        compose.onNodeWithText("1. ", substring = true).performClick()
        finishLesson()
        compose.onNodeWithText("È oltre il tuo livello", substring = true).assertExists()
        shot("oltre_il_livello_fine")
        model.goHome()
        assertTrue(progress.skills().none { it.introduced })
    }

    /** Le schermate della nota sull'accordo che gli altri test non mostrano. */
    private fun chordNotes(name: String) {
        progress.markWelcomed()
        openAll()
        compose.setContent { RechaTheme { RechaApp(model) } }
        for (level in listOf(1, 3, 4)) for (foreign in if (level == 1) listOf(false) else listOf(true, false)) {
            fun outside() = asking().question.let { it.answer == Option.FOREIGN }
            do { model.goHome(); practice(Exercise.CHORD_NOTE, level); model.next() } while (outside() != foreign)
            if (!foreign) shot("${name}_${level}_domanda")
            compose.onNodeWithText("Fondamentale").performScrollTo()
            answer(wrong(asking()))
            passTime(1_000)
            shot("${name}_${level}_${if (foreign) "estranea" else "errore"}")
        }
        model.goHome()
        model.openTheory(Topic.CHORD_ROLES)
        repeat(3) { shot("${name}_teoria_${it + 1}"); if (it < 2) model.turnPage() }
    }

    /** Le schermate dei finali: la domanda, un errore e la risposta giusta, alla prima e all'ultima difficoltà. */
    private fun endings(name: String) {
        progress.markWelcomed()
        openAll()
        compose.setContent { RechaTheme { RechaApp(model) } }
        for (level in listOf(1, 3)) {
            practice(Exercise.ENDING, level)
            shot("${name}_${level}_ascolto")
            model.next()
            shot("${name}_${level}_domanda")
            answer(wrong(asking()))
            passTime(1_000)
            shot("${name}_${level}_errore")
            model.goHome()
            practice(Exercise.ENDING, level)
            model.next()
            answer(asking().question.answer)
            shot("${name}_${level}_giusta")
            model.goHome()
        }
        model.openTheory(Topic.CADENCES)
        repeat(3) { shot("${name}_teoria_${it + 1}"); if (it < 2) model.turnPage() }
    }

    /** Le schermate di «Maggiore o sus?»: esempi, domanda, errore e risposta giusta a ogni difficoltà, poi la teoria. */
    private fun susChords(name: String) {
        progress.markWelcomed()
        openAll()
        compose.setContent { RechaTheme { RechaApp(model) } }
        for (level in 1..3) {
            practice(Exercise.SUS, level)
            shot("${name}_${level}_ascolto")
            model.next()
            shot("${name}_${level}_domanda")
            answer(wrong(asking()))
            passTime(1_000)
            shot("${name}_${level}_errore")
            model.goHome()
            practice(Exercise.SUS, level)
            model.next()
            answer(asking().question.answer)
            shot("${name}_${level}_giusta")
            model.goHome()
        }
        model.openTheory(Topic.SUS_CHORDS)
        repeat(3) { shot("${name}_teoria_${it + 1}"); if (it < 2) model.turnPage() }
    }

    @Test fun accordiSus() = susChords("sus")

    @Test @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun accordiSusSuUnTelefonoPiccolo() = susChords("sus_piccolo")

    @Test fun accordiSusAlBuio() {
        model.setAppearance(Appearance.DARK)
        susChords("sus_buio")
    }

    @Test fun finali() = endings("finali")

    @Test @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun finaliSuUnTelefonoPiccolo() = endings("finali_piccolo")

    @Test fun finaliAlBuio() {
        model.setAppearance(Appearance.DARK)
        endings("finali_buio")
    }

    @Test fun notaSullAccordo() = chordNotes("nota_accordo")

    @Test @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun notaSullAccordoSuUnTelefonoPiccolo() = chordNotes("nota_accordo_piccolo")

    @Test fun notaSullAccordoAlBuio() {
        model.setAppearance(Appearance.DARK)
        chordNotes("nota_accordo_buio")
    }

    @Test fun percorsoChitarra() {
        progress.markWelcomed()
        compose.setContent { RechaTheme { RechaApp(model) } }
        // Prima del livello 6 gli esercizi si provano, ma la chitarra non entra nelle lezioni.
        model.show(Tab.PATH)
        compose.onNodeWithText("Tappa 1: accordi e giro blues").performScrollTo()
        shot("chitarra_chiusa")
        compose.onNodeWithContentDescription("Impostazioni").performClick()
        compose.onNodeWithText("Chitarra nelle lezioni").assertIsNotEnabled()
        shot("impostazioni_blues_chiuso")
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 6 })
        model.show(Tab.PATH)
        compose.onNodeWithContentDescription("Impostazioni").performClick()
        compose.onNodeWithText("Chitarra nelle lezioni").performClick()
        assertTrue(progress.guitar)
        shot("impostazioni_blues_acceso")
        compose.onNodeWithContentDescription("Indietro").performClick()
        compose.onNodeWithText("Tappa 1: accordi e giro blues").performScrollTo()
        shot("chitarra_accesa")
        compose.onNodeWithText("Trova la nota").performScrollTo()
        shot("chitarra_accesa_2")
        compose.onNodeWithText("Che modo è?").performScrollTo()
        shot("chitarra_accesa_modi")
        compose.onNodeWithText("Tutti i modi").performScrollTo()
        shot("chitarra_accesa_modi_2")
        // Le lezioni si alternano.
        val tracks = List(4) {
            model.goHome()
            model.startLesson()
            val exercise = (model.screen as LessonScreen).let { _ -> progress.lastTrack == Track.GUITAR }
            while (model.screen is LessonScreen) {
                val content = (model.screen as LessonScreen).content
                if (content is Asking) { answer(right(content)); passTime(5_000) } else model.next()
            }
            exercise
        }
        assertEquals(listOf(false, true, false, true), tracks)
    }

    @Test fun percorsoRitmo() {
        progress.markWelcomed()
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.show(Tab.PATH)
        compose.onNodeWithText("Tappa 1: note lunghe e pause").performScrollTo()
        shot("ritmo_percorso")
        compose.onNodeWithContentDescription("Impostazioni").performClick()
        compose.onNodeWithText("Percorso ritmo nelle lezioni").performScrollTo().assertIsNotEnabled()
        for (exercise in Exercise.rhythm) for (level in 1..3) {
            model.goHome()
            practice(exercise, level)
            if ((model.screen as LessonScreen).content !is Asking) { shot("ritmo_${exercise.name}_${level}_ascolto"); model.next() }
            shot("ritmo_${exercise.name}_${level}_domanda")
            if (exercise == Exercise.SPLIT && level == 1) {
                assertTrue(asking().aidVisible)
                player.playing.value = Playing(Clip.QUESTION, 1)
                shot("ritmo_SPLIT_aiuto")
                player.playing.value = null
            }
            if (exercise == Exercise.RESTS) {
                model.addTile(question<RestsQuestion>().answer.first())
                shot("ritmo_RESTS_${level}_a_meta")
                model.removeTile()
            }
            if (exercise == Exercise.BUILD_METERS) {
                question<BuildMetersQuestion>().answer.dropLast(1).forEach { model.addTile(it) }
                shot("ritmo_BUILD_METERS_${level}_a_meta")
                question<BuildMetersQuestion>().answer.dropLast(1).forEach { _ -> model.removeTile() }
            }
            if (exercise == Exercise.BUILD_SYNCOPATION) {
                model.addTile(Cell.QUARTER)
                model.addTile(Cell.SYNCOPATION)
                shot("ritmo_BUILD_SYNCOPATION_${level}_a_meta")
                repeat(2) { model.removeTile() }
            }
            answer(wrong(asking()))
            assertFalse(asking().feedback!!.correct)
            passTime(2_000)
            player.playing.value = Playing(Clip.RIGHT, 1)
            shot("ritmo_${exercise.name}_${level}_errore")
        }
        // Con il livello 3 completo si accende, e le lezioni si alternano.
        model.goHome()
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 })
        model.openSettings()
        compose.onNodeWithText("Percorso ritmo nelle lezioni").performScrollTo().performClick()
        assertTrue(progress.rhythm)
        shot("ritmo_impostazioni")
        val tracks = List(4) {
            model.goHome()
            model.startLesson()
            while (model.screen is LessonScreen) {
                val content = (model.screen as LessonScreen).content
                if (content is Asking) { answer(right(content)); passTime(5_000) } else model.next()
            }
            progress.lastTrack
        }
        assertEquals(listOf(Track.RHYTHM, Track.MAIN, Track.RHYTHM, Track.MAIN), tracks)
        model.show(Tab.PROGRESS)
        shot("ritmo_progressi")
    }

    @Test fun giriDiAccordi() {
        progress.markWelcomed()
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.show(Tab.PATH)
        compose.onNodeWithText("Tappa 1: i giri più comuni").performScrollTo()
        compose.onNodeWithText("Scrivi il giro").performScrollTo()
        shot("giri_percorso")
        compose.onNodeWithText("Tappa 2: gli accordi iii e ♭VII").performScrollTo()
        compose.onNodeWithText("V o ♭VII?").performScrollTo()
        shot("giri_percorso_2")
        compose.onNodeWithText("Tappa 3: le dominanti secondarie").performScrollTo()
        compose.onNodeWithText("Scrivi il giro con le dominanti").performScrollTo()
        shot("giri_percorso_3")
        compose.onNodeWithText("Tappa 4: alla chitarra").performScrollTo()
        compose.onNodeWithText("Segui i power chord").performScrollTo()
        shot("giri_percorso_4")
        compose.onNodeWithContentDescription("Impostazioni").performClick()
        compose.onNodeWithText("Giri di accordi nelle lezioni").performScrollTo().assertIsNotEnabled()
        for (exercise in Exercise.loops) for (level in 1..3) {
            model.goHome()
            practice(exercise, level)
            if ((model.screen as LessonScreen).content !is Asking) { shot("giri_${exercise.name}_${level}_ascolto"); model.next() }
            if (level == 1) player.playing.value = Playing(Clip.QUESTION, 2)
            shot("giri_${exercise.name}_${level}_domanda")
            player.playing.value = null
            (asking().question as? WriteLoopQuestion)?.let { question ->
                question.answer.drop(question.given.size).take(2).forEach { model.addTile(it) }
                shot("giri_${exercise.name}_${level}_a_meta")
                // Le battute già scritte non si tolgono.
                repeat(9) { model.removeTile() }
                assertEquals(question.given, (asking().selection as List<*>))
            }
            if (asking().question is GuitarLoopQuestion) {
                model.addTile(Harmony.SUBMEDIANT)
                shot("giri_${exercise.name}_${level}_a_meta")
                model.removeTile()
                model.showAid()
                shot("giri_${exercise.name}_${level}_aiuto")
            }
            (asking().question as? PowerChordQuestion)?.let { question ->
                model.touch(Position(4, question.homeFret))
                assertEquals(listOf(0, 5), asking().selection)
                shot("giri_${exercise.name}_${level}_a_meta")
                // Il primo accordo è dato e non si toglie.
                repeat(3) { model.removeTile() }
                assertEquals(listOf(0), asking().selection)
            }
            answer(wrong(asking()))
            assertFalse(asking().feedback!!.correct)
            passTime(2_000)
            player.playing.value = Playing(Clip.RIGHT, 2)
            shot("giri_${exercise.name}_${level}_errore")
        }
        // Con il titolo di una canzone la conferma resta il tempo di leggerla, e un tocco la chiude.
        model.goHome()
        practice(Exercise.LOOP_START, 3)
        if ((model.screen as LessonScreen).content !is Asking) model.next()
        answer(right(asking()))
        shot("giri_giusto")
        val before = model.screen
        passTime(AppViewModel.CONFIRMATION_MILLIS + 200)
        assertEquals(before, model.screen)
        compose.onNodeWithText("Lo senti in", substring = true).performClick()
        assertTrue(before != model.screen)
        // Dopo «Dove tira?» si sente arrivare l'accordo, prima di andare avanti.
        model.goHome()
        practice(Exercise.DOMINANT_PULL, 3)
        if ((model.screen as LessonScreen).content !is Asking) model.next()
        answer(right(asking()))
        shot("giri_arrivo")
        val arriving = model.screen
        passTime(AppViewModel.CONFIRMATION_MILLIS + 1_000)
        assertEquals(arriving, model.screen)
        passTime(6_000)
        assertTrue(arriving != model.screen)
        // Con il livello 7 completo si accendono, e i tre percorsi facoltativi si danno il turno.
        model.goHome()
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 7 })
        progress.guitar = true
        progress.rhythm = true
        model.openSettings()
        compose.onNodeWithText("Giri di accordi nelle lezioni").performScrollTo().performClick()
        assertTrue(progress.loops)
        shot("giri_impostazioni")
        val tracks = List(4) {
            model.goHome()
            model.startLesson()
            while (model.screen is LessonScreen) {
                val content = (model.screen as LessonScreen).content
                if (content is Asking) { answer(right(content)); passTime(5_000) } else model.next()
            }
            progress.lastTrack
        }
        assertEquals(listOf(Track.GUITAR, Track.RHYTHM, Track.LOOPS, Track.MAIN), tracks)
        model.openRating()
        compose.onNodeWithText("Giri di accordi").performScrollTo()
        shot("giri_punteggio")
    }

    @Test
    @Config(qualifiers = "en-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun giriSuSchermoPiccolo() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        for (exercise in Exercise.loops) {
            practice(exercise, 3)
            shot("piccolo_giri_${exercise.name}_ascolto")
            model.next()
            shot("piccolo_giri_${exercise.name}_domanda")
            answer(wrong(asking()))
            passTime(2_000)
            shot("piccolo_giri_${exercise.name}_errore")
            model.goHome()
        }
    }

    @Test fun unaTesseraCheNonCiStaNonSiAggiunge() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        practice(Exercise.RESTS, 1)
        model.next()
        repeat(3) { model.addTile(Cell.QUARTER) }
        compose.onNodeWithText("Minima").performScrollTo().assertIsNotEnabled()
        model.addTile(Cell.HALF)
        assertEquals(List(3) { Cell.QUARTER }, asking().selection)
        assertFalse(asking().isComplete)
        // Toccando la battuta si toglie l'ultima, e la minima ci sta di nuovo.
        compose.onNodeWithContentDescription("Battito 3: una semiminima").performScrollTo().performClick()
        compose.onNodeWithText("Minima").performScrollTo().performClick()
        assertTrue(asking().isComplete)
        assertNull(asking().feedback)
        passTime(AppViewModel.LAST_TILE_MILLIS)
        assertEquals(asking().question.answer == asking().selection, asking().feedback!!.correct)
    }

    @Test
    @Config(qualifiers = "en-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun ritmoSuSchermoPiccolo() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        for (exercise in listOf(Exercise.LENGTH, Exercise.RESTS, Exercise.SPLIT, Exercise.GROUPS, Exercise.TAP_GROUPS, Exercise.OFFBEAT, Exercise.SYNCOPATIONS, Exercise.BUILD_SYNCOPATION, Exercise.COMPOUND, Exercise.BUILD_METERS, Exercise.TAP_METERS)) {
            practice(exercise, 3)
            shot("piccolo_ritmo_${exercise.name}_ascolto")
            model.next()
            shot("piccolo_ritmo_${exercise.name}_domanda")
            answer(wrong(asking()))
            passTime(2_000)
            shot("piccolo_ritmo_${exercise.name}_errore")
            model.goHome()
        }
    }

    @Test fun chiNonBatteIlTempoRiconosceIGruppi() {
        progress.markWelcomed()
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 } + Exercise.rhythm - Exercise.TAP_GROUPS)
        progress.rhythm = true
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.startLesson()
        while (!asked(Exercise.TAP_GROUPS)) advance()
        compose.onNodeWithText("Non posso battere il tempo").performScrollTo().performClick()
        assertTrue(progress.skipsTapping)
        assertEquals(Exercise.GROUPS, asking().question.exercise)
        while (model.screen is LessonScreen && (model.screen as LessonScreen).content.let { it is Asking || it is Examples }) {
            assertFalse(asked(Exercise.TAP_GROUPS))
            advance()
        }
    }

    private fun asked(exercise: Exercise) = ((model.screen as LessonScreen).content as? Asking)?.question?.exercise == exercise

    private fun advance() {
        if ((model.screen as LessonScreen).content is Asking) answer(right(asking()))
        model.next()
    }

    private inline fun <reified Q> question() = asking().question as Q

    @Test fun impostazioni() {
        progress.markWelcomed()
        progress.skipsTapping = true
        model.show(Tab.PROGRESS)
        compose.setContent { RechaTheme { RechaApp(model) } }
        compose.onNodeWithContentDescription("Impostazioni").performClick()
        compose.onNodeWithText("Battere il tempo").performScrollTo().performClick()
        assertFalse(progress.skipsTapping)
        compose.onNodeWithText("Battere il tempo").performScrollTo().performClick()
        assertTrue(progress.skipsTapping)
        compose.onNodeWithText("Tastiera per mancini").performScrollTo().performClick()
        assertTrue(progress.leftHanded)
        assertFalse(progress.guitar)
        // Si torna alla scheda da cui si era partiti.
        compose.onNodeWithContentDescription("Indietro").performClick()
        assertEquals(Tab.PROGRESS, (model.screen as HomeScreen).tab)
    }

    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun impostazioniSuSchermoPiccolo() {
        progress.markWelcomed()
        model.show(Tab.PATH)
        compose.setContent { RechaTheme { RechaApp(model) } }
        shot("piccolo_percorso")
        compose.onNodeWithContentDescription("Impostazioni").performClick()
        shot("piccolo_impostazioni")
        compose.onNodeWithText("Battere il tempo").performScrollTo().performClick()
        assertTrue(progress.skipsTapping)
    }

    @Test fun tastieraDaToccare() {
        progress.leftHanded = true
        compose.setContent { RechaTheme { RechaApp(model) } }
        practice(Exercise.FIND_NOTE, 1)
        shot("tastiera_mancini_ascolto")
        val played = player.played.size
        model.touch((model.screen as LessonScreen).content.let { it as GuidedBoard }.board.positions(BluesNote.MINOR_PENTATONIC).first())
        assertEquals(played + 1, player.played.size)
        model.next()
        val asking = asking()
        val question = asking.question as FindNoteQuestion
        val given = wrong(asking) as Position
        compose.onNodeWithContentDescription("Corda ${listOf("mi cantino", "si", "sol", "re", "la", "mi basso")[given.string]}, tasto ${given.fret}, ${question.board.note(given).label}")
            .performScrollTo().performClick()
        assertFalse(asking().feedback!!.correct)
        shot("tastiera_mancini_errore")
        // Dopo l'errore la tastiera si può suonare, e la risposta non cambia.
        model.touch(question.target)
        assertEquals(given, asking().selection)
        assertFalse(asking().feedback!!.correct)
        model.goHome()
        practice(Exercise.LICK, 1)
        model.next()
        val lick = asking().question as LickQuestion
        model.removeTile()
        assertEquals(lick.given, asking().selection)
        model.touch(lick.positions[1])
        shot("lick_a_meta")
        model.removeTile()
        assertEquals(lick.given, asking().selection)
    }

    @Test fun scalaBluesMaggiore() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.show(Tab.PATH)
        compose.onNodeWithText("Tappa 3: blues, la scala maggiore").performScrollTo()
        shot("maggiore_percorso")
        for (exercise in Exercise.guitar.filter { it.stage == 11 }) for (level in listOf(1, 3)) {
            practice(exercise, level)
            if ((model.screen as LessonScreen).content !is Asking) { shot("maggiore_${exercise.name}_${level}_ascolto"); model.next() }
            shot("maggiore_${exercise.name}_${level}_domanda")
            answer(wrong(asking()))
            assertFalse(asking().feedback!!.correct)
            passTime(2_000)
            shot("maggiore_${exercise.name}_${level}_errore")
            model.goHome()
        }
    }

    @Test fun bluesNellaSessioneQuotidiana() {
        progress.markWelcomed()
        progress.acquireFromTest(Exercise.path)
        progress.guitar = true
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.goHome()
        shot("quotidiana_con_blues")
        model.startLesson()
        val asked = mutableListOf<Exercise>()
        while (model.screen is LessonScreen) {
            val content = (model.screen as LessonScreen).content
            if (content is Asking) {
                asked += content.question.exercise
                if (content.question.exercise in Exercise.guitar) {
                    val question = player.played.last { it.first == Clip.QUESTION }.second
                    assertTrue(question.events.all { it.instrument == Instrument.ELECTRIC_GUITAR })
                }
                answer(right(content)); passTime(5_000)
            } else model.next()
        }
        assertEquals(12, asked.size)
        assertEquals(4, asked.count { it in Exercise.guitar })
        shot("quotidiana_con_blues_fine")
        model.goHome()
        model.show(Tab.PROGRESS)
        shot("progressi_con_blues")
    }

    @Test fun sfidaUnaVoltaAlGiorno() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.startFromZero()
        compose.onNodeWithText("Sfida").performClick()
        compose.onNodeWithText("Prima fai una lezione").assertExists()
        Exercise.path.take(4).forEach(progress::markIntroduced)
        listOf(3, 4, null, 5, 2, 4).forEachIndexed { i, right ->
            day = LocalDate(2027, 1, 4).plusDays(i)
            if (right != null) { progress.saveChallenge(right); progress.markToday() }
        }
        day = LocalDate(2027, 1, 10)
        model.show(Tab.CHALLENGE)
        shot("sfida")
        compose.onNodeWithText("Inizia la sfida").performClick()
        repeat(5) {
            assertFalse(asking().aidAvailable || asking().aidVisible)
            answer(if (it == 1) wrong(asking()) else right(asking()))
            model.next()
        }
        shot("sfida_fine")
        assertEquals(4, progress.challenge(day))
        assertEquals(6, progress.streak())
        model.goHome()
        shot("sfida_fatta")
        compose.onNodeWithText("Fatta, a domani").assertExists()
        model.startChallenge()
        assertTrue(model.screen is HomeScreen)
        day = day.plusDays(1)
        model.startChallenge()
        assertTrue(model.screen is LessonScreen)
    }

    @Test fun progressi() {
        Exercise.path.take(5).forEachIndexed { i, exercise ->
            progress.setLevel(exercise, if (i == 3) 2 else exercise.required)
            repeat(if (i < 3) 20 else 6) {
                day = LocalDate(2027, 1, 4).plusDays(it / 7)
                progress.markToday()
                progress.record(exercise, it != 3)
            }
        }
        day = LocalDate(2027, 1, 8)
        progress.markToday()
        day = LocalDate(2027, 1, 9)
        model.show(Tab.PROGRESS)
        compose.setContent { RechaTheme { RechaApp(model) } }
        shot("progressi")
        model.show(Tab.PATH)
        shot("percorso")
    }

    @Test fun statistiche() {
        // Un file dei progressi con tre mesi di punteggi.
        val first = LocalDate(2026, 12, 28)
        day = LocalDate(2027, 4, 5)
        val days = (0..98).filter { it % 9 != 4 }.map(first::plusDays)
        val ratings = days.mapIndexed { i, day -> "bravura_$day=${50 + i * 5 / 2 - i % 5 * 3}" }
        progress.restore(Backup.parse((listOf("Recha 1", "giorni=" + days.joinToString(",")) + ratings + "bravura_massima=300" + "lezioni_fatte=97" + "fine").joinToString("\n"))!!)
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 })
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.show(Tab.PROGRESS)
        compose.onNodeWithText("Il tuo punteggio nel tempo").performScrollTo()
        compose.onNodeWithText("97").assertExists()
        compose.onNodeWithText("Qui vedrai quali gradi", substring = true).assertExists()
        shot("statistiche_grafico")

        listOf(Degree.ONE to 20, Degree.TWO to 17, Degree.THREE to 18, Degree.FOUR to 14).forEach { (degree, right) ->
            repeat(20) { progress.recordDegree(degree, if (it < right) degree else Degree.at(degree.step - 1)) }
        }
        repeat(12) { progress.recordDegree(Degree.FIVE, Degree.FIVE) }
        model.show(Tab.PROGRESS)
        compose.onNodeWithText("Il 6 e il 7 arrivano con il livello 4", substring = true).assertExists()
        compose.onNodeWithText("Il 3 e il 4").performScrollTo()
        shot("statistiche_gradi")
        model.setAppearance(Appearance.DARK)
        compose.onNodeWithText("Il tuo punteggio nel tempo").performScrollTo()
        shot("statistiche_scuro")
        model.setAppearance(Appearance.PHONE)
    }

    /** Quasi due anni di punteggi, fino a 1000. */
    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun statisticheSuSchermoPiccolo() {
        val ratings = (0..650 step 3).map { "bravura_${day.plusDays(it - 650)}=${40 + it * 960 / 650}" }
        progress.restore(Backup.parse((listOf("Recha 1", "giorni=$day") + ratings + "bravura_massima=1000" + "fine").joinToString("\n"))!!)
        progress.languageChoice = LanguageChoice.ENGLISH
        Exercise.path.forEach { exercise -> repeat(60) { progress.record(exercise, true) } }
        Degree.entries.forEach { degree -> repeat(15) { progress.recordDegree(degree, if (it % 5 == 0) Degree.SIX else degree) } }
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.setLanguage(LanguageChoice.ENGLISH)
        model.show(Tab.PROGRESS)
        compose.onNodeWithText("days of practice", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Your score over time").performScrollTo()
        shot("piccolo_statistiche_grafico")
        compose.onNodeWithText("The ones you mix up most").performScrollTo()
        shot("piccolo_statistiche_gradi")
    }

    @Test fun rispondereAggiornaLeStatistiche() {
        practice(Exercise.NUMBER, 2)
        val lessons = progress.stats().lessons
        assertEquals(0, lessons)
        finishLesson(correct = true)
        val stats = progress.stats()
        assertEquals(1, stats.lessons)
        assertTrue(stats.degrees.isNotEmpty())
        assertTrue(stats.degrees.all { it.right == it.given.size })
        model.startChallenge()
        finishLesson(correct = true)
        assertEquals(1, progress.stats().lessons)
    }

    @Test fun punteggio() {
        progress.markWelcomed()
        Exercise.path.filter { it.stage <= 4 }.forEach { exercise -> repeat(60) { progress.record(exercise, it != 58) } }
        progress.saveRating()
        val before = progress.rating().points
        day = day.plusDays(31)
        progress.markIntroduced(Exercise.WIDER)
        progress.rhythm = true
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.show(Tab.PROGRESS)
        compose.onNodeWithText("Orecchio attento").assertExists()
        shot("punteggio")
        compose.onNodeWithText("Orecchio attento").performClick()
        compose.onNodeWithText("Da dove vengono i punti").assertExists()
        shot("punteggio_livelli")
        compose.onNodeWithText("Punti extra").performScrollTo()
        shot("punteggio_calcolo")
        compose.onNodeWithContentDescription("Indietro").performClick()
        assertEquals(Tab.PROGRESS, (model.screen as HomeScreen).tab)

        // A fine lezione c'è il confronto con l'ultima volta, anche quando il punteggio scende.
        model.startChallenge()
        finishLesson(correct = false)
        assertTrue(progress.rating().points < before)
        compose.onNodeWithText("in meno dell’ultima volta", substring = true).assertExists()
        shot("punteggio_scende")

        progress.reach(Track.MAIN, 6)
        Exercise.path.filter { it.stage in 5..6 }.forEach { exercise -> repeat(60) { progress.record(exercise, true) } }
        day = day.plusDays(1)
        model.startChallenge()
        finishLesson(correct = true)
        assertEquals(Milestone.GOOD, (model.screen as EndScreen).milestone)
        compose.onNodeWithText("Buon orecchio").assertExists()
        shot("traguardo")
        model.startLesson()
        finishLesson(correct = true)
        assertNull((model.screen as EndScreen).milestone)
        assertEquals(Milestone.GOOD, (model.screen as EndScreen).rating?.milestone)
        shot("dopo_il_traguardo")

        progress.reach(Track.MAIN, 8)
        Exercise.path.forEach { exercise -> repeat(80) { progress.record(exercise, true) } }
        model.show(Tab.PROGRESS)
        model.openRating()
        shot("punteggio_mille")
    }

    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun puntiFacoltativiSuSchermoPiccolo() {
        Exercise.rhythm.forEach { exercise -> repeat(60) { progress.record(exercise, true) } }
        Exercise.loops.forEach { exercise -> repeat(60) { progress.record(exercise, true) } }
        firstRhythmLesson()
        shot("piccolo_fine_ritmo")
        model.show(Tab.PROGRESS)
        shot("piccolo_extra_progressi")
        model.openRating()
        compose.onNodeWithText("Si aggiungono", substring = true).performScrollTo()
        shot("piccolo_extra_bravura")
    }

    @Test fun puntiFacoltativi() {
        // Una lezione sola vale meno di un punto extra: si parte con qualche esercizio già imparato.
        Exercise.rhythm.take(6).forEach { exercise -> repeat(60) { progress.record(exercise, it != 58) } }
        val before = progress.rating().extras.getValue(Track.RHYTHM)
        firstRhythmLesson()
        val extra = (model.screen as EndScreen).extra!!
        assertEquals(TrackRating(Track.RHYTHM, progress.rating().extras.getValue(Track.RHYTHM), before), extra)
        compose.onNodeWithText("${progress.rating().points} +${extra.points} punti di bravura").assertExists()
        compose.onNodeWithText("Ritmo: ${extra.points} punti extra su 100").assertExists()
        shot("fine_ritmo")

        // La lezione dopo tocca al percorso normale: il ritmo non c'entra.
        model.startLesson()
        finishLesson()
        assertNull((model.screen as EndScreen).extra)

        // Un esercizio solo conta come il suo percorso, anche quando va male e il percorso è spento.
        progress.rhythm = false
        practice(Exercise.METER, progress.level(Exercise.METER))
        finishLesson(correct = false)
        val practice = (model.screen as EndScreen).extra!!
        assertTrue(practice.points < practice.before)
        compose.onNodeWithText("in meno di prima", substring = true).assertExists()

        model.show(Tab.PROGRESS)
        compose.onNodeWithText("più ${practice.points} extra", substring = true).assertExists()
        shot("extra_progressi")
        model.openRating()
        compose.onNodeWithText("Si aggiungono", substring = true).performScrollTo()
        shot("extra_bravura")
    }

    /** La prima lezione del percorso ritmo, fatta senza errori. */
    private fun firstRhythmLesson() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 })
        progress.rhythm = true
        progress.saveRating()
        progress.lastTrack = Track.GUITAR
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.startLesson()
        finishLesson()
    }

    /** Finito il livello 3 si propone il percorso ritmo, una volta sola. */
    @Test fun ilRitmoSiProponeDopoIlLivelloTre() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 2 })
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.startLesson()
        finishLesson()
        compose.onNodeWithText("Fine").performClick()
        assertTrue(model.screen is HomeScreen)
        assertFalse(progress.rhythmOffered)

        progress.acquireFromTest(Exercise.path.filter { it.stage == 3 })
        // Una prova non lo propone.
        model.startTrial(1)
        finishLesson()
        model.closeEnd()
        assertTrue(model.screen is HomeScreen)
        model.startLesson()
        finishLesson()
        compose.onNodeWithText("Fine").performClick()
        compose.onNodeWithText("Vuoi allenare anche il ritmo?").assertExists()
        shot("ritmo_proposta")
        compose.onNodeWithText("No, grazie").performClick()
        assertTrue(model.screen is HomeScreen)
        assertFalse(progress.rhythm)
        model.startLesson()
        finishLesson()
        compose.onNodeWithText("Fine").performClick()
        assertTrue(model.screen is HomeScreen)
    }

    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun accettareIlRitmoLoAccende() {
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 })
        progress.loops = true
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.startLesson()
        finishLesson()
        model.closeEnd()
        shot("piccolo_ritmo_proposta")
        compose.onNodeWithText("Sì, aggiungilo").performClick()
        assertTrue(progress.rhythm)
        assertTrue((model.screen as HomeScreen).rhythm.on)
        // Spegnendolo non si torna a proporlo.
        progress.rhythm = false
        model.startLesson()
        finishLesson()
        model.closeEnd()
        assertTrue(model.screen is HomeScreen)
    }

    /** Gli strumenti delle lezioni con i livelli fino a [stage] già imparati: ripassi e miste su abilità imparate, e tutto il resto. */
    private fun instruments(stage: Int): Pair<Set<Instrument?>, Set<Instrument?>> {
        progress.reset()
        progress.acquireFromTest(Exercise.path.filter { it.stage <= stage })
        model.show(Tab.PATH)
        val known = mutableSetOf<Instrument?>()
        val others = mutableSetOf<Instrument?>()
        repeat(12) {
            model.startLesson()
            while (model.screen is LessonScreen) {
                val screen = model.screen as LessonScreen
                (screen.content as? Asking)?.let {
                    val review = screen.phase in setOf("Ripasso", "Domande miste") && progress.skill(it.question.exercise).acquired
                    (if (review) known else others) += it.variation?.instrument
                    it.variation?.let { v -> assertTrue(v.speed == 1.0 && !v.beyond) }
                }
                model.next()
            }
            model.goHome()
        }
        return known to others
    }

    @Test fun dalLivelloQuattroIRipassiCambianoStrumento() {
        assertEquals(setOf<Instrument?>(null) to setOf<Instrument?>(null), instruments(2))
        assertEquals(Instrument.VARIED.toSet<Instrument?>() to setOf<Instrument?>(null), instruments(3))
        // Si sente davvero lo strumento scelto.
        model.startLesson()
        val variation = asking().variation!!
        passTime(500)
        assertEquals(asking().question.sound.played(variation.instrument, 1.0), player.played.last().second)
    }

    private fun finishLesson(correct: Boolean = true) {
        while (model.screen is LessonScreen) {
            val content = (model.screen as LessonScreen).content
            if (content is Asking) answer(if (correct) right(content) else wrong(content))
            model.next()
        }
    }

    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun punteggioSuSchermoPiccolo() {
        progress.acquireFromTest(Exercise.path)
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.show(Tab.PROGRESS)
        shot("piccolo_punteggio")
        model.openRating()
        shot("piccolo_punteggio_livelli")
        compose.onNodeWithText("Come si calcola").performScrollTo()
        shot("piccolo_punteggio_calcolo")
    }

    @Test fun battereIlTempo() {
        practice(Exercise.TAP, 1)
        model.next()
        val beat = ((asking().question as TapQuestion).tune.beat * 1000).toLong()
        // In silenzio il tocco fa ripartire la musica e non conta.
        val before = player.played.size
        model.tap(1000)
        assertNull(asking().selection)
        assertEquals(before + 1, player.played.size)
        player.playing.value = Playing(Clip.QUESTION, null)
        repeat(5) { model.tap(1000 + it * beat) }
        assertEquals(5, (asking().selection as List<*>).size)
        model.tap(1000 + 9 * beat)
        assertEquals(1, (asking().selection as List<*>).size)
        repeat(15) { model.tap(1000 + (10 + it) * beat + if (it % 2 == 0) 20 else -20) }
        assertTrue(asking().feedback!!.correct)
    }

    @Test fun battereIlRitmo() {
        practice(Exercise.TAP_RHYTHM, 1)
        model.next()
        val question = asking().question as TapRhythmQuestion
        val beat = question.bar.beat * 1000
        // Mentre il ritmo suona i tocchi non contano; appena la battuta finisce sì.
        player.playing.value = Playing(Clip.QUESTION, 2)
        model.tap(1000)
        assertNull(asking().selection)
        player.playing.value = Playing(Clip.QUESTION, Bar.OVER)
        model.tap(1000)
        assertEquals(1, (asking().selection as List<*>).size)
        // Un tocco isolato si dimentica, senza contare come errore.
        passTime((beat * 2).toLong())
        assertNull(asking().selection)
        assertNull(asking().feedback)
        // Riascoltando a metà si ricomincia, senza una verifica in ritardo.
        repeat(3) { model.tap(1000 + it * 300L) }
        model.listen()
        passTime(5_000)
        assertNull(asking().selection)
        assertNull(asking().feedback)
        // Chi batte più lento del modello, ma con lo stesso ritmo, ha ragione.
        question.answer.onsets().forEach { model.tap((1000 + it * beat * 1.3).toLong()) }
        passTime((beat * 1.8).toLong() + 20)
        assertTrue(asking().feedback.toString(), asking().feedback!!.correct)
    }

    @Test fun chiNonPuoBattereIlRitmoLoCompone() {
        progress.markIntroduced(Exercise.TAP_RHYTHM)
        model.startTest()
        model.goHome()
        Exercise.path.filter { it.stage < 3 }.let(progress::acquireFromTest)
        model.startTest()
        model.next()
        while (asking().question !is TapRhythmQuestion) { answer(right(asking())); model.next() }
        model.skipTapping()
        assertTrue(asking().question is ComposeQuestion)
        assertTrue(LessonPlan(progress.skills(), day, skipsTapping = true).test(3).none { it is Ask && it.exercise.tapping })
    }

    /** Chi aveva finito i livelli 1 e 2 con la 0.4 trova il livello 3 aperto. */
    @Test fun dopoIlLivello2SiApreIl3() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 3 })
        model.show(Tab.PATH)
        assertEquals(Exercise.STEP, (model.screen as HomeScreen).focus)
        assertEquals(3, (model.screen as HomeScreen).testStage)
        lesson("livello3")
        shot("livello3_percorso")
    }

    /** Chi aveva finito il livello 3 con la 0.5 trova il livello 4 aperto. */
    @Test fun dopoIlLivello3SiApreIl4() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 4 })
        model.show(Tab.PATH)
        assertEquals(Exercise.PULL, (model.screen as HomeScreen).focus)
        assertEquals(4, (model.screen as HomeScreen).testStage)
        lesson("livello4")
        shot("livello4_percorso")
    }

    /** Chi aveva finito il livello 4 con la 0.6 trova il livello 5 aperto. */
    @Test fun dopoIlLivello4SiApreIl5() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 5 })
        model.show(Tab.PATH)
        assertEquals(Exercise.WIDER, (model.screen as HomeScreen).focus)
        assertEquals(5, (model.screen as HomeScreen).testStage)
        lesson("livello5")
        shot("livello5_percorso")
    }

    /** Chi aveva finito il livello 5 con la 0.7 trova il livello 6 aperto. */
    @Test fun dopoIlLivello5SiApreIl6() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 6 })
        model.show(Tab.PATH)
        assertEquals(Exercise.CHORD_QUALITY, (model.screen as HomeScreen).focus)
        assertEquals(6, (model.screen as HomeScreen).testStage)
        lesson("livello6")
        shot("livello6_percorso")
    }

    /** Chi aveva finito il livello 6 con la 0.8 trova il livello 7 aperto. */
    @Test fun dopoIlLivello6SiApreIl7() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 7 })
        model.show(Tab.PATH)
        assertEquals(Exercise.MODE, (model.screen as HomeScreen).focus)
        assertEquals(7, (model.screen as HomeScreen).testStage)
        lesson("livello7")
        shot("livello7_percorso")
    }

    @Test fun dopoIlLivello7SiApreIl8() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 8 })
        model.show(Tab.PATH)
        assertEquals(Exercise.OUTSIDE, (model.screen as HomeScreen).focus)
        assertEquals(8, (model.screen as HomeScreen).testStage)
        lesson("livello8")
        shot("livello8_percorso")
    }

    /** In minore il 3 è mezzo tono più basso, sia nell'ascolto sia toccando i gradini. */
    @Test fun iGradiniInMinoreSuonanoInMinore() {
        practice(Exercise.MINOR_DEGREES, 1)
        val guided = (model.screen as LessonScreen).content as Guided
        assertEquals(Mode.MINOR, guided.mode)
        model.playStep(2)
        assertEquals(guided.tonic + 3, player.played.last().second.events.single().midi)
        model.changeKey()
        assertEquals(Mode.MINOR, ((model.screen as LessonScreen).content as Guided).mode)
        model.next()
        val home = (asking().question as NumberQuestion).home
        model.playStep(2)
        assertEquals(home + 3, player.played.last().second.events.single().midi)
    }

    /** I giri in minore arrivano al secondo gradino: si ascoltano e si risponde con l'aiuto. */
    @Test fun iGiriInMinoreSiAscoltanoPrimaDiRispondere() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 7 })
        Exercise.path.filter { it.stage == 7 }.forEach { progress.markIntroduced(it); progress.setLevel(it, 3) }
        progress.setLevel(Exercise.COMPLETE, 2)
        model.startLesson()
        while ((model.screen as LessonScreen).content !is Examples) model.next()
        val examples = (model.screen as LessonScreen).content as Examples
        assertEquals(Exercise.COMPLETE, examples.exercise)
        assertTrue(examples.items.all { it.first.startsWith("i–") })
        model.next()
        assertTrue(asking().aidVisible)
        assertEquals(Mode.MINOR, (asking().question as CompleteQuestion).mode)
    }

    /** L'aiuto della trascrizione fa sentire metà frammento per volta. */
    @Test fun ilFrammentoSiRiascoltaAMeta() {
        practice(Exercise.TRANSCRIBE, 1)
        model.next()
        val question = asking().question as TranscribeQuestion
        val halves = listOf(0, 1).flatMap { model.playVersion(it); player.played.last().second.events.map { event -> event.midi } }
        assertEquals(question.tune.events.map { it.midi }, halves)
    }

    /** Il IV arriva al secondo gradino: si ascolta e si risponde con l'aiuto, come per i gradi nuovi. */
    @Test fun ilQuartoAccordoSiAscoltaPrimaDiRispondere() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 6 })
        Exercise.path.filter { it.stage == 6 }.forEach { progress.markIntroduced(it); progress.setLevel(it, 3) }
        for ((level, count) in listOf(1 to 2, 2 to 3)) {
            progress.setLevel(Exercise.CHORDS, level)
            model.startLesson()
            while ((model.screen as LessonScreen).content !is Examples) model.next()
            val examples = (model.screen as LessonScreen).content as Examples
            assertEquals(Exercise.CHORDS, examples.exercise)
            assertEquals(count, examples.items.size)
            model.next()
            assertTrue(asking().aidVisible)
            val tonic = (asking().question as ChordQuestion).tonic
            model.playStep(4)
            assertEquals(tonic - 5, player.played.last().second.events.single().midi)
            model.goHome()
        }
    }

    @Test fun gliAccordiScambiatiSiRivedonoAllaFine() {
        practice(Exercise.CHORDS, 1)
        model.next()
        repeat(10) {
            answer(if (it == 0) wrong(asking()) else right(asking()))
            model.next()
        }
        val notes = (model.screen as EndScreen).notes
        assertTrue(notes.toString(), "Hai scambiato l’accordo I e l’accordo V una volta" in notes)
    }

    /** A ogni gradino si riascoltano gli intervalli nuovi, ma le canzoni si richiamano solo al primo. */
    @Test fun leCanzoniSonoUnAiutoDelPrimoGradino() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 5 })
        progress.markIntroduced(Exercise.WIDER)
        progress.setLevel(Exercise.WIDER, 3)
        progress.markIntroduced(Exercise.INTERVALS_UP)
        (Exercise.path.filter { it > Exercise.INTERVALS_UP } + Exercise.INTERVALS_IN_KEY).forEach { progress.markIntroduced(it); progress.setLevel(it, it.required) }
        for (level in 1..3) {
            progress.setLevel(Exercise.INTERVALS_UP, level)
            model.startLesson()
            while ((model.screen as LessonScreen).content !is Examples) model.next()
            val examples = (model.screen as LessonScreen).content as Examples
            assertEquals(Exercise.INTERVALS_UP, examples.exercise)
            assertEquals(Interval.GROUPS[level - 1].size, examples.items.size)
            model.next()
            assertEquals(level == 1, asking().aidVisible)
            assertEquals(level == 1, asking().aidAvailable)
            if (level == 1) {
                val first = (asking().question as IsolatedIntervalQuestion).first
                model.playReference(Interval.FIFTH)
                assertEquals(listOf(first, first + 7, first, first, first + 7), player.played.last().second.events.take(5).map { it.midi })
                assertEquals(Clip.SINGLE, player.played.last().first)
            }
            model.goHome()
        }
    }

    @Test fun gliIntervalliScambiatiSiRivedonoAllaFine() {
        practice(Exercise.INTERVALS_UP, 1)
        model.next()
        skipTask()
        var pair = emptyList<Interval>()
        repeat(10) {
            val asking = asking()
            if (it == 0) pair = listOf(asking.question.answer as Interval, wrong(asking) as Interval).sorted()
            answer(if (it == 0) wrong(asking) else right(asking))
            model.next()
        }
        val end = model.screen as EndScreen
        assertTrue(end.notes.toString(), "Hai scambiato ${pair[0].definite} e ${pair[1].definite} una volta" in end.notes)
    }

    /** Ogni volta che arriva un grado nuovo si comincia ascoltandolo. */
    @Test fun ilSetteSiAscoltaPrimaDiRispondere() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 4 })
        progress.markIntroduced(Exercise.PULL)
        progress.setLevel(Exercise.PULL, 3)
        progress.markIntroduced(Exercise.SCALE_DEGREES)
        for ((level, novelty) in listOf(1 to Degree.SIX, 2 to Degree.SEVEN)) {
            progress.setLevel(Exercise.SCALE_DEGREES, level)
            Exercise.path.filter { it.stage == 4 && it > Exercise.SCALE_DEGREES }.forEach { progress.markIntroduced(it); progress.setLevel(it, 3) }
            model.startLesson()
            while ((model.screen as LessonScreen).content !is Guided) model.next()
            val guided = (model.screen as LessonScreen).content as Guided
            assertTrue(novelty in guided.degrees)
            compose.waitForIdle()
            model.goHome()
        }
        // In cima alla scala c'è la casa alta.
        practice(Exercise.MISSING, 1)
        val tonic = (asking().question as MissingQuestion).tonic
        model.playStep(7)
        assertEquals(tonic + 12, player.played.last().second.events.single().midi)
    }

    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun livelli3A8EBluesSuSchermoPiccolo() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        for (exercise in Exercise.entries.filter { it.stage >= 3 }) {
            practice(exercise, minOf(3, exercise.levels.size))
            if ((model.screen as LessonScreen).content !is Asking) { shot("piccolo3_${exercise.name}_0"); model.next(); skipTask() }
            shot("piccolo3_${exercise.name}_1")
            answer(wrong(asking()))
            passTime(2_000)
            shot("piccolo3_${exercise.name}_2")
            model.goHome()
        }
    }

    @Test fun chiNonPuoBattereProsegueConLAltroEsercizio() {
        Exercise.path.take(6).forEach { progress.setLevel(it, 2) }
        model.startLesson()
        repeat(3) { model.next() }
        assertEquals(Exercise.TAP, ((model.screen as LessonScreen).content as Examples).exercise)
        model.next()
        model.skipTapping()
        assertEquals(Exercise.ON_BEAT, asking().question.exercise)
        while (model.screen is LessonScreen) {
            (asking().question.exercise).let { assertTrue(it != Exercise.TAP) }
            model.next()
        }
        model.goHome()
        assertTrue((model.screen as HomeScreen).focus != Exercise.TAP)
    }

    @Test fun cantareCasa() {
        practice(Exercise.SING, 1)
        model.next()
        val tonic = (asking().question as SingQuestion).tonic
        fun sing(vararg pitches: Double?) { voice = pitches.toList() }
        // Prima cerca la nota, poi la tiene un'ottava sotto: vale.
        sing(*Array(20) { tonic + 3.0 - it * 0.1 }, *Array(10) { null }, *Array(40) { tonic - 12.3 })
        passTime(300)
        player.playing.value = Playing(Clip.QUESTION, null); passTime(50)
        assertFalse(model.voice.listening)
        player.playing.value = null; passTime(300)
        assertTrue(asking().feedback.toString(), asking().feedback!!.correct)
        model.next()
        val second = (asking().question as SingQuestion).tonic
        sing(*Array(60) { second + 2.0 })
        player.playing.value = Playing(Clip.QUESTION, null); passTime(50)
        player.playing.value = null; passTime(300)
        assertEquals("Hai cantato più in alto.", asking().feedback!!.text)
    }

    @Test fun orecchioInteriore() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        progress.markWelcomed()
        model.goHome()
        compose.onNodeWithText("Tappa 1: intonazione e voce").performScrollTo()
        compose.onNodeWithText("Continua nella testa").performScrollTo()
        shot("interiore_percorso")
        compose.onNodeWithContentDescription("Impostazioni").performClick()
        compose.onNodeWithText("Orecchio interiore nelle lezioni").performScrollTo().assertIsNotEnabled()
        for (exercise in Exercise.innerEar) for (level in 1..3) {
            model.goHome()
            practice(exercise, level)
            if ((model.screen as LessonScreen).content !is Asking) { shot("interiore_${exercise.name}_${level}_ascolto"); model.next() }
            shot("interiore_${exercise.name}_${level}_domanda")
            player.playing.value = Playing(Clip.QUESTION, 4)
            shot("interiore_${exercise.name}_${level}_silenzio")
            player.playing.value = null
            val question = asking().question
            if (question is SingDegreeQuestion) {
                voice = List(20) { question.tonic - 1.5 + it * 0.1 } + List(60) { question.tonic + 5.0 }
                passTime(300)
                player.playing.value = Playing(Clip.QUESTION, null); passTime(50)
                player.playing.value = null; passTime(300)
                assertEquals("Hai cantato il 4, che è più in ${if (question.answer < Degree.FOUR) "alto" else "basso"}.", asking().feedback!!.text)
            } else answer(wrong(asking()))
            assertFalse(asking().feedback!!.correct)
            passTime(2_000)
            player.playing.value = Playing(Clip.RIGHT, 2)
            shot("interiore_${exercise.name}_${level}_errore")
            player.playing.value = null
        }
        // Senza microfono si può accendere, o passare oltre.
        model.goHome()
        practice(Exercise.SING_DEGREE, 4)
        if ((model.screen as LessonScreen).content !is Asking) model.next()
        voice = emptyList()
        passTime(300)
        player.playing.value = Playing(Clip.QUESTION, null); passTime(50)
        player.playing.value = null; passTime(300)
        assertTrue(model.voice.denied)
        compose.onNodeWithText("Accendi il microfono").performScrollTo()
        shot("interiore_senza_microfono")
        val before = model.screen
        compose.onNodeWithText("Salta").performScrollTo().performClick()
        assertTrue(before != model.screen)
        // Si accende con il livello 3 completo.
        model.goHome()
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 })
        model.openSettings()
        compose.onNodeWithText("Orecchio interiore nelle lezioni").performScrollTo().performClick()
        assertTrue(progress.innerEar)
        compose.onNodeWithText("Cantare").performScrollTo().performClick()
        assertTrue(progress.skipsSinging)
        shot("interiore_impostazioni")
        model.goHome()
        compose.onNodeWithText("Usa tutta la scala", substring = true).performScrollTo()
        shot("interiore_percorso_acceso")
        model.openRating()
        compose.onNodeWithText("Orecchio interiore").performScrollTo()
        shot("interiore_punteggio")
    }

    @Test fun chiOraNonPuoCantareProsegueConLIntonazione() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 3 } + Exercise.IN_TUNE)
        progress.innerEar = true
        model.goHome()
        assertEquals(Exercise.SING_DEGREE, (model.screen as HomeScreen).focus)
        model.startLesson()
        while ((model.screen as LessonScreen).content.let { it !is Asking || it.question !is SingDegreeQuestion }) model.next()
        shot("interiore_lezione")
        compose.onNodeWithText("Ora non posso cantare").performScrollTo().performClick()
        assertEquals(Exercise.IN_TUNE, asking().question.exercise)
        while (model.screen is LessonScreen) {
            (model.screen as LessonScreen).content.let { if (it is Asking) assertFalse(it.question.exercise.singing) }
            model.next()
        }
        // Vale solo per oggi, e il turno passa agli altri percorsi.
        assertFalse(progress.skipsSinging)
        assertEquals(Track.INNER_EAR, progress.lastTrack)
        assertFalse(progress.skill(Exercise.SING_DEGREE).introduced)
    }

    @Test
    @Config(qualifiers = "en-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun orecchioInterioreSuSchermoPiccolo() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.setAppearance(Appearance.DARK)
        for (exercise in Exercise.innerEar) {
            practice(exercise, 1)
            shot("piccolo_interiore_${exercise.name}_ascolto")
            model.next()
            shot("piccolo_interiore_${exercise.name}_domanda")
            answer(wrong(asking()))
            passTime(2_000)
            shot("piccolo_interiore_${exercise.name}_errore")
            model.goHome()
        }
        model.setAppearance(Appearance.PHONE)
    }

    @Test fun ricostruisciConLeTessere() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        openAll()
        progress.markIntroduced(Exercise.REBUILD)
        model.show(Tab.PATH)
        compose.onNodeWithText("Ricostruisci").performScrollTo().performClick()
        shot("scelta_gradino")
        compose.onNodeWithText("2. Tre note").performClick()
        val before = player.played.size
        compose.onNode(SemanticsMatcher("tessera 5") { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "5" } == true
        }).performClick()
        assertEquals(listOf(Degree.FIVE), asking().selection)
        assertEquals(Clip.SINGLE, player.played[before].first)
        shot("ricostruisci_una_tessera")
        model.removeTile()
        assertEquals(emptyList<Degree>(), asking().selection)
        // Togliere l'ultima tessera in tempo annulla la verifica.
        repeat(3) { model.addTile(Degree.ONE) }
        passTime(300)
        model.removeTile()
        passTime(5_000)
        assertNull(asking().feedback)
        assertEquals(2, (asking().selection as List<*>).size)
    }

    @Test fun inSecondoPianoNonSuona() {
        model.startLesson()
        model.skipTheory()
        model.next()
        answer(asking().question.answer)
        model.onVisible(false)
        val before = player.played.size
        passTime(5_000)
        assertEquals(before, player.played.size)
    }

    @Test fun laDomandaArrivataInSecondoPianoSiSenteAlRitorno() {
        model.startLesson()
        model.skipTheory()
        model.next()
        answer(asking().question.answer)
        model.onVisible(false)
        passTime(5_000)
        val before = player.played.size
        model.onVisible(true)
        assertEquals(before + 1, player.played.size)
        assertEquals(Clip.QUESTION, player.played.last().first)
        // Una domanda già ascoltata non riparte da sola.
        model.onVisible(false)
        model.onVisible(true)
        assertEquals(before + 1, player.played.size)
    }

    @Test fun laDifficoltaSceltaValeDallaPrimaRisposta() {
        val store = context.getSharedPreferences("progressi", Context.MODE_PRIVATE)
        openAll()
        val before = store.all
        practice(Exercise.PULL, 2)
        practice(Exercise.TAP, 2)
        model.goHome()
        assertEquals(before, store.all)
        practice(Exercise.PULL, 2)
        while ((model.screen as LessonScreen).content !is Asking) model.next()
        answer(right(asking()))
        assertEquals(2, progress.level(Exercise.PULL))
        assertTrue(progress.skill(Exercise.PULL).introduced)
    }

    @Test fun uscireAnnullaIlPassaggioAutomatico() {
        model.startLesson()
        model.skipTheory()
        model.next()
        answer(asking().question.answer)
        model.goHome()
        passTime(5_000)
        assertTrue(model.screen is HomeScreen)
    }

    @Test fun gradini() {
        // Otto giuste su dieci: si sale appena è certo, anche prima della decima risposta.
        repeat(8) { assertNull(progress.record(Exercise.SHAPE, it != 0)) }
        assertEquals(LevelChange.UP, progress.record(Exercise.SHAPE, true))
        assertEquals(2, progress.level(Exercise.SHAPE))
        repeat(4) { assertNull(progress.record(Exercise.SHAPE, false)) }
        assertEquals(LevelChange.DOWN, progress.record(Exercise.SHAPE, false))
        assertEquals(1, progress.level(Exercise.SHAPE))
    }

    @Test fun ripassiADistanza() {
        val exercise = Exercise.SAME
        progress.setLevel(exercise, exercise.required)
        // Diciassette giuste nello stesso giorno non bastano: ne servono due diversi.
        repeat(20) { assertNull(progress.record(exercise, true)) }
        day = day.plusDays(1)
        assertEquals(LevelChange.ACQUIRED, progress.record(exercise, true))
        for (interval in listOf(1, 3, 7, 14, 30, 30)) {
            assertEquals(day.plusDays(interval), progress.skill(exercise).due)
            // Prima della scadenza una risposta giusta non cambia niente.
            progress.record(exercise, true)
            assertEquals(day.plusDays(interval), progress.skill(exercise).due)
            day = day.plusDays(interval)
            assertEquals(null, progress.record(exercise, true))
        }
        progress.record(exercise, false)
        assertEquals(day.plusDays(1), progress.skill(exercise).due)
        repeat(4) { progress.record(exercise, false) }
        assertFalse(progress.skill(exercise).acquired)
        assertEquals(exercise.required - 1, progress.level(exercise))
    }

    @Test fun esercitarsiSuUnGradinoPiuFacileNonToccaLAbilitaAcquisita() {
        progress.setLevel(Exercise.SAME, 4)
        repeat(20) { progress.record(Exercise.SAME, true) }
        day = day.plusDays(1); progress.record(Exercise.SAME, true)
        val before = progress.skill(Exercise.SAME)
        practice(Exercise.SAME, 1)
        repeat(6) { answer(wrong(asking())); model.next() }
        assertEquals(before, progress.skill(Exercise.SAME))
    }

    @Test fun leRisposteConAiutoNonContano() {
        progress.markIntroduced(Exercise.NUMBER)
        practice(Exercise.NUMBER, 1)
        repeat(10) {
            if (!asking().aidVisible) model.showAid()
            model.select(asking().question.answer)
            model.next()
        }
        assertEquals(1, progress.level(Exercise.NUMBER))
    }

    @Test fun giorniDiFila() {
        progress.markToday(); day = day.plusDays(1); progress.markToday()
        assertEquals(2, progress.streak())
        day = day.plusDays(1); assertEquals(2, progress.streak())
        // Un giorno saltato si recupera, due no.
        day = day.plusDays(1); assertEquals(2, progress.streak()); assertTrue(progress.canRepair())
        day = day.plusDays(1); assertEquals(0, progress.streak()); assertFalse(progress.canRepair())
        day = day.minusDays(1); progress.markToday()
        assertEquals(3, progress.streak())
        assertEquals(DayState.REST, progress.week()[5].second)
        // Un secondo giorno saltato nella stessa settimana interrompe la serie.
        day = day.plusDays(2); progress.markToday()
        assertEquals(2, progress.streak())
    }

    /** Risponde a un livello del test, sbagliando le prime [mistakes] domande. */
    private fun testStage(stage: Int, mistakes: Int) {
        val asked = mutableListOf<Exercise>()
        skipTask()
        while ((model.screen as? LessonScreen)?.phase == "Test, livello $stage") {
            val asking = asking()
            asked += asking.question.exercise
            assertFalse(asking.aidAvailable || asking.aidVisible)
            answer(if (asked.size <= mistakes) wrong(asking) else right(asking))
            model.next()
        }
        assertEquals(if (mistakes > 2) 3 else 12, asked.size)
        if (mistakes <= 2) assertEquals(Exercise.path.filter { it.stage == stage }.toSet(), asked.toSet())
        assertTrue(asked.count { it == Exercise.TAP } <= 1)
    }

    @Test fun testInizialeSuperato() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        compose.onNodeWithText("So già qualcosa: faccio il test").performClick()
        shot("test_1")
        testStage(1, mistakes = 2)
        // Il primo livello vale subito, anche se poi si esce.
        val skills = progress.skills().filter { it.exercise.stage == 1 }
        assertTrue(skills.all { it.acquired && it.fromTest && it.level == it.exercise.required })
        assertEquals(listOf(1L, 1L, 2L, 2L, 3L, 3L, 4L), skills.map { it.due!!.toEpochDays() - day.toEpochDays() }.sorted())
        assertEquals("Livello 1 superato! Ora il livello 2", (model.screen as LessonScreen).phase)
        shot("test_2_ascolto")
        compose.onNodeWithText("Continua").performClick()
        testStage(2, mistakes = 0)
        assertEquals("Livello 2 superato! Ora il livello 3", (model.screen as LessonScreen).phase)
        shot("test_3_ascolto")
        compose.onNodeWithText("Continua").performClick()
        testStage(3, mistakes = 1)
        assertEquals("Livello 3 superato! Ora il livello 4", (model.screen as LessonScreen).phase)
        shot("test_4_ascolto")
        compose.onNodeWithText("Continua").performClick()
        testStage(4, mistakes = 1)
        // I nomi degli intervalli sono quelli di sempre: senza ascolto si dice subito che cosa fare.
        assertEquals("Livello 4 superato! Ora il livello 5", (model.screen as LessonScreen).phase)
        testStage(5, mistakes = 1)
        assertEquals("Livello 5 superato! Ora il livello 6", (model.screen as LessonScreen).phase)
        shot("test_6_ascolto")
        compose.onNodeWithText("Continua").performClick()
        testStage(6, mistakes = 1)
        shot("test_7_ascolto")
        compose.onNodeWithText("Continua").performClick()
        testStage(7, mistakes = 1)
        shot("test_8_ascolto")
        compose.onNodeWithText("Continua").performClick()
        testStage(8, mistakes = 1)
        assertEquals("Livelli 1, 2, 3, 4, 5, 6, 7 e 8 superati", (model.screen as EndScreen).title)
        shot("test_fine_superato")
        assertEquals(1, progress.streak())
        compose.onNodeWithText("Fine").performClick()
        shot("test_ritmo_proposta")
        compose.onNodeWithText("No, grazie").performClick()
        shot("test_percorso_superato")
        assertNull((model.screen as HomeScreen).testStage)
        model.show(Tab.PROGRESS)
        shot("test_progressi")
        // Il giorno dopo la lezione ripassa ciò che si è saltato.
        day = day.plusDays(1)
        assertEquals(12, LessonPlan(progress.skills(), day).lesson().count { it is Ask })
        // Chi era passato per fortuna torna indietro.
        repeat(5) { progress.record(Exercise.SAME, false) }
        assertFalse(progress.skill(Exercise.SAME).acquired)
        assertEquals(3, progress.level(Exercise.SAME))
    }

    /** Chi usa già l'app fa il test dal Percorso, e un test andato male non tocca i progressi. */
    @Test fun testDalPercorso() {
        progress.setLevel(Exercise.SAME, 4)
        repeat(20) { progress.record(Exercise.SAME, true) }
        day = day.plusDays(1); progress.record(Exercise.SAME, true)
        progress.setLevel(Exercise.DIRECTION, 2); progress.record(Exercise.DIRECTION, false)
        model.show(Tab.PATH)
        val before = progress.skills()
        compose.setContent { RechaTheme { RechaApp(model) } }
        shot("test_percorso_prima")
        compose.onNodeWithText("Sai già queste cose?").performScrollTo().performClick()
        testStage(1, mistakes = 3)
        val end = model.screen as EndScreen
        assertEquals("Si parte dal livello 1", end.title)
        assertEquals(0 to 3, end.right to end.total)
        shot("test_fine_non_superato")
        assertEquals(before, progress.skills())
        model.goHome()
        // Superando solo il livello 1, ciò che era già acquisito resta com'era.
        model.startTest()
        testStage(1, mistakes = 0)
        model.next()
        testStage(2, mistakes = 3)
        assertEquals("Livello 1 superato", (model.screen as EndScreen).title)
        shot("test_fine_a_meta")
        assertEquals(before.first(), progress.skill(Exercise.SAME))
        assertTrue(progress.skills().none { it.exercise.stage == 2 && it.introduced })
        model.goHome()
        assertEquals(2, (model.screen as HomeScreen).testStage)
        assertEquals(Exercise.RESOLVED, (model.screen as HomeScreen).focus)
        shot("test_percorso_a_meta")
    }

    @Test fun testSenzaBattereIlTempo() {
        model.startTest()
        while (asking().question !is TapQuestion) { answer(right(asking())); model.next() }
        model.skipTapping()
        assertEquals(Exercise.ON_BEAT, asking().question.exercise)
        while ((model.screen as LessonScreen).content is Asking) { answer(right(asking())); model.next() }
        assertFalse(progress.skill(Exercise.TAP).acquired)
        assertEquals("Livello 1 superato! Ora il livello 2", (model.screen as LessonScreen).phase)
    }

    /** Risponde alla sessione, sbagliando le domande [mistakes], e restituisce le fasi incontrate. */
    private fun session(prefix: String, mistakes: Set<Int>): List<String> {
        val phases = mutableListOf<String>()
        while (model.screen is LessonScreen) {
            val asking = asking()
            assertFalse(asking.aidVisible || asking.aidAvailable)
            phases += (model.screen as LessonScreen).phase
            val n = phases.size.toString().padStart(2, '0')
            shot("${prefix}_${n}_a")
            answer(if (phases.size in mistakes) wrong(asking) else right(asking))
            assertEquals(asking.question.toString(), phases.size !in mistakes, asking().feedback!!.correct)
            if (phases.size in mistakes) { passTime(1_000); shot("${prefix}_${n}_b") }
            model.next()
        }
        return phases
    }

    @Test fun dopoIlPercorsoCeLaSessioneOgniGiorno() {
        progress.acquireFromTest(Exercise.path)
        model.show(Tab.PATH)
        compose.setContent { RechaTheme { RechaApp(model) } }
        shot("sessione_casa")
        compose.onNodeWithText("Prova la sessione").assertDoesNotExist()
        compose.onNodeWithText("Tema della settimana", substring = true).performClick()
        shot("sessione_temi")
        compose.onNodeWithText("Basso").performClick()
        assertEquals(Theme.BASS, (model.screen as HomeScreen).daily!!.week.theme)
        compose.onNodeWithText("Sessione di oggi, 5 minuti").performClick()
        val phases = session("sessione", mistakes = setOf(3, 11))
        assertEquals(List(4) { "Ripasso" } + List(4) { "Tema: basso" } + List(2) { "Domande miste" } + List(2) { "Musica vera" }, phases)
        val end = model.screen as EndScreen
        assertEquals("Sessione finita", end.title)
        assertEquals(10 to 12, end.right to end.total)
        shot("sessione_fine")
        assertEquals(1, progress.streak())
        assertTrue(progress.ladder(Theme.BASS).step >= 2)
        model.show(Tab.PROGRESS)
        shot("sessione_progressi")
        // Un'abilità che cala non riporta alle lezioni.
        repeat(5) { progress.record(Exercise.SAME, false) }
        assertFalse(progress.skill(Exercise.SAME).acquired)
        model.show(Tab.PATH)
        assertTrue((model.screen as HomeScreen).let { it.daily != null && it.focus == null && it.testStage == null })
        day = day.plusDays(1)
        model.startLesson()
        assertEquals(Exercise.SAME, asking().question.exercise)
        assertNull(asking().variation)
    }

    /** La prova si fa in qualsiasi momento e non lascia traccia. */
    @Test fun provareLaSessioneNonToccaIProgressi() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.startFromZero()
        progress.markIntroduced(Exercise.SAME)
        progress.record(Exercise.SAME, true)
        model.show(Tab.PATH)
        val store = context.getSharedPreferences("progressi", Context.MODE_PRIVATE)
        val before = store.all.toMap()
        compose.onNodeWithText("Prova la sessione").performScrollTo()
        shot("prova_percorso")
        compose.onNodeWithText("Prova la sessione").performClick()
        shot("prova_scelta")
        compose.onNodeWithText("4. Oltre e più veloce").performClick()
        assertTrue(asking().variation != null)
        assertEquals(12, session("prova", mistakes = setOf(2, 6)).size)
        shot("prova_fine")
        assertNull((model.screen as EndScreen).firstToday)
        model.goHome()
        assertEquals(before, store.all)
        assertNull((model.screen as HomeScreen).daily)
        compose.onNodeWithText("Lezione di oggi, 5 minuti").assertExists()
        // Neanche rinunciare a battere il tempo durante una prova cambia le lezioni.
        repeat(40) {
            model.startTrial(1)
            while (model.screen is LessonScreen && !asking().question.exercise.tapping) model.next()
            if (model.screen is LessonScreen) { model.skipTapping(); assertFalse(asking().question.exercise.tapping) }
            model.goHome()
        }
        assertFalse(progress.skipsTapping)
        assertEquals(before, store.all)
    }

    /** Lo strumento e la velocità valgono per la domanda; il confronto dopo un errore è a velocità normale. */
    @Test fun ilConfrontoSiSenteAVelocitaNormale() {
        model.startTrial(2)
        while (asking().variation!!.speed == 1.0) model.next()
        val variation = asking().variation!!
        val question = asking().question
        assertEquals(question.sound.played(variation.instrument, variation.speed), player.played.last().second)
        answer(wrong(asking()))
        passTime(500)
        val feedback = asking().feedback!!
        assertEquals(feedback.right!!.played(variation.instrument, 1.0), player.played.last().second)
    }

    /** Le domande più lunghe entrano anche in uno schermo piccolo con caratteri grandi. */
    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun oltreIlPercorsoSuSchermoPiccolo() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        val seen = mutableSetOf<Exercise>()
        repeat(60) {
            model.startTrial(4)
            while (model.screen is LessonScreen) {
                val asking = asking()
                if (asking.question.exercise.goesBeyond && asking.variation!!.beyond && seen.add(asking.question.exercise)) {
                    answer(wrong(asking))
                    passTime(1_000)
                    shot("oltre_${asking.question.exercise.name}")
                }
                model.next()
            }
        }
        assertEquals(Exercise.path.filter { it.goesBeyond }.toSet(), seen)
    }

    /** Chi impara con costanza arriva in fondo, e ogni lezione resta varia e di 12 domande. */
    @Test fun unPercorsoIntero() {
        for ((accuracy, limit) in listOf(1.0 to 240, 0.92 to 300)) {
            context.getSharedPreferences("progressi", Context.MODE_PRIVATE).edit().clear().commit()
            val random = Random(5)
            var lessons = 0
            var stageTwo = 0
            var stageThree = 0
            var stageFour = 0
            var stageFive = 0
            var stageSix = 0
            var stageSeven = 0
            var stageEight = 0
            while (!Exercise.path.all { progress.skill(it).acquired }) {
                lessons++
                assertTrue("dopo $lessons lezioni: ${progress.skills()}", lessons <= limit)
                val plan = LessonPlan(progress.skills(), day, random = random)
                val steps = plan.lesson()
                assertEquals(12, steps.count { it is Ask })
                assertTrue(steps.count { it is Ask && !it.aidVisible && it.exercise == Exercise.TAP } <= 4)
                val focus = plan.focus
                if (stageTwo == 0 && focus?.stage == 2) stageTwo = lessons
                if (stageThree == 0 && focus?.stage == 3) stageThree = lessons
                if (stageFour == 0 && focus?.stage == 4) stageFour = lessons
                if (stageFive == 0 && focus?.stage == 5) stageFive = lessons
                if (stageSix == 0 && focus?.stage == 6) stageSix = lessons
                if (stageSeven == 0 && focus?.stage == 7) stageSeven = lessons
                if (stageEight == 0 && focus?.stage == 8) stageEight = lessons
                val changed = mutableSetOf<Exercise>()
                steps.filterIsInstance<Ask>().forEach { ask ->
                    progress.markIntroduced(ask.exercise)
                    if (!ask.aidVisible && progress.record(ask.exercise, random.nextDouble() < accuracy) != null) changed += ask.exercise
                }
                if (focus != null && focus !in changed) progress.countLesson(focus)
                progress.markToday()
                day = day.plusDays(1)
            }
            println("PERCORSO accuratezza $accuracy: livello 2 dalla lezione $stageTwo, livello 3 dalla $stageThree, livello 4 dalla $stageFour, livello 5 dalla $stageFive, livello 6 dalla $stageSix, livello 7 dalla $stageSeven, livello 8 dalla $stageEight, tutto acquisito in $lessons")
            assertEquals(lessons, progress.streak())
        }
    }

    /** Anche chi sbaglia molto non resta bloccato sullo stesso esercizio. */
    @Test fun chiRestaFermoProsegue() {
        progress.markIntroduced(Exercise.SAME)
        repeat(3) {
            assertEquals(Exercise.SAME, LessonPlan(progress.skills(), day).focus)
            progress.countLesson(Exercise.SAME)
        }
        val plan = LessonPlan(progress.skills(), day)
        assertEquals(Exercise.DIRECTION, plan.focus)
    }

    /** Tutto ciò che si legge o che legge TalkBack sullo schermo. */
    private fun assertEnglishScreen() {
        compose.waitForIdle()
        compose.onAllNodes(SemanticsMatcher("ogni nodo") { true }, useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
            (node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty())
                // In Impostazioni la scelta dell'italiano resta in italiano.
                .filter { it != "Italiano" }.forEach(::assertEnglish)
        }
    }

    private fun english(name: String) { assertEnglishScreen(); shot("en_$name") }

    @Test fun inInglese() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        compose.onNodeWithText("Parto da zero").performClick()
        compose.onNodeWithContentDescription("Impostazioni").performClick()
        shot("impostazioni_lingua")
        compose.onNodeWithText("English").performClick()
        english("impostazioni")
        compose.onNodeWithContentDescription("Back").performClick()
        english("percorso")
        compose.onNodeWithText("Same or different?").performClick()
        english("gradi")
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Challenge").performClick()
        english("sfida")
        compose.onNodeWithText("Path").performClick()
        compose.onNodeWithText("Today’s lesson, 5 minutes").performClick()
        var wrongs = 0
        while (model.screen is LessonScreen) {
            assertEnglishScreen()
            val content = (model.screen as LessonScreen).content
            if (content is Asking) { answer(if (wrongs++ % 3 == 0) wrong(content) else right(content)); assertEnglishScreen(); model.next() } else model.next()
        }
        english("fine")
        model.goHome()
        // Più avanti nel percorso, con ripassi e percorso finito.
        progress.acquireFromTest(Exercise.path)
        day = day.plusDays(2)
        model.goHome()
        english("sessione")
        model.show(Tab.PROGRESS)
        english("progressi")
        model.openRating()
        english("punteggio")
        model.goHome()
        compose.onNodeWithText("Credits").performScrollTo().performClick()
        english("crediti")
        compose.onNodeWithText("Close").performClick()
        model.show(Tab.CHALLENGE)
        english("sfida_sessione")
        model.startLesson()
        while (model.screen is LessonScreen) {
            val content = (model.screen as LessonScreen).content
            if (content is Asking) answer(right(content))
            assertEnglishScreen()
            model.next()
        }
        english("fine_sessione")
        // La scelta resta, e si può tornare alla lingua del telefono.
        assertEquals(LanguageChoice.ENGLISH, Progress(AndroidStore(context)).languageChoice)
        model.setLanguage(LanguageChoice.PHONE)
        compose.onNodeWithText("Impostazioni").assertExists()
    }

    /** Segna come esercitati i giorni indicati, contati all'indietro da oggi, e fa la lezione di oggi. */
    private fun endAfter(vararg before: IntRange) {
        val today = day
        before.flatMap { it.toList() }.sortedDescending().forEach { day = today.minusDays(it); progress.markToday() }
        day = today
        model.startLesson()
        finishLesson(correct = true)
        compose.waitForIdle()
    }

    private fun first() = (model.screen as EndScreen).firstToday

    @Test fun fineDelPrimoGiorno() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        endAfter()
        compose.onNodeWithText("Primo giorno di esercizio").assertExists()
        compose.onNodeWithText("Lo sapevi?").assertExists()
        compose.onNodeWithText(first()!!.curiosity.text).assertExists()
        assertFalse(first()!!.back)
        shot("fine_primo_giorno")
        // La seconda volta nello stesso giorno la schermata resta semplice.
        model.startLesson()
        finishLesson(correct = true)
        assertNull(first())
        compose.onNodeWithText("Lo sapevi?").assertDoesNotExist()
        shot("fine_seconda_volta")
    }

    @Test fun fineConLaSerie() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        // Con un giorno di riposo in mezzo la serie continua.
        endAfter(1..2, 4..5)
        compose.onNodeWithText("5 giorni di fila").assertExists()
        assertFalse(first()!!.party)
        shot("fine_serie")
        model.setAppearance(Appearance.DARK)
        shot("fine_serie_scuro")
    }

    /** La serie sta nella barra in alto, in tutte le schede, e non nel riquadro di un livello. */
    @Test @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun laSerieStaInAlto() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        compose.onNodeWithText("giorni di fila", substring = true).assertDoesNotExist()
        val today = day
        (1..7).forEach { day = today.minusDays(it); progress.markToday() }
        day = today
        Tab.entries.forEach { tab ->
            model.show(tab)
            compose.waitForIdle()
            val badge = compose.onAllNodesWithText("7 giorni di fila").onFirst().assertIsDisplayed()
            val gear = compose.onNodeWithContentDescription("Impostazioni").assertIsDisplayed()
            assertTrue(badge.getUnclippedBoundsInRoot().right <= gear.getUnclippedBoundsInRoot().left)
            shot("serie_in_alto_${tab.name.lowercase()}")
        }
        compose.onNodeWithText("7 giorni").assertDoesNotExist()
    }

    @Test fun fineDopoUnaPausa() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        endAfter(10..20)
        compose.onNodeWithText("Bentornato").assertExists()
        compose.onNodeWithText("di fila", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Primo giorno", substring = true).assertDoesNotExist()
        shot("fine_bentornato")
    }

    private fun party(days: Int, text: String) {
        compose.setContent { RechaTheme { RechaApp(model) } }
        endAfter(1..<days)
        assertTrue(first()!!.party)
        compose.onNodeWithText(text).assertExists()
        shot("fine_festa_$days")
        model.setAppearance(Appearance.DARK)
        shot("fine_festa_${days}_scuro")
    }

    @Test fun festaDopoSetteGiorni() = party(7, "La prima settimana è fatta.")
    @Test fun festaDopoTrentaGiorni() = party(30, "Il tuo orecchio se n’è accorto.")
    @Test fun festaDopoCentoGiorni() = party(100, "Il fennec si è vestito a festa.")

    @Test
    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun festaSuSchermoPiccolo() {
        party(200, "Il fennec si è vestito a festa.")
        compose.onNodeWithText("Lo sapevi?").performScrollTo()
        shot("fine_piccolo_curiosita")
    }

    @Test fun temaScuro() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        model.openSettings()
        compose.runOnIdle { assertFalse(Palette.dark) }
        compose.onNodeWithText("Scuro").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(Palette.dark) }
        assertEquals(Appearance.DARK, Progress(AndroidStore(context)).appearance)
        compose.onNodeWithText("Chiaro").performClick()
        compose.runOnIdle { assertFalse(Palette.dark) }
        model.setAppearance(Appearance.PHONE)
        compose.runOnIdle { assertFalse(Palette.dark) }
    }

    @Config(sdk = [35], qualifiers = "+night")
    @Test fun temaScuroDelTelefono() {
        compose.setContent { RechaTheme { RechaApp(model) } }
        compose.runOnIdle { assertTrue(Palette.dark) }
        model.setAppearance(Appearance.LIGHT)
        compose.runOnIdle { assertFalse(Palette.dark) }
    }

    @Test fun inIngleseOgniEsercizio() {
        progress.languageChoice = LanguageChoice.ENGLISH
        model.onVisible(true)
        compose.setContent { RechaTheme { RechaApp(model) } }
        for (exercise in Exercise.entries) for (level in exercise.levels.indices.map { it + 1 }) {
            practice(exercise, level)
            if ((model.screen as LessonScreen).content !is Asking) {
                if (level == 1) english("${exercise.name}_0") else assertEnglishScreen()
                model.next()
                skipTask()
            }
            if (level == 1) english("${exercise.name}_1") else assertEnglishScreen()
            answer(wrong(asking()))
            passTime(5_000)
            if (level == 1) english("${exercise.name}_2") else assertEnglishScreen()
            model.goHome()
        }
    }
}
