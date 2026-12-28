package app.recha.exercise

import app.recha.music.Cell
import app.recha.music.held
import kotlin.math.abs

/** Oltre questa distanza dal punto giusto, in battiti, un tocco è sbagliato anche se nessun altro ritmo gli somiglia di più. */
private const val TOLERANCE = 0.2

private fun List<Double>.intervals() = zipWithNext { a, b -> b - a }

/** Gli stessi intervalli, allargati o stretti perché durino in tutto [total]: la velocità non conta. */
private fun List<Double>.lasting(total: Double) = sum().let { sum -> map { it * total / sum } }

private fun distance(a: List<Double>, b: List<Double>) = a.zip(b).sumOf { (x, y) -> (x - y) * (x - y) }

/**
 * Vero se i tocchi ripetono [rhythm]. Contano solo le distanze tra un tocco e l'altro.
 * Con semicrome e terzine una tolleranza fissa non basta: larga accetta anche il ritmo sbagliato, stretta rifiuta chi è appena impreciso.
 * Perciò i tocchi devono somigliare a [rhythm] più che a qualsiasi altro dei ritmi in [others] con lo stesso numero di note.
 */
internal fun repeats(taps: List<Long>, rhythm: List<Cell>, others: List<List<Cell>>): Boolean {
    fun List<Cell>.gaps() = held().map { it.at }.intervals()
    val right = rhythm.gaps()
    if (taps.size != right.size + 1 || taps.last() <= taps.first()) return false
    val mine = taps.map(Long::toDouble).intervals().lasting(right.sum())
    if (mine.zip(right).any { (a, b) -> abs(a - b) > TOLERANCE }) return false
    val distance = distance(mine, right)
    return others.map { it.gaps() }.none { other ->
        if (other.size != right.size) return@none false
        val same = other.lasting(right.sum())
        // Una battuta con le stesse proporzioni è lo stesso ritmo, battuto a un'altra velocità.
        distance(same, right) > 1e-6 && distance(mine, same) < distance
    }
}
