package app.recia.exercise

import app.recia.music.ALL_RHYTHMS
import app.recia.music.BEATS_PER_BAR
import app.recia.music.Bar
import app.recia.music.Degree
import app.recia.music.Figure
import app.recia.music.Harmony
import app.recia.music.Interval
import app.recia.music.MIXED_RHYTHMS
import app.recia.music.Rhythm
import app.recia.music.Tune
import app.recia.music.Voice
import app.recia.music.Voicing
import app.recia.music.scale
import app.recia.music.tonalMelody
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

/** Note usate nelle domande: da sol2 a sol4 in notazione italiana, circa 196–784 Hz. */
val RANGE = 55..79

/** Genera domande sempre nuove, con risposte giuste distribuite in modo equilibrato. */
class QuestionFactory(private val random: Random = Random.Default) {
    private val shapes = Bag { Shape.entries }
    private val positions = Bag { listOf(0, 1, 2) }
    private val rhythmPositions = Bag { listOf(0, 1, 2) }
    private val optionBags = Exercise.entries.associateWith { exercise -> Bag { Option.of(exercise).orEmpty() } }
    private val degreeBags = mutableMapOf<List<Degree>, Bag<Degree>>()
    private val changedBags = mutableMapOf<Int, Bag<Int>>()
    private val intervalBags = mutableMapOf<List<Interval>, Bag<Interval>>()
    private val harmonyBags = mutableMapOf<List<Harmony>, Bag<Harmony>>()
    private var lastProgression: List<Harmony>? = null
    private val pairPositions = Bag { listOf(0, 1, 2) }
    private var tonic: Int? = null
    private var questionsInKey = 0
    private var lastSequence: List<Degree>? = null
    private var lastRhythm: Rhythm? = null
    private var lastStart: Int? = null

    /** Una domanda sul gradino [level]. [forced] ripropone la risposta giusta di un errore precedente. */
    fun question(exercise: Exercise, level: Int, forced: Any? = null, degrees: List<Degree> = Degree.TRIAD): Question {
        val sequence = forced as? List<*>
        fun option() = forced as? Option ?: optionBags.getValue(exercise).next()
        return when (exercise) {
            Exercise.SAME -> same(level, option())
            Exercise.DIRECTION -> direction(level, option())
            Exercise.SHAPE -> shape(level, forced as? Shape)
            Exercise.MEMORY -> memory(level, option())
            Exercise.MELODY -> melody(level, option())
            Exercise.ON_BEAT -> onBeat(level, option())
            Exercise.TAP -> tap(level)
            Exercise.RESOLVED -> resolved(level, option())
            Exercise.FIND_HOME -> findHome(level)
            Exercise.HOME_OR_NOT -> homeOrNot(level, option())
            Exercise.NUMBER -> number(level, forced as? Degree)
            Exercise.REBUILD -> rebuild(level, degrees, sequence?.filterIsInstance<Degree>())
            Exercise.SING -> sing(level)
            Exercise.STEP -> step(level, option())
            Exercise.DEGREES -> degrees(level, forced as? Degree)
            Exercise.RHYTHM -> rhythm(level, sequence?.filterIsInstance<Figure>())
            Exercise.DEGREE_MELODY -> degreeMelody(level, sequence?.filterIsInstance<Degree>())
            Exercise.COMPOSE -> ComposeQuestion(bar(level), nextRhythm(MIXED_RHYTHMS, sequence?.filterIsInstance<Figure>()))
            Exercise.TAP_RHYTHM -> tapRhythm(level, sequence?.filterIsInstance<Figure>())
            Exercise.PULL -> pull(level, option())
            Exercise.SCALE_DEGREES -> scaleDegrees(level, forced as? Degree)
            Exercise.CHANGED -> changed(level, forced as? Int)
            Exercise.MISSING -> missing(level, forced as? Degree)
            Exercise.SCALE_MELODY -> scaleMelody(level, sequence?.filterIsInstance<Degree>())
            Exercise.WIDER -> wider(level, option())
            Exercise.INTERVALS_UP -> isolated(exercise, level, up = true, forced as? Interval)
            Exercise.INTERVALS_DOWN -> isolated(exercise, level, up = false, forced as? Interval)
            Exercise.INTERVALS_TOGETHER -> isolated(exercise, level, up = true, forced as? Interval)
            Exercise.INTERVALS_IN_KEY -> inKey(level, forced as? Interval)
            Exercise.FIND_INTERVAL -> findInterval(level)
            Exercise.CHORD_QUALITY -> chordQuality(level, option())
            Exercise.TOP_VOICE -> voice(level, Voice.TOP, option())
            Exercise.BASS_VOICE -> voice(level, Voice.BASS, option())
            Exercise.CHORDS -> chord(level, forced as? Harmony)
            Exercise.BASS_LINE, Exercise.PROGRESSION -> progression(exercise, level, sequence?.filterIsInstance<Harmony>())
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

    private fun memory(level: Int, answer: Option): MemoryQuestion {
        val distance = listOf(5, 3, 2)[level - 1]
        while (true) {
            val notes = scaleNotes(level + 1)
            if (notes.toSet().size < notes.size) continue
            if (answer == Option.YES) return MemoryQuestion(notes, notes.random(random))
            val strangers = RANGE.filter { note -> notes.minOf { abs(it - note) } == distance }
            if (strangers.isNotEmpty()) return MemoryQuestion(notes, strangers.random(random))
        }
    }

    private fun melody(level: Int, answer: Option): MelodyQuestion {
        while (true) {
            val tonic = nextTonic(2)
            val notes = scaleNotes(level + 2, tonic)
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

    private fun number(exercise: Exercise, choices: List<Degree>, tonic: Int, twoOctaves: Boolean, answer: Degree?): NumberQuestion {
        val degree = nextDegree(choices, answer)
        // Il 6 e il 7 si spostano anche in basso, dove stanno appena sotto casa.
        val octaves = listOf(1, -1).filter { tonic + 12 * it + degree.semitones in RANGE && (it > 0 || degree.homeStep == 7) }
        val octave = if (twoOctaves && octaves.isNotEmpty() && random.nextBoolean()) octaves.random(random) else 0
        return NumberQuestion(tonic, degree, octave, choices, exercise)
    }

    private fun nextDegree(choices: List<Degree>, answer: Degree?) =
        answer?.takeIf { it in choices } ?: degreeBags.getOrPut(choices) { Bag { choices } }.next()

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

    private fun changed(level: Int, answer: Int?): ChangedQuestion {
        val length = level + 2
        val position = answer?.takeIf { it < length } ?: changedBags.getOrPut(length) { Bag { (0 until length).toList() } }.next()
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

    /** Una melodia su tutta la scala. Con tre note c'è sempre il 6 o il 7, che sono la novità. */
    private fun scaleMelody(level: Int, answer: List<Degree>?): RebuildQuestion {
        val length = level + 2
        fun fits(notes: List<Degree>) = notes.size == length && singable(notes.map { it.step }) &&
            (level > 1 || Degree.SIX in notes || Degree.SEVEN in notes)
        var notes = answer?.takeIf(::fits)
        while (notes == null) notes = List(length) { Degree.entries.random(random) }.takeIf { fits(it) && it != lastSequence }
        lastSequence = notes
        return RebuildQuestion(nextTonic(level), notes, Degree.entries, Exercise.SCALE_MELODY)
    }

    private fun step(level: Int, answer: Option): StepQuestion {
        val leap = listOf(4, 3, 2)[level - 1]
        val distance = if (answer == Option.STEP) 1 else leap
        val low = (0..4 - distance).random(random)
        val (first, second) = listOf(low, low + distance).shuffled(random)
        return StepQuestion(nextTonic(level), first, second, leap)
    }

    /** Una melodia sui primi cinque gradi: prima solo note vicine, poi almeno un salto, poi quattro note. */
    private fun degreeMelody(level: Int, answer: List<Degree>?): RebuildQuestion {
        fun fits(notes: List<Degree>): Boolean {
            val distances = notes.zipWithNext { a, b -> abs(a.step - b.step) }
            return notes.size == (if (level == 3) 4 else 3) && 0 !in distances && when (level) {
                1 -> distances.all { it == 1 }
                2 -> distances.any { it > 1 }
                else -> true
            }
        }
        var notes = answer?.takeIf(::fits)
        while (notes == null) {
            notes = List(if (level == 3) 4 else 3) { Degree.FIRST_FIVE.random(random) }.takeIf { fits(it) && it != lastSequence }
        }
        lastSequence = notes
        return RebuildQuestion(nextTonic(level), notes, Degree.FIRST_FIVE, Exercise.DEGREE_MELODY)
    }

    /** Il clic sparisce al secondo gradino; al terzo il ritmo è dentro una melodia. */
    private fun bar(level: Int) = Bar.random(random, nextTonic(2), clicked = level == 1, melodic = level == 3)

    private fun nextRhythm(from: List<Rhythm>, answer: Rhythm?): Rhythm =
        (answer?.takeIf { it in from } ?: from.filter { it != lastRhythm }.random(random)).also { lastRhythm = it }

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
    fun rebuild(level: Int, choices: List<Degree> = Degree.TRIAD, answer: List<Degree>? = null): RebuildQuestion {
        val length = level + 1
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
        answer?.takeIf { it in choices } ?: intervalBags.getOrPut(choices) { Bag { choices } }.next()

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

    private fun chord(level: Int, answer: Harmony?): ChordQuestion {
        val choices = harmonies(level)
        val harmony = answer?.takeIf { it in choices } ?: harmonyBags.getOrPut(choices) { Bag { choices } }.next()
        val tonic = nextTonic(level, CHORD_TONICS)
        return ChordQuestion(tonic, voicing(harmony, tonic, varied = level == 3), choices)
    }

    private fun voicing(harmony: Harmony, tonic: Int, varied: Boolean) =
        if (varied) voicings(tonic).filter { it.harmony == harmony }.random(random) else Voicing.close(harmony)

    private fun progression(exercise: Exercise, level: Int, answer: List<Harmony>?): ProgressionQuestion {
        val length = if (exercise == Exercise.BASS_LINE) (if (level == 3) 4 else 3) else if (level == 1) 3 else 4
        fun fits(chords: List<Harmony>) = chords.size == length && chords.zipWithNext().all { (a, b) -> a != b }
        var chords = answer?.takeIf(::fits)
        while (chords == null) chords = List(length) { Harmony.entries.random(random) }.takeIf { fits(it) && it != lastProgression }
        lastProgression = chords
        val tonic = nextTonic(level, CHORD_TONICS)
        return ProgressionQuestion(
            exercise, tonic, chords.map { voicing(it, tonic, varied = level == 3) },
            strongBass = exercise == Exercise.BASS_LINE && level == 1,
        )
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

    /** Sacchetto da cui si estraggono tutte le risposte prima di ricominciare. */
    private inner class Bag<T>(val content: () -> List<T>) {
        private val left = ArrayDeque<T>()
        private val history = ArrayDeque<T>()

        fun next(): T {
            if (left.isEmpty()) {
                // Due copie per volta: le ultime risposte restano meno prevedibili.
                do {
                    left.clear()
                    left.addAll((content() + content()).shuffled(random))
                } while (history.size == 2 && history[0] == history[1] && left.first() == history[0])
            }
            val value = left.removeFirst()
            history.addLast(value)
            if (history.size > 2) history.removeFirst()
            return value
        }
    }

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

        /** Prima riposo e tensione, poi si aggiunge il IV. */
        fun harmonies(level: Int): List<Harmony> =
            if (level == 1) listOf(Harmony.TONIC, Harmony.DOMINANT) else Harmony.entries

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
