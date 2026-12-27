package app.recia.lesson

import android.content.Context
import androidx.core.content.edit
import app.recia.exercise.Exercise
import java.time.LocalDate

enum class LevelChange { UP, DOWN }

/** Gradini raggiunti, giorni di esercizio e ultimi risultati, salvati solo sul telefono. */
class Progress(context: Context, private val today: () -> LocalDate = LocalDate::now) {
    private val store = context.getSharedPreferences("progressi", Context.MODE_PRIVATE)

    fun level(exercise: Exercise) = store.getInt("gradino_${exercise.name}", 1)

    fun setLevel(exercise: Exercise, level: Int) = store.edit {
        putInt("gradino_${exercise.name}", level)
        remove("risposte_${exercise.name}")
    }

    /**
     * Registra una risposta data senza aiuti. Ogni dieci risposte sullo stesso gradino:
     * si sale con almeno 8 giuste, si scende con meno di 6.
     */
    fun record(exercise: Exercise, correct: Boolean): LevelChange? {
        val key = "risposte_${exercise.name}"
        val recent = (store.getString(key, "") + if (correct) "1" else "0").takeLast(WINDOW)
        store.edit { putString(key, recent) }
        if (recent.length < WINDOW) return null
        val right = recent.count { it == '1' }
        val level = level(exercise)
        return when {
            right >= 8 && level < exercise.levels.size -> LevelChange.UP.also { setLevel(exercise, level + 1) }
            right < 6 && level > 1 -> LevelChange.DOWN.also { setLevel(exercise, level - 1) }
            else -> null
        }
    }

    fun markToday() {
        val days = days() + today()
        store.edit { putStringSet("giorni", days.map { it.toString() }.toSet()) }
    }

    /** Giorni consecutivi fino a oggi, o fino a ieri se oggi non ci si è ancora esercitati. */
    fun streak(): Int {
        val days = days()
        val last = if (today() in days) today() else today().minusDays(1)
        return generateSequence(last) { it.minusDays(1) }.takeWhile { it in days }.count()
    }

    private fun days() = store.getStringSet("giorni", emptySet()).orEmpty().map(LocalDate::parse).toSet()

    /** Restituisce il risultato della volta precedente e salva quello nuovo. */
    fun saveResult(mode: String, right: Int): Int? {
        val previous = store.getInt("risultato_$mode", -1).takeIf { it >= 0 }
        store.edit { putInt("risultato_$mode", right) }
        return previous
    }

    private companion object {
        const val WINDOW = 10
    }
}
