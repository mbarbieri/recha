package app.recha

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.Exercise
import app.recha.exercise.QuestionFactory
import app.recha.exercise.SusChords
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Appearance
import app.recha.lesson.Ask
import app.recha.lesson.Examples
import app.recha.lesson.HomeScreen
import app.recha.lesson.LessonPlan
import app.recha.lesson.LessonScreen
import app.recha.lesson.Picture
import app.recha.lesson.Progress
import app.recha.lesson.Reading
import app.recha.lesson.Study
import app.recha.lesson.TheoryScreen
import app.recha.lesson.Topic
import app.recha.music.Bar
import app.recha.music.Instrument
import app.recha.music.beats
import app.recha.text.LanguageChoice
import app.recha.ui.RechaApp
import app.recha.ui.RechaTheme
import java.io.File
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w390dp-h844dp-420dpi")
class TheoryTest {
    @get:Rule val compose = createComposeRule()

    private val today = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { today }
    private val player = FakePlayer()
    private val model = AppViewModel(progress, QuestionFactory(Random(3))) { player }

    private fun shot(name: String) {
        compose.waitForIdle()
        val view = (compose.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root as ViewRootForTest).view.rootView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(image)) }
        File("build/schermate").apply { mkdirs() }.resolve("$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun show() = compose.setContent { RechaTheme { RechaApp(model) } }
    private val reading get() = (model.screen as? TheoryScreen)?.reading ?: (model.screen as LessonScreen).content as Reading

    @Test fun `ogni pagina ha un'idea e suoni che la illustrano`() {
        assertEquals(Topic.entries.size, Topic.entries.map { it.before }.toSet().size)
        // L'ordine è quello del percorso.
        assertEquals(Topic.entries.map { it.before }, Topic.entries.map { it.before }.sorted())
        for (topic in Topic.entries) {
            assertTrue(topic.name, topic.pages.size in 2..3)
            for (page in topic.pages) for (text in listOf(page.text.it, page.text.en)) {
                assertTrue(text, text.count { it == '*' }.let { it > 0 && it % 2 == 0 })
                assertTrue(text, "  " !in text && text.last() == '.' && text.length < 185)
            }
            for (page in topic.pages) for (example in page.examples) {
                val name = "${topic.name}, ${page.title.it}, ${example.label.it}"
                assertTrue(name, example.sound.duration in 0.5..9.5)
                assertTrue(name, example.sound.events.filter { it.instrument != Instrument.CLICK }.all { it.midi in 36..84 })
                val cues = example.sound.events.mapNotNull { it.cue }.toSet()
                when (page.picture) {
                    Picture.STEPS, Picture.COUNTED_STEPS -> assertTrue(name, cues.all { it in 0..7 } && example.steps.isNotEmpty())
                    Picture.KEYS -> assertTrue(name, example.keys.map { it.semitones }.containsAll(cues))
                    Picture.BEATS -> assertEquals(name, (0 until example.beats).toSet(), cues)
                    Picture.BOARD -> assertTrue(name, cues.isNotEmpty() && example.dots!!.positions.map { it.cue }.containsAll(cues))
                    Picture.TWELVE_BARS -> assertTrue(name, cues.all { it in 1..12 })
                    // Nel ritmo l'ultimo segnale, [Bar.OVER], dice che la battuta è finita.
                    Picture.NONE -> assertEquals(name, (example.line?.notes ?: example.rhythm ?: example.cells?.let { cells -> List(cells.cells.beats) { it } } ?: example.guitar?.chords ?: example.sus.takeIf { it.isNotEmpty() }?.let { if (it.size == 1) (0..SusChords.ALL).toList() else it } ?: example.chords).indices.toSet(), cues - if (example.rhythm != null) setOf(Bar.OVER) else emptySet())
                }
            }
        }
    }

    @Test fun `in inglese ogni pagina e in inglese`() {
        for (topic in Topic.entries) for (words in listOf(topic.title) + topic.pages.flatMap { page -> listOf(page.title, page.text) + page.examples.flatMap { e -> listOf(e.label) + e.keys.map { it.label } } }) {
            assertEnglish(words.en)
        }
    }

    @Test fun `la teoria arriva solo prima del primo incontro`() {
        val plan = LessonPlan(progress.skills(), today).lesson()
        assertEquals(listOf(Topic.PITCH), plan.filterIsInstance<Study>().map { it.topic })
        assertEquals(12, plan.count { it is Ask })
        progress.markIntroduced(Exercise.SAME)
        assertTrue(LessonPlan(progress.skills(), today).lesson().none { it is Study })
        // Anche chi salta un livello con il test non la vede a sorpresa.
        progress.acquireFromTest(Exercise.path.filter { it.stage == 1 })
        assertEquals(listOf(Topic.HOME), LessonPlan(progress.skills(), today).lesson().filterIsInstance<Study>().map { it.topic })
        for (exercise in Exercise.entries) {
            assertEquals(listOfNotNull(Topic.introducing(exercise)), LessonPlan.practice(exercise, 1, introduced = false).filterIsInstance<Study>().map { it.topic })
            assertTrue(LessonPlan.practice(exercise, 1, introduced = true).none { it is Study })
        }
    }

    @Test fun `nella lezione si sfoglia e poi si passa agli esempi`() {
        progress.markWelcomed()
        progress.acquireFromTest(Exercise.path.filter { it.stage == 1 })
        model.goHome()
        show()
        shot("teoria_percorso")
        compose.onNodeWithText("Lezione di oggi, 5 minuti").performClick()
        while ((model.screen as LessonScreen).content !is Reading) model.next()
        assertEquals(Topic.HOME, reading.topic)
        // Il suono parte da solo, e scegliendo un esempio si sente quello.
        assertEquals(Clip.QUESTION to reading.page.examples[0].sound, player.played.last())
        compose.onNodeWithText("Torna a casa").performClick()
        assertEquals(Clip.QUESTION to reading.page.examples[1].sound, player.played.last())
        compose.onNodeWithContentDescription("Esci").performClick()
        compose.onNodeWithText("Resta").performClick()
        compose.onNodeWithText("Avanti").performClick()
        compose.onNodeWithText("Il suo nome è tonica").assertExists()
        compose.onNodeWithText("Avanti").performClick()
        compose.onNodeWithText("Agli esercizi").performClick()
        assertEquals(Exercise.RESOLVED, ((model.screen as LessonScreen).content as Examples).exercise)
        shot("teoria_poi_esempi")
    }

    @Test fun `si salta con un tocco`() {
        model.startPractice(Exercise.WIDER, 1)
        show()
        compose.onNodeWithText("Avanti").performClick()
        compose.onNodeWithText("Salta").performClick()
        assertEquals(Exercise.WIDER, ((model.screen as LessonScreen).content as Examples).exercise)
    }

    @Test fun `si rilegge dal percorso`() {
        progress.markWelcomed()
        model.goHome()
        show()
        compose.onNodeWithText("Gli intervalli").performScrollTo().performClick()
        compose.onNodeWithText("Salta").assertDoesNotExist()
        compose.onNodeWithText("Avanti").performClick()
        compose.onNodeWithText("Da 1 a 5: quinta").assertExists()
        compose.onNodeWithContentDescription("Ascolta il grado 3").performClick()
        compose.onNodeWithText("Da 1 a 3: terza").assertExists()
        assertEquals(listOf(60, 64), player.played.last().second.events.map { it.midi })
        compose.onNodeWithText("Avanti").performClick()
        compose.onNodeWithText("Fine").performClick()
        assertTrue(model.screen is HomeScreen)
        // Rileggere non tocca i progressi.
        assertTrue(progress.isEmpty())
    }

    private fun allPages(prefix: String) {
        show()
        for (topic in Topic.entries) {
            model.openTheory(topic)
            for (i in topic.pages.indices) {
                player.playing.value = Playing(Clip.QUESTION, reading.example.sound.events.mapNotNull { it.cue }.lastOrNull())
                shot("${prefix}_${topic.ordinal + 1}_${topic.name}_${i + 1}")
                if (progress.languageChoice == LanguageChoice.ENGLISH) {
                    compose.onAllNodes(SemanticsMatcher("ogni nodo") { true }, useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
                        (node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()).forEach(::assertEnglish)
                    }
                }
                model.turnPage()
            }
            assertTrue(model.screen is HomeScreen)
        }
    }

    @Test fun `tutte le pagine`() = allPages("teoria")

    @Test fun `tutte le pagine in inglese e al buio`() {
        progress.languageChoice = LanguageChoice.ENGLISH
        model.onVisible(true)
        model.setAppearance(Appearance.DARK)
        allPages("teoria_en")
    }

    @Config(qualifiers = "it-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    @Test fun `tutte le pagine su schermo piccolo`() = allPages("teoria_piccolo")
}
