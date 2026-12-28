package app.recha.audio

import app.recha.music.Score
import kotlinx.coroutines.flow.StateFlow

/** Che cosa sta suonando, per accendere il pulsante o il gradino giusto. */
enum class Clip { QUESTION, MINE, RIGHT, SINGLE }

data class Playing(val clip: Clip, val cue: Int?)

interface Player {
    val playing: StateFlow<Playing?>

    /** Interrompe ciò che suona e fa sentire i brani uno dopo l'altro. */
    fun play(vararg clips: Pair<Clip, Score>, delayMillis: Long = 0)
    fun stop()
    fun isMuted(): Boolean
}
