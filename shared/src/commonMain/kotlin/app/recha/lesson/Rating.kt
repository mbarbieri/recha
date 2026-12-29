package app.recha.lesson

import app.recha.exercise.Exercise
import app.recha.exercise.Track
import app.recha.text.Words
import app.recha.text.en
import kotlinx.datetime.LocalDate

/** Un traguardo del punteggio di bravura. Una volta raggiunto resta, anche se il punteggio scende. */
enum class Milestone(val points: Int, private val words: Words) {
    CURIOUS(100, "Orecchio curioso" en "Curious ear"),
    AWAKE(200, "Orecchio sveglio" en "Wide-awake ear"),
    ATTENTIVE(400, "Orecchio attento" en "Attentive ear"),
    GOOD(600, "Buon orecchio" en "Good ear"),
    FINE(800, "Orecchio fine" en "Sharp ear"),
    GOLDEN(1000, "Orecchio d’oro" en "Golden ear");

    val title get() = words.text

    companion object {
        fun of(points: Int) = entries.lastOrNull { it.points <= points }
    }
}

/** I punti di un livello e quanti se ne possono avere. */
data class StageRating(val stage: Int, val points: Int, val max: Int)

/** Il punteggio di un giorno passato. */
data class PastRating(val day: LocalDate, val points: Int)

/** I punti extra di un percorso facoltativo alla fine di una lezione, e quanti se ne avevano prima di cominciarla. */
data class TrackRating(val track: Track, val points: Int, val before: Int)

/**
 * Quanto si è bravi oggi, da 0 a 1000. Non misura quanto si gioca: ripetere ciò che si sa non dà punti.
 * [extras] sono i punti dei percorsi facoltativi, che si aggiungono di fianco: traguardi e confronti riguardano solo gli 8 livelli.
 */
data class Rating(
    val today: LocalDate,
    val stages: List<StageRating>,
    /** Il traguardo più alto mai raggiunto. */
    val milestone: Milestone?,
    /** L'ultimo giorno di esercizio prima di oggi. */
    val previous: PastRating?,
    val monthAgo: PastRating?,
    val extras: Map<Track, Int>,
) {
    val points = stages.sumOf { it.points }
    val extra = extras.values.sum()

    companion object {
        const val MAX = 1000

        /** I punti extra che può dare ogni percorso facoltativo. */
        const val EXTRA_MAX = 100

        /** Le ultime risposte che contano, per ogni esercizio. */
        const val ANSWERS = 20

        /** I punti di ogni livello: quelli più avanti valgono di più. Si dividono in parti uguali tra i suoi esercizi. */
        val STAGE_POINTS = listOf(90, 100, 115, 125, 130, 140, 145, 155)

        /** Come se si fosse superato un esercizio con il minimo richiesto, 17 risposte giuste su 20: vale per chi l'ha saltato con il test. */
        val PASSED = (0 until ANSWERS).joinToString("") { if (it % 7 == 3) "0" else "1" }

        /** Da 0 a 1: la difficoltà raggiunta per le risposte giuste tra le ultime 20. Quelle che mancano contano come sbagliate. */
        fun share(exercise: Exercise, level: Int, answers: String) =
            minOf(level, exercise.required) * answers.count { it == '1' }.toDouble() / (exercise.required * ANSWERS)

        /** I punti su [max] di un gruppo di esercizi, di cui bastano [needed]. Per difetto: il massimo arriva solo senza nemmeno un errore. */
        fun points(max: Int, shares: List<Double>, needed: Int = shares.size) =
            if (needed == 0) 0 else (max * shares.sum() / needed + 1e-9).toInt().coerceAtMost(max)
    }
}
