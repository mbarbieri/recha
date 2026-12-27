package app.recia.exercise

import app.recia.music.Degree
import app.recia.music.DegreeNames
import app.recia.music.Score
import app.recia.music.melody
import app.recia.music.walkHome

/** Commento a una risposta. Dopo un errore [mine] e [right] permettono di riascoltare la differenza. */
data class Feedback(
    val correct: Boolean,
    val title: String,
    val text: String,
    val mine: Score? = null,
    val right: Score? = null,
)

private val names get() = DegreeNames.current

fun Question.check(given: Any): Feedback = when (this) {
    is ShapeQuestion -> checkShape(given as Shape)
    is NumberQuestion -> checkNumber(given as Degree)
    is RebuildQuestion -> {
        @Suppress("UNCHECKED_CAST")
        checkSequence(given as List<Degree>)
    }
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
    val ordinals = listOf("prima", "seconda", "terza", "quarta")
    val where = if (wrong.first() == answer.lastIndex) "ultima" else ordinals[wrong.first()]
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
