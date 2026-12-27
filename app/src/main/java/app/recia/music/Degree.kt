package app.recia.music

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
        fun at(step: Int) = entries[Math.floorMod(step, 7)]
    }
}

private val MAJOR = listOf(0, 2, 4, 5, 7, 9, 11)

/** Semitoni sopra casa di un gradino della scala maggiore: 0 = casa, -1 = il 7 sotto, 7 = l'ottava. */
fun scale(step: Int) = Math.floorDiv(step, 7) * 12 + MAJOR[Math.floorMod(step, 7)]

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
    fun withArticle(degree: Degree) = article.getValue(degree)

    /** «dall’1», «dal 3» */
    fun from(degree: Degree) = from.getValue(degree)

    /** «all’1», «al 3» */
    fun to(degree: Degree) = to.getValue(degree)

    /** «sull’1», «sul 3» */
    fun on(degree: Degree) = on.getValue(degree)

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
    }
}
