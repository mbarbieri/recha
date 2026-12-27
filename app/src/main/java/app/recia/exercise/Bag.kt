package app.recia.exercise

import kotlin.random.Random

/** Sacchetto da cui si estraggono tutte le risposte prima di ricominciare. */
internal class Bag<T>(private val random: Random, val content: () -> List<T>) {
    private val left = ArrayDeque<T>()
    private val history = ArrayDeque<T>()

    fun next(): T {
        if (left.isEmpty()) {
            // Due copie per volta: le ultime risposte restano meno prevedibili.
            do {
                left.clear()
                left.addAll((content() + content()).shuffled(random))
                // Con una scelta sola la ripetizione è inevitabile.
            } while (left.toSet().size > 1 && history.size == 2 && history[0] == history[1] && left.first() == history[0])
        }
        val value = left.removeFirst()
        history.addLast(value)
        if (history.size > 2) history.removeFirst()
        return value
    }
}
