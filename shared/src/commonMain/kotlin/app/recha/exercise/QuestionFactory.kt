package app.recha.exercise

import app.recha.music.ALL_RHYTHMS
import app.recha.music.BEATS_PER_BAR
import app.recha.music.Bar
import app.recha.music.Cell
import app.recha.music.ChordType
import app.recha.music.Chromatic
import app.recha.music.CountedTune
import app.recha.music.Degree
import app.recha.music.Figure
import app.recha.music.Fragment
import app.recha.music.Harmony
import app.recha.music.HeldBar
import app.recha.music.Interval
import app.recha.music.MIXED_RHYTHMS
import app.recha.music.Meter
import app.recha.music.MeterBar
import app.recha.music.Mode
import app.recha.music.Rhythm
import app.recha.music.SixEighthsTune
import app.recha.music.SplitBar
import app.recha.music.Tune
import app.recha.music.Voice
import app.recha.music.Voicing
import app.recha.music.randomPhrase
import app.recha.music.scale
import app.recha.music.tonalMelody
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

/** Note usate nelle domande: da sol2 a sol4 in notazione italiana, circa 196–784 Hz. */
val RANGE = 55..79

/** Genera domande sempre nuove, con risposte giuste distribuite in modo equilibrato. */
class QuestionFactory(private val random: Random = Random.Default) {
    private val shapes = Bag(random) { Shape.entries }
    private val positions = Bag(random) { listOf(0, 1, 2) }
    private val rhythmPositions = Bag(random) { listOf(0, 1, 2) }
    private val optionBags = Exercise.entries.associateWith { exercise -> Bag(random) { Option.of(exercise).orEmpty() } }
    private val degreeBags = mutableMapOf<List<Degree>, Bag<Degree>>()
    private val changedBags = mutableMapOf<Int, Bag<Int>>()
    private val intervalBags = mutableMapOf<List<Interval>, Bag<Interval>>()
    private val harmonyBags = mutableMapOf<List<Harmony>, Bag<Harmony>>()
    private val chordTypeBags = mutableMapOf<List<ChordType>, Bag<ChordType>>()
    private val chromaticBags = mutableMapOf<List<Chromatic>, Bag<Chromatic>>()
    private var lastProgression: List<Harmony>? = null
    private var lastFragment: Fragment? = null
    private val pairPositions = Bag(random) { listOf(0, 1, 2) }
    private var tonic: Int? = null
    private var questionsInKey = 0
    private var lastSequence: List<Degree>? = null
    private var lastRhythm: Rhythm? = null
    private val lengthBags = mutableMapOf<Int, Bag<Int>>()
    private val groupBags = mutableMapOf<List<Cell>, Bag<Cell>>()
    private val meters = Bag(random) { Meter.entries }
    private var lastCells: List<Cell>? = null
    private var lastStart: Int? = null
    private val blues = BluesFactory(random)
    private val loops = LoopFactory(random)
    private val newChords = NewChordFactory(random)
    private val dominants = DominantFactory(random)
    private val guitarLoops = GuitarLoopFactory(random)
    private val chordNotes = ChordNoteFactory(random)
    private val endings = EndingFactory(random)
    private val innerEar = InnerEarFactory(random)

    /**
     * Una domanda sul gradino [level]. [forced] ripropone la risposta giusta di un errore precedente.
     * Con [beyond] si va oltre il percorso: al primo gradino facoltativo, se c'è, altrimenti con una nota o un accordo in più.
     */
    fun question(exercise: Exercise, level: Int, forced: Any? = null, degrees: List<Degree> = Degree.TRIAD, beyond: Boolean = false): Question {
        if (beyond && exercise.levels.size > exercise.required) return question(exercise, exercise.required + 1, forced, degrees)
        val extra = if (beyond && exercise.goesBeyond) 1 else 0
        val sequence = forced as? List<*>
        fun option() = forced as? Option ?: optionBags.getValue(exercise).next()
        return when (exercise) {
            Exercise.SAME -> same(level, option())
            Exercise.DIRECTION -> direction(level, option())
            Exercise.SHAPE -> shape(level, forced as? Shape)
            Exercise.MEMORY -> memory(level, option(), extra)
            Exercise.MELODY -> melody(level, option(), extra)
            Exercise.ON_BEAT -> onBeat(level, option())
            Exercise.TAP -> tap(level)
            Exercise.RESOLVED -> resolved(level, option())
            Exercise.FIND_HOME -> findHome(level)
            Exercise.HOME_OR_NOT -> homeOrNot(level, option())
            Exercise.NUMBER -> number(level, forced as? Degree)
            Exercise.REBUILD -> rebuild(level, degrees, sequence?.filterIsInstance<Degree>(), extra)
            Exercise.SING -> sing(level)
            Exercise.STEP -> step(level, option())
            Exercise.DEGREES -> degrees(level, forced as? Degree)
            Exercise.RHYTHM -> rhythm(level, sequence?.filterIsInstance<Figure>())
            Exercise.DEGREE_MELODY -> degreeMelody(level, sequence?.filterIsInstance<Degree>(), extra)
            Exercise.COMPOSE -> ComposeQuestion(bar(level), nextRhythm(MIXED_RHYTHMS, sequence?.filterIsInstance<Figure>()))
            Exercise.TAP_RHYTHM -> tapRhythm(level, sequence?.filterIsInstance<Figure>())
            Exercise.METER -> option().let { answer ->
                MeterQuestion(CountedTune.random(random, if (answer == Option.THREE) 3 else 4, nextTonic(2), lightBass = level == 3), clicked = level == 1)
            }
            Exercise.LENGTH -> length(level, forced as? Int)
            Exercise.RESTS -> rests(level, sequence?.filterIsInstance<Cell>())
            Exercise.SPLIT, Exercise.GROUPS -> group(exercise, level, forced as? Cell)
            Exercise.COMPOUND -> (if (option() == Option.THREE_FOUR) Meter.THREE_FOUR else Meter.SIX_EIGHT).let { meter ->
                CompoundQuestion(SixEighthsTune.random(random, meter, nextTonic(2), chorded = level == 1, varied = level == 3), meter)
            }
            Exercise.BUILD_METERS -> meter(level, sequence?.filterIsInstance<Cell>()).let { (bar, cells) -> BuildMetersQuestion(bar, cells) }
            Exercise.TAP_METERS -> meter(level, sequence?.filterIsInstance<Cell>(), Meter::tapped).let { (bar, cells) -> TapMetersQuestion(bar, cells) }
            Exercise.OFFBEAT -> offbeat(level, option())
            Exercise.SYNCOPATIONS -> syncopation(level, sequence?.filterIsInstance<Cell>())
            Exercise.BUILD_SYNCOPATION -> BuildSyncopationQuestion(
                SplitBar.steady(random, nextTonic(2), melodic = level == 3, clicked = level != 2), nextCells(Cell.SYNCOPATED, sequence?.filterIsInstance<Cell>()),
            )
            Exercise.TAP_GROUPS -> TapGroupsQuestion(SplitBar.random(random, nextTonic(2)), nextCells(Cell.tapped(level), sequence?.filterIsInstance<Cell>()))
            Exercise.PULL -> pull(level, option())
            Exercise.IN_TUNE -> innerEar.inTune(level, option(), nextTonic(2))
            Exercise.SING_DEGREE -> innerEar.singDegree(level, forced as? Degree, nextTonic(level))
            Exercise.CONTINUE -> innerEar.continued(level, option(), nextTonic(2))
            Exercise.SCALE_DEGREES -> scaleDegrees(level, forced as? Degree)
            Exercise.CHANGED -> changed(level, forced as? Int, extra)
            Exercise.MISSING -> missing(level, forced as? Degree)
            Exercise.SCALE_MELODY -> scaleMelody(level, sequence?.filterIsInstance<Degree>(), extra)
            Exercise.WIDER -> wider(level, option())
            Exercise.INTERVALS_UP -> isolated(exercise, level, up = true, forced as? Interval)
            Exercise.INTERVALS_DOWN -> isolated(exercise, level, up = false, forced as? Interval)
            Exercise.INTERVALS_TOGETHER -> isolated(exercise, level, up = true, forced as? Interval)
            Exercise.INTERVALS_IN_KEY -> inKey(level, forced as? Interval)
            Exercise.FIND_INTERVAL -> findInterval(level)
            Exercise.CHORD_QUALITY -> chordQuality(level, option())
            Exercise.TOP_VOICE -> voice(level, Voice.TOP, option())
            Exercise.BASS_VOICE -> voice(level, Voice.BASS, option())
            Exercise.CHORDS, Exercise.COLOR_CHORDS, Exercise.MINOR_CHORDS -> chord(exercise, level, forced as? Harmony)
            Exercise.CHORD_NOTE -> chordNotes.question(level, forced as? Option, nextTonic(level, ChordNoteFactory.TONICS))
            Exercise.BASS_LINE, Exercise.PROGRESSION -> progression(exercise, level, sequence?.filterIsInstance<Harmony>(), extra)
            Exercise.MODE -> mode(level, option())
            Exercise.MINOR_DEGREES ->
                number(exercise, minorChoices(level), nextTonic(level), twoOctaves = false, forced as? Degree, Mode.MINOR)
            Exercise.MINOR_MELODY -> scaleMelody(level, sequence?.filterIsInstance<Degree>(), extra, exercise, Mode.MINOR)
            Exercise.CHORD_TYPES -> chordType(level, forced as? ChordType)
            Exercise.INVERSIONS -> inversion(level, option())
            Exercise.ENDING -> endings.question(level, forced as? Option, nextTonic(level, EndingFactory.TONICS))
            Exercise.COMPLETE -> complete(level, forced as? Harmony)
            Exercise.OUTSIDE -> outside(level, option(), extra)
            Exercise.CHROMATIC -> chromatic(level, forced as? Chromatic)
            Exercise.KEY_CHANGE -> keyChange(level, option())
            Exercise.NEW_KEY -> newKey(level, forced as? Degree)
            Exercise.CHANGED_BAR -> changedBar(level, forced as? Int)
            Exercise.TRANSCRIBE -> transcribe(level, sequence?.filterIsInstance<Degree>())
            Exercise.LOOP -> loops.loop(level, sequence?.filterIsInstance<Harmony>(), nextTonic(level, CHORD_TONICS))
            Exercise.LOOP_START -> loops.start(level, forced as? Harmony, nextTonic(level, CHORD_TONICS))
            Exercise.WRITE_LOOP -> loops.write(level, sequence?.filterIsInstance<Harmony>(), nextTonic(level, CHORD_TONICS))
            Exercise.THIRD_CHORD -> newChords.third(level, forced as? Harmony, nextTonic(level, CHORD_TONICS))
            Exercise.FLAT_SEVEN_CHORD -> newChords.flatSeven(level, forced as? Harmony, nextTonic(level, CHORD_TONICS))
            Exercise.MISSING_CHORD -> newChords.complete(level, forced as? Harmony, nextTonic(level, CHORD_TONICS))
            Exercise.MINOR_OR_DOMINANT -> dominants.seventh(level, forced as? Harmony, nextTonic(level, CHORD_TONICS))
            Exercise.DOMINANT_PULL -> dominants.arrival(level, forced as? Harmony, nextTonic(level, CHORD_TONICS))
            Exercise.WRITE_DOMINANTS -> dominants.write(level, sequence?.filterIsInstance<Harmony>(), nextTonic(level, CHORD_TONICS))
            Exercise.GUITAR_CHORD -> guitarLoops.chord(level, forced as? Harmony)
            Exercise.WRITE_GUITAR_LOOP -> guitarLoops.loop(level, sequence?.filterIsInstance<Harmony>())
            Exercise.POWER_CHORDS -> guitarLoops.power(level, sequence?.filterIsInstance<Int>())
            else -> blues.question(exercise, level, forced)
        }
    }

    /** Una nota di partenza diversa dalla precedente, per cui tutte le note restano udibili. */
    private fun start(vararg offsets: Int): Int =
        RANGE.filter { note -> note != lastStart && offsets.all { note + it in RANGE } }.random(random).also { lastStart = it }

    private fun same(level: Int, answer: Option): SameQuestion {
        val distance = listOf(7, 4, 2, 1)[level - 1]
        val jump = if (answer == Option.SAME) 0 else distance * sign()
        val first = start(jump)
        return SameQuestion(first, first + jump, distance)
    }

    private fun direction(level: Int, answer: Option): DirectionQuestion {
        val jump = listOf(12, 7, 4, 2, 1)[level - 1] * if (answer == Option.UP) 1 else -1
        val first = start(jump)
        return DirectionQuestion(first, first + jump)
    }

    private fun sign() = if (random.nextBoolean()) 1 else -1

    /** Note di una scala maggiore, senza salti oltre la quinta e senza note ripetute di seguito. */
    private fun scaleNotes(length: Int, tonic: Int = nextTonic(2)): List<Int> {
        while (true) {
            val notes = List(length) { tonic + scale((0..7).random(random)) }
            if (notes.all { it in RANGE } && notes.zipWithNext().all { (a, b) -> abs(a - b) in 1..7 }) return notes
        }
    }

    private fun memory(level: Int, answer: Option, extra: Int): MemoryQuestion {
        val distance = listOf(5, 3, 2)[level - 1]
        while (true) {
            val notes = scaleNotes(level + 1 + extra)
            if (notes.toSet().size < notes.size) continue
            if (answer == Option.YES) return MemoryQuestion(notes, notes.random(random))
            val strangers = RANGE.filter { note -> notes.minOf { abs(it - note) } == distance }
            if (strangers.isNotEmpty()) return MemoryQuestion(notes, strangers.random(random))
        }
    }

    private fun melody(level: Int, answer: Option, extra: Int): MelodyQuestion {
        while (true) {
            val tonic = nextTonic(2)
            val notes = scaleNotes(level + 2 + extra, tonic)
            if (answer == Option.SAME_MELODY) return MelodyQuestion(notes, notes)
            val i = notes.indices.random(random)
            val changed = notes.toMutableList().also { it[i] = tonic + scale((0..7).random(random)) }
            val distance = abs(changed[i] - notes[i])
            val fits = when (level) {
                1 -> distance >= 3 && contour(changed) != contour(notes)
                2 -> distance in 3..5
                else -> distance in 1..3
            }
            if (fits && changed.zipWithNext().all { (a, b) -> a != b }) return MelodyQuestion(notes, changed)
        }
    }

    private fun contour(notes: List<Int>) = notes.zipWithNext { a, b -> a < b }

    private fun onBeat(level: Int, answer: Option): BeatQuestion {
        val offset = listOf(0.35, 0.24, 0.15)[level - 1] * sign()
        return BeatQuestion(Tune.random(random), if (answer == Option.ON_TIME) 0.0 else offset, offset)
    }

    private fun tap(level: Int) = TapQuestion(
        Tune.random(random),
        clicksUntil = when (level) {
            1 -> TapQuestion.BARS * BEATS_PER_BAR
            2 -> 12
            else -> 0
        },
    )

    /** Mai sul 3 o sul 5: sono abbastanza stabili da rendere discutibile la risposta. */
    private val suspended = listOf(-1, 3, 1)

    private fun resolved(level: Int, answer: Option): ResolvedQuestion {
        val end = suspended[level - 1]
        val steps = tonalMelody(random, (5..8).random(random), if (answer == Option.RESOLVED) 0 else end)
        return ResolvedQuestion(nextTonic(level), steps, end)
    }

    private fun findHome(level: Int): FindHomeQuestion {
        val steps = tonalMelody(random, (5..8).random(random), if (level == 1) 0 else listOf(2, 4).random(random))
        val others = listOf(listOf(-1, 1, 3).random(random), listOf(2, 4).random(random)).shuffled(random)
        return FindHomeQuestion(nextTonic(level), steps, others.toMutableList().also { it.add(positions.next(), 0) })
    }

    private fun homeOrNot(level: Int, answer: Option): HomeOrNotQuestion {
        val tonic = nextTonic(level)
        val step = if (answer == Option.HOME) 0 else listOf(listOf(-1, 3), listOf(1), listOf(2, 4), listOf(1, 2, 3, 4, 6))[level - 1].random(random)
        val up = level == 4 && tonic + scale(step + 7) in RANGE && random.nextBoolean()
        return HomeOrNotQuestion(tonic, if (up) step + 7 else step)
    }

    private fun sing(level: Int) = SingQuestion(
        nextTonic(level), tonalMelody(random, (5..7).random(random), suspended.random(random)), noteGiven = level == 1,
    )

    fun shape(level: Int, answer: Shape? = null): ShapeQuestion {
        val jumps = listOf(5..7, 3..4, 1..2)[level - 1]
        val shape = answer ?: shapes.next()
        val first = jumps.random(random)
        val second = jumps.random(random)
        val starts = RANGE.filter { start ->
            start != lastStart && ShapeQuestion(start, first, second, shape).notes.all { it in RANGE }
        }
        val start = starts.random(random).also { lastStart = it }
        return ShapeQuestion(start, first, second, shape)
    }

    fun number(level: Int, answer: Degree? = null) =
        number(Exercise.NUMBER, knownDegrees(level), nextTonic(level), twoOctaves = level >= 3, answer)

    fun degrees(level: Int, answer: Degree? = null) =
        number(Exercise.DEGREES, degreeChoices(level), nextTonic(level), twoOctaves = level >= 4, answer)

    private fun number(
        exercise: Exercise, choices: List<Degree>, tonic: Int, twoOctaves: Boolean, answer: Degree?, mode: Mode = Mode.MAJOR,
    ): NumberQuestion {
        val degree = nextDegree(choices, answer)
        // Il 6 e il 7 si spostano anche in basso, dove stanno appena sotto casa.
        val octaves = listOf(1, -1).filter { tonic + 12 * it + degree.semitones in RANGE && (it > 0 || degree.homeStep == 7) }
        val octave = if (twoOctaves && octaves.isNotEmpty() && random.nextBoolean()) octaves.random(random) else 0
        return NumberQuestion(tonic, degree, octave, choices, exercise, mode)
    }

    private fun nextDegree(choices: List<Degree>, answer: Degree?) =
        answer?.takeIf { it in choices } ?: degreeBags.getOrPut(choices) { Bag(random) { choices } }.next()

    private fun scaleDegrees(level: Int, answer: Degree?) =
        number(Exercise.SCALE_DEGREES, scaleChoices(level), nextTonic(level), twoOctaves = level >= 4, answer)

    /** Il 7 sale, l'altro grado scende. Le due note si avvicinano di gradino in gradino. */
    private fun pull(level: Int, answer: Option): PullQuestion {
        val tonic = nextTonic(level)
        val steps = if (answer == Option.UP) listOf(6, -1) else listOf(listOf(3), listOf(1), listOf(5, -2))[level - 1]
        return PullQuestion(tonic, steps.filter { tonic + scale(it) in RANGE }.random(random))
    }

    /** Gradini della scala che si possono cantare in fila: nessuna nota ripetuta, nessun salto oltre la quinta. */
    private fun singable(steps: List<Int>) = steps.zipWithNext().map { (a, b) -> abs(a - b) }.let { distances ->
        distances.all { it in 1..4 } && distances.count { it > 2 } <= 2
    }

    private fun changed(level: Int, answer: Int?, extra: Int): ChangedQuestion {
        val length = level + 2 + extra
        val position = answer?.takeIf { it < length } ?: changedBags.getOrPut(length) { Bag(random) { (0 until length).toList() } }.next()
        while (true) {
            val first = List(length) { (0..7).random(random) }
            val second = first.toMutableList().also { it[position] = (0..7).random(random) }
            if (abs(first[position] - second[position]) in 2..4 && singable(first) && singable(second)) {
                return ChangedQuestion(nextTonic(level), first, second)
            }
        }
    }

    /** Prima la scala intera, poi sei gradini che cominciano da un punto qualsiasi: contare non basta più. */
    private fun missing(level: Int, answer: Degree?): MissingQuestion {
        val degree = nextDegree(Degree.entries - Degree.ONE, answer)
        val low = if (level < 3) 0 else (0..2).filter { degree.step in it + 1..it + 4 }.random(random)
        val steps = (low..if (level < 3) 7 else low + 5).toList()
        val down = level == 2 || level == 3 && random.nextBoolean()
        return MissingQuestion(nextTonic(level), if (down) steps.reversed() else steps, degree)
    }

    /** Una melodia su tutta la scala. Con tre note c'è sempre una novità: il 6 o il 7, e in minore anche il ♭3. */
    private fun scaleMelody(
        level: Int, answer: List<Degree>?, extra: Int, exercise: Exercise = Exercise.SCALE_MELODY, mode: Mode = Mode.MAJOR,
    ): RebuildQuestion {
        val new = if (mode == Mode.MINOR) listOf(Degree.THREE, Degree.SIX, Degree.SEVEN) else listOf(Degree.SIX, Degree.SEVEN)
        val length = level + 2 + extra
        fun fits(notes: List<Degree>) = notes.size == length && singable(notes.map { it.step }) &&
            (level > 1 || notes.any { it in new })
        var notes = answer?.takeIf(::fits)
        while (notes == null) notes = List(length) { Degree.entries.random(random) }.takeIf { fits(it) && it != lastSequence }
        lastSequence = notes
        return RebuildQuestion(nextTonic(level), notes, Degree.entries, exercise, mode)
    }

    private fun step(level: Int, answer: Option): StepQuestion {
        val leap = listOf(4, 3, 2)[level - 1]
        val distance = if (answer == Option.STEP) 1 else leap
        val low = (0..4 - distance).random(random)
        val (first, second) = listOf(low, low + distance).shuffled(random)
        return StepQuestion(nextTonic(level), first, second, leap)
    }

    /** Una melodia sui primi cinque gradi: prima solo note vicine, poi almeno un salto, poi quattro note. */
    private fun degreeMelody(level: Int, answer: List<Degree>?, extra: Int): RebuildQuestion {
        val length = (if (level == 3) 4 else 3) + extra
        fun fits(notes: List<Degree>): Boolean {
            val distances = notes.zipWithNext { a, b -> abs(a.step - b.step) }
            return notes.size == length && 0 !in distances && when (level) {
                1 -> distances.all { it == 1 }
                2 -> distances.any { it > 1 }
                else -> true
            }
        }
        var notes = answer?.takeIf(::fits)
        while (notes == null) {
            notes = List(length) { Degree.FIRST_FIVE.random(random) }.takeIf { fits(it) && it != lastSequence }
        }
        lastSequence = notes
        return RebuildQuestion(nextTonic(level), notes, Degree.FIRST_FIVE, Exercise.DEGREE_MELODY)
    }

    /** Il clic sparisce al secondo gradino; al terzo il ritmo è dentro una melodia. */
    private fun bar(level: Int) = Bar.random(random, nextTonic(2), clicked = level == 1, melodic = level == 3)

    private fun nextRhythm(from: List<Rhythm>, answer: Rhythm?): Rhythm =
        (answer?.takeIf { it in from } ?: from.filter { it != lastRhythm }.random(random)).also { lastRhythm = it }

    private fun length(level: Int, answer: Int?): LengthQuestion {
        val choices = if (level == 1) listOf(1, 2, 4) else listOf(1, 2, 3, 4)
        val beats = answer?.takeIf { it in choices } ?: lengthBags.getOrPut(choices.size) { Bag(random) { choices } }.next()
        val tonic = nextTonic(2)
        // Quattro semiminime, poi la nota di casa tenuta all'inizio della battuta dopo.
        val before = if (level == 3) tonalMelody(random, BEATS_PER_BAR + 1, 0).dropLast(1).map { tonic + scale(it) } else emptyList()
        return LengthQuestion(HeldBar.random(random, tonic), before, beats, choices)
    }

    private fun rests(level: Int, answer: List<Cell>?): RestsQuestion {
        return RestsQuestion(HeldBar.random(random, nextTonic(2)), nextCells(Cell.bars(level), answer), Cell.tiles(level))
    }

    /** Mai la battuta appena sentita, tranne quando si ripropone un errore. */
    private fun nextCells(bars: List<List<Cell>>, answer: List<Cell>?) =
        (answer?.takeIf { it in bars } ?: bars.filter { it != lastCells }.random(random)).also { lastCells = it }

    /** Prima un tempo, poi l'altro, poi uno dei due dentro una melodia. */
    private fun meter(level: Int, answer: List<Cell>?, rhythms: (Meter) -> List<List<Cell>> = Meter::rhythms): Pair<MeterBar, List<Cell>> {
        val meter = when (level) {
            1 -> Meter.THREE_FOUR
            2 -> Meter.SIX_EIGHT
            else -> Meter.entries.firstOrNull { answer != null && answer in it.rhythms } ?: meters.next()
        }
        return MeterBar.random(random, meter, nextTonic(2), melodic = level == 3) to nextCells(rhythms(meter), answer)
    }

    /** Nella melodia ci sono anche crome, che cadono già in levare: bisogna seguire l'ultima nota. */
    private fun offbeat(level: Int, answer: Option): OffbeatQuestion {
        val before = when (level) {
            1 -> emptyList()
            2 -> List(3) { Cell.QUARTER }
            else -> List(3) { Cell.QUARTER }.toMutableList().also { it[random.nextInt(3)] = Cell.EIGHTHS }
        }
        return OffbeatQuestion(SplitBar.steady(random, nextTonic(2), melodic = level == 3), before, answer)
    }

    private fun syncopation(level: Int, answer: List<Cell>?): SyncopationQuestion {
        val all = Cell.syncopations(level)
        val choices = all.filter { answer in it }.ifEmpty { all }.random(random)
        val right = answer?.takeIf { it in choices } ?: choices[rhythmPositions.next()]
        return SyncopationQuestion(SplitBar.steady(random, nextTonic(2)), right, choices.shuffled(random))
    }

    private fun group(exercise: Exercise, level: Int, answer: Cell?): GroupQuestion {
        val split = exercise == Exercise.SPLIT
        val choices = if (split) Cell.SPLITS else Cell.groups(level)
        val cell = answer?.takeIf { it in choices } ?: groupBags.getOrPut(choices) { Bag(random) { choices } }.next()
        val at = random.nextInt(BEATS_PER_BAR)
        val template = when {
            split && level == 1 -> List(BEATS_PER_BAR) { null }
            // Dopo il battito da riconoscere resta solo il clic.
            split && level == 2 -> listOf(null, Cell.REST)
            else -> List(BEATS_PER_BAR) { if (it == at) null else Cell.QUARTER }
        }
        return GroupQuestion(exercise, SplitBar.random(random, nextTonic(2), melodic = split && level == 3), template, cell, choices)
    }

    private fun tapRhythm(level: Int, answer: Rhythm?): TapRhythmQuestion {
        val rhythms = MIXED_RHYTHMS.filter { rhythm ->
            val pairs = rhythm.count { it == Figure.EIGHTHS }
            if (level == 1) pairs == 1 else if (level == 2) pairs > 1 else true
        }
        return TapRhythmQuestion(Bar.random(random, nextTonic(2), clicked = true, melodic = level == 3), nextRhythm(rhythms, answer))
    }

    /** Tre disegni sempre più simili. All'ultimo gradino hanno lo stesso numero di note: contarle non basta. */
    private fun rhythm(level: Int, answer: Rhythm?): RhythmQuestion {
        fun distance(a: Rhythm, b: Rhythm) = a.zip(b).count { (x, y) -> x != y }
        val from = if (level == 3) MIXED_RHYTHMS else ALL_RHYTHMS
        val right = nextRhythm(from, answer)
        while (true) {
            val (second, third) = (from - setOf(right)).shuffled(random).take(2)
            val distances = listOf(distance(right, second), distance(right, third), distance(second, third))
            val fits = when (level) {
                1 -> distances.all { it >= 2 }
                // Una catena di ritmi vicini: quello giusto può starne anche a un'estremità.
                2 -> distances.sorted() == listOf(1, 1, 2)
                else -> listOf(right, second, third).map { it.count { figure -> figure == Figure.EIGHTHS } }.toSet().size == 1
            }
            if (!fits) continue
            val choices = mutableListOf(second, third).also { it.add(rhythmPositions.next(), right) }
            return RhythmQuestion(Bar.random(random, nextTonic(2), clicked = true, melodic = false), right, choices)
        }
    }

    /** [choices] si restringe nelle lezioni finché il 3 non è stato presentato. */
    fun rebuild(level: Int, choices: List<Degree> = Degree.TRIAD, answer: List<Degree>? = null, extra: Int = 0): RebuildQuestion {
        val length = level + 1 + extra
        var sequence = answer?.takeIf { it.size == length && choices.containsAll(it) }
        while (sequence == null) {
            val candidate = List(length) { choices.random(random) }
            // Mai la stessa nota due volte di seguito, mai la sequenza appena sentita (se ce n'è un'altra).
            val repeats = candidate.zipWithNext().any { (a, b) -> a == b }
            if (!repeats && (candidate != lastSequence || choices.size == 2)) sequence = candidate
        }
        lastSequence = sequence
        return RebuildQuestion(nextTonic(level), sequence, choices)
    }

    private fun wider(level: Int, answer: Option): WiderQuestion {
        val differences = listOf(6..10, 3..5, 2..2)[level - 1]
        val (narrow, wide) = Interval.entries.flatMap { a -> Interval.entries.map { a to it } }
            .filter { (a, b) -> b.semitones - a.semitones in differences }.random(random)
        val intervals = if (answer == Option.FIRST) listOf(wide, narrow) else listOf(narrow, wide)
        // All'inizio si sale sempre; ogni partenza va bene per entrambi, così nel confronto possono averla uguale.
        val up = level == 1 || random.nextBoolean()
        val reach = if (up) wide.semitones else -wide.semitones
        return WiderQuestion(List(2) { start(reach) }, intervals, up)
    }

    private fun nextInterval(choices: List<Interval>, answer: Interval? = null) =
        answer?.takeIf { it in choices } ?: intervalBags.getOrPut(choices) { Bag(random) { choices } }.next()

    private fun isolated(exercise: Exercise, level: Int, up: Boolean, answer: Interval?): IsolatedIntervalQuestion {
        val choices = intervals(exercise, level)
        val interval = nextInterval(choices, answer)
        return IsolatedIntervalQuestion(exercise, start(if (up) interval.semitones else -interval.semitones), interval, up, choices)
    }

    /** Prima da casa in su, poi da ogni gradino, poi anche in discesa. */
    private fun inKey(level: Int, answer: Interval?): KeyIntervalQuestion {
        val choices = intervals(Exercise.INTERVALS_IN_KEY, level)
        val interval = nextInterval(choices, answer)
        val low = (if (level == 1) 0..0 else 0..6).flatMap { from -> (from + 1..7).map { from to it } }
            .filter { (from, to) -> scale(to) - scale(from) == interval.semitones }.random(random)
        val down = level == 3 && random.nextBoolean()
        return KeyIntervalQuestion(nextTonic(level), if (down) low.second else low.first, if (down) low.first else low.second, choices)
    }

    /** Le altre due coppie sono sempre più vicine a quella giusta; all'ultimo gradino una dista mezzo tono. */
    private fun findInterval(level: Int): FindIntervalQuestion {
        val choices = intervals(Exercise.FIND_INTERVAL, level)
        val target = nextInterval(choices)
        fun distance(a: Interval, b: Interval) = abs(a.semitones - b.semitones)
        val others = if (level == 1) {
            (choices - target).shuffled(random)
        } else {
            val near = Interval.entries.filter { distance(it, target) in if (level == 2) 2..4 else 1..2 }
            near.flatMap { a -> near.map { a to it } }
                .filter { (a, b) -> if (level == 2) distance(a, b) >= 2 else a != b && (distance(a, target) == 1 || distance(b, target) == 1) }
                .random(random).toList()
        }
        val answer = pairPositions.next()
        val candidates = others.toMutableList().also { it.add(answer, target) }
        val up = level == 1 || random.nextBoolean()
        val reach = candidates.maxOf { it.semitones }.let { if (up) it else -it }
        return FindIntervalQuestion(start(reach), up, candidates, answer, referenceStart = start(reach))
    }

    private fun chordQuality(level: Int, answer: Option): ChordQualityQuestion {
        if (level < 3) return ChordQualityQuestion(start(7), answer, broken = level == 1)
        val position = positions.next()
        // La nota più alta, e per il basso un registro che un telefono fa ancora sentire.
        val top = listOf(7, 12, 16)[position]
        val root = (LOWEST_BASS + 12..RANGE.last - top).filter { it != lastStart }.random(random).also { lastStart = it }
        return ChordQualityQuestion(root, answer, broken = false, position, bass = true)
    }

    /** La voce seguita fa prima salti ampi, poi passi piccoli; alla fine l'altra voce va dalla parte opposta. */
    private fun voice(level: Int, voice: Voice, answer: Option): VoiceQuestion {
        val tonic = nextTonic(level, CHORD_TONICS)
        val other = if (voice == Voice.TOP) Voice.BASS else Voice.TOP
        val chords = voicings(tonic)
        fun move(voice: Voice, a: Voicing, b: Voicing) = b.voice(voice, tonic) - a.voice(voice, tonic)
        val (first, second) = chords.flatMap { a -> chords.map { a to it } }.filter { (a, b) ->
            val mine = move(voice, a, b)
            val others = move(other, a, b)
            val fits = when {
                // Una voce ferma non inganna solo se si muove l'altra.
                mine == 0 -> level == 1 || others != 0
                level == 1 -> abs(mine) >= 5
                level == 2 -> voice == Voice.BASS || abs(mine) <= 2
                else -> mine.sign == -others.sign
            }
            fits && mine.sign == when (answer) { Option.UP -> 1; Option.DOWN -> -1; else -> 0 }
        }.random(random)
        return VoiceQuestion(tonic, listOf(first, second), voice, strongBass = voice == Voice.BASS && level == 1)
    }

    private fun voicings(tonic: Int) = Voicing.ALL.filter { it.bass(tonic) >= LOWEST_BASS }

    private fun chord(exercise: Exercise, level: Int, answer: Harmony?): ChordQuestion {
        val choices = harmonies(exercise, level)
        val harmony = nextHarmony(choices, answer)
        val tonic = nextTonic(level, CHORD_TONICS)
        return ChordQuestion(tonic, voicing(harmony, tonic, varied = level == 3), choices, exercise)
    }

    private fun nextHarmony(choices: List<Harmony>, answer: Harmony?) =
        answer?.takeIf { it in choices } ?: harmonyBags.getOrPut(choices) { Bag(random) { choices } }.next()

    private fun voicing(harmony: Harmony, tonic: Int, varied: Boolean) = when {
        !varied -> Voicing.close(harmony)
        harmony in Harmony.MAIN -> voicings(tonic).filter { it.harmony == harmony }.random(random)
        else -> Voicing(harmony, harmony.tops.random(random))
    }

    private fun progression(exercise: Exercise, level: Int, answer: List<Harmony>?, extra: Int): ProgressionQuestion {
        val length = extra + if (exercise == Exercise.BASS_LINE) (if (level == 3) 4 else 3) else if (level == 1) 3 else 4
        fun fits(chords: List<Harmony>) = chords.size == length && chords.zipWithNext().all { (a, b) -> a != b }
        var chords = answer?.takeIf(::fits)
        while (chords == null) chords = List(length) { Harmony.MAIN.random(random) }.takeIf { fits(it) && it != lastProgression }
        lastProgression = chords
        val tonic = nextTonic(level, CHORD_TONICS)
        return ProgressionQuestion(
            exercise, tonic, chords.map { voicing(it, tonic, varied = level == 3) },
            strongBass = exercise == Exercise.BASS_LINE && level == 1,
        )
    }

    /** Prima la cadenza, poi una melodia con il suo accordo di casa, poi la melodia da sola. Tocca sempre il 3 e finisce a casa. */
    private fun mode(level: Int, answer: Option): ModeQuestion {
        val steps = if (level == 1) emptyList() else tonalMelody(random, (5..8).random(random), 0)
        // Anche al primo gradino cambia sempre: altrimenti basterebbe confrontare con la domanda prima.
        return ModeQuestion(nextTonic(2, CHORD_TONICS), answer, steps, chord = level == 2)
    }

    private fun chordType(level: Int, answer: ChordType?): ChordTypeQuestion {
        val choices = chordTypes(level)
        val type = answer?.takeIf { it in choices } ?: chordTypeBags.getOrPut(choices) { Bag(random) { choices } }.next()
        return ChordTypeQuestion(start(ChordType.MAJOR_SEVENTH.notes.last()), type, choices)
    }

    private fun inversion(level: Int, answer: Option): InversionQuestion {
        // Le voci sopra cambiano posizione, così la risposta sta solo nel basso.
        val position = positions.next()
        val root = (LOWEST_BASS + 12..RANGE.last - listOf(7, 12, 16)[position]).filter { it != lastStart }.random(random).also { lastStart = it }
        return InversionQuestion(root, minor = level == 3 && random.nextBoolean(), position, answer, strongBass = level == 1)
    }

    /** Un giro comune a cui manca un accordo, mai il primo. All'ultimo gradino l'accordo da trovare può essere un rivolto. */
    private fun complete(level: Int, answer: Harmony?): CompleteQuestion {
        val mode = if (level == 2) Mode.MINOR else Mode.MAJOR
        val choices = if (mode == Mode.MINOR) Harmony.MINOR_KEY else Harmony.MAJOR_KEY
        val harmony = nextHarmony(choices, answer)
        val giri = if (mode == Mode.MINOR) CompleteQuestion.MINOR else CompleteQuestion.MAJOR
        val (giro, missing) = giri.flatMap { giro -> (1..giro.lastIndex).filter { giro[it] == harmony }.map { giro to it } }
            .filter { it.first != lastProgression }.random(random)
        lastProgression = giro
        val inverted = Voicing.INVERTED.filter { it.harmony == harmony }.takeIf { level == 3 && random.nextInt(3) > 0 }.orEmpty()
        val chords = giro.mapIndexed { i, chord -> if (i == missing && inverted.isNotEmpty()) inverted.random(random) else Voicing.close(chord) }
        return CompleteQuestion(nextTonic(level, CHORD_TONICS), mode, chords, missing, choices)
    }

    /**
     * Una melodia nella scala e la stessa con una nota fuori, a mezzo tono da quella che la segue. Restituisce le due melodie,
     * in semitoni sopra casa, e la posizione della nota. Con [stranger] la nota fuori scala è quella.
     */
    private fun strangerInMelody(length: Int, stranger: Chromatic? = null): Triple<List<Int>, List<Int>, Int> {
        while (true) {
            val steps = List(length) { (0..7).random(random) }
            if (!singable(steps)) continue
            val inside = steps.map { scale(it) }
            val index = (1..length - 2).random(random)
            val note = inside[index + 1] + sign()
            val found = Chromatic.of(note) ?: continue
            if (stranger != null && found != stranger) continue
            // La nota sostituita è vicina e sta dalla stessa parte: la forma della melodia non tradisce la risposta.
            if (abs(note - inside[index]) != 1 || note == inside[index - 1]) continue
            return Triple(inside, inside.toMutableList().also { it[index] = note }, index)
        }
    }

    private fun outside(level: Int, answer: Option, extra: Int): OutsideQuestion {
        val tonic = nextTonic(level)
        if (level > 1) return strangerInMelody(level * 2 + extra).let { (inside, outside, index) -> OutsideQuestion(tonic, inside, outside, index, answer) }
        val stranger = Chromatic.entries.random(random)
        val near = listOf(stranger.lower, stranger.upper).random(random)
        return OutsideQuestion(tonic, listOf(near.semitones), listOf(stranger.semitones), 0, answer)
    }

    private fun chromatic(level: Int, answer: Chromatic?): ChromaticQuestion {
        val choices = chromatics(level)
        val stranger = answer?.takeIf { it in choices } ?: chromaticBags.getOrPut(choices) { Bag(random) { choices } }.next()
        val tonic = nextTonic(level)
        if (level < 3) return ChromaticQuestion(tonic, listOf(stranger.semitones), 0, choices)
        return strangerInMelody(4, stranger).let { (_, line, index) -> ChromaticQuestion(tonic, line, index, choices) }
    }

    /** Un inizio che fissa la tonalità e un finale, uguale in ogni tonalità, che porta alla casa di arrivo. */
    private fun chordPath(tonic: Int, shift: Int, mode: Mode): KeyPath {
        val start = listOf(
            listOf(Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT, Harmony.TONIC),
            listOf(Harmony.TONIC, Harmony.SUPERTONIC, Harmony.DOMINANT, Harmony.TONIC),
        ).random(random)
        val end = if (mode == Mode.MINOR) {
            listOf(Harmony.MINOR_SUBDOMINANT, Harmony.DOMINANT, Harmony.MINOR_TONIC)
        } else {
            listOf(listOf(Harmony.SUBDOMINANT, Harmony.SUPERTONIC).random(random), Harmony.DOMINANT, Harmony.TONIC)
        }
        return KeyPath(tonic, shift, mode, start.map(Voicing::close), end.map(Voicing::close))
    }

    /** Una tonalità da cui anche il basso della casa nuova resta udibile. */
    private fun tonicBefore(shift: Int) = nextTonic(2, CHORD_TONICS.filter { it + shift - 12 >= LOWEST_BASS })

    private fun keyChange(level: Int, answer: Option): KeyChangeQuestion {
        val changes = answer == Option.NEW_KEY
        if (level < 3) {
            val shift = if (!changes) 0 else if (level == 1) listOf(-4, -3, 3).random(random) else listOf(-5, 5).random(random)
            return KeyChangeQuestion(chordPath(tonicBefore(shift), shift, Mode.MAJOR))
        }
        // Verso il 5 la nota nuova è il 7 della casa nuova, verso il 4 è il suo 4: la melodia deve toccarla.
        val shift = if (changes) listOf(-5, 5).random(random) else 0
        val needed = if (shift == -5) -1 else if (shift == 5) 3 else null
        val first = tonalMelody(random, 6, 0)
        val second = generateSequence { tonalMelody(random, 7, 0) }.first { needed == null || needed in it }
        return KeyChangeQuestion(KeyPath(tonicBefore(shift), shift, Mode.MAJOR, melodies = listOf(first, second)))
    }

    private fun newKey(level: Int, answer: Degree?): NewKeyQuestion {
        val choices = newKeys(level)
        val degree = nextDegree(choices, answer)
        // La casa nuova può stare sotto la vecchia. Sul 2, sul 3 e sul 6 la tonalità vicina è minore.
        val shift = if (degree.semitones > 5) degree.semitones - 12 else degree.semitones
        val mode = if (degree == Degree.FOUR || degree == Degree.FIVE) Mode.MAJOR else Mode.MINOR
        return NewKeyQuestion(chordPath(tonicBefore(shift), shift, mode), degree, choices)
    }

    private fun changedBar(level: Int, answer: Int?): ChangedBarQuestion {
        val length = level + 1
        val bar = answer?.takeIf { it < length } ?: changedBags.getOrPut(-length) { Bag(random) { (0 until length).toList() } }.next()
        while (true) {
            val phrase = randomPhrase(random, length)
            // Mai la prima nota della frase né l'ultima: quelle si notano anche senza ricordare il resto.
            val note = phrase[bar].indices.filter { (bar > 0 || it > 0) && (bar < length - 1 || it < phrase[bar].lastIndex) }.random(random)
            val step = phrase[bar][note].step + listOf(-3, -2, 2, 3).random(random)
            val changed = phrase[bar].toMutableList().also { it[note] = it[note].copy(step = step) }
            val line = phrase.flatMapIndexed { i, notes -> if (i == bar) changed else notes }.map { it.step }
            if (step in -1..7 && line.zipWithNext().all { (a, b) -> abs(a - b) in 1..4 }) return ChangedBarQuestion(nextTonic(2), phrase, bar, changed)
        }
    }

    private fun transcribe(level: Int, answer: List<Degree>?): TranscribeQuestion {
        val fragments = FRAGMENTS[if (level == 1) 0 else 1]
        val same = fragments.filter { fragment -> fragment.notes.map { Degree.at(it.step) } == answer }
        // Prima il brano e poi il pezzo: altrimenti uscirebbero quasi sempre i brani più lunghi.
        val fragment = same.ifEmpty { fragments.filter { it.tune != lastFragment?.tune } }.groupBy { it.tune }.values.random(random).random(random)
        lastFragment = fragment
        val tonics = TONICS.filter { tonic -> fragment.notes.all { tonic + scale(it.step, fragment.tune.mode) in RANGE } }
        return TranscribeQuestion(nextTonic(2, tonics), fragment, accompanied = level == 3)
    }

    /** Al primo gradino la tonalità cambia ogni quattro domande, poi a ogni domanda. */
    fun nextTonic(level: Int, from: List<Int> = TONICS): Int {
        val current = tonic
        if (current !in from || level > 1 || questionsInKey >= 4) {
            tonic = from.filter { it != current }.random(random)
            questionsInKey = 0
        }
        questionsInKey++
        return tonic!!
    }

    /** Una zona della tastiera per l'ascolto guidato. */
    fun nextBoard() = blues.nextBoard(1)

    companion object {
        /** Gli intervalli tra cui scegliere, o da trovare, a ogni gradino. */
        fun intervals(exercise: Exercise, level: Int): List<Interval> = when {
            exercise == Exercise.INTERVALS_IN_KEY && level == 1 -> Interval.GROUPS[1]
            exercise == Exercise.INTERVALS_IN_KEY && level == 2 -> Interval.GROUPS[2]
            exercise == Exercise.INTERVALS_IN_KEY -> listOf(
                Interval.MINOR_THIRD, Interval.MAJOR_THIRD, Interval.FOURTH, Interval.FIFTH, Interval.MAJOR_SIXTH, Interval.OCTAVE,
            )
            exercise == Exercise.FIND_INTERVAL && level == 3 -> Interval.entries - Interval.TRITONE
            else -> Interval.GROUPS[level - 1]
        }

        val TONICS = (56..66).toList()

        /** Con gli accordi restano udibili sia la nota più alta sia il basso. */
        val CHORD_TONICS = (58..65).toList()

        /** Il basso più grave, sol1: sotto, dall'altoparlante di un telefono si perde. */
        const val LOWEST_BASS = 43

        /**
         * Nel livello 6 prima riposo e tensione, poi si aggiunge il IV. Nel livello 7 il vi si confronta con il I e il V,
         * il ii con il IV e il V, poi si mescolano tutti; in minore si procede allo stesso modo.
         */
        fun harmonies(exercise: Exercise, level: Int): List<Harmony> = when {
            exercise == Exercise.CHORDS -> if (level == 1) listOf(Harmony.TONIC, Harmony.DOMINANT) else Harmony.MAIN
            exercise == Exercise.MINOR_CHORDS -> when (level) {
                1 -> listOf(Harmony.MINOR_TONIC, Harmony.DOMINANT, Harmony.MINOR_SUBMEDIANT)
                2 -> listOf(Harmony.MINOR_SUBDOMINANT, Harmony.DOMINANT, Harmony.MINOR_SUBTONIC)
                else -> Harmony.MINOR_KEY
            }
            level == 1 -> listOf(Harmony.TONIC, Harmony.DOMINANT, Harmony.SUBMEDIANT)
            level == 2 -> listOf(Harmony.SUPERTONIC, Harmony.SUBDOMINANT, Harmony.DOMINANT)
            else -> Harmony.MAJOR_KEY
        }

        /** Prima i gradi stabili, con il 3 abbassato, poi il 6 e il 7. */
        fun minorChoices(level: Int): List<Degree> = when (level) {
            1 -> Degree.TRIAD
            2 -> listOf(Degree.FIVE, Degree.SIX, Degree.SEVEN)
            else -> Degree.entries
        }

        fun chordTypes(level: Int): List<ChordType> = when (level) {
            1 -> listOf(ChordType.MAJOR, ChordType.MINOR, ChordType.SEVENTH)
            2 -> listOf(ChordType.SEVENTH, ChordType.MINOR_SEVENTH, ChordType.MAJOR_SEVENTH)
            else -> ChordType.entries
        }

        fun chromatics(level: Int): List<Chromatic> =
            if (level == 1) listOf(Chromatic.FLAT_THREE, Chromatic.SHARP_FOUR, Chromatic.FLAT_SEVEN) else Chromatic.entries

        fun newKeys(level: Int): List<Degree> = when (level) {
            1 -> listOf(Degree.FOUR, Degree.FIVE)
            2 -> listOf(Degree.FOUR, Degree.FIVE, Degree.SIX)
            else -> listOf(Degree.TWO, Degree.THREE, Degree.FOUR, Degree.FIVE, Degree.SIX)
        }

        /** I pezzi da trascrivere: prima cinque o sei note, poi sette o otto. */
        val FRAGMENTS by lazy { listOf(Fragment.all(5..6), Fragment.all(7..8)) }

        fun knownDegrees(numberLevel: Int): List<Degree> =
            if (numberLevel == 1) listOf(Degree.ONE, Degree.FIVE) else Degree.TRIAD

        /** Prima si aggiunge il 2, poi il 4, poi si mescolano tutti. */
        fun degreeChoices(level: Int): List<Degree> = when (level) {
            1 -> listOf(Degree.ONE, Degree.TWO, Degree.THREE)
            2 -> listOf(Degree.THREE, Degree.FOUR, Degree.FIVE)
            else -> Degree.FIRST_FIVE
        }

        /** Prima si aggiunge il 6, poi il 7, poi si mescolano tutti. */
        fun scaleChoices(level: Int): List<Degree> = when (level) {
            1 -> listOf(Degree.FOUR, Degree.FIVE, Degree.SIX)
            2 -> listOf(Degree.FIVE, Degree.SIX, Degree.SEVEN)
            else -> Degree.entries
        }
    }
}
