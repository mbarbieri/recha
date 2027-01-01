package app.recha.lesson

import app.recha.exercise.Exercise
import app.recha.exercise.Track
import app.recha.music.Degree
import kotlinx.datetime.LocalDate

/** Quanto c'è in un insieme di progressi, per riconoscerlo prima di sostituirlo o cancellarlo. */
data class Summary(val days: Int, val acquired: Int)

/**
 * I progressi da portare su un altro dispositivo: un file di testo con un valore per riga, uguale su Android e sul web.
 * Le scelte del dispositivo, come la lingua, non ci sono.
 */
class Backup private constructor(private val values: Map<String, String>) {
    val text get() = (listOf(FIRST) + values.map { (key, value) -> "$key=$value" } + LAST).joinToString("\n", postfix = "\n")

    val summary: Summary get() = Progress(MapStore(values)).summary()

    /** Sostituisce tutti i progressi, in una volta sola. */
    fun restore(store: Store) = store.edit {
        (store.keys() - Progress.DEVICE).forEach(::remove)
        values.forEach { (key, value) -> kind(key)!!.put(this, key, value) }
    }

    private class MapStore(private val values: Map<String, String>) : TextStore() {
        override fun keys() = values.keys
        override fun read(key: String) = values[key]
        override fun write(key: String, value: String) = error("Sola lettura")
        override fun remove(key: String) = error("Sola lettura")
        override fun phoneLanguages() = emptyList<String>()
    }

    /** Come un valore si legge e si scrive: Android conserva anche il tipo. */
    private enum class Type(val get: Store.(String) -> String, val put: Store.Editor.(String, String) -> Unit) {
        INT({ getInt(it, 0).toString() }, { key, value -> putInt(key, value.toInt()) }),
        BOOLEAN({ getBoolean(it, false).toString() }, { key, value -> putBoolean(key, value.toBooleanStrict()) }),
        TEXT({ getString(it, "")!! }, { key, value -> putString(key, value) }),
        SET({ getStringSet(it, emptySet()).sorted().joinToString(",") }, { key, value -> putStringSet(key, value.split(",").filter(String::isNotEmpty).toSet()) }),
    }

    /** Le chiavi di un certo genere e i valori che possono avere: uno sbagliato non deve entrare, perché bloccherebbe l'app. */
    private class Kind(val type: Type, val key: Regex, val valid: (String) -> Boolean) {
        val put get() = type.put
    }

    companion object {
        private const val FIRST = "Recha 1"

        /** Senza questa riga il file è incompleto. */
        private const val LAST = "fine"

        private const val DAY = "\\d{4}-\\d\\d-\\d\\d"
        private val EXERCISE = Exercise.entries.joinToString("|", "(", ")") { it.name }
        private val TASK = Topic.entries.filter { it.explains.isNotEmpty() }.joinToString("|", "(", ")") { it.name }
        private val TRACK = Track.entries.joinToString("|", "(", ")") { it.name }
        private val DEGREE = Degree.entries.joinToString("|", "(", ")") { it.name }
        private val THEME = Theme.entries.joinToString("|", "(", ")") { it.name }

        private fun isDay(value: String) = Regex(DAY).matches(value) && runCatching { LocalDate.parse(value) }.isSuccess
        private fun isCount(value: String) = value.toIntOrNull().let { it != null && it >= 0 }
        private fun isBoolean(value: String) = value.toBooleanStrictOrNull() != null
        private fun all(value: String, valid: (String) -> Boolean) = value.isEmpty() || value.split(",").all(valid)

        /** Ogni valore che [Progress] salva, tranne [Progress.DEVICE], deve stare qui, altrimenti non passa sull'altro dispositivo. */
        private val KINDS = listOf(
            Kind(Type.INT, Regex("(gradino|lezioni)_$EXERCISE"), ::isCount),
            Kind(Type.INT, Regex("arrivato_$TRACK")) { it.toIntOrNull() in 0..Exercise.entries.maxOf(Exercise::stage) },
            Kind(Type.INT, Regex("intervallo_$EXERCISE")) { it.toIntOrNull() in Progress.INTERVALS.indices },
            Kind(Type.INT, Regex("sfida_$DAY|risultato_\\w+|lezioni_fatte"), ::isCount),
            Kind(Type.INT, Regex("bravura_($DAY|massima)")) { it.toIntOrNull() in 0..Rating.MAX },
            Kind(Type.BOOLEAN, Regex("(incontrato|dal_test|aggiunto|presentato)_$EXERCISE|tema_scelto_$DAY"), ::isBoolean),
            Kind(Type.BOOLEAN, Regex("spiegato_$TASK"), ::isBoolean),
            Kind(Type.BOOLEAN, Regex("percorso_finito|benvenuto_visto|senza_battere|chitarra|senza_cantare|percorso_ritmo|ritmo_proposto|percorso_giri|percorso_interiore|ultima_blues|mancino"), ::isBoolean),
            Kind(Type.TEXT, Regex("risposte_$EXERCISE")) { value -> value.all { it in "01" } },
            Kind(Type.TEXT, Regex("ultime_$EXERCISE")) { value -> value.length <= Rating.ANSWERS && value.all { it in "01" } },
            Kind(Type.TEXT, Regex("grado_$DEGREE")) { value -> value.length <= DegreeStats.ANSWERS && value.all { it in '1'..'7' } },
            Kind(Type.TEXT, Regex("storico_$EXERCISE")) { value -> all(value) { isDay(it.dropLast(2)) && it.takeLast(2) in listOf(":0", ":1") } },
            Kind(Type.TEXT, Regex("(ripasso|sentito)_$EXERCISE"), ::isDay),
            Kind(Type.TEXT, Regex("tema_$THEME")) { Regex("[1-${Ladder.STEPS.size}]/\\d").matches(it) },
            Kind(Type.TEXT, Regex("settimana_${DAY}_$THEME")) { Regex("\\d{1,6}/\\d{1,6}/[1-${Ladder.STEPS.size}]").matches(it) },
            Kind(Type.TEXT, Regex("tema_del_$DAY")) { value -> Theme.entries.any { it.name == value } },
            Kind(Type.TEXT, Regex("ultimo_percorso")) { value -> Track.entries.any { it.name == value } },
            Kind(Type.SET, Regex("giorni")) { all(it, ::isDay) },
            // Una versione più nuova può averne altre.
            Kind(Type.SET, Regex("curiosita")) { all(it, Regex("[A-Z0-9_]+")::matches) },
        )

        private fun kind(key: String) = KINDS.firstOrNull { it.key.matches(key) }

        fun of(store: Store) = Backup(store.keys().sorted().mapNotNull { key -> kind(key)?.let { key to it.type.get(store, key) } }.toMap())

        /** Null se il testo non è un file di progressi, se è incompleto o se un valore non è valido. Ciò che non si conosce si salta. */
        fun parse(text: String): Backup? {
            val lines = text.removePrefix("\uFEFF").lines().map(String::trim).filter(String::isNotEmpty)
            if (lines.size < 2 || lines.first() != FIRST || lines.last() != LAST) return null
            val values = lines.subList(1, lines.lastIndex).associate { line ->
                if ('=' !in line) return null
                line.substringBefore('=') to line.substringAfter('=')
            }.filterKeys { kind(it) != null }
            return if (values.all { (key, value) -> kind(key)!!.valid(value) }) Backup(values) else null
        }
    }
}
