package app.recha.music

import kotlin.random.Random

/**
 * I due tempi con sei crome per battuta. In 3/4 vanno a due a due, in 6/8 a tre a tre: lì il battito è la semiminima puntata.
 * [beats] sono i battiti di una battuta, [eighths] le crome di un battito e [bars] le battute di una domanda.
 */
enum class Meter(val label: String, val beats: Int, val eighths: Int, val bars: Int) {
    THREE_FOUR("3/4", 3, 2, 1), SIX_EIGHT("6/8", 2, 3, 2);

    /** I battiti di tutta la domanda. */
    val total get() = beats * bars

    /** Le tessere per comporre. */
    val tiles
        get() = if (this == THREE_FOUR) listOf(Cell.QUARTER, Cell.EIGHTHS, Cell.HALF, Cell.DOTTED)
        else listOf(Cell.DOTTED_QUARTER, Cell.QUARTER_EIGHTH, Cell.THREE_EIGHTHS)

    /** La figura che riempie un battito da sola: non dice niente di nuovo sul ritmo. */
    val plain get() = if (this == THREE_FOUR) Cell.QUARTER else Cell.DOTTED_QUARTER

    /** Le domande da comporre: almeno due figure diverse. */
    val rhythms: List<List<Cell>> get() = RHYTHMS.getValue(this)

    /** Quelle da battere: con meno di quattro note le distanze da confrontare sarebbero troppo poche. */
    val tapped get() = rhythms.filter { it.held().size in 4..8 }

    /** I ritmi con cui si confrontano i tocchi. Contengono anche gli sbagli tipici: dividere a metà un battito che va in tre, e il contrario. */
    val confusable: List<List<Cell>> get() = CONFUSABLE.getValue(this)

    private fun fill(cells: List<Cell>, beats: Int): List<List<Cell>> =
        if (beats == 0) listOf(emptyList()) else cells.filter { it.beats <= beats }.flatMap { cell -> fill(cells, beats - cell.beats).map { listOf(cell) + it } }

    private companion object {
        val RHYTHMS by lazy { entries.associateWith { meter -> meter.fill(meter.tiles, meter.total).filter { it.toSet().size > 1 } } }
        val CONFUSABLE by lazy {
            entries.associateWith { meter ->
                meter.fill(meter.tiles + if (meter == THREE_FOUR) listOf(Cell.TRIPLET, Cell.EIGHTH_SIXTEENTHS, Cell.SIXTEENTHS_EIGHTH) else listOf(Cell.EIGHTHS), meter.total)
            }
        }
    }
}

/** Un ritmo in 3/4 o in 6/8, suonato dal pianoforte. [pitches] ha una nota per croma. La croma dura uguale nei due tempi. */
data class MeterBar(val meter: Meter, val eighth: Double, val pitches: List<Int>) {
    val beat get() = eighth * meter.eighths

    /** Una battuta di clic, poi arrivano le note. In 6/8 l'attesa fa sentire anche le crome, più piano. */
    fun question(cells: List<Cell>) = score(cells, meter.beats)

    /** Senza attesa, per confrontare due ritmi. */
    fun play(cells: List<Cell>) = score(cells, 0)

    /** Una tessera sola. */
    fun single(cell: Cell) = Score(notes(listOf(cell), 0))

    private fun click(at: Double, gain: Float) = SoundEvent(at, 0.08, 0, gain, instrument = Instrument.CLICK)

    private fun notes(cells: List<Cell>, from: Int) = cells.held().map {
        SoundEvent((from + it.at) * beat, it.beats * beat * 0.9, pitches[(it.at * meter.eighths + 0.01).toInt()])
    }

    private fun score(cells: List<Cell>, countIn: Int): Score {
        val clicks = List(countIn + cells.beats) { click(it * beat, if (it % meter.beats == 0) 0.9f else 0.5f) }
        val between = if (meter == Meter.SIX_EIGHT) (0 until countIn * meter.eighths).filter { it % meter.eighths != 0 }.map { click(it * eighth, 0.25f) } else emptyList()
        // Il cue è il battito; quello finale dice che il ritmo è finito e tocca a chi ascolta.
        val cues = List(cells.beats) { SoundEvent((countIn + it) * beat, beat, pitches.first(), gain = 0f, cue = it) } +
            SoundEvent((countIn + cells.beats - 0.2) * beat, 0.2 * beat + 0.3, pitches.first(), gain = 0f, cue = Bar.OVER)
        return Score(clicks + between + notes(cells, countIn) + cues)
    }

    companion object {
        fun random(random: Random, meter: Meter, tonic: Int, melodic: Boolean): MeterBar {
            val steps = generateSequence(listOf(0, 2, 4).random(random)) { step -> listOf(step - 1, step + 1).filter { it in 0..4 }.random(random) }
            val count = meter.total * meter.eighths
            return MeterBar(meter, (31..37).random(random) / 100.0, if (melodic) steps.take(count).map { tonic + scale(it) }.toList() else List(count) { tonic })
        }
    }
}

/**
 * Quattro battute da sei crome: la melodia non cambia, il basso dice se si contano tre battiti da due crome o due da tre.
 * [melody] ha per ogni battuta le durate in crome e la nota dell'accordo.
 */
data class SixEighthsTune(val eighth: Double, val tonic: Int, val chords: List<Int>, val melody: List<List<Pair<Int, Int>>>, val chorded: Boolean, val lightBass: Boolean) {
    private val total get() = chords.size * EIGHTHS

    fun play(meter: Meter, strongBass: Boolean = false) = Score(chords.flatMapIndexed { bar, root ->
        val from = bar * EIGHTHS
        val triad = listOf(root, root + 2, root + 4)
        fun low(step: Int) = (tonic + scale(step) - 12).let { if (it > 60) it - 12 else it }
        val gain = if (strongBass) 1f else if (lightBass) 0.4f else 0.8f
        val length = meter.eighths * eighth
        var start = from
        (0 until meter.beats).flatMap { i ->
            val at = from * eighth + i * length
            // Il primo colpo di ogni battuta è la fondamentale, più forte; gli altri la quinta.
            listOf(SoundEvent(at, length * 0.85, low(if (i == 0) root else root + 4), if (i == 0) gain else gain * 0.8f)) +
                if (chorded) triad.map { SoundEvent(at, length * 0.6, tonic + scale(it), 0.2f) } else emptyList()
        } + melody[bar].map { (eighths, voice) ->
            val midi = (tonic + scale(triad[voice] + 7)).let { if (it > 79) it - 12 else it }
            SoundEvent(start * eighth, eighths * eighth * 0.95, midi, 0.42f).also { start += eighths }
        }
    })

    /** Una luce a ogni colpo del basso, contati nella battuta. */
    fun strokes(meter: Meter) = Score(List(total / meter.eighths) {
        SoundEvent(it * meter.eighths * eighth, eighth * 1.2, tonic, gain = 0f, cue = it % meter.beats)
    })

    /** La stessa musica con il basso forte e un clic a ogni suo colpo. */
    fun counted(meter: Meter) = play(meter, strongBass = true).with(strokes(meter)).with(Score(List(total / meter.eighths) {
        SoundEvent(it * meter.eighths * eighth, 0.08, 0, if (it % meter.beats == 0) 1f else 0.4f, instrument = Instrument.CLICK)
    }))

    companion object {
        const val EIGHTHS = 6
        private val PROGRESSIONS = listOf(listOf(0, 3, 4, 0), listOf(0, 5, 4, 0), listOf(0, 4, 3, 0))

        /** Ritmi che seguono il tempo: nessuno sta bene anche nell'altro. */
        private val LENGTHS = mapOf(
            Meter.THREE_FOUR to listOf(listOf(2, 2, 2), listOf(4, 2), listOf(2, 1, 1, 2), listOf(2, 2, 1, 1)),
            Meter.SIX_EIGHT to listOf(listOf(2, 1, 2, 1), listOf(3, 2, 1), listOf(2, 1, 3), listOf(1, 1, 1, 3), listOf(3, 1, 1, 1)),
        )

        /** Con [varied] la melodia ha note lunghe e corte; altrimenti sono tutte crome, uguali nei due tempi. */
        fun random(random: Random, meter: Meter, tonic: Int, chorded: Boolean, varied: Boolean): SixEighthsTune {
            val melody = List(4) { bar ->
                // L'ultima nota riposa per tutta la battuta.
                val lengths = if (bar == 3) listOf(EIGHTHS) else if (varied) LENGTHS.getValue(meter).random(random) else List(EIGHTHS) { 1 }
                lengths.map { it to (0..2).random(random) }
            }
            return SixEighthsTune((27..32).random(random) / 100.0, tonic, PROGRESSIONS.random(random), melody, chorded, lightBass = varied)
        }
    }
}
