package app.recia.music

/** Gradi della scala maggiore usati nei primi livelli. [step] conta i passi sopra casa. */
enum class Degree(val semitones: Int, val step: Int) {
    ONE(0, 0), THREE(4, 2), FIVE(7, 4)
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
) {
    fun short(degree: Degree) = short.getValue(degree)

    /** «l’1», «il 3» */
    fun withArticle(degree: Degree) = article.getValue(degree)

    /** «dall’1», «dal 3» */
    fun from(degree: Degree) = from.getValue(degree)

    companion object {
        val numbers = DegreeNames(
            short = mapOf(Degree.ONE to "1", Degree.THREE to "3", Degree.FIVE to "5"),
            article = mapOf(Degree.ONE to "l’1", Degree.THREE to "il 3", Degree.FIVE to "il 5"),
            from = mapOf(Degree.ONE to "dall’1", Degree.THREE to "dal 3", Degree.FIVE to "dal 5"),
        )
        val syllables = DegreeNames(
            short = mapOf(Degree.ONE to "do", Degree.THREE to "mi", Degree.FIVE to "sol"),
            article = mapOf(Degree.ONE to "il do", Degree.THREE to "il mi", Degree.FIVE to "il sol"),
            from = mapOf(Degree.ONE to "dal do", Degree.THREE to "dal mi", Degree.FIVE to "dal sol"),
        )

        val current = numbers
    }
}
