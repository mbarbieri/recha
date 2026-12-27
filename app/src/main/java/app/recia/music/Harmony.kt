package app.recia.music

/**
 * Gli accordi principali di una tonalità maggiore, tutti e tre maggiori. [root] è il grado al basso,
 * [tops] i gradini che la nota più alta può avere e [closeTop] quello con cui le voci si muovono meno, come nella cadenza.
 */
enum class Harmony(val label: String, val root: Degree, val tops: List<Int>, val closeTop: Int) {
    TONIC("I", Degree.ONE, listOf(2, 4, 7), 4),
    SUBDOMINANT("IV", Degree.FOUR, listOf(3, 5, 7), 5),
    DOMINANT("V", Degree.FIVE, listOf(4, 6, 8), 4);

    /** «l’accordo IV» */
    val withArticle get() = "l’accordo $label"

    companion object {
        fun on(root: Degree) = entries.first { it.root == root }
    }
}

/** Le due voci esterne di un accordo, quelle che si seguono a orecchio. */
enum class Voice { TOP, BASS }

/**
 * Un accordo di pianoforte: il basso e tre voci vicine. [top] è il gradino della nota più alta e
 * [lowBass] porta il basso un'ottava sotto.
 */
data class Voicing(val harmony: Harmony, val top: Int, val lowBass: Boolean = false) {
    /** Il basso parte dalla casa un'ottava sotto [tonic]. */
    fun bass(tonic: Int) = tonic - 12 + harmony.root.semitones - if (lowBass) 12 else 0

    /** Le tre voci sopra il basso, dalla più bassa. */
    fun upper(tonic: Int): List<Int> {
        val steps = (top downTo top - 6).filter { Math.floorMod(it - harmony.root.step, 7) in listOf(0, 2, 4) }
        return steps.take(3).reversed().map { tonic + scale(it) }
    }

    fun voice(voice: Voice, tonic: Int) = if (voice == Voice.TOP) tonic + scale(top) else bass(tonic)

    /** [strongBass] mette il basso in primo piano. Il [cue] è lo stesso per tutto l'accordo. */
    fun score(tonic: Int, seconds: Double, cue: Int?, strongBass: Boolean = false) = Score(
        upper(tonic).map { SoundEvent(0.0, seconds, it, if (strongBass) 0.22f else 0.35f, cue) } +
            SoundEvent(0.0, seconds, bass(tonic), if (strongBass) 0.7f else 0.46f, cue),
    )

    companion object {
        fun close(harmony: Harmony) = Voicing(harmony, harmony.closeTop)

        /** Tutte le posizioni. Solo il V ha anche il basso sotto casa: il IV sarebbe troppo grave per un telefono. */
        val ALL = Harmony.entries.flatMap { harmony -> harmony.tops.map { Voicing(harmony, it) } } +
            Harmony.DOMINANT.tops.map { Voicing(Harmony.DOMINANT, it, lowBass = true) }
    }
}
