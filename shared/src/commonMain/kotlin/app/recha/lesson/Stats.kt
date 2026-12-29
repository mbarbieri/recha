package app.recha.lesson

import app.recha.exercise.Exercise
import app.recha.music.Degree
import app.recha.text.minusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Come si riconosce un grado: per ognuna delle ultime 20 risposte, dalla più vecchia, il grado che si è toccato. */
data class DegreeStats(val degree: Degree, val given: List<Degree>) {
    val right get() = given.count { it == degree }

    companion object {
        const val ANSWERS = 20
    }
}

/** Due gradi scambiati, in un verso o nell'altro. */
data class MixUp(val low: Degree, val high: Degree, val times: Int)

/** I numeri della pagina Progressi. */
data class Stats(
    /** Il punteggio di ogni giorno di esercizio, dal più vecchio. */
    val ratings: List<PastRating>,
    val lessons: Int,
    val days: Int,
    val longestStreak: Int,
    /** Solo i gradi già capitati. */
    val degrees: List<DegreeStats>,
    /** I gradi che le lezioni non hanno ancora presentato, con il livello in cui arrivano. */
    val later: Map<Int, List<Degree>>,
) {
    /** Le due coppie scambiate più spesso. Uno scambio solo può essere una distrazione. */
    val mixUps get() = degrees.flatMap { stats -> stats.given.filter { it != stats.degree }.map { listOf(stats.degree, it).sorted() } }
        .groupingBy { it }.eachCount().filter { it.value > 1 }
        .map { (pair, times) -> MixUp(pair[0], pair[1], times) }
        .sortedByDescending { it.times }.take(2)

    companion object {
        /** L'esercizio del percorso in cui un grado compare per la prima volta. */
        fun first(degree: Degree) = when (degree) {
            in Degree.TRIAD -> Exercise.NUMBER
            in Degree.FIRST_FIVE -> Exercise.DEGREES
            else -> Exercise.SCALE_DEGREES
        }

        /**
         * La serie più lunga, con la stessa regola di quella in corso: un giorno saltato non la interrompe
         * se non ce n'è un altro negli stessi sette giorni.
         */
        fun longestStreak(days: Set<LocalDate>): Int {
            var best = 0
            var run = 0
            var sinceRest = 0
            var rest: LocalDate? = null
            var previous: LocalDate? = null
            for (day in days.sorted()) {
                val gap = previous?.daysUntil(day)
                if (gap == 2) {
                    val skipped = day.minusDays(1)
                    if (rest != null && rest.daysUntil(skipped) < 7) run = sinceRest
                    rest = skipped
                    sinceRest = 0
                } else if (gap != 1) {
                    run = 0
                    sinceRest = 0
                    rest = null
                }
                run++
                sinceRest++
                best = maxOf(best, run)
                previous = day
            }
            return best
        }
    }
}
