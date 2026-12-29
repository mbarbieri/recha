package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.lesson.AndroidStore
import app.recha.lesson.Curiosity
import app.recha.lesson.Progress
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CuriosityTest {
    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>())) { LocalDate(2027, 1, 4) }
    private val random = Random(2)

    @Test fun `prima quelle sull'esercizio, poi le altre, e nessuna due volte finche non sono finite`() {
        val about = Curiosity.entries.filter { Exercise.TAP in it.exercises }
        val first = List(about.size) { progress.nextCuriosity(Exercise.TAP, setOf(Exercise.LICK), random) }
        assertEquals(about.toSet(), first.toSet())
        assertTrue(Exercise.LICK in progress.nextCuriosity(Exercise.TAP, setOf(Exercise.LICK), random).exercises)
        val rest = List(Curiosity.entries.size - first.size - 1) { progress.nextCuriosity(null, emptySet(), random) }
        assertEquals(Curiosity.entries.size - 1, (first + rest).toSet().size)
        // Lette tutte, si ricomincia.
        assertTrue(progress.nextCuriosity(Exercise.TAP, emptySet(), random) in about)
        assertTrue(progress.nextCuriosity(null, emptySet(), random) in Curiosity.entries)
    }
}
