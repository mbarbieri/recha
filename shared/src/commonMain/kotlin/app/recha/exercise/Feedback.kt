package app.recha.exercise

import app.recha.music.BEATS_PER_BAR
import app.recha.music.BluesChord
import app.recha.music.BluesNote
import app.recha.music.Cell
import app.recha.music.ChordType
import app.recha.music.Chromatic
import app.recha.music.Degree
import app.recha.music.DegreeNames
import app.recha.music.Figure
import app.recha.music.GuitarKey
import app.recha.music.GuitarMode
import app.recha.music.Harmony
import app.recha.music.Held
import app.recha.music.Interval
import app.recha.music.LoopSong
import app.recha.music.Meter
import app.recha.music.Mode
import app.recha.music.Position
import app.recha.music.Rhythm
import app.recha.music.Score
import app.recha.music.Voice
import app.recha.music.Voicing
import app.recha.music.beats
import app.recha.music.held
import app.recha.music.melody
import app.recha.music.onsets
import app.recha.music.scale
import app.recha.music.walk
import app.recha.music.walkHome
import app.recha.text.midSentence
import app.recha.text.tr
import kotlin.math.abs
import kotlin.math.roundToInt

/** Commento a una risposta. Dopo un errore [mine] e [right] permettono di riascoltare la differenza. */
data class Feedback(
    val correct: Boolean,
    val title: String,
    val text: String,
    val mine: Score? = null,
    val right: Score? = null,
    val mineLabel: String = tr("La tua", "Yours"),
    val rightLabel: String = tr("Quella giusta", "The right one"),
    /** I due ritmi come strisce, con blocchi lunghi quanto le note: la differenza si vede anche senza leggere le figure. */
    val mineStrip: Strip? = null,
    val rightStrip: Strip? = null,
    /** I due giri di accordi, da vedere mentre si riascoltano. I loro cue partono da [chordsFrom]. */
    val mineChords: List<Harmony>? = null,
    val rightChords: List<Harmony>? = null,
    val chordsFrom: Int = 0,
    /** Alla chitarra i giri si leggono con i nomi degli accordi in questa tonalità. */
    val chordKey: GuitarKey? = null,
    /** I power chord non sono né maggiori né minori: si vedono solo le fondamentali. */
    val mineRoots: List<BluesNote>? = null,
    val rightRoots: List<BluesNote>? = null,
    /** Una canzone in cui si sente il giro. */
    val song: LoopSong? = null,
    /** Ciò che si ascolta dopo una risposta giusta: dove arriva l'accordo. */
    val arrival: Score? = null,
)

/** [beats] è la lunghezza di tutta la striscia. */
data class Strip(val beats: Int, val notes: List<Held>)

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
    is SingDegreeQuestion -> checkSung(given as Double)
    is InTuneQuestion -> checkTuning(given)
    is ContinueQuestion -> checkEnd(given)
    is NumberQuestion -> checkNumber(given as Degree)
    is RebuildQuestion -> {
        @Suppress("UNCHECKED_CAST")
        checkSequence(given as List<Degree>)
    }
    is StepQuestion -> checkStep(given)
    is RhythmQuestion -> checkRhythm((given as List<*>).filterIsInstance<Figure>())
    is ComposeQuestion -> checkCompose((given as List<*>).filterIsInstance<Figure>())
    is MeterQuestion -> checkMeter(given as Option)
    is LengthQuestion -> checkLength(given as Int)
    is CellsQuestion -> checkCells((given as List<*>).filterIsInstance<Cell>())
    is GroupQuestion -> if (exercise == Exercise.SPLIT) checkSplit(given as Cell) else checkGroup(given as Cell)
    is CompoundQuestion -> checkCompound(given as Option)
    is TapMetersQuestion -> checkRepeat((given as List<*>).filterIsInstance<Long>(), answer, setOf(bar.meter.plain), bar.meter.confusable, bar::play)
    is OffbeatQuestion -> checkOffbeat(given as Option)
    is SyncopationQuestion -> checkSyncopation((given as List<*>).filterIsInstance<Cell>())
    is TapGroupsQuestion -> checkRepeat((given as List<*>).filterIsInstance<Long>(), answer, setOf(Cell.QUARTER, Cell.EIGHTHS), Cell.ONE_BEAT_BARS, bar::play)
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
    is ChordNoteQuestion -> checkChordNote(given as Option)
    is ProgressionQuestion -> checkProgression((given as List<*>).filterIsInstance<Harmony>())
    is ModeQuestion -> checkMode(given as Option)
    is ChordTypeQuestion -> checkType(given as ChordType)
    is InversionQuestion -> checkInversion(given as Option)
    is EndingQuestion -> checkEnding(given as Option)
    is CompleteQuestion -> checkComplete(given as Harmony)
    is LoopQuestion -> checkLoop((given as List<*>).filterIsInstance<Harmony>())
    is LoopStartQuestion -> checkStart(given as Harmony)
    is NewChordQuestion -> checkNewChord(given as Harmony)
    is GuitarChordQuestion -> checkGuitarChord(given as Harmony)
    is GuitarLoopQuestion -> checkGuitarLoop((given as List<*>).filterIsInstance<Harmony>())
    is PowerChordQuestion -> checkPower((given as List<*>).filterIsInstance<Int>())
    is DominantQuestion -> checkDominant(given as Harmony)
    is ArrivalQuestion -> checkArrival(given as Harmony)
    is MissingChordQuestion -> checkMissingChord(given as Harmony)
    is WriteLoopQuestion -> checkWritten((given as List<*>).filterIsInstance<Harmony>())
    is OutsideQuestion -> checkOutside(given)
    is ChromaticQuestion -> checkChromatic(given as Chromatic)
    is KeyChangeQuestion -> checkKeyChange(given)
    is NewKeyQuestion -> checkNewKey(given as Degree)
    is ChangedBarQuestion -> checkChangedBar(given as Int)
    is TranscribeQuestion -> checkTranscribe((given as List<*>).filterIsInstance<Degree>())
    is SeventhQuestion -> checkSeventh(given)
    is SusQuestion -> checkSus(given as Option)
    is BluesChordQuestion -> checkBluesChord(given as BluesChord)
    is TwelveBarQuestion -> checkTwelveBars(given as Int)
    is FindNoteQuestion -> checkFindNote(given as Position)
    is BlueNoteQuestion -> checkBlueNote(given)
    is PentatonicQuestion -> checkPentatonic(given)
    is BluesScaleQuestion -> checkBluesScale(given)
    is BendingQuestion -> checkBending(given)
    is GuitarModeQuestion -> checkGuitarMode(given as GuitarMode)
    is LickQuestion -> checkLick((given as List<*>).filterIsInstance<Position>())
}

internal val RIGHT get() = tr("Giusto!", "Correct!")
internal val ORDINALS get() = listOf(tr("prima", "first"), tr("seconda", "second"), tr("terza", "third"), tr("quarta", "fourth"), tr("quinta", "fifth"), tr("sesta", "sixth"), tr("settima", "seventh"), tr("ottava", "eighth"))

private fun SameQuestion.checkSame(given: Any): Feedback {
    val higher = if (second > first) tr("più alta", "higher") else tr("più bassa", "lower")
    if (given == answer) return Feedback(true, RIGHT, if (first == second) tr("Le due note sono identiche.", "The two notes are identical.") else tr("La seconda è $higher.", "The second is $higher."))
    val real = melody(listOf(first, second), 1.0)
    return if (first == second) {
        val other = if (first + distance in RANGE) first + distance else first - distance
        Feedback(
            false, tr("Erano uguali", "They were the same"), tr("Le due note sono identiche: tra loro non c’è nessuna differenza.", "The two notes are identical: there’s no gap at all between them."),
            melody(listOf(first, other), 1.0, listOf(null, null)), real, tr("Due diverse", "Two different ones"), tr("Le due note", "The two notes"),
        )
    } else {
        val little = if (distance <= 2) tr("un po’ ", "a little ") else ""
        Feedback(
            false, tr("Erano diverse", "They were different"), tr("La seconda è $little$higher. Ascolta la differenza.", "The second is $little$higher. Listen for the gap."),
            melody(listOf(first, first), 1.0, listOf(null, null)), real, tr("Due uguali", "Two the same"), tr("Le due note", "The two notes"),
        )
    }
}

private fun DirectionQuestion.checkDirection(given: Any): Feedback {
    val up = second > first
    if (given == answer) return Feedback(true, RIGHT, if (up) tr("La seconda nota è più alta.", "The second note is higher.") else tr("La seconda nota è più bassa.", "The second note is lower."))
    // Le note intermedie, a passi di un tono, rendono evidente la direzione.
    val between = if (up) (first + 2 until second step 2) else (first - 2 downTo second + 1 step 2)
    val notes = listOf(first) + between + second
    val cues = listOf(0) + between.map { null } + 1
    val text = tr("Qui il suono ${if (up) "sale" else "scende"}", "Here the sound goes ${if (up) "up" else "down"}") +
        if (notes.size > 2) tr(": segui i passi dalla prima alla seconda.", ": follow the steps from the first note to the second.") else tr(", di un passo piccolissimo.", ", by a tiny step.")
    return Feedback(
        false, tr("Era «${answer.label.midSentence()}»", "It was “${answer.label.midSentence()}”"), text,
        melody(listOf(second, first), cues = listOf(null, null)), melody(notes, if (notes.size > 2) 0.4 else 1.0, cues),
    )
}

private fun MemoryQuestion.checkMemory(given: Any): Feedback {
    val present = answer == Option.YES
    val nearest = notes.minBy { abs(it - probe) }
    val index = notes.indexOf(nearest)
    if (given == answer) return Feedback(true, RIGHT, if (present) tr("Era la ${ORDINALS[index]} nota.", "It was the ${ORDINALS[index]} note.") else tr("Nella melodia non c’era.", "It wasn’t in the melody."))
    val single = melody(listOf(probe), 1.0, listOf(notes.size))
    return if (present) {
        Feedback(false, tr("C’era", "It was there"), tr("Era la ${ORDINALS[index]} nota della melodia.", "It was the ${ORDINALS[index]} note of the melody."), single, melody(notes), tr("La nota", "The note"), tr("La melodia", "The melody"))
    } else {
        val where = if (nearest < probe) tr("più bassa", "lower") else tr("più alta", "higher")
        Feedback(
            false, tr("Non c’era", "It wasn’t there"), tr("Nella melodia c’era una nota vicina, ma $where: la ${ORDINALS[index]}.", "The melody had a note close to it, but $where: the ${ORDINALS[index]} one."),
            single, melody(notes).then(melody(listOf(nearest), 1.0, listOf(index)), 0.6), tr("La nota", "The note"), tr("La melodia", "The melody"),
        )
    }
}

private fun MelodyQuestion.checkMelody(given: Any): Feedback {
    val i = first.indices.firstOrNull { first[it] != second[it] }
    val change = i?.let { tr("Cambia ${if (it == first.lastIndex) "l’ultima" else "la ${ORDINALS[it]}"} nota.", "The ${if (it == first.lastIndex) "last" else ORDINALS[it]} note changes.") }
    if (given == answer) return Feedback(true, RIGHT, change ?: tr("Sono identiche, nota per nota.", "They’re identical, note for note."))
    if (i == null) return Feedback(false, tr("Erano uguali", "They were the same"), tr("Sono identiche, nota per nota.", "They’re identical, note for note."), play(0), play(1), tr("La prima", "The first"), tr("La seconda", "The second"))
    // Solo il punto che cambia, con una nota di contesto.
    val from = (i - 1).coerceAtLeast(0)
    val until = if (i == 0) 2 else i + 1
    return Feedback(false, tr("Erano diverse", "They were different"), change!!, play(0, from, until), play(1, from, until), tr("La prima", "The first"), tr("La seconda", "The second"))
}

private fun BeatQuestion.checkBeat(given: Any): Feedback {
    val on = answer == Option.ON_TIME
    val text = when {
        on -> tr("Il clic cade insieme alla musica.", "The click lands together with the music.")
        offset < 0 -> tr("Il clic arriva un po’ prima della musica.", "The click comes a little before the music.")
        else -> tr("Il clic arriva un po’ dopo la musica.", "The click comes a little after the music.")
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(
        false, tr("Era ${answer.label.midSentence()}", "It was ${answer.label.midSentence()}"), tr("$text Senti la differenza.", "$text Listen to the difference."),
        play(2, 1, levelOffset), play(2, 1, 0.0), tr("Fuori tempo", "Off the beat"), tr("A tempo", "On the beat"),
    )
}

/** Conta la regolarità, non l'istante esatto: schermo e audio dei telefoni hanno ritardi propri. */
private fun TapQuestion.checkTaps(taps: List<Long>): Feedback {
    val intervals = taps.zipWithNext { a, b -> (b - a) / 1000.0 }
    val mean = intervals.average()
    val variation = intervals.map { abs(it - mean) }.average() / mean
    val speed = tune.beat / mean
    if (variation < 0.10 && speed in 0.92..1.08) return Feedback(true, RIGHT, tr("Tieni bene il tempo.", "You keep time well."))
    val half = intervals.size / 2
    val drift = intervals.take(half).average() / intervals.takeLast(half).average()
    val text = when {
        variation < 0.15 && speed in 1.8..2.2 -> tr("Hai battuto due volte per ogni pulsazione.", "You tapped twice on every beat.")
        variation < 0.15 && speed in 0.45..0.55 -> tr("Hai battuto una volta ogni due pulsazioni.", "You tapped once every two beats.")
        drift > 1.08 -> tr("Hai accelerato verso la fine.", "You sped up toward the end.")
        drift < 0.92 -> tr("Hai rallentato verso la fine.", "You slowed down toward the end.")
        variation >= 0.10 -> tr("I tocchi non erano regolari.", "Your taps weren’t even.")
        speed > 1 -> tr("Hai battuto più veloce della musica.", "You tapped faster than the music.")
        else -> tr("Hai battuto più lento della musica.", "You tapped slower than the music.")
    }
    return Feedback(
        false, tr("Non ancora a tempo", "Not on the beat yet"), tr("$text Segui il basso.", "$text Follow the bass."),
        tapsScore(taps.takeLast(8)), tune.score(2).with(tune.clicks(0, 8)), tr("I tuoi tocchi", "Your taps"), tr("Con il clic", "With the click"),
    )
}

private fun ResolvedQuestion.checkResolved(given: Any): Feedback {
    val home = answer == Option.RESOLVED
    if (given == answer) return Feedback(true, RIGHT, if (home) tr("L’ultima nota è quella di casa.", "The last note is home.") else tr("Manca ancora un passo per arrivare a casa.", "It’s still one move away from home."))
    val ending = steps.takeLast(3)
    return if (home) {
        val before = if (suspendedOn == 3) 2 else 0
        Feedback(
            false, tr("Era tornata a casa", "It had come home"), tr("L’ultima nota era già quella di riposo: non doveva più muoversi.", "The last note was already the resting note: it didn’t need to move any more."),
            play(ending.dropLast(2) + before + suspendedOn), play(ending), tr("Se fosse sospesa", "If it were hanging"), tr("Il finale", "The ending"),
        )
    } else {
        // Dal 4 si torna a casa passando per 3 e 2.
        val resolution = if (suspendedOn == 3) listOf(2, 1, 0) else listOf(0)
        Feedback(
            false, tr("Era sospesa", "It was hanging"), tr("Mancava un passo. Senti come si ferma, ora?", "One move was missing. Hear how it settles now?"),
            play(ending), play(ending + resolution), tr("Il finale", "The ending"), tr("Fino a casa", "All the way home"),
        )
    }
}

private fun FindHomeQuestion.checkFindHome(given: Int): Feedback {
    if (given == answer) return Feedback(true, RIGHT, tr("Qui la melodia può riposare.", "Here the melody can rest."))
    val path = walk(tonic, choices[given], 0).let { score ->
        Score(score.events.mapIndexed { i, e -> e.copy(cue = if (i == 0) given else if (i == score.events.lastIndex) answer else null) })
    }
    return Feedback(
        false, tr("La nota di casa era la ${ORDINALS[answer]}", "Home was the ${ORDINALS[answer]} one"), tr("La nota che hai scelto vuole ancora muoversi. Senti dove si ferma.", "The note you chose still wants to move. Listen to where it settles."),
        choice(given), path, tr("La tua", "Yours"), tr("Fino a casa", "All the way home"),
    )
}

private fun HomeOrNotQuestion.checkHome(given: Any): Feedback {
    val upper = step >= 6
    if (given == answer) {
        val text = if (answer == Option.NOT_HOME) tr("Questa nota vuole ancora muoversi.", "This note still wants to move.") else if (upper) tr("È la nota di casa, un’ottava più in alto.", "It’s home, an octave higher.") else tr("Sei a casa.", "You’re home.")
        return Feedback(true, RIGHT, text)
    }
    return if (answer == Option.HOME) {
        val octave = if (upper) tr(" Era la nota di casa, un’ottava più in alto.", " It was home an octave higher.") else ""
        Feedback(false, tr("Era la nota di casa", "It was home"), tr("Questa nota non doveva più muoversi.$octave", "This note didn’t need to move any more.$octave"), note, inKey, tr("La nota", "The note"), tr("Dopo gli accordi", "After the chords"))
    } else {
        Feedback(false, tr("Non era la nota di casa", "It wasn’t home"), tr("Questa nota vuole ancora muoversi. Senti dove arriva.", "This note still wants to move. Listen to where it ends up."), note, walkHome, tr("La nota", "The note"), tr("Fino a casa", "All the way home"))
    }
}

private fun SingQuestion.checkSing(given: Double): Feedback {
    val distance = distance(given)
    if (abs(distance) <= 0.5) return Feedback(true, RIGHT, tr("Hai cantato la nota di casa.", "You sang home."))
    val much = if (abs(distance) < 1.5) tr("un po’ ", "a little ") else ""
    val where = if (distance > 0) tr("alto", "high") else tr("basso", "low")
    return Feedback(
        false, tr("Non era ancora la nota di casa", "Not home yet"), tr("Hai cantato ${much}più in $where.", "You sang ${much}too $where."),
        melody(listOf(tonic + distance.roundToInt()), 1.2, listOf(null)), home, tr("La tua", "Yours"), tr("Nota di casa", "Home"),
    )
}

private fun ShapeQuestion.checkShape(given: Shape): Feedback {
    if (given == answer) {
        val text = when (answer) {
            Shape.UP -> tr("Ogni nota è più alta della precedente.", "Each note is higher than the one before.")
            Shape.DOWN -> tr("Ogni nota è più bassa della precedente.", "Each note is lower than the one before.")
            Shape.UP_DOWN -> tr("La nota più alta è quella in mezzo.", "The highest note is the middle one.")
            Shape.DOWN_UP -> tr("La nota più bassa è quella in mezzo.", "The lowest note is the middle one.")
        }
        return Feedback(true, tr("Giusto!", "Correct!"), text)
    }
    fun many(direction: Int) = if (direction > 0) tr("salgono", "go up") else tr("scendono", "go down")
    fun one(direction: Int) = if (direction > 0) tr("sale", "goes up") else tr("scende", "goes down")
    val text = when {
        given.first == answer.first ->
            tr("Le prime due note ${many(answer.first)} in entrambe. La differenza è l’ultima: qui ${one(answer.second)}.", "The first two notes ${many(answer.first)} in both. The difference is the last one: here it ${one(answer.second)}.")
        given.second == answer.second ->
            tr("La fine è uguale. La differenza è all’inizio: qui la seconda nota ${one(answer.first)}.", "The ending is the same. The difference is at the start: here the second note ${one(answer.first)}.")
        answer.first == answer.second -> tr("È il contrario: qui la melodia ${one(answer.first)} sempre.", "It’s the opposite: here the melody always ${one(answer.first)}.")
        else ->
            tr("È il contrario: qui la seconda nota ${one(answer.first)} e la terza ${one(answer.second)}.", "It’s the opposite: here the second note ${one(answer.first)} and the third ${one(answer.second)}.")
    }
    return Feedback(false, tr("Era «${answer.label.midSentence()}»", "It was “${answer.label.midSentence()}”"), text, melody(notesFor(given)), melody(notes))
}

private val COUNT get() = listOf(tr("nessun", "no"), tr("un", "one"), tr("due", "two"), tr("tre", "three"), tr("quattro", "four"))

/** Quanti passi separano un grado dalla casa più vicina: dal 6 e dal 7 si sale. */
private val Degree.stepsHome get() = abs(homeStep - step)

private fun stepsHome(degree: Degree): String {
    val up = if (degree.homeStep == 7) tr(" in su", " up") else ""
    return when (val steps = degree.stepsHome) {
        0 -> tr("non serve nessun passo", "you don’t need to move at all")
        1 -> tr("basta un passo$up per arrivare a casa", "it takes one step$up to get home")
        2 -> tr("bastano due passi$up per arrivare a casa", "it takes two steps$up to get home")
        else -> tr("servono ${COUNT[steps]} passi per arrivare a casa", "it takes ${COUNT[steps]} steps to get home")
    }
}

/** Confronta due gradi diversi da casa: «Dal 3 bastano due passi per arrivare a casa, dal 5 ne servono quattro.» */
private fun compareSteps(low: Degree, high: Degree, names: DegreeNames): String {
    val steps = high.stepsHome
    // Se uno scende e l'altro sale, la direzione va detta per entrambi.
    val opposite = low.homeStep != high.homeStep
    val first = stepsHome(low).let { if (opposite) it.replace(tr(" per arrivare", " to get"), tr(" in giù per arrivare", " down to get")) else it }
    val verb = if (steps == 1) tr("ne basta uno", "it takes one") else if (opposite) tr("ne bastano due", "it takes two") else tr("ne servono ${COUNT[steps]}", "it takes ${COUNT[steps]}")
    return tr("${names.from(low).cap()} $first, ${names.from(high)} $verb${if (opposite) " in su" else ""}.", "${names.from(low).cap()} $first, ${names.from(high)} $verb${if (opposite) " up" else ""}.")
}

private fun NumberQuestion.checkNumber(given: Degree): Feedback {
    val names = mode.names
    if (given == answer) {
        val text = when (answer) {
            Degree.ONE -> tr("Sei a casa.", "You’re home.")
            Degree.TWO -> tr("Un passo sopra l’1.", "One step above home.")
            Degree.THREE -> tr("Due passi sopra l’1.", "Two steps above home.")
            Degree.FOUR -> tr("Tre passi sopra l’1.", "Three steps above home.")
            Degree.FIVE -> tr("Quattro passi sopra l’1.", "Four steps above home.")
            Degree.SIX -> tr("Salendo di due passi sei a casa.", "Go up two steps and you’re home.")
            Degree.SEVEN -> tr("Salendo di un passo sei a casa.", "Go up one step and you’re home.")
        } + if (scale(answer.step, mode) < answer.semitones) tr(" È mezzo tono più basso del ${DegreeNames.current.short(answer)} della scala maggiore.", " It’s a half step lower than the ${DegreeNames.current.short(answer)} of the major scale.") else ""
        return Feedback(true, tr("Giusto, è ${names.withArticle(answer)}!", "Correct, it’s ${names.withArticle(answer)}!"), text)
    }
    val pair = setOf(given, answer)
    val text = when {
        Degree.ONE !in pair -> {
            val (low, high) = pair.sorted()
            compareSteps(low, high, names)
        }
        answer == Degree.ONE ->
            tr("Questa nota era già quella di casa: non doveva più muoversi. ${names.from(given).cap()} ${stepsHome(given)}.", "This note was already home: it didn’t need to move any more. ${names.from(given).cap()} ${stepsHome(given)}.")
        else ->
            tr("Non era ancora la nota di casa. ${names.from(answer).cap()} ${stepsHome(answer)}.", "It wasn’t home yet. ${names.from(answer).cap()} ${stepsHome(answer)}.")
    }
    // Il 6 e il 7 si confrontano nell'ottava più vicina alla nota sentita, che può essere sotto casa.
    val homes = if (given.homeStep == 7) listOf(home - 12, home) else listOf(home)
    val givenHome = homes.minBy { abs(it + scale(given.step, mode) - home - scale(answer.step, mode)) }
    return Feedback(
        false, tr("Era ${names.withArticle(answer)}", "It was ${names.withArticle(answer)}"), text,
        mine = walkHome(givenHome, given, mode), right = walkHome(home, answer, mode),
    )
}

private fun RebuildQuestion.checkSequence(given: List<Degree>) = compareSequences(given, answer, play(given), play(answer), mode.names)

private fun compareSequences(given: List<Degree>, answer: List<Degree>, mine: Score, right: Score, names: DegreeNames = DegreeNames.current): Feedback {
    val wrong = answer.indices.filter { given[it] != answer[it] }
    if (wrong.isEmpty()) return Feedback(true, tr("Giusto!", "Correct!"), tr("Hai ricostruito ${answer.joinToString("–") { names.short(it) }}.", "You rebuilt ${answer.joinToString("–") { names.short(it) }}."))
    val where = if (wrong.first() == answer.lastIndex) tr("ultima", "last") else ORDINALS[wrong.first()]
    val article = if (where == tr("ultima", "last")) tr("L’", "The ") else tr("La ", "The ")
    val detail = tr("$article$where nota era ${names.withArticle(answer[wrong.first()])}, non ${names.withArticle(given[wrong.first()])}.", "The $where note was ${names.withArticle(answer[wrong.first()])}, not ${names.withArticle(given[wrong.first()])}.")
    val rest = when {
        wrong.size > 1 -> tr(" Era ${answer.joinToString("–") { names.short(it) }}.", " It was ${answer.joinToString("–") { names.short(it) }}.")
        answer.size == 2 -> tr(" L’altra è giusta.", " The other one is right.")
        else -> tr(" Le altre sono giuste.", " The others are right.")
    }
    return Feedback(false, if (wrong.size == 1) tr("Quasi", "Almost") else tr("Riascolta la differenza", "Listen to the difference"), detail + rest, mine, right)
}

private fun StepQuestion.checkStep(given: Any): Feedback {
    val between = abs(second - first) - 1
    val skipped = if (between == 1) tr("c’è un grado", "there’s one degree") else if (between == 2) tr("ci sono due gradi", "there are two degrees") else tr("ci sono tre gradi", "there are three degrees")
    if (given == answer) {
        return Feedback(true, RIGHT, if (between == 0) tr("Le due note sono su gradi vicini.", "The two notes are on neighboring degrees.") else tr("In mezzo $skipped.", "In between $skipped."))
    }
    fun pair(to: Int) = melody(listOf(note(first), note(to)), cues = listOf(null, null))
    val real = melody(listOf(note(first), note(second)))
    if (between == 0) {
        return Feedback(
            false, tr("Era un passo", "It was a step"), tr("Le due note sono su gradi vicini: in mezzo non ce n’è nessun altro.", "The two notes are on neighboring degrees: there’s nothing in between."),
            pair(first + leap), real, tr("Un salto", "A leap"), tr("Il passo", "The step"),
        )
    }
    // Si sentono anche i gradini scavalcati; nel disegno si accendono solo le due note della domanda.
    val path = walk(tonic, first, second).let { score ->
        Score(score.events.mapIndexed { i, e -> e.copy(cue = if (i == 0) 0 else if (i == score.events.lastIndex) 1 else null) })
    }
    return Feedback(
        false, tr("Era un salto", "It was a leap"), tr("In mezzo $skipped: ${if (between == 1) "ascoltalo" else "ascoltali"}.", "In between $skipped: listen to ${if (between == 1) "it" else "them"}."),
        pair(if (second > first) first + 1 else first - 1), path, tr("Un passo", "A step"), tr("Il salto, a passi", "The leap, in steps"),
    )
}

/** Per i battiti e per gli accordi di un giro, che nella sessione arrivano a cinque. */
private val BEATS get() = listOf(tr("primo", "first"), tr("secondo", "second"), tr("terzo", "third"), tr("quarto", "fourth"), tr("quinto", "fifth"))

/** Il primo battito in cui i due ritmi differiscono. */
private fun rhythmDifference(given: Rhythm, answer: Rhythm): String {
    val wrong = answer.indices.filter { given[it] != answer[it] }
    val first = if (answer[wrong.first()] == Figure.EIGHTHS) tr("c’erano due note, non una", "there were two notes, not one") else tr("c’era una nota sola, non due", "there was just one note, not two")
    val rest = when (wrong.size) {
        1 -> tr(" Il resto è giusto.", " The rest is right.")
        2 -> tr(" È diverso anche il ${BEATS[wrong[1]]}.", " The ${BEATS[wrong[1]]} is different too.")
        else -> tr(" Sono diversi anche altri battiti.", " Other beats are different too.")
    }
    return tr("Nel ${BEATS[wrong.first()]} battito $first.$rest", "On the ${BEATS[wrong.first()]} beat $first.$rest")
}

private fun Rhythm.pairs(): String {
    val beats = indices.filter { this[it] == Figure.EIGHTHS }.map { tr("nel ${BEATS[it]}", "the ${BEATS[it]}") }
    return listOf(beats.dropLast(1).joinToString(", "), beats.last()).filter { it.isNotEmpty() }.joinToString(tr(" e ", " and ")) + tr(" battito", " beat")
}

private fun RhythmQuestion.checkRhythm(given: Rhythm): Feedback {
    if (given == answer) {
        val text = when (answer.toSet().singleOrNull()) {
            Figure.QUARTER -> tr("Una nota per ogni battito.", "One note on every beat.")
            Figure.EIGHTHS -> tr("Due note per ogni battito.", "Two notes on every beat.")
            null -> tr("Due note ${answer.pairs()}.", "Two notes on ${answer.pairs()}.")
        }
        return Feedback(true, RIGHT, text)
    }
    val text = rhythmDifference(given, answer).replace(tr(" Il resto è giusto.", " The rest is right."), tr(" Il resto è uguale.", " The rest is the same."))
    return Feedback(false, tr("Era un altro ritmo", "It was another rhythm"), text, bar.play(given), bar.play(answer))
}

private fun ComposeQuestion.checkCompose(given: Rhythm): Feedback {
    if (given == answer) return Feedback(true, RIGHT, tr("Due note ${answer.pairs()}.", "Two notes on ${answer.pairs()}."))
    val title = if (answer.indices.count { given[it] != answer[it] } == 1) tr("Quasi", "Almost") else tr("Riascolta la differenza", "Listen to the difference")
    return Feedback(false, title, rhythmDifference(given, answer), bar.play(given), bar.play(answer))
}

private fun MeterQuestion.checkMeter(given: Option): Feedback {
    val again = if (tune.count == 3) tr("L’1 torna ogni tre battiti.", "The 1 comes back every three beats.") else tr("L’1 torna ogni quattro battiti.", "The 1 comes back every four beats.")
    if (given == answer) return Feedback(true, RIGHT, again)
    val count = if (given == Option.THREE) 3 else 4
    return Feedback(
        false, tr("Si contava in ${tune.count}", "The count was ${tune.count}"),
        again + tr(" Il clic più forte è l’1: contando fino a $count non cade insieme al basso.", " The louder click is the 1: counting to $count it doesn’t land with the bass."),
        tune.counted(count), tune.counted(tune.count), tr("Contando $count", "Counting $count"), tr("Contando ${tune.count}", "Counting ${tune.count}"),
    )
}

private fun LengthQuestion.checkLength(given: Int): Feedback {
    val name = Cell.lasting(answer).inSentence
    if (given == answer) return Feedback(true, RIGHT, tr("Era $name.", "It was $name."))
    val lasted = when (answer) {
        1 -> tr("È durata un battito: ha smesso sul secondo clic.", "It lasted one beat: it stopped on the second click.")
        2 -> tr("È durata due battiti: ha smesso sul terzo clic.", "It lasted two beats: it stopped on the third click.")
        3 -> tr("È durata tre battiti: ha smesso sul quarto clic.", "It lasted three beats: it stopped on the fourth click.")
        else -> tr("È durata quattro battiti: ha smesso sul quinto clic.", "It lasted four beats: it stopped on the fifth click.")
    }
    fun strip(beats: Int) = Strip(BEATS_PER_BAR, listOf(Held(0.0, beats.toDouble())))
    return Feedback(false, tr("Era $name", "It was $name"), lasted, play(given), play(answer), mineStrip = strip(given), rightStrip = strip(answer))
}

private fun CellsQuestion.checkCells(given: List<Cell>): Feedback {
    // La figura più nuova della battuta è quella da ricordare.
    if (given == answer) return Feedback(true, RIGHT, answer.maxBy(tiles::indexOf).clue)
    return compared(given, answer, ::play)
}

/** Spiega la prima figura diversa e fa riascoltare le due battute. */
private fun compared(given: List<Cell>, answer: List<Cell>, play: (List<Cell>) -> Score): Feedback {
    val same = given.zip(answer).takeWhile { (a, b) -> a == b }
    val right = answer[same.size]
    val text = difference(same.sumOf { (cell, _) -> cell.beats }, given[same.size], right) + right.clue
    return Feedback(
        false, tr("Riascolta la differenza", "Listen to the difference"), text, play(given), play(answer),
        mineStrip = Strip(answer.beats, given.held()), rightStrip = Strip(answer.beats, answer.held()),
    )
}

private fun SyncopationQuestion.checkSyncopation(given: List<Cell>): Feedback {
    if (given != answer) return compared(given, answer, bar::play)
    val moved = answer.firstOrNull { it == Cell.SYNCOPATION || it == Cell.TIED }
    return Feedback(true, RIGHT, moved?.clue ?: tr("Nessuna sincope: una nota comincia insieme a ogni clic.", "No syncopation: a note starts together with every click."))
}

private fun CompoundQuestion.checkCompound(given: Option): Feedback {
    val text = if (meter == Meter.THREE_FOUR) tr("Il basso batte tre colpi per battuta, ognuno con due crome.", "The bass plays three strokes per bar, each with two eighth notes.")
    else tr("Il basso batte due colpi per battuta, ognuno con tre crome.", "The bass plays two strokes per bar, each with three eighth notes.")
    if (given == answer) return Feedback(true, RIGHT, text)
    val other = Meter.entries.first { it != meter }
    return Feedback(
        false, tr("Era in ${meter.label}", "It was in ${meter.label}"), text + tr(" Senti la stessa melodia nei due tempi.", " Hear the same melody in both."),
        tune.counted(other), tune.counted(meter), "In ${other.label}", "In ${meter.label}",
    )
}

private fun OffbeatQuestion.checkOffbeat(given: Option): Feedback {
    val on = answer == Option.ON_CLICK
    val text = when {
        before.isEmpty() && on -> tr("Ogni nota cadeva insieme a un clic.", "Every note came together with a click.")
        before.isEmpty() -> tr("Le note cadevano a metà tra un clic e l’altro.", "The notes came halfway between one click and the next.")
        on -> tr("L’ultima nota cadeva insieme al clic.", "The last note came together with the click.")
        else -> tr("L’ultima nota cadeva a metà tra un clic e l’altro.", "The last note came halfway between one click and the next.")
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    val title = when {
        before.isEmpty() -> if (on) tr("Erano sul battito", "They were on the beat") else tr("Erano in levare", "They were off the beat")
        else -> if (on) tr("Era sul battito", "It was on the beat") else tr("Era in levare", "It was off the beat")
    }
    return Feedback(
        false, title, text, play(given), play(answer), given.label, answer.label,
        mineStrip = Strip(BEATS_PER_BAR, notes(given)), rightStrip = Strip(BEATS_PER_BAR, notes(answer)),
    )
}

private fun GroupQuestion.checkSplit(given: Cell): Feedback {
    val equal = when (answer) {
        Cell.EIGHTHS -> tr("due note uguali", "two equal notes")
        Cell.TRIPLET -> tr("tre note uguali", "three equal notes")
        else -> tr("quattro note uguali", "four equal notes")
    }
    if (given == answer) return Feedback(true, RIGHT, tr("Erano $equal: ${answer.inSentence}.", "They were $equal: ${answer.inSentence}."))
    val count = when (answer) {
        Cell.EIGHTHS -> tr("un-due", "one-two")
        Cell.TRIPLET -> tr("un-due-tre", "one-two-three")
        else -> tr("un-due-tre-quattro", "one-two-three-four")
    }
    val place = if (template.count { it == null } > 1) tr("su ogni clic", "on every click") else tr("in quel battito", "in that beat")
    return compared(
        given, if (answer.several) tr("Erano ${answer.inSentence}", "They were ${answer.inSentence}") else tr("Era ${answer.inSentence}", "It was ${answer.inSentence}"),
        tr("Nel battito c’erano $equal. Prova a dire «$count» $place.", "There were $equal in the beat. Try saying “$count” $place."),
    )
}

private fun GroupQuestion.checkGroup(given: Cell): Feedback {
    if (given == answer) return Feedback(true, RIGHT, answer.clue)
    return compared(given, tr("Riascolta la differenza", "Listen to the difference"), difference(at, given, answer) + answer.clue)
}

private fun GroupQuestion.compared(given: Cell, title: String, text: String) = Feedback(
    false, title, text, bar.play(cells(given)), bar.play(cells(answer)),
    mineStrip = Strip(template.size, cells(given).held()), rightStrip = Strip(template.size, cells(answer).held()),
)

/** «Nel terzo battito c’era una minima, non una pausa. » */
private fun difference(beat: Int, given: Cell, right: Cell) = tr(
    "Nel ${BEATS[beat]} battito ${if (right.several) "c’erano" else "c’era"} ${right.inSentence}, non ${given.inSentence}. ",
    "On the ${BEATS[beat]} beat there ${if (right.several) "were" else "was"} ${right.inSentence}, not ${given.inSentence}. ",
)

/** Il commento nomina la prima figura che non sta tra quelle [plain]. I tocchi si confrontano con [others]. */
private fun checkRepeat(taps: List<Long>, answer: List<Cell>, plain: Set<Cell>, others: List<List<Cell>>, play: (List<Cell>) -> Score): Feedback {
    val group = answer.first { it !in plain }
    val beat = answer.takeWhile { it in plain }.beats
    val expected = answer.held()
    val where = tr(
        "Nel ${BEATS[beat]} battito ${if (group.several) "c’erano" else "c’era"} ${group.inSentence}.", "On the ${BEATS[beat]} beat there ${if (group.several) "were" else "was"} ${group.inSentence}.",
    )
    if (repeats(taps, answer, others)) return Feedback(true, RIGHT, where)
    val text = if (taps.size != expected.size) tr("Hai battuto ${taps.size} note, erano ${expected.size}. $where", "You tapped ${taps.size} notes, there were ${expected.size}. $where")
    else tr("Il numero di note è giusto, ma non la loro distanza. ${group.clue}", "The number of notes is right, but not the spacing. ${group.clue}")
    // I tocchi si allungano o si accorciano fino a finire insieme al ritmo giusto: così si confrontano le distanze.
    val total = (taps.last() - taps.first()).coerceAtLeast(1).toDouble()
    val starts = taps.map { (it - taps.first()) / total * expected.last().at }
    val mine = starts.mapIndexed { i, at -> Held(at, (starts.getOrNull(i + 1) ?: (at + expected.last().beats)) - at) }
    return Feedback(
        false, tr("Non ancora", "Not yet"), text, tapsScore(taps), play(answer), tr("I tuoi tocchi", "Your taps"), tr("Con il clic", "With the click"),
        mineStrip = Strip(answer.beats, mine), rightStrip = Strip(answer.beats, expected),
    )
}

/** Conta il rapporto tra un tocco e l'altro, non la velocità né l'istante esatto. */
private fun TapRhythmQuestion.checkTapRhythm(taps: List<Long>): Feedback {
    val expected = answer.onsets().zipWithNext { a, b -> b - a }
    val intervals = taps.zipWithNext { a, b -> (b - a).toDouble() }
    val beat = intervals.sum() / expected.sum()
    val text = when {
        taps.size != expected.size + 1 -> tr("Hai battuto ${taps.size} note, erano ${expected.size + 1}.", "You tapped ${taps.size} notes, there were ${expected.size + 1}.")
        intervals.zip(expected).all { (interval, length) -> abs(interval / beat - length) < 0.22 } ->
            return Feedback(true, RIGHT, tr("Due note ${answer.pairs()}.", "Two notes on ${answer.pairs()}."))
        else -> tr("Il numero di note è giusto, ma non la loro distanza.", "The number of notes is right, but not the spacing.")
    }
    val fast = if (answer.count { it == Figure.EIGHTHS } == 1) tr("Le due note veloci erano", "The two fast notes were on") else tr("Le coppie veloci erano", "The fast pairs were on")
    return Feedback(
        false, tr("Non ancora", "Not yet"), "$text $fast ${answer.pairs()}.",
        tapsScore(taps), bar.play(answer), tr("I tuoi tocchi", "Your taps"), tr("Con il clic", "With the click"),
    )
}

private fun PullQuestion.checkPull(given: Any): Feedback {
    val goalName = if (goal % 7 == 0) tr("a casa", "home") else tr("verso ${names.withArticle(Degree.at(goal))}", "to ${names.withArticle(Degree.at(goal))}")
    val text = tr("Era ${names.withArticle(degree)}, che tende a ${if (answer == Option.UP) "salire" else "scendere"} $goalName.", "It was ${names.withArticle(degree)}, which tends to ${if (answer == Option.UP) "rise" else "fall"} $goalName.")
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(
        false, if (answer == Option.UP) tr("Voleva salire", "It wanted to go up") else tr("Voleva scendere", "It wanted to go down"), tr("$text Senti come si ferma.", "$text Listen to how it settles."),
        note, resolution, tr("La nota", "The note"), tr("Dove si ferma", "Where it settles"),
    )
}

private fun ChangedQuestion.checkChanged(given: Int): Feedback {
    val before = names.withArticle(Degree.at(first[answer]))
    val after = names.withArticle(Degree.at(second[answer]))
    val text = tr("Prima era $before, poi $after.", "First it was $before, then $after.")
    if (given == answer) return Feedback(true, RIGHT, text)
    val which = if (answer == first.lastIndex) tr("l’ultima", "the last") else tr("la ${ORDINALS[answer]}", "the ${ORDINALS[answer]}")
    return Feedback(false, tr("Cambiava $which nota", "It was $which note that changed"), text, play(0), play(1), tr("La prima", "The first"), tr("La seconda", "The second"))
}

private fun MissingQuestion.checkMissing(given: Degree): Feedback {
    val i = steps.indexOf(answer.step)
    val text = tr("Tra ${names.withArticle(Degree.at(steps[i - 1]))} e ${names.withArticle(Degree.at(steps[i + 1]))} c’era un salto.", "Between ${names.withArticle(Degree.at(steps[i - 1]))} and ${names.withArticle(Degree.at(steps[i + 1]))} there was a leap.")
    if (given == answer) return Feedback(true, tr("Giusto, mancava ${names.withArticle(answer)}!", "Correct, ${names.withArticle(answer)} was missing!"), text)
    return Feedback(
        false, tr("Mancava ${names.withArticle(answer)}", "${names.withArticle(answer).cap()} was missing"), tr("$text Senti dove la scala salta un grado.", "$text Listen for where the scale skips a degree."),
        reaching(given).without(given), without(answer), tr("Senza ${names.withArticle(given)}", "Without ${names.withArticle(given)}"), tr("Senza ${names.withArticle(answer)}", "Without ${names.withArticle(answer)}"),
    )
}

private fun WiderQuestion.checkWider(given: Any): Feedback {
    val text = tr("Il primo è ${intervals[0].indefinite}, il secondo ${intervals[1].indefinite}.", "The first is ${intervals[0].indefinite}, the second ${intervals[1].indefinite}.")
    if (given == answer) return Feedback(true, RIGHT, text)
    // Dalla stessa nota si sente subito quale arriva più lontano.
    val (mine, right) = if (answer == Option.FIRST) 1 to 0 else 0 to 1
    return Feedback(
        false, tr("Era più ampio ${answer.label.midSentence()}", "${answer.label} was wider"), tr("$text Ascoltali dalla stessa nota.", "$text Listen to them from the same note."),
        play(mine, starts[0]), play(right, starts[0]), Option.of(exercise)!![mine].label, answer.label,
    )
}

/** «È la distanza dall’1 al 5.» In discesa i due gradi si scambiano. */
private fun Interval.inScale(up: Boolean): String {
    if (this == Interval.OCTAVE) return tr("È la distanza tra una nota di casa e la successiva.", "It’s the distance from one home to the next.")
    val high = if (to.step < from.step) tr(" in alto", " up high") else ""
    return if (up) tr("È la distanza ${names.from(from)} ${names.to(to)}$high.", "It’s the distance ${names.from(from)} ${names.to(to)}$high.") else tr("È la distanza ${names.from(to)}$high ${names.to(from)}.", "It’s the distance ${names.from(to)}$high ${names.to(from)}.")
}

private fun IsolatedIntervalQuestion.checkInterval(given: Interval): Feedback {
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.indefinite}!", "Correct, it’s ${answer.indefinite}!"), answer.inScale(up))
    // La nota data non è nel disegno: lì si accende solo la prima.
    val mine = listOf(0, null)
    return Feedback(
        false, tr("Era ${answer.indefinite}", "It was ${answer.indefinite}"), tr("È", "It’s") + " ${answer.compare(given)}. ${answer.inScale(up)}",
        if (together) split(given, mine) else play(given, mine), if (together) split(answer) else play(answer), given.label, answer.label,
    )
}

private val NUMBERS get() = listOf(tr("due", "two"), tr("tre", "three"), tr("quattro", "four"), tr("cinque", "five"), tr("sei", "six"), tr("sette", "seven"), tr("otto", "eight"))
private val FAMILIES get() = listOf(tr("una seconda", "a second"), tr("una terza", "a third"), tr("una quarta", "a fourth"), tr("una quinta", "a fifth"), tr("una sesta", "a sixth"), tr("una settima", "a seventh"), tr("un’ottava", "an octave"))

private fun KeyIntervalQuestion.checkInterval(given: Interval): Feedback {
    fun high(step: Int) = if (step == 7) tr(" in alto", " up high") else ""
    val number = abs(to - from) + 1
    val count = tr("${names.from(Degree.at(from)).cap()}${high(from)} ${names.to(Degree.at(to))}${high(to)} si contano ${NUMBERS[number - 2]} gradi", "${names.from(Degree.at(from)).cap()}${high(from)} ${names.to(Degree.at(to))}${high(to)} you count ${NUMBERS[number - 2]} degrees")
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.indefinite}!", "Correct, it’s ${answer.indefinite}!"), "$count.")
    // Se il numero è giusto resta da sentire se è maggiore o minore.
    val quality = if (given.number == number) tr(" È", " It’s") + " ${answer.compare(given)}." else ""
    val first = tonic + scale(from)
    val second = first + if (to > from) given.semitones else -given.semitones
    return Feedback(
        false, tr("Era ${answer.indefinite}", "It was ${answer.indefinite}"), tr("$count, compresi i due estremi: è ${FAMILIES[number - 2]}.$quality", "$count, including both ends: it’s ${FAMILIES[number - 2]}.$quality"),
        melody(listOf(first, second), cues = listOf(from, null)), walk(tonic, from, to), given.label, tr("${answer.label}, a passi", "${answer.label}, in steps"),
    )
}

private fun FindIntervalQuestion.checkFindInterval(given: Int): Feedback {
    if (given == answer) return Feedback(true, RIGHT, target.inScale(up))
    val chosen = candidates[given]
    return Feedback(
        // «La seconda» e «la terza» sono anche nomi di intervalli: le coppie si chiamano per numero.
        false, tr("Era la coppia ${answer + 1}", "It was pair ${answer + 1}"), tr("La coppia ${given + 1} era ${chosen.indefinite}, ${chosen.compare(target)}.", "Pair ${given + 1} was ${chosen.indefinite}, ${chosen.compare(target)}."),
        candidate(given), candidate(answer), tr("Coppia ${given + 1}", "Pair ${given + 1}"), tr("Coppia ${answer + 1}", "Pair ${answer + 1}"),
    )
}

private fun ChordQualityQuestion.checkQuality(given: Any): Feedback {
    val third = if (answer == Option.MAJOR) Interval.MAJOR_THIRD else Interval.MINOR_THIRD
    val text = tr("Sopra la fondamentale, la nota che dà il nome all’accordo, c’è ${third.indefinite}.", "Above the root there’s ${third.indefinite}.")
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.label.midSentence()}!", "Correct, it’s ${answer.label.midSentence()}!"), text)
    val where = if (answer == Option.MAJOR) tr("più alta", "higher") else tr("più bassa", "lower")
    val other = if (answer == Option.MAJOR) Option.MINOR else Option.MAJOR
    return Feedback(
        false, tr("Era ${answer.label.midSentence()}", "It was ${answer.label.midSentence()}"), tr("Cambia una nota sola, la terza: qui è mezzo tono $where. $text", "Only one note changes, the third: here it’s a half step $where. $text"),
        split(other, lit = false), split(answer), other.label, answer.label,
    )
}

private fun VoiceQuestion.checkVoice(given: Any): Feedback {
    val (name, short) = if (voice == Voice.TOP) tr("La voce acuta", "The top voice") to tr("Solo la voce acuta", "Just the top voice") else tr("Il basso", "The bass") to tr("Solo il basso", "Just the bass")
    val (first, second) = notes
    fun moves(from: Int, to: Int) = if (to > from) tr("sale", "goes up") else if (to < from) tr("scende", "goes down") else tr("resta fermo", "stays put")
    val text = if (first == second) {
        tr("$name ripete la stessa nota.", "$name repeats the same note.")
    } else {
        tr("$name ${moves(first, second)} di ${Interval.of(second - first).indefinite}.", "$name ${moves(first, second)} by ${Interval.of(second - first).indefinite}.")
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    // Chi sbaglia spesso ha seguito l'altra voce.
    val (a, b) = notes(if (voice == Voice.TOP) Voice.BASS else Voice.TOP)
    val followed = if (b > a) Option.UP else if (b < a) Option.DOWN else Option.STILL
    val hint = if (given != followed) "" else if (voice == Voice.TOP) tr(" È il basso che ${moves(a, b)}.", " It’s the bass that ${moves(a, b)}.") else tr(" È la voce acuta che ${if (a == b) "resta ferma" else moves(a, b)}.", " It’s the top voice that ${moves(a, b)}.")
    return Feedback(false, tr("Era «${answer.label.midSentence()}»", "It was “${answer.label.midSentence()}”"), tr("$text$hint Ora ${if (voice == Voice.TOP) "senti solo la voce acuta" else "senti solo il basso"}.", "$text$hint Now listen to ${if (voice == Voice.TOP) "just the top voice" else "just the bass"}."), sound, alone, tr("Gli accordi", "The chords"), short)
}

/** Che effetto fa un accordo dentro la tonalità. */
internal val Harmony.effect
    get() = when (this) {
        Harmony.TONIC, Harmony.MINOR_TONIC -> tr("è casa, l’accordo di riposo", "is home, the chord of rest")
        Harmony.SUBDOMINANT, Harmony.MINOR_SUBDOMINANT -> tr("si allontana da casa, senza fretta di tornarci", "moves away from home, in no hurry to return")
        Harmony.DOMINANT -> tr("è in tensione e vuole tornare a casa", "is tense and wants to go back home")
        Harmony.MINOR_DOMINANT -> tr("è minore: senza il 7 tira poco verso casa", "is minor: without the 7 it pulls only weakly toward home")
        Harmony.SUPERTONIC -> tr("è minore e di solito prepara il V", "is minor and usually leads to the V")
        Harmony.SUBMEDIANT -> tr("è minore: somiglia al I, ma è più scuro", "is minor: it resembles home, but darker")
        Harmony.MINOR_SUBMEDIANT -> tr("è maggiore: porta luce in una tonalità minore", "is major: it brings light into a minor key")
        Harmony.MINOR_SUBTONIC -> tr("è maggiore e sta un passo sotto l’accordo di casa, verso cui tende a salire", "is major and sits one step below home, where it tends to rise")
        Harmony.MEDIANT -> tr("è minore e sta tra il I e il V: ha due note in comune con ognuno", "is minor and sits between the I and the V: it shares two notes with each")
        Harmony.SUBTONIC -> tr("è maggiore e sta un tono sotto il I: è comune nel rock", "is major and sits a whole step below the I: it’s common in rock")
        Harmony.SUPERTONIC_SEVENTH, Harmony.MEDIANT_SEVENTH, Harmony.SUBMEDIANT_SEVENTH -> tr("è minore, con la settima: tutte le sue note sono nella scala", "is minor, with a seventh: all its notes are in the scale")
        Harmony.DOMINANT_OF_DOMINANT -> tr("tira verso il V, come il V tira verso casa", "pulls toward the V, the way the V pulls toward home")
        Harmony.DOMINANT_OF_SUBMEDIANT -> tr("tira verso il vi", "pulls toward the vi")
        Harmony.DOMINANT_OF_SUPERTONIC -> tr("tira verso il ii", "pulls toward the ii")
        Harmony.DOMINANT_OF_SUBDOMINANT -> tr("è il I con il ♭7: così tira verso il IV", "is the I with the ♭7: that makes it pull toward the IV")
        Harmony.MINOR_MEDIANT -> tr("è maggiore: porta luce, come il ♭VI", "is major: it brings light, like the ♭VI")
    }

private fun ChordQuestion.checkChord(given: Harmony): Feedback {
    val effect = tr("L’accordo ${answer.label} ${answer.effect}.", "The ${answer.label} chord ${answer.effect}.")
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.withArticle}!", "Correct, it’s ${answer.withArticle}!"), effect)
    return Feedback(
        false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"), tr("Il basso era ${answer.rootName}, non ${given.rootName}. $effect", "The bass was ${answer.rootName}, not ${given.rootName}. $effect"),
        withBass(Voicing.close(given)), withBass(chord), tr("Accordo ${given.label}", "${given.label} chord"), tr("Accordo ${answer.label}", "${answer.label} chord"),
    )
}

private fun ProgressionQuestion.checkProgression(given: List<Harmony>): Feedback {
    val all = answer.joinToString("–") { if (bassOnly) names.short(it.root) else it.label }
    val wrong = answer.indices.filter { given[it] != answer[it] }
    if (wrong.isEmpty()) return Feedback(true, RIGHT, if (bassOnly) tr("Il basso fa $all.", "The bass goes $all.") else tr("Il giro è $all.", "The progression is $all."))
    val i = wrong.first()
    val detail = if (bassOnly) {
        tr("La ${ORDINALS[i]} nota del basso era ${names.withArticle(answer[i].root)}, non ${names.withArticle(given[i].root)}.", "The ${ORDINALS[i]} bass note was ${names.withArticle(answer[i].root)}, not ${names.withArticle(given[i].root)}.")
    } else {
        tr("Il ${BEATS[i]} accordo era ${answer[i].label}, non ${given[i].label}: il basso stava ${names.on(answer[i].root)}.", "The ${BEATS[i]} chord was ${answer[i].label}, not ${given[i].label}: the bass was ${names.on(answer[i].root)}.")
    }
    val rest = if (wrong.size > 1) tr(" Il giro era $all.", " The whole thing was $all.") else tr(" Il resto è giusto.", " The rest is right.")
    val mine = replaced(given)
    return Feedback(
        false, if (wrong.size == 1) tr("Quasi", "Almost") else tr("Riascolta la differenza", "Listen to the difference"), detail + rest,
        if (bassOnly) bassLine(mine) else play(mine), if (bassOnly) bassLine(chords) else play(chords),
    )
}

private fun ModeQuestion.checkMode(given: Option): Feedback {
    val minor = answer == Option.MINOR
    val text = if (minor) tr("C’è il ♭3, mezzo tono più basso del 3: tutto ha un suono più scuro.", "It has the ♭3, a half step lower than the 3: everything sounds darker.") else tr("C’è il 3, mezzo tono più alto del ♭3: tutto ha un suono più luminoso.", "It has the 3, a half step higher than the ♭3: everything sounds brighter.")
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.label.midSentence()}!", "Correct, it’s ${answer.label.midSentence()}!"), text)
    return Feedback(
        false, tr("Era ${answer.label.midSentence()}", "It was ${answer.label.midSentence()}"), tr("$text Ascolta la stessa musica nei due modi.", "$text Listen to the same music both ways."),
        play(given), play(answer), given.label, answer.label,
    )
}

private fun ChordTypeQuestion.checkType(given: ChordType): Feedback {
    val text = "${answer.withArticle.cap()} ${answer.description}."
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.label.midSentence()}!", "Correct, it’s ${answer.withArticle}!"), text)
    val same = given.notes.zip(answer.notes).count { (a, b) -> a == b }
    val difference = when {
        given.notes.size != answer.notes.size && same == 3 -> tr(" Le prime tre note sono uguali: cambia solo la quarta.", " The first three notes are the same: only the fourth changes.")
        given.notes.size == answer.notes.size && same == given.notes.size - 1 -> tr(" Cambia una nota sola.", " Only one note changes.")
        else -> ""
    }
    return Feedback(false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"), text + difference, split(given), split(answer), given.label, answer.label)
}

private fun InversionQuestion.checkInversion(given: Option): Feedback {
    val text = when (answer) {
        Option.ROOT -> tr("Al basso c’è la nota che dà il nome all’accordo: ha un suono fermo e stabile.", "The bass has the note that names the chord: it sounds firm and stable.")
        Option.THIRD -> tr("Al basso c’è la terza: l’accordo è più leggero e vuole muoversi.", "The bass has the third: the chord is lighter and wants to move.")
        else -> tr("Al basso c’è la quinta: l’accordo sembra restare in bilico.", "The bass has the fifth: the chord seems to hang in the balance.")
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(
        false, tr("Al basso c’era la ${answer.label.midSentence()}", "The ${answer.label.midSentence()} was in the bass"), tr("$text Le note sopra sono sempre le stesse.", "$text The notes above are always the same."),
        withBass(given), withBass(answer), tr("Con la ${given.label.midSentence()}", "With the ${given.label.midSentence()}"), tr("Con la ${answer.label.midSentence()}", "With the ${answer.label.midSentence()}"),
    )
}

private fun CompleteQuestion.checkComplete(given: Harmony): Feedback {
    val chord = chords[missing]
    val all = chords.joinToString("–") { it.harmony.label }
    val inverted = tr("al basso c’era ${names.withArticle(chord.bassDegree)}, la sua terza", "the bass had ${names.withArticle(chord.bassDegree)}, its third")
    if (given == answer) {
        return Feedback(true, tr("Giusto, è ${answer.withArticle}!", "Correct, it’s ${answer.withArticle}!"), if (chord.inversion > 0) tr("È un rivolto: $inverted.", "It’s an inversion: $inverted.") else tr("Il giro è $all.", "The progression is $all."))
    }
    val bass = when {
        chord.inversion > 0 -> tr("Era un rivolto: $inverted.", "It was an inversion: $inverted.")
        given.root == answer.root -> ""
        else -> tr("Il basso stava ${answer.onRoot}, non ${given.onRoot}.", "The bass was ${answer.onRoot}, not ${given.onRoot}.")
    }
    return Feedback(
        false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"), tr("$bass L’accordo ${answer.label} ${answer.effect}.", "$bass The ${answer.label} chord ${answer.effect}.").trim(),
        play(given), play(answer), tr("Con ${given.label}", "With ${given.label}"), tr("Con ${answer.label}", "With ${answer.label}"),
    )
}

private fun OutsideQuestion.checkOutside(given: Any): Feedback {
    val place = tr("tra ${names.withArticle(stranger.lower)} e ${names.withArticle(stranger.upper)}", "between ${names.withArticle(stranger.lower)} and ${names.withArticle(stranger.upper)}")
    val which = if (outside.size == 1) tr("Era", "It was") else tr("La ${ORDINALS[index]} nota era", "The ${ORDINALS[index]} note was")
    val outsideText = tr("$which ${stranger.withArticle}, che sta $place.", "$which ${stranger.withArticle}, which sits $place.")
    if (given == answer) return Feedback(true, RIGHT, if (answer == Option.OUTSIDE) outsideText else tr("Ogni nota sta su un grado della scala.", "Every note is on a degree of the scale."))
    return if (answer == Option.OUTSIDE) {
        Feedback(false, tr("Era fuori dalla scala", "It was outside the scale"), tr("$outsideText Ascolta come sarebbe nella scala.", "$outsideText Listen to how it would sound inside the scale."), play(Option.INSIDE), play(answer), tr("Nella scala", "In the scale"), tr("Fuori scala", "Outside the scale"))
    } else {
        Feedback(
            false, tr("Era nella scala", "It was in the scale"), tr("Ogni nota sta su un grado della scala. Ascolta come sarebbe con una nota fuori.", "Every note is on a degree of the scale. Listen to how it would sound with a note outside it."),
            play(Option.OUTSIDE), play(answer), tr("Fuori scala", "Outside the scale"), tr("Nella scala", "In the scale"),
        )
    }
}

private fun ChromaticQuestion.checkChromatic(given: Chromatic): Feedback {
    val text = tr("Sta tra ${names.withArticle(answer.lower)} e ${names.withArticle(answer.upper)}.", "It sits between ${names.withArticle(answer.lower)} and ${names.withArticle(answer.upper)}.")
    if (given == answer) return Feedback(true, tr("Giusto, è ${answer.withArticle}!", "Correct, it’s ${answer.withArticle}!"), text)
    return Feedback(
        false, tr("Era ${answer.withArticle}", "It was ${answer.withArticle}"), tr("$text Ascolta i due gradi e la nota in mezzo.", "$text Listen to the two degrees and the note in between."),
        between(given), between(answer), given.label, answer.label,
    )
}

private fun KeyChangeQuestion.checkKeyChange(given: Any): Feedback {
    val changed = answer == Option.NEW_KEY
    val text = if (changed) {
        tr("La nuova tonica sta ${Interval.of(path.shift).indefinite} più in ${if (path.shift > 0) "alto" else "basso"}.", "The new home is ${Interval.of(path.shift).indefinite} ${if (path.shift > 0) "higher" else "lower"}.")
    } else {
        tr("La musica si riposa sulla stessa nota da cui era partita.", "The music rests on the same note it started from.")
    }
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(
        false, if (changed) tr("La tonalità era cambiata", "Home had changed") else tr("La tonalità era la stessa", "Home was the same"), tr("$text Confronta le due toniche.", "$text Compare the two homes."),
        path.oldHome, path.newHome, tr("Tonica all’inizio", "Home at the start"), tr("Tonica alla fine", "Home at the end"),
    )
}

private fun NewKeyQuestion.checkNewKey(given: Degree): Feedback {
    val color = if (path.mode == Mode.MINOR) tr(" e la tonalità è diventata minore", " and the key has turned minor") else ""
    val text = tr("La nuova tonica sta dove prima c’era ${names.withArticle(answer)}$color.", "The new home is where ${names.withArticle(answer)} used to be$color.")
    if (given == answer) return Feedback(true, tr("Giusto, è ${names.withArticle(answer)}!", "Correct, ${names.on(answer)}!"), text)
    return Feedback(
        false, tr("Era ${names.withArticle(answer)}", "It was ${names.on(answer)}"), tr("$text Senti quanti passi ci sono dalla vecchia tonica.", "$text Listen to how many steps there are from the old home."),
        climb(given), climb(answer), tr("Fino ${names.to(given)}", "Up to ${names.withArticle(given)}"), tr("Fino ${names.to(answer)}", "Up to ${names.withArticle(answer)}"),
    )
}

private fun ChangedBarQuestion.checkChangedBar(given: Int): Feedback {
    val note = changed.indices.first { changed[it] != first[answer][it] }
    val before = names.withArticle(Degree.at(first[answer][note].step))
    val after = names.withArticle(Degree.at(changed[note].step))
    val text = tr("Nella ${ORDINALS[answer]} battuta $before è diventato $after.", "In the ${ORDINALS[answer]} bar $before became $after.")
    if (given == answer) return Feedback(true, RIGHT, text)
    return Feedback(false, tr("Cambiava la ${ORDINALS[answer]} battuta", "It was the ${ORDINALS[answer]} bar that changed"), tr("$text Ascolta solo quella.", "$text Listen to just that one."), bar(0), bar(1), tr("La prima volta", "The first time"), tr("La seconda", "The second"))
}

private fun TranscribeQuestion.checkTranscribe(given: List<Degree>): Feedback {
    if (given == answer) return Feedback(true, RIGHT, tr("Hai trascritto «${fragment.tune.title}».", "You wrote down “${fragment.tune.title}”."))
    return compareSequences(given, answer, play(given), play(answer), mode.names).let { it.copy(text = tr("${it.text} Il brano è «${fragment.tune.title}».", "${it.text} The tune is “${fragment.tune.title}”.")) }
}

internal fun String.cap() = replaceFirstChar { it.uppercase() }
