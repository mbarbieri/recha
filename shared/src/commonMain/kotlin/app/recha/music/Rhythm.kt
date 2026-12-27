package app.recha.music

import kotlin.random.Random

/** Ciò che si sente in un battito. [notes] sono le note che lo dividono in parti uguali. */
enum class Figure(val notes: Int) {
    /** Semiminima: una nota per battito. */
    QUARTER(1),

    /** Due crome: due note per battito. */
    EIGHTHS(2),
}

/** Una battuta di quattro battiti. */
typealias Rhythm = List<Figure>

/** Gli istanti in cui comincia una nota, in battiti dall'inizio della battuta. */
fun Rhythm.onsets(): List<Double> = flatMapIndexed { beat, figure -> List(figure.notes) { beat + it.toDouble() / figure.notes } }

val ALL_RHYTHMS: List<Rhythm> = (0 until 16).map { bits ->
    List(BEATS_PER_BAR) { if (bits shr it and 1 == 1) Figure.EIGHTHS else Figure.QUARTER }
}

/** Ritmi con almeno una semiminima e almeno una coppia di crome. */
val MIXED_RHYTHMS = ALL_RHYTHMS.filter { it.toSet().size == 2 }

/**
 * Come suona un ritmo. [pitches] ha una nota per ogni mezzo battito: ritmi diversi sulla stessa [Bar]
 * hanno le stesse altezze negli stessi istanti, così nel confronto cambia solo il ritmo.
 */
data class Bar(val bpm: Int, val pitches: List<Int>, val clicked: Boolean) {
    val beat get() = 60.0 / bpm

    /** Quattro clic danno il tempo, poi arriva la battuta. */
    fun question(rhythm: Rhythm): Score = score(rhythm, BEATS_PER_BAR, clicked)

    /** Senza attesa e sempre con il clic, per confrontare due ritmi. */
    fun play(rhythm: Rhythm): Score = score(rhythm, 0, true)

    /** Un solo battito, per ascoltare una tessera. */
    fun single(figure: Figure): Score =
        Score(List(figure.notes) { SoundEvent(it * beat / figure.notes, beat / figure.notes * 0.9, pitches.first(), cue = 0) })

    private fun score(rhythm: Rhythm, countIn: Int, clicked: Boolean): Score {
        val clicks = List(countIn + if (clicked) BEATS_PER_BAR else 0) {
            SoundEvent(it * beat, 0.08, 0, CLICK_GAIN, instrument = Instrument.CLICK)
        }
        val notes = rhythm.flatMapIndexed { i, figure ->
            val length = beat / figure.notes
            List(figure.notes) { SoundEvent((countIn + i) * beat + it * length, length * 0.9, pitches[i * 2 + it]) }
        }
        // Il cue è il battito; quello finale dice che la battuta è finita e tocca a chi ascolta.
        val cues = rhythm.indices.map { SoundEvent((countIn + it) * beat, beat, pitches.first(), gain = 0f, cue = it) } +
            SoundEvent((countIn + BEATS_PER_BAR - 0.2) * beat, 0.2 * beat + 0.3, pitches.first(), gain = 0f, cue = OVER)
        return Score(clicks + notes + cues)
    }

    companion object {
        const val OVER = BEATS_PER_BAR
        private const val CLICK_GAIN = 0.6f

        /** Con [melodic] le note camminano sui primi cinque gradi, altrimenti resta sempre la stessa. */
        fun random(random: Random, tonic: Int, clicked: Boolean, melodic: Boolean): Bar {
            val steps = generateSequence(listOf(0, 2, 4).random(random)) { step ->
                listOf(step - 1, step + 1).filter { it in 0..4 }.random(random)
            }
            val pitches = if (melodic) steps.take(BEATS_PER_BAR * 2).map { tonic + scale(it) }.toList() else List(BEATS_PER_BAR * 2) { tonic }
            return Bar((76..96).random(random), pitches, clicked)
        }
    }
}
