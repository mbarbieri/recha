package app.recia.exercise

import app.recia.music.BluesChord
import app.recia.music.ChordType
import app.recia.music.Chromatic
import app.recia.music.Degree
import app.recia.music.DegreeNames
import app.recia.music.Figure
import app.recia.music.GuitarMode
import app.recia.music.Harmony
import app.recia.music.Interval
import app.recia.music.Mode
import app.recia.music.Position
import app.recia.music.Rhythm
import app.recia.music.Score
import app.recia.music.Voice
import app.recia.music.Voicing
import app.recia.music.melody
import app.recia.music.onsets
import app.recia.music.scale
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

internal val names get() = DegreeNames.current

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
    is StepQuestion -> checkStep(given)
    is RhythmQuestion -> checkRhythm((given as List<*>).filterIsInstance<Figure>())
    is ComposeQuestion -> checkCompose((given as List<*>).filterIsInstance<Figure>())
    is TapRhythmQuestion -> checkTapRhythm((given as List<*>).filterIsInstance<Long>())
    is PullQuestion -> checkPull(given)
    is ChangedQuestion -> checkChanged(given as Int)
    is MissingQuestion -> checkMissing(given as Degree)
    is WiderQuestion -> checkWider(given)
    is IsolatedIntervalQuestion -> checkInterval(given as Interval)
    is KeyIntervalQuestion -> checkInterval(given as Interval)
    is FindIntervalQuestion -> checkFindInterval(given as Int)
    is ChordQualityQuestion -> checkQuality(given)
    is VoiceQuestion -> checkVoice(given)
    is ChordQuestion -> checkChord(given as Harmony)
    is ProgressionQuestion -> checkProgression((given as List<*>).filterIsInstance<Harmony>())
    is ModeQuestion -> checkMode(given as Option)
    is ChordTypeQuestion -> checkType(given as ChordType)
    is InversionQuestion -> checkInversion(given as Option)
    is CompleteQuestion -> checkComplete(given as Harmony)
    is OutsideQuestion -> checkOutside(given)
    is ChromaticQuestion -> checkChromatic(given as Chromatic)
    is KeyChangeQuestion -> checkKeyChange(given)
    is NewKeyQuestion -> checkNewKey(given as Degree)
    is ChangedBarQuestion -> checkChangedBar(given as Int)
    is TranscribeQuestion -> checkTranscribe((given as List<*>).filterIsInstance<Degree>())
    is SeventhQuestion -> checkSeventh(given)
    is BluesChordQuestion -> checkBluesChord(given as BluesChord)
    is TwelveBarQuestion -> checkTwelveBars(given as Int)
    is FindNoteQuestion -> checkFindNote(given as Position)
    is BlueNoteQuestion -> checkBlueNote(given)
    is PentatonicQuestion -> checkPentatonic(given)
    is BendingQuestion -> checkBending(given)
    is GuitarModeQuestion -> checkGuitarMode(given as GuitarMode)
    is LickQuestion -> checkLick((given as List<*>).filterIsInstance<Position>())
}

internal const val RIGHT = "Giusto!"
internal val ORDINALS = listOf("prima", "seconda", "terza", "quarta", "quinta", "sesta", "settima", "ottava")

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

private val COUNT = listOf("nessun", "un", "due", "tre", "quattro")

/** Quanti passi separano un grado dalla casa più vicina: dal 6 e dal 7 si sale. */
private val Degree.stepsHome get() = abs(homeStep - step)

private fun stepsHome(degree: Degree): String {
    val up = if (degree.homeStep == 7) " in su" else ""
    return when (val steps = degree.stepsHome) {
        0 -> "non serve nessun passo"
        1 -> "basta un passo$up per arrivare a casa"
        2 -> "bastano due passi$up per arrivare a casa"
        else -> "servono ${COUNT[steps]} passi per arrivare a casa"
    }
}

/** Confronta due gradi diversi da casa: «Dal 3 bastano due passi per arrivare a casa, dal 5 ne servono quattro.» */
private fun compareSteps(low: Degree, high: Degree): String {
    val steps = high.stepsHome
    // Se uno scende e l'altro sale, la direzione va detta per entrambi.
    val opposite = low.homeStep != high.homeStep
    val first = stepsHome(low).let { if (opposite) it.replace(" per arrivare", " in giù per arrivare") else it }
    val verb = if (steps == 1) "ne basta uno" else if (opposite) "ne bastano due" else "ne servono ${COUNT[steps]}"
    return "${names.from(low).cap()} $first, ${names.from(high)} $verb${if (opposite) " in su" else ""}."
}

/** I gradi che in minore si abbassano di mezzo tono. */
private val LOWERED = listOf(Degree.THREE, Degree.SIX, Degree.SEVEN)

private fun NumberQuestion.checkNumber(given: Degree): Feedback {
    if (given == answer) {
        val text = when (answer) {
            Degree.ONE -> "Sei a casa."
            Degree.TWO -> "Un passo sopra casa."
            Degree.THREE -> "Due passi sopra casa."
            Degree.FOUR -> "Tre passi sopra casa."
            Degree.FIVE -> "Quattro passi sopra casa."
            Degree.SIX -> "Salendo di due passi sei a casa."
            Degree.SEVEN -> "Salendo di un passo sei a casa."
        } + if (mode == Mode.MINOR && answer in LOWERED) " In minore è mezzo tono più basso." else ""
        return Feedback(true, "Giusto, è ${names.withArticle(answer)}!", text)
    }
    val pair = setOf(given, answer)
    val text = when {
        Degree.ONE !in pair -> {
            val (low, high) = pair.sorted()
            compareSteps(low, high)
        }
        answer == Degree.ONE ->
            "Questa nota era già casa: non doveva più muoversi. ${names.from(given).cap()} ${stepsHome(given)}."
        else ->
            "Non era ancora casa. ${names.from(answer).cap()} ${stepsHome(answer)}."
    }
    // Il 6 e il 7 si confrontano nell'ottava più vicina alla nota sentita, che può essere sotto casa.
    val homes = if (given.homeStep == 7) listOf(home - 12, home) else listOf(home)
    val givenHome = homes.minBy { abs(it + scale(given.step, mode) - home - scale(answer.step, mode)) }
    return Feedback(
        false, "Era ${names.withArticle(answer)}", text,
        mine = walkHome(givenHome, given, mode), right = walkHome(home, answer, mode),
    )
}

private fun RebuildQuestion.checkSequence(given: List<Degree>) = compareSequences(given, answer, play(given), play(answer))

private fun compareSequences(given: List<Degree>, answer: List<Degree>, mine: Score, right: Score): Feedback {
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
    return Feedback(false, if (wrong.size == 1) "Quasi" else "Riascolta la differenza", detail + rest, mine, right)
}

private fun StepQuestion.checkStep(given: Any): Feedback {
    val between = abs(second - first) - 1
    val skipped = if (between == 1) "c’è un gradino" else if (between == 2) "ci sono due gradini" else "ci sono tre gradini"
    if (given == answer) {
        return Feedback(true, RIGHT, if (between == 0) "Le due note sono su gradini vicini." else "In mezzo $skipped.")
    }
    fun pair(to: Int) = melody(listOf(note(first), note(to)), cues = listOf(null, null))
    val real = melody(listOf(note(first), note(second)))
    if (between == 0) {
        return Feedback(
            false, "Era un passo", "Le due note sono su gradini vicini: in mezzo non ce n’è nessun altro.",
            pair(first + leap), real, "Un salto", "Il passo",
        )
    }
    // Si sentono anche i gradini scavalcati; nel disegno si accendono solo le due note della domanda.
    val path = walk(tonic, first, second).let { score ->
        Score(score.events.mapIndexed { i, e -> e.copy(cue = if (i == 0) 0 else if (i == score.events.lastIndex) 1 else null) })
    }
    return Feedback(
        false, "Era un salto", "In mezzo $skipped: ${if (between == 1) "ascoltalo" else "ascoltali"}.",
        pair(if (second > first) first + 1 else first - 1), path, "Un passo", "Il salto, a passi",
    )
}

private val BEATS = listOf("primo", "secondo", "terzo", "quarto")

/** Il primo battito in cui i due ritmi differiscono. */
private fun rhythmDifference(given: Rhythm, answer: Rhythm): String {
    val wrong = answer.indices.filter { given[it] != answer[it] }
    val first = if (answer[wrong.first()] == Figure.EIGHTHS) "c’erano due note, non una" else "c’era una nota sola, non due"
    val rest = when (wrong.size) {
        1 -> " Il resto è giusto."
        2 -> " È diverso anche il ${BEATS[wrong[1]]}."
        else -> " Sono diversi anche altri battiti."
    }
    return "Nel ${BEATS[wrong.first()]} battito $first.$rest"
}

private fun Rhythm.pairs(): String {
    val beats = indices.filter { this[it] == Figure.EIGHTHS }.map { "nel ${BEATS[it]}" }
    return listOf(beats.dropLast(1).joinToString(", "), beats.last()).filter { it.isNotEmpty() }.joinToString(" e ") + " battito"
}

private fun RhythmQuestion.checkRhythm(given: Rhythm): Feedback {
    if (given == answer) {
        val text = when (answer.toSet().singleOrNull()) {
            Figure.QUARTER -> "Una nota per ogni battito."
            Figure.EIGHTHS -> "Due note per ogni battito."
            null -> "Due note ${answer.pairs()}."
        }
        return Feedback(true, RIGHT, text)
    }
    val text = rhythmDifference(given, answer).replace(" Il resto è giusto.", " Il resto è uguale.")
    return Feedback(false, "Era un altro ritmo", text, bar.play(given), bar.play(answer))
}

private fun ComposeQuestion.checkCompose(given: Rhythm): Feedback {
    if (given == answer) return Feedback(true, RIGHT, "Due note ${answer.pairs()}.")
    val title = if (answer.indices.count { given[it] != answer[it] } == 1) "Quasi" else "Riascolta la differenza"
    return Feedback(false, title, rhythmDifference(given, answer), bar.play(given), bar.play(answer))
}

/** Conta il rapporto tra un tocco e l'altro, non la velocità né l'istante esatto. */
private fun TapRhythmQuestion.checkTapRhythm(taps: List<Long>): Feedback {
    val expected = answer.onsets().zipWithNext { a, b -> b - a }
    val intervals = taps.zipWithNext { a, b -> (b - a).toDouble() }
    val beat = intervals.sum() / expected.sum()
    val text = when {
        taps.size != expected.size + 1 -> "Hai battuto ${taps.size} note, erano ${expected.size + 1}."
        intervals.zip(expected).all { (interval, length) -> abs(interval / beat - length) < 0.22 } ->
            return Feedback(true, RIGHT, "Due note ${answer.pairs()}.")
        else -> "Il numero di note è giusto, ma non la loro distanza."
    }
    val fast = if (answer.count { it == Figure.EIGHTHS } == 1) "Le due note veloci erano" else "Le coppie veloci erano"
    return Feedback(
        false, "Non ancora", "$text $fast ${answer.pairs()}.",
        tapsScore(taps), bar.play(answer), "I tuoi tocchi", "Con il clic",
    )
}

private fun PullQuestion.checkPull(given: Any): Feedback {
    val goalName = if (goal % 7 == 0) "a casa" else "verso ${names.withArticle(Degree.at(goal))}"
    val text = "Era ${names.withArticle(degree)}, che tende a ${if (answer == Option.UP) "salire" else "scendere"} $goalName."
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(
        false, if (answer == Option.UP) "Voleva salire" else "Voleva scendere", "$text Senti come si ferma.",
        note, resolution, "La nota", "Dove si ferma",
    )
}

private fun ChangedQuestion.checkChanged(given: Int): Feedback {
    val before = names.withArticle(Degree.at(first[answer]))
    val after = names.withArticle(Degree.at(second[answer]))
    val text = "Prima era $before, poi $after."
    if (given == answer) return Feedback(true, RIGHT, text)
    val which = if (answer == first.lastIndex) "l’ultima" else "la ${ORDINALS[answer]}"
    return Feedback(false, "Cambiava $which nota", text, play(0), play(1), "La prima", "La seconda")
}

private fun MissingQuestion.checkMissing(given: Degree): Feedback {
    val i = steps.indexOf(answer.step)
    val text = "Tra ${names.withArticle(Degree.at(steps[i - 1]))} e ${names.withArticle(Degree.at(steps[i + 1]))} c’era un salto."
    if (given == answer) return Feedback(true, "Giusto, mancava ${names.withArticle(answer)}!", text)
    return Feedback(
        false, "Mancava ${names.withArticle(answer)}", "$text Senti dove la scala salta un gradino.",
        without(given), without(answer), "Senza ${names.withArticle(given)}", "Senza ${names.withArticle(answer)}",
    )
}

private fun WiderQuestion.checkWider(given: Any): Feedback {
    val text = "Il primo è ${intervals[0].indefinite}, il secondo ${intervals[1].indefinite}."
    if (given == answer) return Feedback(true, RIGHT, text)
    // Dalla stessa nota si sente subito quale arriva più lontano.
    val (mine, right) = if (answer == Option.FIRST) 1 to 0 else 0 to 1
    return Feedback(
        false, "Era più ampio ${answer.label.lowercase()}", "$text Ascoltali dalla stessa nota.",
        play(mine, starts[0]), play(right, starts[0]), Option.of(exercise)!![mine].label, answer.label,
    )
}

/** «È la distanza dall’1 al 5.» In discesa i due gradi si scambiano. */
private fun Interval.inScale(up: Boolean): String {
    if (this == Interval.OCTAVE) return "È la distanza da una casa all’altra."
    val high = if (to.step < from.step) " in alto" else ""
    return if (up) "È la distanza ${names.from(from)} ${names.to(to)}$high." else "È la distanza ${names.from(to)}$high ${names.to(from)}."
}

private fun IsolatedIntervalQuestion.checkInterval(given: Interval): Feedback {
    if (given == answer) return Feedback(true, "Giusto, è ${answer.indefinite}!", answer.inScale(up))
    // La nota data non è nel disegno: lì si accende solo la prima.
    val mine = listOf(0, null)
    return Feedback(
        false, "Era ${answer.indefinite}", "È ${answer.compare(given)}. ${answer.inScale(up)}",
        if (together) split(given, mine) else play(given, mine), if (together) split(answer) else play(answer), given.label, answer.label,
    )
}

private val NUMBERS = listOf("due", "tre", "quattro", "cinque", "sei", "sette", "otto")
private val FAMILIES = listOf("una seconda", "una terza", "una quarta", "una quinta", "una sesta", "una settima", "un’ottava")

private fun KeyIntervalQuestion.checkInterval(given: Interval): Feedback {
    fun high(step: Int) = if (step == 7) " in alto" else ""
    val number = abs(to - from) + 1
    val count = "${names.from(Degree.at(from)).cap()}${high(from)} ${names.to(Degree.at(to))}${high(to)} si contano ${NUMBERS[number - 2]} gradini"
    if (given == answer) return Feedback(true, "Giusto, è ${answer.indefinite}!", "$count.")
    // Se il numero è giusto resta da sentire se è maggiore o minore.
    val quality = if (given.number == number) " È ${answer.compare(given)}." else ""
    val first = tonic + scale(from)
    val second = first + if (to > from) given.semitones else -given.semitones
    return Feedback(
        false, "Era ${answer.indefinite}", "$count, compresi i due estremi: è ${FAMILIES[number - 2]}.$quality",
        melody(listOf(first, second), cues = listOf(from, null)), walk(tonic, from, to), given.label, "${answer.label}, a passi",
    )
}

private fun FindIntervalQuestion.checkFindInterval(given: Int): Feedback {
    if (given == answer) return Feedback(true, RIGHT, target.inScale(up))
    val chosen = candidates[given]
    return Feedback(
        // «La seconda» e «la terza» sono anche nomi di intervalli: le coppie si chiamano per numero.
        false, "Era la coppia ${answer + 1}", "La coppia ${given + 1} era ${chosen.indefinite}, ${chosen.compare(target)}.",
        candidate(given), candidate(answer), "Coppia ${given + 1}", "Coppia ${answer + 1}",
    )
}

private fun ChordQualityQuestion.checkQuality(given: Any): Feedback {
    val third = if (answer == Option.MAJOR) Interval.MAJOR_THIRD else Interval.MINOR_THIRD
    val text = "Sopra la nota di base c’è ${third.indefinite}."
    if (given == answer) return Feedback(true, "Giusto, è ${answer.label.lowercase()}!", text)
    val where = if (answer == Option.MAJOR) "più alta" else "più bassa"
    val other = if (answer == Option.MAJOR) Option.MINOR else Option.MAJOR
    return Feedback(
        false, "Era ${answer.label.lowercase()}", "Cambia una nota sola, la terza: qui è mezzo tono $where. $text",
        split(other, lit = false), split(answer), other.label, answer.label,
    )
}

private fun VoiceQuestion.checkVoice(given: Any): Feedback {
    val (name, short) = if (voice == Voice.TOP) "La voce alta" to "Solo la voce alta" else "Il basso" to "Solo il basso"
    val (first, second) = notes
    fun moves(from: Int, to: Int) = if (to > from) "sale" else if (to < from) "scende" else "resta fermo"
    val text = if (first == second) {
        "$name ripete la stessa nota."
    } else {
        "$name ${moves(first, second)} di ${Interval.of(second - first).indefinite}."
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    // Chi sbaglia spesso ha seguito l'altra voce.
    val (a, b) = notes(if (voice == Voice.TOP) Voice.BASS else Voice.TOP)
    val followed = if (b > a) Option.UP else if (b < a) Option.DOWN else Option.STILL
    val hint = if (given != followed) "" else if (voice == Voice.TOP) " È il basso che ${moves(a, b)}." else " È la voce alta che ${if (a == b) "resta ferma" else moves(a, b)}."
    return Feedback(false, "Era «${answer.label.lowercase()}»", "$text$hint Ora ${if (voice == Voice.TOP) "senti solo la voce alta" else "senti solo il basso"}.", sound, alone, "Gli accordi", short)
}

/** Che effetto fa un accordo dentro la tonalità. */
private val Harmony.effect
    get() = when (this) {
        Harmony.TONIC, Harmony.MINOR_TONIC -> "è casa, l’accordo di riposo"
        Harmony.SUBDOMINANT, Harmony.MINOR_SUBDOMINANT -> "si allontana da casa, senza fretta di tornarci"
        Harmony.DOMINANT -> "è in tensione e vuole tornare a casa"
        Harmony.SUPERTONIC -> "è minore e di solito prepara il V"
        Harmony.SUBMEDIANT -> "è minore: somiglia a casa, ma più scuro"
        Harmony.MINOR_SUBMEDIANT -> "è maggiore: porta luce in una tonalità minore"
        Harmony.MINOR_SUBTONIC -> "è maggiore e sta un passo sotto casa, dove tende a salire"
    }

private fun ChordQuestion.checkChord(given: Harmony): Feedback {
    val effect = "L’accordo ${answer.label} ${answer.effect}."
    if (given == answer) return Feedback(true, "Giusto, è ${answer.withArticle}!", effect)
    return Feedback(
        false, "Era ${answer.withArticle}", "Il basso era ${names.withArticle(answer.root)}, non ${names.withArticle(given.root)}. $effect",
        withBass(Voicing.close(given)), withBass(chord), "Accordo ${given.label}", "Accordo ${answer.label}",
    )
}

private fun ProgressionQuestion.checkProgression(given: List<Harmony>): Feedback {
    val all = answer.joinToString("–") { if (bassOnly) names.short(it.root) else it.label }
    val wrong = answer.indices.filter { given[it] != answer[it] }
    if (wrong.isEmpty()) return Feedback(true, RIGHT, if (bassOnly) "Il basso fa $all." else "Il giro è $all.")
    val i = wrong.first()
    val detail = if (bassOnly) {
        "La ${ORDINALS[i]} nota del basso era ${names.withArticle(answer[i].root)}, non ${names.withArticle(given[i].root)}."
    } else {
        "Il ${BEATS[i]} accordo era ${answer[i].label}, non ${given[i].label}: il basso stava ${names.on(answer[i].root)}."
    }
    val rest = if (wrong.size > 1) " In tutto era $all." else " Il resto è giusto."
    val mine = replaced(given)
    return Feedback(
        false, if (wrong.size == 1) "Quasi" else "Riascolta la differenza", detail + rest,
        if (bassOnly) bassLine(mine) else play(mine), if (bassOnly) bassLine(chords) else play(chords),
    )
}

private fun ModeQuestion.checkMode(given: Option): Feedback {
    val minor = answer == Option.MINOR
    val text = if (minor) "Il 3 è mezzo tono più basso che in maggiore: tutto suona più scuro." else "Il 3 è mezzo tono più alto che in minore: tutto suona più luminoso."
    if (given == answer) return Feedback(true, "Giusto, è ${answer.label.lowercase()}!", text)
    return Feedback(
        false, "Era ${answer.label.lowercase()}", "$text Ascolta la stessa musica nei due modi.",
        play(given), play(answer), given.label, answer.label,
    )
}

private fun ChordTypeQuestion.checkType(given: ChordType): Feedback {
    val text = "${answer.withArticle.cap()} ${answer.description}."
    if (given == answer) return Feedback(true, "Giusto, è ${answer.label.lowercase()}!", text)
    val same = given.notes.zip(answer.notes).count { (a, b) -> a == b }
    val difference = when {
        given.notes.size != answer.notes.size && same == 3 -> " Le prime tre note sono uguali: cambia solo la quarta."
        given.notes.size == answer.notes.size && same == given.notes.size - 1 -> " Cambia una nota sola."
        else -> ""
    }
    return Feedback(false, "Era ${answer.withArticle}", text + difference, split(given), split(answer), given.label, answer.label)
}

private fun InversionQuestion.checkInversion(given: Option): Feedback {
    val text = when (answer) {
        Option.ROOT -> "Al basso c’è la nota che dà il nome all’accordo: suona fermo e stabile."
        Option.THIRD -> "Al basso c’è la terza: l’accordo è più leggero e vuole muoversi."
        else -> "Al basso c’è la quinta: l’accordo sembra restare in bilico."
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(
        false, "Al basso c’era la ${answer.label.lowercase()}", "$text Le note sopra sono sempre le stesse.",
        withBass(given), withBass(answer), "Con la ${given.label.lowercase()}", "Con la ${answer.label.lowercase()}",
    )
}

private fun CompleteQuestion.checkComplete(given: Harmony): Feedback {
    val chord = chords[missing]
    val all = chords.joinToString("–") { it.harmony.label }
    val inverted = "al basso c’era ${names.withArticle(chord.bassDegree)}, la sua terza"
    if (given == answer) {
        return Feedback(true, "Giusto, è ${answer.withArticle}!", if (chord.inversion > 0) "È un rivolto: $inverted." else "Il giro è $all.")
    }
    val bass = when {
        chord.inversion > 0 -> "Era un rivolto: $inverted."
        given.root == answer.root -> ""
        else -> "Il basso stava ${names.on(answer.root)}, non ${names.on(given.root)}."
    }
    return Feedback(
        false, "Era ${answer.withArticle}", "$bass L’accordo ${answer.label} ${answer.effect}.".trim(),
        play(given), play(answer), "Con ${given.label}", "Con ${answer.label}",
    )
}

private fun OutsideQuestion.checkOutside(given: Any): Feedback {
    val place = "tra ${names.withArticle(stranger.lower)} e ${names.withArticle(stranger.upper)}"
    val which = if (outside.size == 1) "Era" else "La ${ORDINALS[index]} nota era"
    val outsideText = "$which ${stranger.withArticle}, che sta $place."
    if (given == answer) return Feedback(true, RIGHT, if (answer == Option.OUTSIDE) outsideText else "Ogni nota sta su un gradino della scala.")
    return if (answer == Option.OUTSIDE) {
        Feedback(false, "Era fuori dalla scala", "$outsideText Ascolta come sarebbe nella scala.", play(Option.INSIDE), play(answer), "Nella scala", "Fuori scala")
    } else {
        Feedback(
            false, "Era nella scala", "Ogni nota sta su un gradino della scala. Ascolta come sarebbe con una nota fuori.",
            play(Option.OUTSIDE), play(answer), "Fuori scala", "Nella scala",
        )
    }
}

private fun ChromaticQuestion.checkChromatic(given: Chromatic): Feedback {
    val text = "Sta tra ${names.withArticle(answer.lower)} e ${names.withArticle(answer.upper)}."
    if (given == answer) return Feedback(true, "Giusto, è ${answer.withArticle}!", text)
    return Feedback(
        false, "Era ${answer.withArticle}", "$text Ascolta i due gradini e la nota in mezzo.",
        between(given), between(answer), given.label, answer.label,
    )
}

private fun KeyChangeQuestion.checkKeyChange(given: Any): Feedback {
    val changed = answer == Option.NEW_KEY
    val text = if (changed) {
        "La casa nuova sta ${Interval.of(path.shift).indefinite} più in ${if (path.shift > 0) "alto" else "basso"}."
    } else {
        "La musica si riposa sulla stessa nota da cui era partita."
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(
        false, if (changed) "La casa era cambiata" else "La casa era la stessa", "$text Confronta le due case.",
        path.oldHome, path.newHome, "Casa all’inizio", "Casa alla fine",
    )
}

private fun NewKeyQuestion.checkNewKey(given: Degree): Feedback {
    val color = if (path.mode == Mode.MINOR) " e la tonalità è diventata minore" else ""
    val text = "La casa nuova sta dove prima c’era ${names.withArticle(answer)}$color."
    if (given == answer) return Feedback(true, "Giusto, ${names.on(answer)}!", text)
    return Feedback(
        false, "Era ${names.on(answer)}", "$text Senti quanti passi ci sono dalla casa vecchia.",
        climb(given), climb(answer), "Fino ${names.to(given)}", "Fino ${names.to(answer)}",
    )
}

private fun ChangedBarQuestion.checkChangedBar(given: Int): Feedback {
    val note = changed.indices.first { changed[it] != first[answer][it] }
    val before = names.withArticle(Degree.at(first[answer][note].step))
    val after = names.withArticle(Degree.at(changed[note].step))
    val text = "Nella ${ORDINALS[answer]} battuta $before è diventato $after."
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(false, "Cambiava la ${ORDINALS[answer]} battuta", "$text Ascolta solo quella.", bar(0), bar(1), "La prima volta", "La seconda")
}

private fun TranscribeQuestion.checkTranscribe(given: List<Degree>): Feedback {
    if (given == answer) return Feedback(true, RIGHT, "Hai trascritto «${fragment.tune.title}».")
    return compareSequences(given, answer, play(given), play(answer)).let { it.copy(text = "${it.text} Il brano è «${fragment.tune.title}».") }
}

internal fun String.cap() = replaceFirstChar { it.uppercase() }
