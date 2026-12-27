package app.recia

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import app.recia.audio.Clip
import app.recia.audio.Player
import app.recia.audio.Playing
import app.recia.exercise.Exercise
import app.recia.exercise.QuestionFactory
import app.recia.lesson.AppViewModel
import app.recia.lesson.Asking
import app.recia.lesson.EndScreen
import app.recia.lesson.Guided
import app.recia.lesson.HomeScreen
import app.recia.lesson.LessonScreen
import app.recia.lesson.LevelChange
import app.recia.lesson.Progress
import app.recia.music.Degree
import app.recia.music.Score
import app.recia.ui.ReciaApp
import app.recia.ui.ReciaTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration
import java.time.LocalDate
import kotlin.random.Random

class FakePlayer : Player {
    override val playing = MutableStateFlow<Playing?>(null)
    val played = mutableListOf<Pair<Clip, Score>>()
    override fun play(vararg clips: Pair<Clip, Score>, delayMillis: Long) { played += clips }
    override fun stop() { playing.value = null }
    override fun isMuted() = false
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-420dpi")
class AppTest {
    @get:Rule val compose = createComposeRule()

    private var day = LocalDate.of(2027, 1, 4)
    private val progress = Progress(ApplicationProvider.getApplicationContext<Context>()) { day }
    private val player = FakePlayer()
    private val model = AppViewModel(progress, QuestionFactory(Random(3))) { player }

    private fun shot(name: String) {
        compose.waitForIdle()
        val view = (compose.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root as ViewRootForTest).view.rootView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(image)) }
        File("build/schermate").apply { mkdirs() }.resolve("$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun asking() = (model.screen as LessonScreen).content as Asking
    private fun wrong(asking: Asking): Any = when (val question = asking.question) {
        is app.recia.exercise.ShapeQuestion -> app.recia.exercise.Shape.entries.first { it != question.answer }
        is app.recia.exercise.NumberQuestion -> question.choices.first { it != question.answer }
        is app.recia.exercise.RebuildQuestion -> question.answer.reversed().let { if (it == question.answer) question.answer.map { Degree.ONE } else it }
    }

    private fun passTime(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    private fun answer(choice: Any) {
        if (choice is List<*>) {
            choice.forEach { model.addTile(it as Degree) }
            assertNull(asking().feedback)
            passTime(AppViewModel.LAST_TILE_MILLIS)
        } else {
            model.select(choice)
        }
    }

    private fun lesson(prefix: String) {
        compose.setContent { ReciaTheme { ReciaApp(model) } }
        shot("${prefix}_00_casa")
        compose.onNodeWithText("Comincia la lezione").performClick()
        var i = 0
        while (model.screen is LessonScreen) {
            i++
            val n = i.toString().padStart(2, '0')
            val content = (model.screen as LessonScreen).content
            if (content is Asking) {
                if (content.aidVisible) player.playing.value = Playing(Clip.QUESTION, 2)
                shot("${prefix}_${n}_a")
                player.playing.value = null
                compose.onNodeWithText("Controlla").assertDoesNotExist()
                answer(if (i % 3 == 0) wrong(content) else content.question.answer)
                compose.waitForIdle()
                assertEquals(i % 3 != 0, asking().feedback!!.correct)
                if (i % 3 == 0) player.playing.value = Playing(Clip.RIGHT, 1)
                shot("${prefix}_${n}_b")
            } else {
                assertTrue(content is Guided)
                shot("${prefix}_$n")
            }
            if (content is Asking && i % 3 != 0) {
                // Risposta giusta: nessun pulsante, si avanza da soli.
                compose.onNodeWithText("Continua").assertDoesNotExist()
                val before = model.screen
                passTime(AppViewModel.CONFIRMATION_MILLIS - 100)
                assertEquals(before, model.screen)
                passTime(200)
                assertTrue(before != model.screen)
            } else {
                // Errore: si resta finché l'utente non continua.
                passTime(10_000)
                compose.onNodeWithText("Continua").performClick()
            }
            compose.waitForIdle()
        }
        assertTrue(model.screen is EndScreen)
        shot("${prefix}_99_fine")
        assertEquals(1, progress.streak())
        compose.onNodeWithText("Fine").performClick()
        assertTrue(model.screen is HomeScreen)
    }

    @Test fun lezioneCompleta() = lesson("normale")

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun lezioneSuSchermoPiccolo() {
        progress.setLevel(Exercise.NUMBER, 2)
        progress.setLevel(Exercise.REBUILD, 3)
        lesson("piccolo")
    }

    @Test fun ricostruisciConLeTessere() {
        compose.setContent { ReciaTheme { ReciaApp(model) } }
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
        answer(asking().question.answer)
        model.onVisible(false)
        val before = player.played.size
        passTime(5_000)
        assertEquals(before, player.played.size)
    }

    @Test fun uscireAnnullaIlPassaggioAutomatico() {
        model.startLesson()
        answer(asking().question.answer)
        model.goHome()
        passTime(5_000)
        assertTrue(model.screen is HomeScreen)
    }

    @Test fun gradini() {
        repeat(9) { assertNull(progress.record(Exercise.SHAPE, it != 0)) }
        assertEquals(LevelChange.UP, progress.record(Exercise.SHAPE, false))
        assertEquals(2, progress.level(Exercise.SHAPE))
        repeat(9) { assertNull(progress.record(Exercise.SHAPE, it < 5)) }
        assertEquals(LevelChange.DOWN, progress.record(Exercise.SHAPE, false))
        assertEquals(1, progress.level(Exercise.SHAPE))
    }

    @Test fun leRisposteConAiutoNonContano() {
        model.startPractice(Exercise.NUMBER, 1)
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
        day = day.plusDays(1); assertEquals(0, progress.streak())
    }
}
