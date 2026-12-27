package app.recia.exercise

import app.recia.music.BluesChord
import app.recia.music.BluesNote
import app.recia.music.Position
import app.recia.music.picked
import kotlin.math.abs

internal fun SeventhQuestion.checkSeventh(given: Any): Feedback {
    val seventh = answer == Option.SEVENTH
    val text = if (seventh) "Qui c’è una nota in più, il ♭7: dà all’accordo un suono più ruvido." else "Qui ci sono solo 1, 3 e 5: manca il ♭7, che lo renderebbe più ruvido."
    if (given == answer) return Feedback(true, "Giusto, è ${if (seventh) "di settima" else "maggiore"}!", text)
    fun example(option: Option) = together(option).let { if (option == Option.SEVENTH) it.then(picked(listOf(this.seventh)), 0.3) else it }
    val other = if (seventh) Option.MAJOR else Option.SEVENTH
    return Feedback(false, "Era ${if (seventh) "di settima" else "maggiore"}", text, example(other), example(answer), other.label, answer.label)
}

/** Che effetto fa un accordo nel blues. */
private val BluesChord.effect
    get() = when (this) {
        BluesChord.ONE -> "è casa"
        BluesChord.FOUR -> "si allontana da casa, ma con calma"
        BluesChord.FIVE -> "è il più teso e vuole tornare a casa"
    }

internal fun BluesChordQuestion.checkBluesChord(given: BluesChord): Feedback {
    val effect = "L’accordo ${answer.label} ${answer.effect}."
    if (given == answer) return Feedback(true, "Giusto, è ${answer.withArticle}!", effect)
    return Feedback(
        false, "Era ${answer.withArticle}", "Il basso era ${names.withArticle(answer.root)}, non ${names.withArticle(given.root)}. $effect",
        withBass(given), withBass(answer), "Accordo ${given.label}", "Accordo ${answer.label}",
    )
}

private val ROWS = listOf(
    "La prima riga resta sempre sul I.",
    "La seconda riga comincia con due battute di IV, poi torna sul I.",
    "La terza riga comincia sul V e cambia a ogni battuta: V, IV, I, V.",
)

/** Come si riconosce ogni battuta del giro. */
private val BARS = listOf(
    "Il giro comincia sul I.",
    "Fino alla 4 l’accordo resta il I: qui si può solo contare.",
    "Fino alla 4 l’accordo resta il I: qui si può solo contare.",
    "Il I dura quattro battute: la 4 è l’ultima prima del cambio.",
    "Il primo cambio arriva alla battuta 5: dal I si passa al IV.",
    "Il IV dura due battute, la 5 e la 6: quella era la seconda.",
    "Il IV dura due battute, poi si torna a casa: quella è la 7.",
    "Tornati a casa alla 7, ci si resta anche per la 8.",
    "Dopo due battute di I arriva il V: quella è la 9.",
    "Il V dura una battuta sola: il cambio subito dopo è la 10.",
    "Dopo il V e il IV si torna a casa: quella è la 11.",
    "Nell’ultima battuta torna il V, che riporta all’inizio: è la 12.",
)

internal fun TwelveBarQuestion.checkTwelveBars(given: Int): Feedback {
    if (rows) {
        if (given == answer) return Feedback(true, RIGHT, ROWS[answer - 1])
        return Feedback(false, "Era la ${ORDINALS[answer - 1]} riga", ROWS[answer - 1], row(given), row(answer), "La ${ORDINALS[given - 1]}", "La ${ORDINALS[answer - 1]}")
    }
    if (given == answer) return Feedback(true, "Giusto, è la $answer!", BARS[answer - 1])
    return Feedback(false, "Era la battuta $answer", BARS[answer - 1], arrival(given), piece, "Verso la $given", "Fino alla $answer")
}

internal fun FindNoteQuestion.checkFindNote(given: Position): Feedback {
    val note = board.note(given)
    if (note == answer) {
        val mode = board.mode
        val text = when {
            given.midi != target.midi -> "Suonava nell’altra ottava, dove vedi il segno."
            mode != null && answer in mode.signature -> mode.description
            mode != null -> "Senti come sta sopra la nota di fondo."
            answer == BluesNote.ONE -> "Sei a casa."
            answer == BluesNote.FLAT_THREE -> "Tre tasti sopra casa: è lui a dare il colore al blues."
            answer == BluesNote.FOUR -> "Due tasti sopra il ♭3."
            answer == BluesNote.FIVE -> "È fermo, quasi quanto casa."
            else -> "Due tasti sotto casa: tira verso l’1."
        }
        return Feedback(true, "Giusto, è ${answer.withArticle}!", text)
    }
    val distance = target.midi - given.midi
    val where = if (distance > 0) "in alto" else "in basso"
    val far = when (val frets = abs(distance)) {
        1 -> "Sulla stessa corda sarebbe un tasto più $where ${note.of} che hai toccato."
        in 2..7 -> "Sulla stessa corda sarebbe $frets tasti più $where ${note.of} che hai toccato."
        else -> "È molto più $where ${note.of} che hai toccato."
    }
    return Feedback(false, "Era ${answer.withArticle}", "$far Senti la strada fino all’1.", walk(given), walk(target), note.from.cap(), answer.from.cap())
}

internal fun BlueNoteQuestion.checkBlueNote(given: Any): Feedback {
    val present = answer == Option.BLUE
    val text = if (present) "Tra il 4 e il 5 c’era una nota di passaggio: è lei la blue note." else "Dal 4 al 5 si andava senza note in mezzo."
    if (given == answer) return Feedback(true, RIGHT, text)
    return if (present) {
        Feedback(false, "C’era", text, play(without), play(with), "Senza", "Con la blue note")
    } else {
        Feedback(false, "Non c’era", "$text Con la blue note sarebbe così.", play(with), play(without), "Con la blue note", "Senza")
    }
}

internal fun PentatonicQuestion.checkPentatonic(given: Any): Feedback {
    val minor = answer == Option.MINOR
    val text = if (minor) "La terza era bassa, il ♭3: è la pentatonica minore." else "La terza era alta, il 3: è la pentatonica maggiore."
    if (given == answer) return Feedback(true, RIGHT, text)
    val other = if (minor) Option.MAJOR else Option.MINOR
    return Feedback(false, "Era ${answer.label.lowercase()}", "$text Senti solo l’1 e la terza.", thirds(other), thirds(answer), other.label, answer.label)
}

internal fun BendingQuestion.checkBending(given: Any): Feedback {
    val half = answer == Option.HALF_STEP
    val path = "${BluesNote.at(start).from} è arrivata ${BluesNote.at(start + size(answer)).to}, ${if (half) "un tasto" else "due tasti"} più su."
    val text = "È salita di ${if (half) "mezzo tono" else "un tono"}: $path"
    if (given == answer) return Feedback(true, RIGHT, text)
    val other = if (half) Option.WHOLE_STEP else Option.HALF_STEP
    return Feedback(false, "Era ${answer.label.lowercase()}", text, bend(other), bend(answer), other.label, answer.label)
}

internal fun LickQuestion.checkLick(given: List<Position>): Feedback {
    val heard = given.map(board::semitones)
    val name = answer.joinToString("–") { board.note(it).label }
    val i = answer.indices.firstOrNull { heard[it] != answer[it] } ?: return Feedback(true, RIGHT, if (board.mode == null) "Il lick fa $name." else "La frase fa $name.")
    val note = board.note(answer[i])
    val mine = board.note(heard[i])
    val which = if (i == answer.lastIndex) "L’ultima" else "La ${ORDINALS[i]}"
    val detail = if (note == mine) {
        "$which nota è ${note.withArticle}, ma in un’altra ottava."
    } else {
        "$which nota è ${note.withArticle}, non ${mine.withArticle}."
    }
    val wrong = answer.indices.count { heard[it] != answer[it] }
    val rest = if (i > 1) " Le note prima sono giuste." else if (wrong > 1) " In tutto era $name." else " Le altre sono giuste."
    return Feedback(false, if (wrong == 1) "Quasi" else "Riascolta la differenza", detail + rest, play(given), play(positions), if (board.mode == null) "Il tuo" else "La tua", if (board.mode == null) "Quello giusto" else "Quella giusta")
}
