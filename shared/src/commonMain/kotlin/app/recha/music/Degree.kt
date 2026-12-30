package app.recha.music

import app.recha.text.tr

/** I gradi della scala maggiore. [step] conta i passi sopra casa. */
enum class Degree(val semitones: Int, val step: Int) {
    ONE(0, 0), TWO(2, 1), THREE(4, 2), FOUR(5, 3), FIVE(7, 4), SIX(9, 5), SEVEN(11, 6);

    /** Il gradino della casa più vicina seguendo la scala: dal 6 e dal 7 si sale. */
    val homeStep get() = if (step > 4) 7 else 0

    companion object {
        /** I gradi stabili, gli unici usati nel livello 2. */
        val TRIAD = listOf(ONE, THREE, FIVE)

        /** I gradi del livello 3. */
        val FIRST_FIVE = listOf(ONE, TWO, THREE, FOUR, FIVE)

        /** Il grado di un gradino della scala, in qualsiasi ottava. */
        fun at(step: Int) = entries[step.mod(7)]
    }
}

/** Il modo di una tonalità, con i semitoni dei gradini sopra casa. In minore il 3, il 6 e il 7 sono mezzo tono più bassi. */
enum class Mode(val semitones: List<Int>) {
    MAJOR(listOf(0, 2, 4, 5, 7, 9, 11)),
    MINOR(listOf(0, 2, 3, 5, 7, 8, 10));

    /** Come si chiamano i gradi: in minore «♭3», «♭6» e «♭7», perché l'intervallo dall'1 non è quello della scala maggiore. */
    val names get() = if (this == MAJOR) DegreeNames.current else DegreeNames.minor
}

/** Semitoni sopra casa di un gradino della scala: 0 = casa, -1 = il 7 sotto, 7 = l'ottava. */
fun scale(step: Int, mode: Mode = Mode.MAJOR) = step.floorDiv(7) * 12 + mode.semitones[step.mod(7)]

/** Come [scale], ma il 7 appena sotto casa è sempre a mezzo tono: così anche una melodia in minore torna a casa con decisione. */
fun melodicScale(step: Int, mode: Mode) = if (step == -1) -1 else scale(step, mode)

/** Le note fuori dalla scala maggiore, con i due gradi tra cui stanno. */
enum class Chromatic(val semitones: Int, val label: String, val lower: Degree, val upper: Degree) {
    FLAT_TWO(1, "♭2", Degree.ONE, Degree.TWO),
    FLAT_THREE(3, "♭3", Degree.TWO, Degree.THREE),
    SHARP_FOUR(6, "♯4", Degree.FOUR, Degree.FIVE),
    FLAT_SIX(8, "♭6", Degree.FIVE, Degree.SIX),
    FLAT_SEVEN(10, "♭7", Degree.SIX, Degree.SEVEN);

    val withArticle get() = tr("il $label", "the $label")

    companion object {
        /** La nota fuori scala a questi semitoni da casa, in qualsiasi ottava; null se è della scala. */
        fun of(semitones: Int) = entries.firstOrNull { it.semitones == semitones.mod(12) }
    }
}

/**
 * Come si chiamano i gradi nell'app. Per passare a do, mi, sol basta cambiare [DegreeNames.current].
 */
class DegreeNames(
    private val short: Map<Degree, String>,
    private val article: Map<Degree, String>,
    private val from: Map<Degree, String>,
    private val to: Map<Degree, String>,
    private val on: Map<Degree, String>,
) {
    fun short(degree: Degree) = short.getValue(degree)

    /** «l’1», «il 3» */
    fun withArticle(degree: Degree) = tr(article.getValue(degree), "the ${short(degree)}")

    /** «dall’1», «dal 3» */
    fun from(degree: Degree) = tr(from.getValue(degree), "from ${short(degree)}")

    /** «all’1», «al 3» */
    fun to(degree: Degree) = tr(to.getValue(degree), "to ${short(degree)}")

    /** «sull’1», «sul 3» */
    fun on(degree: Degree) = tr(on.getValue(degree), "on ${short(degree)}")

    companion object {
        val numbers = DegreeNames(
            short = Degree.entries.associateWith { "${it.step + 1}" },
            article = Degree.entries.associateWith { if (it == Degree.ONE) "l’1" else "il ${it.step + 1}" },
            from = Degree.entries.associateWith { if (it == Degree.ONE) "dall’1" else "dal ${it.step + 1}" },
            to = Degree.entries.associateWith { if (it == Degree.ONE) "all’1" else "al ${it.step + 1}" },
            on = Degree.entries.associateWith { if (it == Degree.ONE) "sull’1" else "sul ${it.step + 1}" },
        )
        private val solfege = Degree.entries.zip(listOf("do", "re", "mi", "fa", "sol", "la", "si")).toMap()
        val syllables = DegreeNames(
            short = solfege,
            article = solfege.mapValues { "il ${it.value}" },
            from = solfege.mapValues { "dal ${it.value}" },
            to = solfege.mapValues { "al ${it.value}" },
            on = solfege.mapValues { "sul ${it.value}" },
        )

        val current = numbers

        private val LOWERED = Degree.entries.filter { Mode.MINOR.semitones[it.step] < it.semitones }
        private fun DegreeNames.lowered() = LOWERED.associateWith { "♭" + short(it) }.let { flats ->
            DegreeNames(
                short + flats, article + flats.mapValues { "il ${it.value}" }, from + flats.mapValues { "dal ${it.value}" },
                to + flats.mapValues { "al ${it.value}" }, on + flats.mapValues { "sul ${it.value}" },
            )
        }

        /** I gradi della scala minore. */
        val minor = current.lowered()
    }
}
