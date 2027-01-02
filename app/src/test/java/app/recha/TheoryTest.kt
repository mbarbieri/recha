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
import app.recha.exercise.IsolatedIntervalQuestion
import app.recha.exercise.NumberQuestion
import app.recha.exercise.QuestionFactory
import app.recha.exercise.SusChords
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.Appearance
import app.recha.lesson.Ask
import app.recha.lesson.Asking
import app.recha.lesson.Examples
import app.recha.lesson.GuidedListening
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
        val theory = Topic.entries.filter { it.explains.isEmpty() }
        assertEquals(theory.size, theory.map { it.before }.toSet().size)
        // L'ordine è quello del percorso.
        assertEquals(Topic.entries.map { it.before }, Topic.entries.map { it.before }.sorted())
        for (topic in Topic.entries) {
            assertTrue(topic.name, topic.pages.size in if (topic.explains.isEmpty()) 2..3 else 1..2)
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
                    Picture.THREE_KEYS -> assertEquals(name, (0..2).flatMap { key -> example.steps.map { it + 8 * key } }.toSet(), cues)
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
        for (topic in Topic.entries) for (words in listOf(topic.title) + topic.pages.flatMap { page -> listOf(page.title, page.text) + page.examples.flatMap { e -> listOfNotNull(e.label, e.note, e.answer) + e.keys.map { it.label } } }) {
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
            assertEquals(listOfNotNull(Topic.introducing(exercise), Topic.explaining(exercise)), LessonPlan.practice(exercise, 1, introduced = false).filterIsInstance<Study>().map { it.topic })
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

    @Test fun `prima delle domande si dice una volta sola che cosa fare`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage == 1 })
        for (exercise in listOf(Exercise.RESOLVED, Exercise.FIND_HOME, Exercise.HOME_OR_NOT)) progress.acquireFromTest(listOf(exercise))
        fun lesson() = LessonPlan(progress.skills(), today).lesson()
        val steps = lesson().dropWhile { it !is Study }.take(4)
        assertEquals(listOf(Study(Topic.DEGREES), GuidedListening(Exercise.NUMBER), Study(Topic.THIRD_AND_FIFTH)), steps.take(3))
        assertEquals(Exercise.NUMBER, (steps[3] as Ask).exercise)
        // Nel test del livello 2 dopo l'ascolto, in quello del livello 5 per prima cosa.
        assertEquals(listOf(GuidedListening(Exercise.NUMBER), Study(Topic.THIRD_AND_FIFTH)), LessonPlan(progress.skills(), today).test(2).take(2))
        assertEquals(listOf(Topic.INTERVAL_TASK), LessonPlan(progress.skills(), today).test(5).mapNotNull { (it as? Study)?.topic })
        assertEquals(listOf(Topic.FOURTH_TO_SIXTH), LessonPlan(progress.skills(), today).test(4).mapNotNull { (it as? Study)?.topic })
        for (stage in listOf(1, 3, 6, 7, 8)) assertTrue(LessonPlan(progress.skills(), today).test(stage).none { it is Study })
        // Leggere la teoria non basta; le pagine dell'esercizio sì, e passano sull'altro dispositivo.
        progress.markExplained(Topic.DEGREES)
        assertTrue(Study(Topic.THIRD_AND_FIFTH) in lesson())
        progress.markExplained(Topic.THIRD_AND_FIFTH)
        assertEquals(listOf(Topic.DEGREES), lesson().filterIsInstance<Study>().map { it.topic })
        assertTrue("spiegato_THIRD_AND_FIFTH=true" in progress.backup().text)
        // Chi ha già risposto a un intervallo sa che cosa fare anche negli altri.
        progress.markIntroduced(Exercise.INTERVALS_IN_KEY)
        assertTrue(progress.skill(Exercise.INTERVALS_UP).explained)
    }

    @Test fun `chi ha gia cominciato Da 1 a 7 legge una volta la pagina sui suoni`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 4 })
        progress.setLevel(Exercise.SCALE_DEGREES, 2)
        fun skill() = progress.skill(Exercise.SCALE_DEGREES)
        assertTrue(skill().introduced && !skill().explained)
        for (level in 1..3) assertEquals(Study(Topic.FOURTH_TO_SIXTH), LessonPlan.practice(Exercise.SCALE_DEGREES, level, introduced = true, explained = false).first())
        model.startPractice(Exercise.SCALE_DEGREES, 2)
        show()
        while ((model.screen as LessonScreen).content !is Reading) model.next()
        compose.onNodeWithText("In fa").assertExists()
        compose.onNodeWithText("Sesta").performClick()
        compose.onNodeWithText("Dall’1 al 6: ampia e calda.").assertExists()
        shot("suono_degli_intervalli")
        compose.onNodeWithText("Alle domande").performClick()
        assertTrue(skill().explained)
        // Si risponde toccando la scala: solo i gradi colorati sono risposte.
        compose.onNodeWithText("Se l’1 è la nota di casa, che numero è l’ultima?").assertExists()
        compose.onNodeWithContentDescription("il 2").performClick()
        assertEquals(null, ((model.screen as LessonScreen).content as Asking).feedback)
        val question = ((model.screen as LessonScreen).content as Asking).question as NumberQuestion
        val wrong = question.choices.first { it != question.answer }
        shot("scala_da_toccare")
        compose.onNodeWithContentDescription("il ${wrong.step + 1}").performClick()
        assertEquals(wrong, ((model.screen as LessonScreen).content as Asking).selection)
        shot("scala_corretta")
        // Dopo la risposta ogni grado si ascolta, anche quelli grigi.
        compose.onNodeWithContentDescription("il 2").performClick()
        assertEquals(listOf(question.home + 2), player.played.last().second.events.map { it.midi })
        progress.acquireFromTest(listOf(Exercise.NUMBER))
        assertTrue(progress.skill(Exercise.NUMBER).explained)
    }

    @Test fun `nel test del livello 5 le pagine vengono prima delle domande`() {
        progress.acquireFromTest(Exercise.path.filter { it.stage < 5 })
        progress.markWelcomed()
        show()
        model.startTest()
        assertEquals(Topic.INTERVAL_TASK, reading.topic)
        compose.onNodeWithText("Prima delle domande").assertExists()
        compose.onNodeWithText("La risposta è").assertExists()
        compose.onNodeWithText("Avanti").performClick()
        compose.onNodeWithText("Ricorda una canzone").performClick()
        compose.onNodeWithText("Alle domande").performClick()
        assertTrue((model.screen as LessonScreen).content is Asking)
        while (((model.screen as LessonScreen).content as Asking).question !is IsolatedIntervalQuestion) model.next()
        compose.onNodeWithText("Quanto sono lontane le due note? Tocca il nome della distanza.").assertExists()
        shot("spiegazione_poi_domanda")
        model.goHome()
        model.startTest()
        assertTrue((model.screen as LessonScreen).content is Asking)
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
