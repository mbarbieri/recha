package app.recha.audio

import app.recha.Bridge
import app.recha.music.Instrument
import app.recha.music.Score
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.khronos.webgl.Float32Array
import org.khronos.webgl.get
import org.khronos.webgl.set

class WebPlayer(private val scope: CoroutineScope) : Player {
    private val samples = mutableMapOf<Instrument, Deferred<Map<Int, ShortArray>?>>()
    private val state = MutableStateFlow<Playing?>(null)
    override val playing: StateFlow<Playing?> = state
    private var job: Job? = null

    init {
        // Il pianoforte serve subito; gli altri strumenti si caricano dopo, uno alla volta.
        scope.launch { Instrument.PITCHED.sortedBy { it != Instrument.PIANO }.forEach { load(it) } }
    }

    /** Il browser non dice a che volume è il dispositivo. */
    override fun isMuted() = false

    override fun play(vararg clips: Pair<Clip, Score>, delayMillis: Long) {
        val previous = job
        job = scope.launch {
            previous?.cancelAndJoin()
            delay(delayMillis)
            try {
                clips.forEachIndexed { i, (clip, score) ->
                    if (i > 0) delay(450)
                    playOne(clip, score)
                }
            } finally {
                Bridge.stop()
                state.value = null
            }
        }
    }

    override fun stop() {
        job?.cancel()
    }

    private suspend fun playOne(clip: Clip, score: Score) {
        val needed = score.events.map { it.instrument }.filter { it != Instrument.CLICK }.distinct()
        // Senza rete e senza i suoni già salvati si resta in silenzio, come con l'audio occupato.
        val audio = SampleRenderer(needed.associateWith { load(it) ?: return }).render(score)
        val output = Float32Array(audio.size)
        for (i in audio.indices) output[i] = audio[i] / 32768f
        Bridge.play(output)
        while (true) {
            val seconds = Bridge.position()
            if (seconds < 0) return
            val cue = score.events.lastOrNull { it.cue != null && seconds >= it.start && seconds < it.end }?.cue
            state.value = Playing(clip, cue)
            delay(10)
        }
    }

    private suspend fun load(instrument: Instrument): Map<Int, ShortArray>? {
        val loading = samples.getOrPut(instrument) {
            scope.async {
                val notes = SampleRenderer.notes(instrument).toList()
                val loaded = notes.map { midi -> async { loadSample("suoni/${instrument.folder}/$midi.flac") } }.awaitAll()
                if (null in loaded) null else notes.zip(loaded.filterNotNull()).toMap()
            }
        }
        // Dopo un errore di rete si riprova alla richiesta successiva.
        return loading.await().also { if (it == null && samples[instrument] === loading) samples -= instrument }
    }

    private suspend fun loadSample(path: String): ShortArray? = suspendCancellableCoroutine { waiting ->
        Bridge.loadSample(path) { data ->
            waiting.resume(data?.let { ShortArray(it.length) { i -> (it[i] * 32768f).toInt().coerceIn(-32768, 32767).toShort() } })
        }
    }
}
