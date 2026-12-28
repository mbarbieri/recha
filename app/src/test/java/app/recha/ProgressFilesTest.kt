package app.recha

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.HomeScreen
import app.recha.lesson.Progress
import app.recha.lesson.Summary
import app.recha.lesson.Tab
import app.recha.lesson.WelcomeScreen
import app.recha.text.Language
import app.recha.text.LanguageChoice
import app.recha.ui.MAX_FILE_BYTES
import app.recha.ui.RechaApp
import app.recha.ui.RechaTheme
import java.io.File
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Esportare, importare e azzerare dalle schermate, con file veri al posto della scelta di sistema. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w390dp-h844dp-420dpi")
class ProgressFilesTest {
    @get:Rule val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var day = LocalDate(2027, 1, 4)
    private val progress = Progress(AndroidStore(context)) { day }
    private val model by lazy { AppViewModel(progress) { FakePlayer() } }
    private val folder = File(context.cacheDir, "file").apply { mkdirs() }

    /** Il file scelto; null se si rinuncia. */
    private var chosen: File? = File(folder, "progressi.txt")
    private var proposedName: Any? = null
    private val registry = object : ActivityResultRegistry(), ActivityResultRegistryOwner {
        override val activityResultRegistry get() = this
        override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
            proposedName = input
            dispatchResult(requestCode, chosen?.let(Uri::fromFile))
        }
    }

    @After fun italian() { Language.current = Language.ITALIAN }

    private fun start() = compose.setContent {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides registry) { RechaTheme { RechaApp(model) } }
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        val view = (compose.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root as ViewRootForTest).view.rootView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(image)) }
        File("build/schermate").apply { mkdirs() }.resolve("file_$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun waitFor(text: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    private fun tap(text: String, scroll: Boolean = false) {
        compose.onNodeWithText(text).apply { if (scroll) performScrollTo() }.performClick()
        compose.waitForIdle()
    }

    private fun practise() {
        progress.markWelcomed()
        progress.acquireFromTest(Exercise.path.filter { it.stage <= 2 })
        progress.markToday()
    }

    @Test fun esportaAzzeraEImporta() {
        practise()
        val before = progress.summary()
        start()
        model.openSettings()
        compose.waitForIdle()
        compose.onNodeWithText("Azzera tutto").performScrollTo()
        shot("impostazioni")

        tap("Esporta", scroll = true)
        waitFor("File esportato.")
        assertTrue((proposedName as String).matches(Regex("recha-progressi-\\d{4}-\\d\\d-\\d\\d\\.txt")))
        assertEquals(progress.backup().text, chosen!!.readText())

        tap("Azzera tutto", scroll = true)
        shot("azzera")
        tap("Annulla")
        assertEquals(before, progress.summary())
        tap("Azzera tutto", scroll = true)
        tap("Azzera")
        assertEquals(WelcomeScreen, model.screen)
        assertTrue(progress.isNew())
        shot("benvenuto")

        // Senza progressi non c'è niente da sostituire: si importa subito.
        tap("Importa i miei progressi")
        compose.waitUntil(5_000) { model.screen is HomeScreen }
        assertEquals(Tab.PROGRESS, (model.screen as HomeScreen).tab)
        assertEquals(before, progress.summary())
    }

    @Test fun importareChiedeConferma() {
        practise()
        chosen!!.writeText("Recha 1\ngiorni=2027-01-01,2027-01-02\nincontrato_SAME=true\nfine\n")
        val before = progress.summary()
        start()
        model.openSettings()
        tap("Importa", scroll = true)
        waitFor("Sostituire i progressi?")
        shot("importa")
        tap("Annulla")
        assertEquals(before, progress.summary())
        tap("Importa", scroll = true)
        waitFor("Sostituire i progressi?")
        tap("Sostituisci")
        assertEquals(Summary(2, 0), progress.summary())
        assertEquals(Tab.PROGRESS, (model.screen as HomeScreen).tab)
    }

    @Test fun unFileSbagliatoNonCambiaNiente() {
        practise()
        start()
        val before = progress.backup().text
        model.openSettings()
        val wrong = listOf<File.() -> Unit>({ writeText("lista della spesa") }, { writeBytes(ByteArray(MAX_FILE_BYTES + 1)) }, { delete() })
        wrong.forEach { prepare ->
            chosen!!.prepare()
            tap("Importa", scroll = true)
            waitFor("Il file non si può importare")
            shot("sbagliato")
            tap("Chiudi")
        }
        // Rinunciare non mostra niente.
        chosen = null
        tap("Importa", scroll = true)
        tap("Esporta", scroll = true)
        compose.onNodeWithText("Il file non si può importare").assertDoesNotExist()
        compose.onNodeWithText("File esportato.").assertDoesNotExist()
        assertEquals(before, progress.backup().text)
    }

    private fun assertEnglishScreen() {
        compose.waitForIdle()
        compose.onAllNodes(SemanticsMatcher("ogni nodo") { true }, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }.filter { it != "Italiano" }.forEach(::assertEnglish)
    }

    @Test
    @Config(qualifiers = "en-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun inIngleseSuSchermoPiccolo() {
        progress.languageChoice = LanguageChoice.ENGLISH
        practise()
        start()
        model.openSettings()
        tap("Reset everything", scroll = true)
        assertEnglishScreen()
        shot("en_azzera")
        tap("Cancel")
        chosen!!.writeText("niente")
        tap("Import", scroll = true)
        waitFor("This file can’t be imported")
        assertEnglishScreen()
        tap("Close")
        chosen!!.writeText("Recha 1\ngiorni=2027-01-01\nfine")
        tap("Import", scroll = true)
        waitFor("Replace your progress?")
        assertEnglishScreen()
        shot("en_importa")
        tap("Cancel")
        tap("Reset everything", scroll = true)
        tap("Reset")
        assertEnglishScreen()
        shot("en_benvenuto")
    }
}
