package app.recha.exercise

import app.recha.music.BluesChord
import app.recha.music.BluesNote
import app.recha.music.Position
import app.recha.music.picked
import app.recha.text.midSentence
import app.recha.text.tr
import kotlin.math.abs

internal fun SeventhQuestion.checkSeventh(given: Any): Feedback {
    val seventh = answer == Option.SEVENTH
    val text = if (seventh) tr("Qui c’è una nota in più, il ♭7: dà all’accordo un suono più ruvido.", "There’s an extra note here, the ♭7: it gives the chord a rougher sound.") else tr("Qui ci sono solo 1, 3 e 5: manca il ♭7, che lo renderebbe più ruvido.", "There are only 1, 3 and 5 here: the ♭7, which would make it rougher, is missing.")
    if (given == answer) return Feedback(true, tr("Giusto, è ${if (seventh) "di settima" else "maggiore"}!", "Correct, it’s ${if (seventh) "a seventh chord" else "major"}!"), text)
    fun example(option: Option) = together(option).let { if (option == Option.SEVENTH) it.then(picked(listOf(this.seventh)), 0.3) else it }
    val other = if (seventh) Option.MAJOR else Option.SEVENTH
    return Feedback(false, tr("Era ${if (seventh) "di settima" else "maggiore"}", "It was ${if (seventh) "a seventh chord" else "major"}"), text, example(other), example(answer), other.label, answer.label)
}

/** Che effetto fa un accordo nel blues. */
private val BluesChord.effect
    get() = when (this) {
        BluesChord.ONE -> tr("è casa", "is home")
        BluesChord.FOUR -> tr("si allontana da casa, ma con calma", "moves away from home, but calmly")
        BluesChord.FIVE -> tr("è il più teso e vuole tornare a casa", "is the tensest and wants to go back home")
    }

internal fun BluesChordQuestion.checkBluesChord(given: BluesChord): Feedback {
    val effect = tr("L’accordo ${answer.label} ${answer.effect}.", "The ${answer.label} chord ${answer.effect}.")
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.withArticle}!", "Correct, it’s ${answer.withArticle}!"), effect)
    return Feedback(
        false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"), tr("Il basso era ${names.withArticle(answer.root)}, non ${names.withArticle(given.root)}. $effect", "The bass was ${names.withArticle(answer.root)}, not ${names.withArticle(given.root)}. $effect"),
        withBass(given), withBass(answer), tr("Accordo ${given.label}", "${given.label} chord"), tr("Accordo ${answer.label}", "${answer.label} chord"),
    )
}

private val ROWS get() = listOf(
    tr("La prima riga resta sempre sul I.", "The first row stays on the I throughout."),
    tr("La seconda riga comincia con due battute di IV, poi torna sul I.", "The second row starts with two bars of IV, then goes back to the I."),
    tr("La terza riga comincia sul V e cambia a ogni battuta: V, IV, I, V.", "The third row starts on the V and changes every bar: V, IV, I, V."),
)

/** Come si riconosce ogni battuta del giro. */
private val BARS get() = listOf(
    tr("Il giro comincia sul I.", "The 12 bars start on the I."),
    tr("Fino alla 4 l’accordo resta il I: qui si può solo contare.", "The chord stays on the I until bar 4: here you can only count."),
    tr("Fino alla 4 l’accordo resta il I: qui si può solo contare.", "The chord stays on the I until bar 4: here you can only count."),
    tr("Il I dura quattro battute: la 4 è l’ultima prima del cambio.", "The I lasts four bars: bar 4 is the last one before the change."),
    tr("Il primo cambio arriva alla battuta 5: dal I si passa al IV.", "The first change comes at bar 5: from the I to the IV."),
    tr("Il IV dura due battute, la 5 e la 6: quella era la seconda.", "The IV lasts two bars, 5 and 6: that was the second one."),
    tr("Il IV dura due battute, poi si torna a casa: quella è la 7.", "The IV lasts two bars, then you’re back home: that’s bar 7."),
    tr("Tornati a casa alla 7, ci si resta anche per la 8.", "Once you’re home at bar 7, you stay there for bar 8 too."),
    tr("Dopo due battute di I arriva il V: quella è la 9.", "After two bars of I the V arrives: that’s bar 9."),
    tr("Il V dura una battuta sola: il cambio subito dopo è la 10.", "The V lasts just one bar: the change right after it is bar 10."),
    tr("Dopo il V e il IV si torna a casa: quella è la 11.", "After the V and the IV you’re back home: that’s bar 11."),
    tr("Nell’ultima battuta torna il V, che riporta all’inizio: è la 12.", "In the last bar the V returns and leads back to the start: it’s bar 12."),
)

internal fun TwelveBarQuestion.checkTwelveBars(given: Int): Feedback {
    if (rows) {
        if (given == answer) return Feedback(true, RIGHT, ROWS[answer - 1])
        return Feedback(false, tr("Era la ${ORDINALS[answer - 1]} riga", "It was the ${ORDINALS[answer - 1]} row"), ROWS[answer - 1], row(given), row(answer), tr("La ${ORDINALS[given - 1]}", "The ${ORDINALS[given - 1]}"), tr("La ${ORDINALS[answer - 1]}", "The ${ORDINALS[answer - 1]}"))
    }
    if (given == answer) return Feedback(true, tr("Giusto, è la $answer!", "Correct, it’s bar $answer!"), BARS[answer - 1])
    return Feedback(false, tr("Era la battuta $answer", "It was bar $answer"), BARS[answer - 1], arrival(given), piece, tr("Verso la $given", "Into bar $given"), tr("Fino alla $answer", "Up to bar $answer"))
}

internal fun FindNoteQuestion.checkFindNote(given: Position): Feedback {
    val note = board.note(given)
    if (note == answer) {
        val mode = board.mode
        val text = when {
            given.midi != target.midi -> tr("Suonava nell’altra ottava, dove vedi il segno.", "It was playing in the other octave, where you see the mark.")
            mode != null && answer in mode.signature -> mode.description
            mode != null -> tr("Senti come sta sopra la nota di fondo.", "Listen to how it sits above the drone.")
            answer == BluesNote.ONE -> tr("Sei a casa.", "You’re home.")
            answer == BluesNote.TWO -> tr("Due tasti sopra l’1: di solito è di passaggio.", "Two frets above home: it’s usually a passing note.")
            answer == BluesNote.FLAT_THREE && board.major -> tr("È la blue note di questa scala: vuole salire al 3.", "It’s the blue note of this scale: it wants to rise to the 3.")
            answer == BluesNote.THREE -> tr("Un tasto sopra il ♭3: è lui a rendere dolce la scala.", "One fret above the ♭3: this is what makes the scale sweet.")
            answer == BluesNote.SIX -> tr("Due tasti sopra il 5: anche lui ha un suono dolce.", "Two frets above the 5: it sounds sweet too.")
            answer == BluesNote.FLAT_THREE -> tr("Tre tasti sopra l’1: è lui a dare il colore al blues.", "Three frets above home: this is what gives the blues its color.")
            answer == BluesNote.FOUR -> tr("Due tasti sopra il ♭3.", "Two frets above the ♭3.")
            answer == BluesNote.FIVE -> tr("È fermo, quasi quanto l’1.", "It’s steady, almost as much as home.")
            else -> tr("Due tasti sotto l’1: tira verso l’alto, per tornarci.", "Two frets below home: it pulls toward the 1.")
        }
        return Feedback(true, tr("Giusto, è ${answer.withArticle}!", "Correct, it’s ${answer.withArticle}!"), text)
    }
    val distance = target.midi - given.midi
    val where = if (distance > 0) tr("in alto", "higher") else tr("in basso", "lower")
    val far = when (val frets = abs(distance)) {
        1 -> tr("Sulla stessa corda sarebbe un tasto più $where ${note.of} che hai toccato.", "On the same string it would be one fret $where than ${note.of} you touched.")
        in 2..7 -> tr("Sulla stessa corda sarebbe $frets tasti più $where ${note.of} che hai toccato.", "On the same string it would be $frets frets $where than ${note.of} you touched.")
        else -> tr("È molto più $where ${note.of} che hai toccato.", "It’s much $where than ${note.of} you touched.")
    }
    return Feedback(false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"), tr("$far Senti la strada fino all’1.", "$far Listen to the way back to the 1."), walk(given), walk(target), note.from.cap(), answer.from.cap())
}

internal fun BlueNoteQuestion.checkBlueNote(given: Any): Feedback {
    val present = answer == Option.BLUE
    val text = if (present) tr("Tra il 4 e il 5 c’era una nota di passaggio: è lei la blue note.", "Between the 4 and the 5 there was a passing note: that’s the blue note.") else tr("Dal 4 al 5 si andava senza note in mezzo.", "It went from the 4 to the 5 with no notes in between.")
    if (given == answer) return Feedback(true, RIGHT, text)
    return if (present) {
        Feedback(false, tr("C’era", "It was there"), text, play(without), play(with), tr("Senza", "Without"), tr("Con la blue note", "With the blue note"))
    } else {
        Feedback(false, tr("Non c’era", "It wasn’t there"), tr("$text Con la blue note sarebbe così.", "$text With the blue note it would sound like this."), play(with), play(without), tr("Con la blue note", "With the blue note"), tr("Senza", "Without"))
    }
}

internal fun PentatonicQuestion.checkPentatonic(given: Any): Feedback {
    val minor = answer == Option.MINOR
    val text = if (minor) tr("La terza era bassa, il ♭3: è la pentatonica minore.", "The third was low, the ♭3: it’s the minor pentatonic.") else tr("La terza era alta, il 3: è la pentatonica maggiore.", "The third was high, the 3: it’s the major pentatonic.")
    if (given == answer) return Feedback(true, RIGHT, text)
    val other = if (minor) Option.MAJOR else Option.MINOR
    return Feedback(false, tr("Era ${answer.label.midSentence()}", "It was ${answer.label.midSentence()}"), tr("$text Senti solo l’1 e la terza.", "$text Listen to just the 1 and the third."), thirds(other), thirds(answer), other.label, answer.label)
}

internal fun BluesScaleQuestion.checkBluesScale(given: Any): Feedback {
    val minor = answer == Option.MINOR
    val text = if (minor) tr("C’era il ♭3, ma mai il 3: è la scala blues minore.", "The ♭3 was there, but never the 3: it’s the minor blues scale.")
        else tr("Accanto al ♭3 c’era il 3: è la scala blues maggiore.", "Next to the ♭3 there was the 3: it’s the major blues scale.")
    if (given == answer) return Feedback(true, RIGHT, text)
    val other = if (minor) Option.MAJOR else Option.MINOR
    return Feedback(false, tr("Era ${answer.label.midSentence()}", "It was ${answer.label.midSentence()}"), text + tr(" Senti la stessa frase nelle due scale.", " Hear the same phrase in both scales."), play(other), play(answer), other.label, answer.label)
}

internal fun BendingQuestion.checkBending(given: Any): Feedback {
    val half = answer == Option.HALF_STEP
    val path = tr("${BluesNote.at(start).from} è arrivata ${BluesNote.at(start + size(answer)).to}, ${if (half) "un tasto" else "due tasti"} più su.", "${BluesNote.at(start).from} ${BluesNote.at(start + size(answer)).to}, ${if (half) "one fret" else "two frets"} higher.")
    val text = tr("È salita di ${if (half) "mezzo tono" else "un tono"}: $path", "It went up ${if (half) "a half step" else "a whole step"}: $path")
    if (given == answer) return Feedback(true, RIGHT, text)
    val other = if (half) Option.WHOLE_STEP else Option.HALF_STEP
    return Feedback(false, tr("Era ${answer.label.midSentence()}", "It was ${if (half) "a half step" else "a whole step"}"), text, bend(other), bend(answer), other.label, answer.label)
}

internal fun LickQuestion.checkLick(given: List<Position>): Feedback {
    val heard = given.map(board::semitones)
    val name = answer.joinToString("–") { board.note(it).label }
    val i = answer.indices.firstOrNull { heard[it] != answer[it] } ?: return Feedback(true, RIGHT, if (board.mode == null) tr("Il lick fa $name.", "The lick goes $name.") else tr("La frase fa $name.", "The phrase goes $name."))
    val note = board.note(answer[i])
    val mine = board.note(heard[i])
    val which = if (i == answer.lastIndex) tr("L’ultima", "The last") else tr("La ${ORDINALS[i]}", "The ${ORDINALS[i]}")
    val detail = if (note == mine) {
        tr("$which nota è ${note.withArticle}, ma in un’altra ottava.", "$which note is ${note.withArticle}, but in another octave.")
    } else {
        tr("$which nota è ${note.withArticle}, non ${mine.withArticle}.", "$which note is ${note.withArticle}, not ${mine.withArticle}.")
    }
    val wrong = answer.indices.count { heard[it] != answer[it] }
    val rest = if (i > 1) tr(" Le note prima sono giuste.", " The notes before it are right.") else if (wrong > 1) tr(" La sequenza era $name.", " The whole thing was $name.") else tr(" Le altre sono giuste.", " The others are right.")
    return Feedback(false, if (wrong == 1) tr("Quasi", "Almost") else tr("Riascolta la differenza", "Listen to the difference"), detail + rest, play(given), play(positions), if (board.mode == null) tr("Il tuo", "Yours") else tr("La tua", "Yours"), if (board.mode == null) tr("Quello giusto", "The right one") else tr("Quella giusta", "The right one"))
}
