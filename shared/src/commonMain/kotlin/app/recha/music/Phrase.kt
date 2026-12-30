package app.recha.music

import app.recha.text.Words
import app.recha.text.en
import kotlin.random.Random

/** Una nota di una melodia: il gradino della scala e quanto dura, in battiti. */
data class PhraseNote(val step: Int, val beats: Double)

/** Una melodia con il suo ritmo. Il cue è la posizione della nota. */
fun phraseScore(notes: List<PhraseNote>, tonic: Int, beat: Double, mode: Mode = Mode.MAJOR): Score {
    var time = 0.0
    return Score(notes.mapIndexed { i, note ->
        SoundEvent(time, note.beats * beat, tonic + scale(note.step, mode), 0.85f, i).also { time += note.beats * beat }
    })
}

/**
 * L'inizio di una melodia celebre, di pubblico dominio. In [mode] minore usa solo il ♭3, il ♭6 e il ♭7. [notes] elenca gradino e battiti, «4:1.5»; senza i due punti
 * la nota dura un battito e le stanghette separano le battute. [chords] ha gli accordi di ogni battuta, come gradini della fondamentale.
 * Con [pickup] le note prima della prima stanghetta sono un levare, senza accordi.
 */
class FamousTune(private val name: Words, val beatsPerBar: Int, notes: String, chords: String, pickup: Boolean = false, val mode: Mode = Mode.MAJOR) {
    val title get() = name.text
    private val bars = notes.split("|").map { bar ->
        bar.trim().split(" ").map { note -> note.split(":").let { PhraseNote(it[0].toInt(), it.getOrNull(1)?.toDouble() ?: 1.0) } }
    }
    private val chords = chords.split("|").map { bar -> bar.trim().split(" ").map(String::toInt) }
    val notes = bars.flatten()

    /** Quanti battiti ci sono prima della prima battuta intera. */
    val pickupBeats = if (pickup) bars.first().sumOf { it.beats } else 0.0
    val totalBeats get() = pickupBeats + this.chords.size * beatsPerBar

    /** I punti da cui può cominciare un frammento: l'inizio di ogni battuta. */
    val starts = bars.runningFold(0) { sum, bar -> sum + bar.size }.dropLast(1)

    /** Il battito, dall'inizio, in cui comincia una nota. */
    fun beatOf(index: Int) = notes.take(index).sumOf { it.beats }

    /** Il gradino della fondamentale dell'accordo in quel battito, null nel levare. */
    fun chordAt(beat: Double): Int? {
        val inBars = beat - pickupBeats
        if (inBars < 0) return null
        val bar = chords.getOrNull((inBars / beatsPerBar).toInt()) ?: return null
        return bar[(inBars % beatsPerBar / beatsPerBar * bar.size).toInt()]
    }

    companion object {
        val ODE_TO_JOY = FamousTune("Inno alla gioia" en "Ode to Joy", 4, "2 2 3 4|4 3 2 1|0 0 1 2|2:1.5 1:.5 1:2|2 2 3 4|4 3 2 1|0 0 1 2|1:1.5 0:.5 0:2", "0|4|0|4|0|4|0|4 0")
        val FRERE_JACQUES = FamousTune("Fra Martino" en "Frère Jacques", 4, "0 1 2 0|0 1 2 0|2 3 4:2|2 3 4:2|4:.5 5:.5 4:.5 3:.5 2 0|4:.5 5:.5 4:.5 3:.5 2 0|0 -3 0:2|0 -3 0:2", "0|0|0|0|0|0|0|0")
        val MAHLER = FamousTune("Fra Martino di Mahler" en "Mahler’s Frère Jacques", 4, "0 1 2:.5 1:.5 0|0 1 2:.5 1:.5 0|2 3 4:2|2 3 4:2|4:.75 5:.25 4:.5 3:.5 2:.5 1:.5 0|4:.75 5:.25 4:.5 3:.5 2:.5 1:.5 0|4 -3 0:2|4 -3 0:2", "0|0|0|0|0|0|0|0", mode = Mode.MINOR)

        /** Niente 7 alzato né altre note fuori dalla scala minore: con i numeri dell'esercizio non si potrebbero scrivere. */
        private val IN_MINOR = listOf(
            MAHLER,
            FamousTune("Lago dei cigni" en "Swan Lake", 4, "4:2 0:.5 1:.5 2:.5 3:.5|4:1.5 2:.5 4:1.5 2:.5|4:1.5 0:.5 2:.5 0:.5 -2:.5 2:.5|0:2.5 3:.5 2:.5 1:.5|4:2 0:.5 1:.5 2:.5 3:.5|4:1.5 2:.5 4:1.5 2:.5|4:1.5 0:.5 2:.5 0:.5 -2:.5 2:.5|0:4", "0|0|0 5|0|0|0|0 5|0", mode = Mode.MINOR),
            FamousTune("Sinfonia n. 40 di Mozart" en "Mozart’s Symphony No. 40", 4, "5:.5 4:.5|4 5:.5 4:.5 4 5:.5 4:.5|4 9:2 9:.5 8:.5|7 7:.5 6:.5 5 5:.5 4:.5|3 3:3", "0|0|0 5|3", pickup = true, mode = Mode.MINOR),
            FamousTune("Quinta sinfonia di Beethoven" en "Beethoven’s Fifth Symphony", 2, "4:.5 4:.5 4:.5|2:2.5 3:.5 3:.5 3:.5|1:4", "0|0 4|4|4", pickup = true, mode = Mode.MINOR),
            FamousTune("Korobeiniki, la musica di Tetris" en "Korobeiniki, the Tetris music", 4, "4 1:.5 2:.5 3 2:.5 1:.5|0 0:.5 2:.5 4 3:.5 2:.5|1:1.5 2:.5 3 4|2 0 0:2", "4|0|4|0", mode = Mode.MINOR),
            FamousTune("Dies irae" en "Dies irae", 4, "2 1 2 0|1 -1 0 0", "0|6 0", mode = Mode.MINOR),
            FamousTune("God Rest Ye Merry, Gentlemen" en "God Rest Ye Merry, Gentlemen", 4, "0|0 4 4 3|2 1 0 -1|0 1 2 3|4:3 4|5 3 4 5|6 7 4 3|2 0 1 2|3:2 2 3|4:2 5 4|4 3 2 1|0:2 2:.5 1:.5 0|3:2 2 3|4 5 6 7|4 3 2 1|0:4", "0|0 2|0|4|3 0|2 0|0|6|2|0|0|6|2|0|0", pickup = true, mode = Mode.MINOR),
            FamousTune("Veni, veni, Emmanuel" en "O Come, O Come, Emmanuel", 4, "0|2 4 4 4|3 5 4 3|2:3 3|4 2 0 2|3 1 0 -1|0:3 3|3 0 0 1|2:2 1 0|-1:3 2|3 4 4 4|3 5 4 3|2:4", "0|3 2|2|0|6 2|0|3 0|0|6|2|3 2|2", pickup = true, mode = Mode.MINOR),
            FamousTune("We Three Kings" en "We Three Kings", 3, "4:2 3|2:2 0|1 2 1|0:3|4:2 3|2:2 0|1 2 1|0:3|2:2 2|3:2 3|4:2 4|6 5 4|3 4 3|2:2 1|0:3", "0|0|4|0|0|0|4|0|0|6|2|2|3|0 0 4|0", mode = Mode.MINOR),
        )
        val ALL = IN_MINOR + listOf(
            ODE_TO_JOY,
            FRERE_JACQUES,
            FamousTune("Brilla brilla la stellina" en "Twinkle, Twinkle, Little Star", 4, "0 0 4 4|5 5 4:2|3 3 2 2|1 1 0:2|4 4 3 3|2 2 1:2", "0|3 0|3 0|4 0|0 3|0 4"),
            FamousTune("Jingle Bells" en "Jingle Bells", 4, "2 2 2:2|2 2 2:2|2 4 0:1.5 1:.5|2:4|3 3 3:1.5 3:.5|3 2 2 2:.5 2:.5|2 1 1 2|1:2 4:2", "0|0|0|0|3|0|4|4"),
            FamousTune("Deck the Halls" en "Deck the Halls", 4, "4:1.5 3:.5 2 1|0 1 2 0|1:.5 2:.5 3:.5 1:.5 2:1.5 1:.5|0 -1 0:2", "0|0|4 0|4 0"),
            FamousTune("Yankee Doodle" en "Yankee Doodle", 4, "0 0 1 2|0 2 1 -3|0 0 1 2|0:2 -1:2|0 0 1 2|3 2 1 0|-1 -3 -2 -1|0:2 0:2", "0|0 4|0|0 4|0|3|4|0"),
            FamousTune("Nella vecchia fattoria" en "Old MacDonald", 4, "7 7 7 4|5 5 4:2|9 9 8 8|7:4", "0|3 0|0 4|0"),
            FamousTune("Au clair de la lune" en "Au clair de la lune", 4, "0 0 0 1|2:2 1:2|0 2 1 1|0:4", "0|0 4|0 4|0"),
            FamousTune("London Bridge" en "London Bridge", 4, "4:1.5 5:.5 4 3|2 3 4:2|1 2 3:2|2 3 4:2|4:1.5 5:.5 4 3|2 3 4:2|1:2 4:2|2 0:3", "0|0|4|0|0|0|4|0"),
            FamousTune("Minuetto in sol" en "Minuet in G", 3, "4 0:.5 1:.5 2:.5 3:.5|4 0 0|5 3:.5 4:.5 5:.5 6:.5|7 0 0|3 4:.5 3:.5 2:.5 1:.5|2 3:.5 2:.5 1:.5 0:.5|-1 0:.5 1:.5 2:.5 0:.5|1:3", "0|0|3|0|3|0|4|4"),
            FamousTune("Largo «Dal nuovo mondo»" en "Largo from the New World Symphony", 4, "2:1.5 4:.5 4:2|2:1.5 1:.5 0:2|1 2 4:1.5 2:.5|1:4", "0|0|0|4"),
            FamousTune("Astro del ciel" en "Silent Night", 3, "4:1.5 5:.5 4|2:3|4:1.5 5:.5 4|2:3|8:2 8|6:3|7:2 7|4:3|5:2 5|7:1.5 6:.5 5|4:1.5 5:.5 4|2:3", "0|0|0|0|4|4|0|0|3|3|0|0"),
            FamousTune("Oh! Susanna" en "Oh! Susanna", 4, "0:.5 1:.5|2 4 4:1.5 5:.5|4 2 0:1.5 1:.5|2 2 1 0|1:3 0:.5 1:.5|2 4 4:1.5 5:.5|4 2 0:1.5 1:.5|2 2 1 1|0:4", "0|0|0|4|0|0|0 4|0", pickup = true),
            FamousTune("Valzer delle candele" en "Auld Lang Syne", 4, "-3|0:1.5 0:.5 0 2|1:1.5 0:.5 1 2|0:1.5 0:.5 2 4|5:3 5|4:1.5 2:.5 2 0|1:1.5 0:.5 1 2|0:1.5 -2:.5 -2 -3|0:4", "0|4|0|3|0|4|3 4|0", pickup = true),
            FamousTune("Ninna nanna di Brahms" en "Brahms’ Lullaby", 3, "2:.5 2:.5|4:1.5 2:.5 2|4:2 2:.5 4:.5|7 6:1.5 5:.5|5 4 1:.5 2:.5|3 1 1:.5 2:.5|3:2 1:.5 3:.5|6:.5 5:.5 4 6|7:3", "0|0|0|0|4|4|4|0", pickup = true),
            FamousTune("Tanti auguri a te" en "Happy Birthday", 3, "-3:.5 -3:.5|-2 -3 0|-1:2 -3:.5 -3:.5|-2 -3 1|0:2 -3:.5 -3:.5|4 2 0|-1 -2 3:.5 3:.5|2 0 1|0:3", "0|4|4|0|0|3|0 0 4|0", pickup = true),
            FamousTune("When the Saints" en "When the Saints", 4, "0 2 3|4:5 0 2 3|4:5 0 2 3|4:2 2:2|0:2 2:2|1:4", "0|0|0|0|0|0|4", pickup = true),
            FamousTune("Piccola serenata notturna" en "Eine kleine Nachtmusik", 4, "0:1.5 -3:.5 0:1.5 -3:.5|0:.5 -3:.5 0:.5 2:.5 4:2|3:1.5 1:.5 3:1.5 1:.5|3:.5 1:.5 -1:.5 1:.5 -3:2", "0|0|4|4"),
            FamousTune("Mary Had a Little Lamb" en "Mary Had a Little Lamb", 4, "2 1 0 1|2 2 2:2|1 1 1:2|2 4 4:2|2 1 0 1|2 2 2 2|1 1 2 1|0:4", "0|0|4|0|0|0|4|0"),
            FamousTune("Good King Wenceslas" en "Good King Wenceslas", 4, "0 0 0 1|0 0 -3:2|-2 -3 -2 -1|0:2 0:2", "0|0|4|0"),
            FamousTune("Joy to the World" en "Joy to the World", 2, "7 6:.75 5:.25|4:1.5 3:.5|2 1|0:1.5 4:.5|5:1.5 5:.5|6:1.5 6:.5|7:2", "0|0|0 4|0|3|4|0"),
        )
    }
}

/** Un pezzo di una melodia celebre: [size] note a partire da [from]. */
data class Fragment(val tune: FamousTune, val from: Int, val size: Int) {
    val notes get() = tune.notes.subList(from, from + size)

    /** La melodia, con sotto basso e accordi se [accompanied]. */
    fun score(tonic: Int, beat: Double, accompanied: Boolean): Score {
        val melody = phraseScore(notes, tonic, beat, tune.mode)
        if (!accompanied) return melody
        val start = tune.beatOf(from)
        // Il levare può durare una frazione di battito: i battiti si contano dalla prima battuta intera.
        val offset = tune.pickupBeats % 1
        val beats = generateSequence(kotlin.math.ceil(start - offset) + offset) { it + 1 }.takeWhile { it < start + notes.sumOf { note -> note.beats } }
        var last: Int? = null
        return Score(melody.events + beats.toList().flatMap { at ->
            val root = tune.chordAt(at) ?: return@flatMap emptyList()
            // Il basso segna l'accordo nuovo e l'inizio della battuta, le altre due voci riempiono gli altri battiti.
            val bass = root != last || (at - tune.pickupBeats) % tune.beatsPerBar == 0.0
            last = root
            val steps = if (bass) listOf(root) else listOf(root + 2, root + 4)
            // Anche in minore il V è maggiore, come nella cadenza.
            val raised = if (tune.mode == Mode.MINOR && root == 4) 1 else 0
            steps.map { SoundEvent((at - start) * beat, beat * 0.95, tonic - 12 + scale(it, tune.mode) + if (it == 6) raised else 0, if (bass) 0.42f else 0.2f) }
        })
    }

    companion object {
        /** I frammenti con un numero di note in [sizes], che cominciano con una battuta e finiscono su una nota tenuta almeno un battito. */
        fun all(sizes: IntRange) = FamousTune.ALL.flatMap { tune ->
            tune.starts.flatMap { from -> sizes.filter { from + it <= tune.notes.size }.map { Fragment(tune, from, it) } }
        }.filter { it.notes.last().beats >= 1 && it.notes.map(PhraseNote::step).toSet().size >= 3 }
    }
}

private val BAR_RHYTHMS = listOf(
    listOf(1.0, 1.0, 1.0, 1.0), listOf(1.0, 1.0, 2.0), listOf(2.0, 1.0, 1.0), listOf(1.0, 0.5, 0.5, 1.0, 1.0),
    listOf(1.5, 0.5, 1.0, 1.0), listOf(1.0, 1.0, 0.5, 0.5, 1.0),
)

/** Una frase inventata di [bars] battute da quattro: comincia da casa, dal 3 o dal 5 e finisce a casa. */
fun randomPhrase(random: Random, bars: Int): List<List<PhraseNote>> {
    while (true) {
        var step = listOf(0, 2, 4).random(random)
        val phrase = List(bars) { bar ->
            val rhythm = if (bar == bars - 1) listOf(1.0, 1.0, 2.0) else BAR_RHYTHMS.random(random)
            rhythm.map { beats -> PhraseNote(step, beats).also { step += listOf(-2, -1, -1, 1, 1, 2).random(random) } }
        }
        val steps = phrase.flatten().map { it.step }
        if (steps.last() == 0 && steps.all { it in -1..7 } && steps.max() - steps.min() >= 3) return phrase
    }
}
