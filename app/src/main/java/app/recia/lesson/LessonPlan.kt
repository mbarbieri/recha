package app.recia.lesson

import app.recia.exercise.Exercise

sealed interface Step {
    val phase: String
}

/** Esempi da ascoltare senza rispondere. */
data object GuidedListening : Step {
    override val phase = "Ascolto guidato"
}

/** Una domanda ancora da generare. [forced] ripropone la risposta di un errore precedente. */
data class Ask(
    override val phase: String,
    val exercise: Exercise,
    val aidVisible: Boolean = false,
    val forced: Any? = null,
) : Step

object LessonPlan {
    const val MIXED = "Domande miste"

    /** Ripasso, ascolto guidato, novità con aiuti, poi domande miste senza aiuti: 12 domande. */
    fun lesson(): List<Step> =
        List(3) { Ask("Ripasso", Exercise.SHAPE) } +
            GuidedListening +
            List(3) { Ask("Novità", Exercise.NUMBER, aidVisible = true) } +
            mixed()

    /** Un solo esercizio, 10 domande. Al primo gradino le prime tre hanno l'aiuto visibile. */
    fun practice(exercise: Exercise, level: Int): List<Step> = List(10) { i ->
        Ask(exercise.levels[level - 1], exercise, aidVisible = level == 1 && i < 3 && exercise != Exercise.REBUILD)
    }

    /** Due domande per esercizio, mai due uguali di seguito. */
    private fun mixed(): List<Step> {
        val round = Exercise.entries.shuffled()
        val second = Exercise.entries.shuffled().let { if (it.first() == round.last()) it.reversed() else it }
        return (round + second).map { Ask(MIXED, it) }
    }

    /**
     * Dopo un errore ripropone una domanda simile più avanti, mai subito.
     * Prende il posto di una domanda senza aiuti, così la lezione non si allunga.
     */
    fun requeue(steps: List<Step>, mistakeAt: Int, exercise: Exercise, answer: Any): List<Step> {
        fun free(i: Int) = (steps[i] as? Ask)?.let { !it.aidVisible && it.forced == null && it.phase != "Ripasso" } == true
        val later = (mistakeAt + 2..steps.lastIndex).filter(::free)
        val slot = later.firstOrNull { (steps[it] as Ask).exercise == exercise } ?: later.firstOrNull() ?: return steps
        return steps.toMutableList().also { it[slot] = (it[slot] as Ask).copy(exercise = exercise, forced = answer) }
    }
}
