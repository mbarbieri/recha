package app.recha.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.SystemClock
import app.recha.music.Instrument
import app.recha.music.Score
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min

class AndroidPlayer(context: Context, private val scope: CoroutineScope) : Player {
    private val app = context.applicationContext
    private val manager = app.getSystemService(AudioManager::class.java)
    private val renderer = scope.async(Dispatchers.IO) { loadSamples(app.assets::open) }
    private val state = MutableStateFlow<Playing?>(null)
    override val playing: StateFlow<Playing?> = state
    private var job: Job? = null

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { if (it < 0) stop() }
        .build()

    override fun isMuted() = manager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0

    override fun play(vararg clips: Pair<Clip, Score>, delayMillis: Long) {
        val previous = job
        job = scope.launch(Dispatchers.Default) {
            previous?.cancelAndJoin()
            delay(delayMillis)
            // Durante una telefonata il sistema nega l'audio: si resta in silenzio.
            if (manager.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return@launch
            try {
                clips.forEachIndexed { i, (clip, score) ->
                    if (i > 0) delay(450)
                    playOne(clip, score)
                }
            } finally {
                state.value = null
                manager.abandonAudioFocusRequest(focus)
            }
        }
    }

    override fun stop() {
        job?.cancel()
    }

    private suspend fun playOne(clip: Clip, score: Score) {
        val audio = renderer.await().render(score)
        val channel = AudioFormat.CHANNEL_OUT_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val bufferBytes = max(AudioTrack.getMinBufferSize(SAMPLE_RATE, channel, encoding), SAMPLE_RATE / 2)
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(SAMPLE_RATE).setChannelMask(channel).setEncoding(encoding).build(),
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(bufferBytes)
            .build()
        try {
            // Il silenzio finale riempie il buffer, così le ultime note escono tutte.
            val pending = ByteBuffer.allocateDirect((audio.size + bufferBytes) * 2).order(ByteOrder.nativeOrder())
            pending.asShortBuffer().put(audio)
            var lastHead = 0
            var lastMoved = SystemClock.elapsedRealtime()
            state.value = Playing(clip, null)
            track.play()
            while (true) {
                while (pending.hasRemaining()) {
                    val count = track.write(pending, min(8192, pending.remaining()), AudioTrack.WRITE_NON_BLOCKING)
                    if (count < 0) return
                    if (count == 0) break
                }
                val head = track.playbackHeadPosition
                if (head >= audio.size) return
                // Se l'uscita audio si blocca non si resta in attesa per sempre.
                val now = SystemClock.elapsedRealtime()
                if (head != lastHead) {
                    lastHead = head
                    lastMoved = now
                } else if (now - lastMoved > 3000) {
                    return
                }
                val seconds = head.toDouble() / SAMPLE_RATE
                val cue = score.events.lastOrNull { it.cue != null && seconds >= it.start && seconds < it.end }?.cue
                state.value = Playing(clip, cue)
                delay(10)
            }
        } finally {
            track.setVolume(0f)
            track.pause()
            track.flush()
            track.release()
        }
    }
}

fun loadSamples(open: (String) -> InputStream) = SampleRenderer(
    Instrument.PITCHED.associateWith { instrument ->
        SampleRenderer.notes(instrument).associateWith { midi ->
            val bytes = open("${instrument.folder}/$midi.pcm").use { it.readBytes() }
            ShortArray(bytes.size / 2).also {
                ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(it)
            }
        }
    },
)
