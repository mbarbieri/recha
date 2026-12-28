package app.recha.exercise

import app.recha.music.BluesNote
import app.recha.music.Fretboard
import app.recha.music.GuitarKey
import app.recha.music.Harmony
import app.recha.music.Loop
import app.recha.music.Loops
import app.recha.music.Position
import app.recha.music.PowerLoops
import app.recha.music.Score
import app.recha.music.bar
import app.recha.music.cadence
import app.recha.music.powerChord
import app.recha.text.tr
import kotlin.math.abs
import kotlin.random.Random

/** Quanto dura un power chord del giro. */
private const val POWER_SECONDS = 1.15

/** Cadenza e un accordo di chitarra: quale si suona? Si sceglie dal nome e dal disegno delle dita. */
data class GuitarChordQuestion(val key: GuitarKey, override val answer: Harmony, val choices: List<Harmony>) : Question {
    override val exercise get() = Exercise.GUITAR_CHORD
    fun play(harmony: Harmony) = key.chord(harmony).bar(capo = 0, strummed = false, cue = null)
    override val sound get() = key.cadence().then(play(answer), PAUSE_AFTER_CADENCE)
}

/** Cadenza e un giro suonato con la chitarra, da scrivere con i nomi degli accordi. Con il [capo] si sente più in alto, ma le forme restano quelle di [key]. */
data class GuitarLoopQuestion(val key: GuitarKey, override val answer: Loop, val strummed: Boolean, val capo: Int = 0) : TileQuestion {
    override val exercise get() = Exercise.WRITE_GUITAR_LOOP
    override fun tile(tile: Any) = key.chord(tile as Harmony).bar(capo, strummed = false, cue = null)

    /** Il cue è la posizione dell'accordo. */
    fun play(chords: List<Harmony>) = chords.mapIndexed { i, harmony -> key.chord(harmony).bar(capo, strummed, i) }.reduce { a, b -> a.then(b, 0.0) }
    override val sound get() = key.cadence(capo).then(play(answer), PAUSE_AFTER_CADENCE)
}

/** Cadenza e tre o quattro power chord: si toccano le fondamentali sulle due corde gravi. [answer] sono semitoni dall'1; il primo è dato. */
data class PowerChordQuestion(val homeFret: Int, override val answer: List<Int>, val level: Int) : TileQuestion {
    override val exercise get() = Exercise.POWER_CHORDS
    val board get() = Fretboard(homeFret)

    /** Da due tasti sotto l'1 a tre sopra: sulle due corde gravi ci stanno così tutte le fondamentali. */
    val frets get() = homeFret - 2..homeFret + 3

    /** I numeri scritti sulla tastiera; all'ultimo gradino solo l'1. */
    val numbered get() = if (level < 3) PowerLoops.roots(level) else listOf(0)

    /** I punti che si possono toccare. Il ♭3 sta in due punti, e valgono tutti e due. */
    fun canTouch(position: Position) = level == 3 || board.semitones(position) in numbered
    override val given get() = answer.take(1)
    override fun tile(tile: Any) = powerChord(board.tonic + tile as Int, POWER_SECONDS, null)

    /** Il cue è la posizione dell'accordo nel giro. */
    fun play(roots: List<Int>): Score = roots.mapIndexed { i, root -> powerChord(board.tonic + root, POWER_SECONDS, i) }.reduce { a, b -> a.then(b, 0.0) }
    private val cadence get() = listOf(0, 5, 7, 0).map { powerChord(board.tonic + it, 0.62, null) }.reduce { a, b -> a.then(b, 0.08) }
    override val sound get() = cadence.then(play(answer), PAUSE_AFTER_CADENCE)

    companion object {
        val STRINGS = listOf(4, 5)
    }
}

/** Le domande della quarta tappa dei giri: alla chitarra. */
class GuitarLoopFactory(private val random: Random) {
    private val bags = mutableMapOf<List<Harmony>, Bag<Harmony>>()
    private var lastKey: GuitarKey? = null
    private var last: List<Any>? = null

    private fun key(keys: List<GuitarKey>) = (keys.filter { it != lastKey }.ifEmpty { keys }).random(random).also { lastKey = it }

    fun chord(level: Int, answer: Harmony?): GuitarChordQuestion {
        val choices = choices(level)
        return GuitarChordQuestion(key(keys(level)), answer?.takeIf { it in choices } ?: bags.getOrPut(choices) { Bag(random) { choices } }.next(), choices)
    }

    fun loop(level: Int, answer: Loop?): GuitarLoopQuestion {
        val loop = answer?.takeIf { it in Loops.COMMON } ?: Loops.COMMON.filter { it != last }.random(random)
        last = loop
        return when (level) {
            1 -> GuitarLoopQuestion(GuitarKey.G, loop, strummed = false)
            2 -> GuitarLoopQuestion(key(GuitarKey.entries), loop, strummed = true)
            else -> GuitarLoopQuestion(key(listOf(GuitarKey.G, GuitarKey.C, GuitarKey.D)), loop, strummed = true, capo = (1..5).random(random))
        }
    }

    fun power(level: Int, answer: List<Int>?): PowerChordQuestion {
        val loops = PowerLoops.of(level)
        val loop = answer?.takeIf { it in loops } ?: loops.filter { it != last }.random(random)
        last = loop
        return PowerChordQuestion((5..8).random(random), loop, level)
    }

    companion object {
        fun keys(level: Int) = when (level) {
            1 -> listOf(GuitarKey.G)
            2 -> listOf(GuitarKey.C, GuitarKey.D, GuitarKey.A)
            else -> GuitarKey.entries
        }

        /** All'ultimo gradino ogni dominante sta accanto all'accordo minore con la stessa fondamentale. */
        fun choices(level: Int) = if (level < 3) Harmony.MAJOR_KEY else listOf(
            Harmony.SUPERTONIC, Harmony.DOMINANT, Harmony.SUBMEDIANT, Harmony.DOMINANT_OF_DOMINANT, Harmony.SUBTONIC, Harmony.DOMINANT_OF_SUPERTONIC,
        )
    }
}

internal fun GuitarChordQuestion.checkGuitarChord(given: Harmony): Feedback {
    val (right, wrong) = key.chord(answer) to key.chord(given)
    val where = tr("In ${key.label()}", "In ${key.label()}")
    if (given == answer) return Feedback(true, tr("Giusto, è ${right.name}!", "Correct, it’s ${right.name}!"), "$where " + tr("è il ${answer.label}.", "it’s the ${answer.label}."))
    return Feedback(
        false, tr("Era ${right.name}", "It was ${right.name}"),
        "$where " + tr("il ${answer.label} è ${right.name}, il ${given.label} è ${wrong.name}.", "the ${answer.label} is ${right.name} and the ${given.label} is ${wrong.name}."),
        play(given), play(answer), wrong.label, right.label,
    )
}

internal fun GuitarLoopQuestion.checkGuitarLoop(chords: List<Harmony>): Feedback {
    val wrong = answer.indices.filter { chords[it] != answer[it] }
    if (wrong.isEmpty()) return Feedback(true, RIGHT, answer.joinToString(", ") { key.chord(it).name } + ". " + answer.named(), song = Loops.SONGS[answer])
    val i = wrong.first()
    val (right, mine) = key.chord(answer[i]).name to key.chord(chords[i]).name
    val where = if (capo == 0) tr("in ${key.label()}", "in ${key.label()}") else tr("con le forme di ${key.label()}", "with ${key.label()} shapes")
    return Feedback(
        false, almostOr(wrong.size), nthChord(i) + tr(" era il ${answer[i].label}: $where è $right, non $mine.", " was the ${answer[i].label}: $where that’s $right, not $mine.") + othersText(wrong.size),
        play(chords), play(answer), MINE, THE_RIGHT_ONE, mineChords = chords, rightChords = answer, chordKey = key,
    )
}

/** Dove sta una fondamentale rispetto all'1, sulle due corde gravi. */
private fun PowerChordQuestion.place(root: Int): String {
    if (root == 0) return tr("è da lì che si parte", "that’s where you start")
    val low = root <= 3
    val frets = if (low) root else root - 5
    val count = when (abs(frets)) { 1 -> tr("un tasto", "one fret"); 2 -> tr("due tasti", "two frets"); else -> tr("tre tasti", "three frets") }
    if (low) return if (frets < 0) tr("sta $count sotto l’1, sulla stessa corda", "it’s $count below the 1, on the same string") else tr("sta $count sopra l’1, sulla stessa corda", "it’s $count above the 1, on the same string")
    return if (frets == 0) tr("sta sulla corda la, allo stesso tasto dell’1", "it’s on the A string, at the same fret as the 1")
    else tr("sta sulla corda la, $count più ${if (frets > 0) "su" else "giù"} dell’1", "it’s on the A string, $count ${if (frets > 0) "above" else "below"} the 1")
}

internal fun PowerChordQuestion.checkPower(roots: List<Int>): Feedback {
    val wrong = answer.indices.filter { roots[it] != answer[it] }
    if (wrong.isEmpty()) return Feedback(true, RIGHT, tr("Le fondamentali sono ", "The roots are ") + answer.joinToString("–") { BluesNote.at(it).label } + ".", song = PowerLoops.SONGS[answer])
    val i = wrong.first()
    val (right, mine) = BluesNote.at(answer[i]) to BluesNote.at(roots[i])
    return Feedback(
        false, almostOr(wrong.size),
        nthChord(i) + tr(" era ${right.on}, non ${mine.on}: ${place(answer[i])}.", " was on ${right.withArticle}, not ${mine.withArticle}: ${place(answer[i])}.") + othersText(wrong.size),
        play(roots), play(answer), MINE, THE_RIGHT_ONE, mineRoots = roots.map(BluesNote::at), rightRoots = answer.map(BluesNote::at),
    )
}

/** «sul ♭7», «sull’1» */
private val BluesNote.on get() = if (altered) tr("sul $label", "on $label") else names.on(upper)
