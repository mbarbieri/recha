package app.recia.exercise

import app.recia.music.Degree
import app.recia.music.DegreeNames
import app.recia.music.Score
import app.recia.music.melody
import app.recia.music.walk
import app.recia.music.walkHome
import kotlin.math.abs
import kotlin.math.roundToInt

/** Commento a una risposta. Dopo un errore [mine] e [right] permettono di riascoltare la differenza. */
data class Feedback(
    val correct: Boolean,
    val title: String,
    val text: String,
    val mine: Score? = null,
    val right: Score? = null,
    val mineLabel: String = "La tua",
    val rightLabel: String = "Quella giusta",
)

private val names get() = DegreeNames.current

fun Question.check(given: Any): Feedback = when (this) {
    is SameQuestion -> checkSame(given)
    is DirectionQuestion -> checkDirection(given)
    is ShapeQuestion -> checkShape(given as Shape)
    is MemoryQuestion -> checkMemory(given)
    is MelodyQuestion -> checkMelody(given)
    is BeatQuestion -> checkBeat(given)
    is TapQuestion -> checkTaps((given as List<*>).filterIsInstance<Long>())
    is ResolvedQuestion -> checkResolved(given)
    is FindHomeQuestion -> checkFindHome(given as Int)
    is HomeOrNotQuestion -> checkHome(given)
    is SingQuestion -> checkSing(given as Double)
    is NumberQuestion -> checkNumber(given as Degree)
    is RebuildQuestion -> {
        @Suppress("UNCHECKED_CAST")
        checkSequence(given as List<Degree>)
    }
}

private const val RIGHT = "Giusto!"
private val ORDINALS = listOf("prima", "seconda", "terza", "quarta", "quinta")

private fun SameQuestion.checkSame(given: Any): Feedback {
    val higher = if (second > first) "più alta" else "più bassa"
    if (given == answer) return Feedback(true, RIGHT, if (first == second) "Le due note sono identiche." else "La seconda è $higher.")
    val real = melody(listOf(first, second), 1.0)
    return if (first == second) {
        val other = if (first + distance in RANGE) first + distance else first - distance
        Feedback(
            false, "Erano uguali", "Le due note sono identiche: tra loro non c’è nessuno scalino.",
            melody(listOf(first, other), 1.0, listOf(null, null)), real, "Due diverse", "Le due note",
        )
    } else {
        val little = if (distance <= 2) "un po’ " else ""
        Feedback(
            false, "Erano diverse", "La seconda è $little$higher. Ascolta lo scalino.",
            melody(listOf(first, first), 1.0, listOf(null, null)), real, "Due uguali", "Le due note",
        )
    }
}

private fun DirectionQuestion.checkDirection(given: Any): Feedback {
    val up = second > first
    if (given == answer) return Feedback(true, RIGHT, if (up) "La seconda nota è più alta." else "La seconda nota è più bassa.")
    // Le note intermedie, a passi di un tono, rendono evidente la direzione.
    val between = if (up) (first + 2 until second step 2) else (first - 2 downTo second + 1 step 2)
    val notes = listOf(first) + between + second
    val cues = listOf(0) + between.map { null } + 1
    val text = "Qui il suono ${if (up) "sale" else "scende"}" +
        if (notes.size > 2) ": segui i passi dalla prima alla seconda." else ", di un passo piccolissimo."
    return Feedback(
        false, "Era «${answer.label.lowercase()}»", text,
        melody(listOf(second, first), cues = listOf(null, null)), melody(notes, if (notes.size > 2) 0.4 else 1.0, cues),
    )
}

private fun MemoryQuestion.checkMemory(given: Any): Feedback {
    val present = answer == Option.YES
    val nearest = notes.minBy { abs(it - probe) }
    val index = notes.indexOf(nearest)
    if (given == answer) return Feedback(true, RIGHT, if (present) "Era la ${ORDINALS[index]} nota." else "Nella melodia non c’era.")
    val single = melody(listOf(probe), 1.0, listOf(notes.size))
    return if (present) {
        Feedback(false, "C’era", "Era la ${ORDINALS[index]} nota della melodia.", single, melody(notes), "La nota", "La melodia")
    } else {
        val where = if (nearest < probe) "più bassa" else "più alta"
        Feedback(
            false, "Non c’era", "Nella melodia c’era una nota vicina, ma $where: la ${ORDINALS[index]}.",
            single, melody(notes).then(melody(listOf(nearest), 1.0, listOf(index)), 0.6), "La nota", "La melodia",
        )
    }
}

private fun MelodyQuestion.checkMelody(given: Any): Feedback {
    val i = first.indices.firstOrNull { first[it] != second[it] }
    val change = i?.let { "Cambia ${if (it == first.lastIndex) "l’ultima" else "la ${ORDINALS[it]}"} nota." }
    if (given == answer) return Feedback(true, RIGHT, change ?: "Sono identiche, nota per nota.")
    if (i == null) return Feedback(false, "Erano uguali", "Sono identiche, nota per nota.", play(0), play(1), "La prima", "La seconda")
    // Solo il punto che cambia, con una nota di contesto.
    val from = (i - 1).coerceAtLeast(0)
    val until = if (i == 0) 2 else i + 1
    return Feedback(false, "Erano diverse", change!!, play(0, from, until), play(1, from, until), "La prima", "La seconda")
}

private fun BeatQuestion.checkBeat(given: Any): Feedback {
    val on = answer == Option.ON_TIME
    val text = when {
        on -> "Il clic cade insieme alla musica."
        offset < 0 -> "Il clic arriva un po’ prima della musica."
        else -> "Il clic arriva un po’ dopo la musica."
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(
        false, "Era ${answer.label.lowercase()}", "$text Senti la differenza.",
        play(2, 1, levelOffset), play(2, 1, 0.0), "Fuori tempo", "A tempo",
    )
}

/** Conta la regolarità, non l'istante esatto: schermo e audio dei telefoni hanno ritardi propri. */
private fun TapQuestion.checkTaps(taps: List<Long>): Feedback {
    val intervals = taps.zipWithNext { a, b -> (b - a) / 1000.0 }
    val mean = intervals.average()
    val variation = intervals.map { abs(it - mean) }.average() / mean
    val speed = tune.beat / mean
    if (variation < 0.10 && speed in 0.92..1.08) return Feedback(true, RIGHT, "Tieni bene il tempo.")
    val half = intervals.size / 2
    val drift = intervals.take(half).average() / intervals.takeLast(half).average()
    val text = when {
        variation < 0.15 && speed in 1.8..2.2 -> "Hai battuto due volte per ogni pulsazione."
        variation < 0.15 && speed in 0.45..0.55 -> "Hai battuto una volta ogni due pulsazioni."
        drift > 1.08 -> "Hai accelerato verso la fine."
        drift < 0.92 -> "Hai rallentato verso la fine."
        variation >= 0.10 -> "I tocchi non erano regolari."
        speed > 1 -> "Hai battuto più veloce della musica."
        else -> "Hai battuto più lento della musica."
    }
    return Feedback(
        false, "Non ancora a tempo", "$text Segui il basso.",
        tapsScore(taps.takeLast(8)), tune.score(2).with(tune.clicks(0, 8)), "I tuoi tocchi", "Con il clic",
    )
}

private fun ResolvedQuestion.checkResolved(given: Any): Feedback {
    val home = answer == Option.RESOLVED
    if (given == answer) return Feedback(true, RIGHT, if (home) "L’ultima nota è casa." else "Manca ancora un passo per arrivare a casa.")
    val ending = steps.takeLast(3)
    return if (home) {
        val before = if (suspendedOn == 3) 2 else 0
        Feedback(
            false, "Era tornata a casa", "L’ultima nota era già quella di riposo: non doveva più muoversi.",
            play(ending.dropLast(2) + before + suspendedOn), play(ending), "Se fosse sospesa", "Il finale",
        )
    } else {
        // Dal 4 si torna a casa passando per 3 e 2.
        val resolution = if (suspendedOn == 3) listOf(2, 1, 0) else listOf(0)
        Feedback(
            false, "Era sospesa", "Mancava un passo. Senti come si ferma, ora?",
            play(ending), play(ending + resolution), "Il finale", "Fino a casa",
        )
    }
}

private fun FindHomeQuestion.checkFindHome(given: Int): Feedback {
    if (given == answer) return Feedback(true, RIGHT, "Qui la melodia può riposare.")
    val path = walk(tonic, choices[given], 0).let { score ->
        Score(score.events.mapIndexed { i, e -> e.copy(cue = if (i == 0) given else if (i == score.events.lastIndex) answer else null) })
    }
    return Feedback(
        false, "Casa era la ${ORDINALS[answer]}", "La nota che hai scelto vuole ancora muoversi. Senti dove si ferma.",
        choice(given), path, "La tua", "Fino a casa",
    )
}

private fun HomeOrNotQuestion.checkHome(given: Any): Feedback {
    val upper = step >= 6
    if (given == answer) {
        val text = if (answer == Option.NOT_HOME) "Questa nota vuole ancora muoversi." else if (upper) "È casa, un’ottava più in alto." else "Sei a casa."
        return Feedback(true, RIGHT, text)
    }
    return if (answer == Option.HOME) {
        val octave = if (upper) " Era casa un’ottava più in alto." else ""
        Feedback(false, "Era casa", "Questa nota non doveva più muoversi.$octave", note, inKey, "La nota", "Dopo gli accordi")
    } else {
        Feedback(false, "Non era casa", "Questa nota vuole ancora muoversi. Senti dove arriva.", note, walkHome, "La nota", "Fino a casa")
    }
}

private fun SingQuestion.checkSing(given: Double): Feedback {
    val distance = distance(given)
    if (abs(distance) <= 0.5) return Feedback(true, RIGHT, "Hai cantato casa.")
    val much = if (abs(distance) < 1.5) "un po’ " else ""
    val where = if (distance > 0) "alto" else "basso"
    return Feedback(
        false, "Non era ancora casa", "Hai cantato ${much}più in $where.",
        melody(listOf(tonic + distance.roundToInt()), 1.2, listOf(null)), home, "La tua", "Casa",
    )
}

private fun ShapeQuestion.checkShape(given: Shape): Feedback {
    if (given == answer) {
        val text = when (answer) {
            Shape.UP -> "Ogni nota è più alta della precedente."
            Shape.DOWN -> "Ogni nota è più bassa della precedente."
            Shape.UP_DOWN -> "La nota più alta è quella in mezzo."
            Shape.DOWN_UP -> "La nota più bassa è quella in mezzo."
        }
        return Feedback(true, "Giusto!", text)
    }
    fun many(direction: Int) = if (direction > 0) "salgono" else "scendono"
    fun one(direction: Int) = if (direction > 0) "sale" else "scende"
    val text = when {
        given.first == answer.first ->
            "Le prime due note ${many(answer.first)} in entrambe. La differenza è l’ultima: qui ${one(answer.second)}."
        given.second == answer.second ->
            "La fine è uguale. La differenza è all’inizio: qui la seconda nota ${one(answer.first)}."
        answer.first == answer.second -> "È il contrario: qui la melodia ${one(answer.first)} sempre."
        else ->
            "È il contrario: qui la seconda nota ${one(answer.first)} e la terza ${one(answer.second)}."
    }
    return Feedback(false, "Era «${answer.label.lowercase()}»", text, melody(notesFor(given)), melody(notes))
}

private fun stepsHome(degree: Degree) = when (degree) {
    Degree.ONE -> "non serve nessun passo"
    Degree.THREE -> "bastano due passi per arrivare a casa"
    Degree.FIVE -> "servono quattro passi per arrivare a casa"
}

private fun NumberQuestion.checkNumber(given: Degree): Feedback {
    if (given == answer) {
        val text = when (answer) {
            Degree.ONE -> "Sei a casa."
            Degree.THREE -> "Due passi sopra casa."
            Degree.FIVE -> "Quattro passi sopra casa."
        }
        return Feedback(true, "Giusto, è ${names.withArticle(answer)}!", text)
    }
    val pair = setOf(given, answer)
    val text = when {
        pair == setOf(Degree.THREE, Degree.FIVE) ->
            "${names.from(Degree.THREE).cap()} bastano due passi per arrivare a casa, ${names.from(Degree.FIVE)} ne servono quattro."
        answer == Degree.ONE ->
            "Questa nota era già casa: non doveva più muoversi. ${names.from(given).cap()} ${stepsHome(given)}."
        else ->
            "Non era ancora casa. ${names.from(answer).cap()} ${stepsHome(answer)}."
    }
    return Feedback(
        false, "Era ${names.withArticle(answer)}", text,
        mine = walkHome(home, given), right = walkHome(home, answer),
    )
}

private fun RebuildQuestion.checkSequence(given: List<Degree>): Feedback {
    val wrong = answer.indices.filter { given[it] != answer[it] }
    if (wrong.isEmpty()) return Feedback(true, "Giusto!", "Hai ricostruito ${answer.joinToString("–") { names.short(it) }}.")
    val where = if (wrong.first() == answer.lastIndex) "ultima" else ORDINALS[wrong.first()]
    val article = if (where == "ultima") "L’" else "La "
    val detail = "$article$where nota era ${names.withArticle(answer[wrong.first()])}, non ${names.withArticle(given[wrong.first()])}."
    val rest = when {
        wrong.size > 1 -> " Era ${answer.joinToString("–") { names.short(it) }}."
        answer.size == 2 -> " L’altra è giusta."
        else -> " Le altre sono giuste."
    }
    return Feedback(false, if (wrong.size == 1) "Quasi" else "Riascolta la differenza", detail + rest, play(given), play(answer))
}

private fun String.cap() = replaceFirstChar { it.uppercase() }
