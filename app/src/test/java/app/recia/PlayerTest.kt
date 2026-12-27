package app.recia

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recia.audio.AndroidPlayer
import app.recia.audio.Clip
import app.recia.audio.PianoRenderer
import app.recia.music.melody
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioTrack
import java.io.ByteArrayOutputStream
import java.util.Collections

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlayerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = CoroutineScope(Dispatchers.Default)
    private val player = AndroidPlayer(context, scope)
    private val written = Collections.synchronizedList(mutableListOf<Int>())

    private fun waitFor(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            assertTrue("attesa scaduta: $what", System.currentTimeMillis() < end)
            Thread.sleep(2)
        }
    }

    @Test fun `scrive tutto l'audio, un brano dopo l'altro, poi torna in silenzio`() {
        ShadowAudioTrack.addAudioDataListener { _, _, format -> written += format.sampleRate }
        val bytes = ByteArrayOutputStream()
        ShadowAudioTrack.addAudioDataListener { _, data, _ -> synchronized(bytes) { bytes.write(data) } }
        player.play(Clip.MINE to melody(listOf(60)), Clip.RIGHT to melody(listOf(64)))
        // Qui l'audio simulato è istantaneo, quindi si contano i campioni e non gli stati intermedi.
        val piano = PianoRenderer.load(context.assets::open)
        val scores = listOf(60, 64).map { piano.render(melody(listOf(it))) }
        val total = scores.sumOf { it.size + 22_050 } * 2
        waitFor("entrambi i brani") { synchronized(bytes) { bytes.size() } >= total }
        waitFor("fine") { player.playing.value == null }
        assertEquals(total, bytes.size())
        assertTrue(written.all { it == 44_100 })
        val expected = scores[0]
        val audio = synchronized(bytes) { bytes.toByteArray() }
        val first = ShortArray(expected.size) { i -> ((audio[2 * i + 1].toInt() shl 8) or (audio[2 * i].toInt() and 0xff)).toShort() }
        assertTrue(expected.contentEquals(first))
        scope.cancel()
    }

    @Test fun `un nuovo suono interrompe il precedente e stop ferma tutto`() {
        repeat(5) { player.play(Clip.QUESTION to melody(List(8) { 60 })) }
        waitFor("domanda") { player.playing.value?.clip == Clip.QUESTION }
        player.play(Clip.SINGLE to melody(List(8) { 67 }))
        waitFor("nota singola") { player.playing.value?.clip == Clip.SINGLE }
        player.stop()
        waitFor("silenzio") { player.playing.value == null }
        Thread.sleep(100)
        assertNull(player.playing.value)
        scope.cancel()
    }
}
