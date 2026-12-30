package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.exercise.Track
import app.recha.lesson.AndroidStore
import app.recha.lesson.Appearance
import app.recha.lesson.Backup
import app.recha.lesson.Progress
import app.recha.lesson.Summary
import app.recha.lesson.TextStore
import app.recha.lesson.Theme
import app.recha.music.Degree
import app.recha.text.LanguageChoice
import app.recha.text.plusDays
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Come lo spazio del browser. */
private class FakeWebStore : TextStore() {
    val values = mutableMapOf<String, String>()
    override fun keys() = values.keys.toSet()
    override fun read(key: String) = values[key]
    override fun write(key: String, value: String) { values[key] = value }
    override fun remove(key: String) { values -= key }
    override fun phoneLanguages() = listOf("it-IT")
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupTest {
    private val android = AndroidStore(ApplicationProvider.getApplicationContext<Context>())
    private val web = FakeWebStore()
    private var day = LocalDate(2027, 1, 4)
    private val progress = Progress(android) { day }

    /** Usa tutto ciò che salva qualcosa. */
    private fun practise() = with(progress) {
        markWelcomed()
        Exercise.entries.forEach { markIntroduced(it); record(it, true); countLesson(it) }
        markAdded(Exercise.CHORD_NOTE)
        acquireFromTest(Exercise.path)
        pathFinished = true
        repeat(9) { i -> Exercise.entries.forEach { recordSession(it, i % 4 != 0) }; markToday(); weekTheme(); day = day.plusDays(1) }
        repeat(20) { record(Exercise.SAME, true) }
        chooseTheme(Theme.entries.last())
        saveRating()
        countFinished()
        Degree.entries.forEach { recordDegree(it, Degree.FIVE) }
        nextCuriosity(Exercise.SAME, emptySet(), Random(1))
        saveChallenge(4)
        saveResult("lezione", 11)
        saveResult("NUMBER_2", 8)
        skipsTapping = true
        guitar = true
        rhythm = true
        rhythmOffered = true
        loops = true
        innerEar = true
        skipsSinging = true
        leftHanded = true
        lastTrack = Track.RHYTHM
        languageChoice = LanguageChoice.ENGLISH
        statistics = false
        appearance = Appearance.DARK
        startStages()
    }

    private fun Progress.all() = listOf(
        skills(), themes(), weekTheme(), streak(), week(), challengeWeek(), pathFinished, skipsTapping, guitar, rhythm, rhythmOffered, loops, innerEar, skipsSinging, leftHanded, lastTrack, isNew(), summary(), rating(), stats(),
    )

    @Test fun `da Android al web e ritorno non si perde niente`() {
        practise()
        // Se qui manca una chiave, va aggiunta a Backup.
        val text = progress.backup().text
        val exported = text.lines().filter { '=' in it }.map { it.substringBefore('=') }.toSet()
        assertEquals(android.keys() - Progress.DEVICE, exported)

        val other = Progress(web) { day }
        other.restore(Backup.parse(text)!!)
        assertEquals(progress.all(), other.all())
        assertEquals(LanguageChoice.PHONE, other.languageChoice)
        assertEquals(Appearance.PHONE, other.appearance)
        assertEquals(text, other.backup().text)

        val before = progress.all()
        progress.reset()
        progress.markIntroduced(Exercise.LICK)
        progress.restore(Backup.parse(other.backup().text)!!)
        assertEquals(before, progress.all())
        assertEquals(text, progress.backup().text)
        // I valori hanno di nuovo il loro tipo: si può continuare.
        Exercise.entries.forEach { progress.recordSession(it, false) }
        progress.markToday()
    }

    @Test fun `importare sostituisce e azzerare cancella tutto tranne le scelte del dispositivo`() {
        practise()
        assertEquals(9, progress.summary().days)
        progress.restore(Backup.parse("Recha 1\ngiorni=2027-01-01\nincontrato_SAME=true\nfine")!!)
        assertEquals(Summary(1, 0), progress.summary())
        assertEquals(listOf(Exercise.SAME), progress.skills().filter { it.introduced }.map { it.exercise })
        progress.reset()
        assertTrue(progress.isNew())
        assertEquals(Progress.DEVICE, android.keys())
        assertFalse(progress.statistics)
        assertEquals(LanguageChoice.ENGLISH, progress.languageChoice)
        assertEquals(Appearance.DARK, progress.appearance)
    }

    @Test fun `un file sbagliato non si importa`() {
        fun file(line: String) = Backup.parse("Recha 1\n$line\nfine\n")
        listOf("", "ciao", "Recha 1", "Recha 2\nfine", "Recha 1\ngiorni=2027-01-01").forEach { assertNull(it, Backup.parse(it)) }
        listOf(
            "giorni", "giorni=ieri", "giorni=2027-02-30", "gradino_SAME=alto", "gradino_SAME=-1", "intervallo_SAME=9", "ripasso_SAME=domani",
            "storico_SAME=2027-01-01", "tema_del_2027-01-04=NIENTE", "ultimo_percorso=PIANO", "chitarra=forse", "tema_RHYTHM=7/0", "bravura_massima=1001", "curiosita=a=b", "ultime_SAME=012", "grado_ONE=8", "lezioni_fatte=-1", "arrivato_MAIN=99",
        ).forEach { assertNull(it, file(it)) }
        // A capo di Windows, segno iniziale e valori sconosciuti non danno problemi.
        assertNotNull(Backup.parse("\uFEFFRecha 1\r\ngiorni=2027-01-01\r\nfine\r\n"))
        assertEquals("Recha 1\nfine\n", file("lingua=ENGLISH\nnovita=3\ngradino_NUOVO=2")!!.text)
    }
}
