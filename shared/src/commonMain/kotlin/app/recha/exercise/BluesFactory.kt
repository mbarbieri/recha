package app.recha.exercise

import app.recha.music.BluesChord
import app.recha.music.BluesNote
import app.recha.music.Fretboard
import kotlin.math.abs
import kotlin.random.Random

/** Genera le domande del percorso chitarra. */
internal class BluesFactory(private val random: Random) {
    private val optionBags = Exercise.guitar.associateWith { exercise -> Bag(random) { Option.of(exercise).orEmpty() } }
    private val bags = mutableMapOf<List<Any>, Bag<Any>>()
    private var board: Fretboard? = null
    private var questionsOnBoard = 0
    private val sus = SusFactory(random)
    private val modes = ModeFactory(random, ::nextBoard)
    private var lastLick: List<Int>? = null
    private var lastRiff: List<RiffNote>? = null
    private var lastPhrases: Pair<List<Int>, List<Int>>? = null

    fun question(exercise: Exercise, level: Int, forced: Any?): Question {
        fun option() = (forced as? Option)?.takeIf { it in Option.of(exercise)!! } ?: optionBags.getValue(exercise).next()
        return when (exercise) {
            Exercise.BLUES_SEVENTH -> SeventhQuestion((43..52).random(random), option(), inner = level > 1 && random.nextBoolean(), level)
            Exercise.BLUES_CHORDS -> chords(level).let { BluesChordQuestion(nextBoard(level).tonic, next(it, forced), it, shuffle = level == 3) }
            Exercise.TWELVE_BARS -> twelveBars(level, forced)
            Exercise.SUS -> sus.question(level, forced as? Option)
            Exercise.FIND_NOTE, Exercise.MAJOR_NOTE -> findNote(level, forced, major = exercise == Exercise.MAJOR_NOTE)
            Exercise.BLUE_NOTE -> blueNote(level, option())
            Exercise.PENTATONIC -> pentatonic(level, option())
            Exercise.BENDING -> bending(level, option())
            Exercise.LICK -> lick(level, (forced as? List<*>)?.filterIsInstance<Int>())
            Exercise.BLUES_SCALES -> bluesScale(level, option())
            Exercise.MAJOR_LICK -> majorLick(level, (forced as? List<*>)?.filterIsInstance<Int>())
            else -> modes.question(exercise, level, forced)
        }
    }

    /** Al primo gradino la zona della tastiera cambia ogni quattro domande, poi a ogni domanda. */
    fun nextBoard(level: Int): Fretboard {
        val current = board
        if (current == null || level > 1 || questionsOnBoard >= 4) {
            board = Fretboard.HOME_FRETS.filter { it != current?.homeFret }.random(random).let(::Fretboard)
            questionsOnBoard = 0
        }
        questionsOnBoard++
        return board!!
    }

    /** La risposta di un errore precedente, se c'è ancora, oppure la prossima da un sacchetto. */
    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> next(choices: List<T>, forced: Any?): T =
        (choices.firstOrNull { it == forced } ?: bags.getOrPut(choices) { Bag(random) { choices } }.next()) as T

    /** Prima quattro battute intere, poi un pezzo dalla partenza segnata, poi sempre dall'inizio. */
    private fun twelveBars(level: Int, forced: Any?): TwelveBarQuestion {
        val tonic = nextBoard(level).tonic
        if (level == 1) return next(listOf(1, 2, 3), forced).let { TwelveBarQuestion(tonic, rows = true, it * 4 - 3, it) }
        if (level == 3) return TwelveBarQuestion(tonic, rows = false, 1, next((3..12).toList(), forced))
        val stop = next((2..12).toList(), forced)
        return TwelveBarQuestion(tonic, rows = false, listOf(1, 3, 5, 7, 9).filter { stop - it in 1..5 }.random(random), stop)
    }

    private fun findNote(level: Int, forced: Any?, major: Boolean): FindNoteQuestion {
        val board = nextBoard(level).copy(major = major)
        val choices = if (major) majorNotes(level) else notes(level)
        val note = next(choices, forced)
        val strings = if (level < 4) 4 else 6
        val help = if (level < 3) BoardHelp.NUMBERS else if (level == 3) BoardHelp.DOTS else BoardHelp.EMPTY
        return FindNoteQuestion(board, board.positions(listOf(note), strings).random(random), choices, help, strings)
    }

    private fun blueNote(level: Int, answer: Option): BlueNoteQuestion {
        val riffs = RIFFS[level - 1].getValue(answer).filter { it != lastRiff }
        return BlueNoteQuestion(nextBoard(level).tonic, riffs.random(random).also { lastRiff = it })
    }

    /** La frase tocca sempre il secondo e il terzo gradino: lì sta la terza, bassa o alta. */
    private fun pentatonic(level: Int, answer: Option): PentatonicQuestion {
        val tonic = nextBoard(level).tonic
        if (level == 1) return (0..5).toList().let { PentatonicQuestion(tonic, if (random.nextBoolean()) it else it.reversed(), answer) }
        val length = if (level == 2) 6 else 4
        while (true) {
            val steps = List(length - 1) { (-1..5).random(random) } + 0
            if (1 in steps && 2 in steps && steps.zipWithNext().all { (a, b) -> abs(a - b) in 1..2 }) return PentatonicQuestion(tonic, steps, answer)
        }
    }

    /** Si parte quasi sempre dal 4, da cui mezzo tono porta al ♭5 e un tono al 5; a volte dal ♭3. */
    private fun bending(level: Int, answer: Option): BendingQuestion {
        val tonic = nextBoard(level).tonic
        val start = if (random.nextInt(3) > 0) 5 else 3
        if (level < 3) return BendingQuestion(tonic, start, answer, arrivalHeard = level == 1)
        val before = listOf(listOf(7), listOf(10, 7), listOf(12, 10), listOf(0)).random(random)
        val after = listOf(listOf(0), listOf(3, 0), listOf(3, 0, -2), listOf(0, -2, 0)).filter { it.first() != start }.random(random)
        return BendingQuestion(tonic, start, answer, arrivalHeard = false, before, after)
    }

    /** Note vicine sulla scala, che finiscono sull'1 o sul 5. All'ultimo gradino il ♭5 passa una volta tra il 4 e il 5. */
    private fun lick(level: Int, forced: List<Int>?): LickQuestion {
        val length = level + 2
        val scale = if (level == 3) BluesNote.BLUES else BluesNote.MINOR_PENTATONIC
        val board = nextBoard(level)
        val range = board.positions(scale, 4).map(board::semitones)
        fun fits(notes: List<Int>) = notes.size == length && range.containsAll(notes) && BluesNote.at(notes.last()) in listOf(BluesNote.ONE, BluesNote.FIVE) &&
            notes.zipWithNext().all { (a, b) -> abs(range.indexOf(a) - range.indexOf(b)) in 1..2 } &&
            (level < 3 || notes.count { it == HIGH_BLUE } == 1 && notes.zipWithNext().all { (a, b) -> HIGH_BLUE !in listOf(a, b) || abs(a - b) == 1 })
        var notes = forced?.takeIf(::fits)
        while (notes == null) notes = List(length) { range.random(random) }.takeIf { fits(it) && it != lastLick }
        lastLick = notes
        return LickQuestion(board, notes, if (level == 1) BoardHelp.NUMBERS else BoardHelp.DOTS, scale)
    }

    private fun bluesScale(level: Int, answer: Option): BluesScaleQuestion {
        val (minor, major) = PHRASES[level - 1].filter { it != lastPhrases }.random(random).also { lastPhrases = it }
        return BluesScaleQuestion(nextBoard(level).tonic, minor, major, answer)
    }

    /** Ogni lick passa una volta dal ♭3 al 3, poi può saltare all'1, e finisce su una nota dell'accordo: 1, 3 o 5. */
    private fun majorLick(level: Int, forced: List<Int>?): LickQuestion {
        val length = level + 2
        val board = nextBoard(level).copy(major = true)
        val range = board.positions(board.scale, 4).map(board::semitones)
        fun fits(notes: List<Int>) = notes.size == length && range.containsAll(notes) &&
            board.note(notes.last()) in listOf(BluesNote.ONE, BluesNote.THREE, BluesNote.FIVE) &&
            notes.count { board.note(it) == BluesNote.FLAT_THREE } == 1 && notes.zipWithNext().any { it == SLIDE } &&
            notes.zipWithNext().all { (a, b) -> abs(range.indexOf(a) - range.indexOf(b)) in 1..2 || a == SLIDE.second && b == HOME }
        var notes = forced?.takeIf(::fits)
        while (notes == null) notes = List(length) { range.random(random) }.takeIf { fits(it) && it != lastLick }
        lastLick = notes
        return LickQuestion(board, notes, if (level == 1) BoardHelp.NUMBERS else BoardHelp.DOTS, board.scale)
    }

    companion object {
        /** L'1 di mezzo e il passaggio dal ♭3 al 3 che gli sta sopra, in semitoni sopra la casa grave. */
        private const val HOME = 12
        private val SLIDE = 15 to 16

        /** Il ♭5 sulla terza corda, in semitoni sopra la casa grave. */
        private const val HIGH_BLUE = 18

        fun chords(level: Int) = if (level == 1) listOf(BluesChord.ONE, BluesChord.FOUR) else BluesChord.entries

        fun notes(level: Int): List<BluesNote> = when (level) {
            1 -> listOf(BluesNote.ONE, BluesNote.FLAT_THREE, BluesNote.FOUR)
            2 -> listOf(BluesNote.FOUR, BluesNote.FIVE, BluesNote.FLAT_SEVEN)
            else -> BluesNote.MINOR_PENTATONIC
        }

        fun majorNotes(level: Int): List<BluesNote> = when (level) {
            1 -> listOf(BluesNote.ONE, BluesNote.TWO, BluesNote.THREE)
            2 -> listOf(BluesNote.FLAT_THREE, BluesNote.THREE, BluesNote.SIX)
            else -> BluesNote.MAJOR_BLUES
        }

        /** Coppie «minore / maggiore» con la stessa forma. Nella minore c'è sempre il ♭3, nella maggiore il ♭3 accanto al 3. */
        private val PHRASES = listOf(
            "0 3 5 6 7 10 12 / 0 2 3 4 7 9 12|12 10 7 6 5 3 0 / 12 9 7 4 3 2 0",
            "10 7 6 5 3 0 / 9 7 3 4 2 0|0 3 5 6 7 12 / 0 2 3 4 7 12|3 5 6 5 3 0 / 2 3 4 3 2 0|7 10 7 5 3 0 / 7 9 7 3 4 0|" +
                "12 10 7 5 3 0 / 12 9 7 3 4 0|0 -2 0 3 5 0 / 0 -3 0 3 4 0|5 6 7 5 3 0 / 3 4 7 4 2 0|7 5 3 5 3 0 / 7 4 3 4 2 0",
            "3 5 3 0 / 3 4 2 0|0 3 5 0 / 0 3 4 0|7 5 3 0 / 7 3 4 0|3 5 7 0 / 3 4 7 0|5 3 -2 0 / 4 3 2 0|-2 0 3 0 / 2 3 4 0",
        ).map { level ->
            level.split("|").map { pair -> pair.split(" / ").map { it.split(" ").map(String::toInt) }.let { (minor, major) -> minor to major } }
        }

        /** Semitoni sopra casa; «6:4» dura quattro ottavi. */
        private fun riffs(text: String) = text.split("|").map { riff ->
            riff.trim().split(" ").map { note -> note.split(":").let { RiffNote(it[0].toInt(), it.getOrNull(1)?.toInt() ?: 1) } }
        }

        /** Frasi tipiche, con e senza il ♭5: la stessa lunghezza e forme simili, così non basta contare le note. In tutte il 4 e il 5 sono vicini. */
        val RIFFS = listOf(
            mapOf(
                Option.BLUE to riffs("5 6:4 5 3 0|7 6:4 5 3|3 5 6:4 5|10 7 6:4 5|12 10 7 6:4 5|0 3 5 6:4 7"),
                Option.NOT_BLUE to riffs("5 7:4 5 3 0|7 5:4 3 0|3 5 7:4 5|10 7 5:4 3|12 10 7:4 5 3|0 3 5 7:4 5"),
            ),
            mapOf(
                Option.BLUE to riffs("7 6 5 3 0|3 5 6 7 5|10 7 6 5 3|12 10 7 6 5|5 6 7 10 7|0 5 6 5 3"),
                Option.NOT_BLUE to riffs("7 5 3 5 0|3 5 7 5 3|10 7 5 3 0|12 10 7 5 3|5 7 10 7 5|0 5 7 5 3"),
            ),
            mapOf(
                Option.BLUE to riffs("12 10 7 6 5 3|0 3 5 6 7 10|7 10 7 6 5 3|3 5 6 5 3 0|10 12 10 7 6 5|5 6 7 5 3 0"),
                Option.NOT_BLUE to riffs("12 10 7 5 3 0|0 3 5 7 10 12|7 10 7 5 3 0|3 5 7 5 3 0|10 12 10 7 5 3|5 7 5 3 5 0"),
            ),
        )
    }
}
