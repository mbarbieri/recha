package app.recia.music

import kotlin.random.Random

/**
 * Melodia di [length] note che fa sentire la tonalità e finisce sul gradino [end].
 * Restituisce gradini della scala, da -1 (il 7 sotto casa) a 5.
 */
fun tonalMelody(random: Random, length: Int, end: Int): List<Int> {
    val before = if (end == 0) listOf(1, -1) else listOf(end - 1, end + 1)
    while (true) {
        val steps = OPENINGS.random(random) + List(length - 5) { (-1..5).random(random) } +
            before.filter { it in -1..5 }.random(random) + end
        // Dopo l'inizio si procede per gradi vicini, senza ribattere la stessa nota.
        if (steps.drop(2).zipWithNext().all { (a, b) -> kotlin.math.abs(a - b) in 1..2 }) return steps
    }
}

/** Ogni inizio contiene casa e il 3 o il 5, così la tonalità è chiara da subito. */
private val OPENINGS = listOf(listOf(0, 2, 4), listOf(4, 2, 0), listOf(0, 1, 2), listOf(2, 1, 0), listOf(0, 4, 2))

const val BEATS_PER_BAR = 4

/**
 * Brano per gli esercizi di ritmo: basso e accordi segnano ogni pulsazione, sopra c'è una melodia.
 * Il cue di ogni battito è il suo numero, per far pulsare la luce.
 */
data class Tune(val bpm: Int, val tonic: Int, val chords: List<Int>, val melody: List<List<Int>>) {
    val beat get() = 60.0 / bpm

    fun score(bars: Int): Score {
        val events = mutableListOf<SoundEvent>()
        for (bar in 0 until bars) {
            val root = chords[bar % chords.size]
            val triad = listOf(root, root + 2, root + 4)
            val figure = melody[bar % melody.size]
            for (i in 0 until BEATS_PER_BAR) {
                val index = bar * BEATS_PER_BAR + i
                val time = index * beat
                events += SoundEvent(time, beat * 0.45, tonic, gain = 0f, cue = index)
                if (i % 2 == 0) {
                    val low = tonic + scale(if (i == 0) root else root + 4) - 12
                    events += SoundEvent(time, beat * 0.9, if (low > 60) low - 12 else low, 0.75f)
                } else {
                    triad.forEach { events += SoundEvent(time, beat * 0.5, tonic + scale(it), 0.28f) }
                }
                // Una figura con otto valori suona due note per battito, con quattro una sola.
                val perBeat = figure.size / BEATS_PER_BAR
                for (n in 0 until perBeat) {
                    val step = triad[figure[i * perBeat + n]] + 7
                    val midi = (tonic + scale(step)).let { if (it > 79) it - 12 else it }
                    events += SoundEvent(time + n * beat / perBeat, beat / perBeat, midi, 0.5f)
                }
            }
        }
        return Score(events)
    }

    /** Clic a ogni battito da [from] a [until] escluso, spostati di [offset] battiti. */
    fun clicks(from: Int, until: Int, offset: Double = 0.0) =
        Score((from until until).map { SoundEvent((it + offset) * beat, 0.08, 0, instrument = Instrument.CLICK) })

    companion object {
        private val PROGRESSIONS = listOf(listOf(0, 3, 4, 0), listOf(0, 5, 3, 4), listOf(0, 4, 5, 3), listOf(0, 0, 3, 4))
        private val FIGURES = listOf(
            listOf(0, 1, 2, 1), listOf(2, 1, 0, 1), listOf(0, 0, 1, 2),
            listOf(0, 1, 2, 2, 1, 1, 0, 1), listOf(2, 2, 1, 1, 0, 0, 1, 1),
        )

        fun random(random: Random) = Tune(
            bpm = (80..110).random(random),
            tonic = (55..62).random(random),
            chords = PROGRESSIONS.random(random),
            melody = List(4) { FIGURES.random(random) },
        )
    }
}
