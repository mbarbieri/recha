package app.recha.lesson

import app.recha.exercise.ContinueQuestion
import app.recha.exercise.Option
import app.recha.exercise.SusChords
import app.recha.music.BEATS_PER_BAR
import app.recha.music.BluesChord
import app.recha.music.BluesNote
import app.recha.music.Cell
import app.recha.music.CountedTune
import app.recha.music.Fretboard
import app.recha.music.GuitarKey
import app.recha.music.GuitarMode
import app.recha.music.Harmony
import app.recha.music.Held
import app.recha.music.HeldBar
import app.recha.music.Instrument
import app.recha.music.Loop
import app.recha.music.Loops
import app.recha.music.Meter
import app.recha.music.MeterBar
import app.recha.music.Position
import app.recha.music.Score
import app.recha.music.SixEighthsTune
import app.recha.music.SoundEvent
import app.recha.music.SplitBar
import app.recha.music.Voicing
import app.recha.music.bar
import app.recha.music.barsOf
import app.recha.music.beats
import app.recha.music.bent
import app.recha.music.melody
import app.recha.music.overGround
import app.recha.music.picked
import app.recha.music.powerChord
import app.recha.music.scale
import app.recha.music.strum
import app.recha.music.strummed
import app.recha.music.strummedBar
import app.recha.text.Words
import app.recha.text.en

// Le pagine dei percorsi facoltativi: chitarra, ritmo, giri di accordi e orecchio interiore. Le lezioni che le usano sono in [Topic].

/** Il quinto tasto, cioè il la: la mano sta comoda e le note gravi si sentono anche dal telefono. */
private const val HOME_FRET = 5

/** Con cinque tasti ci stanno tutte le scale di queste pagine, compreso il modo lidio. */
private fun board(home: Int = HOME_FRET) = Fretboard(home, major = true)

private fun dots(semitones: List<Int>, home: Int = HOME_FRET) = Dots(home, semitones.map(board(home)::at))

/** L'accordo dell'1 con la settima, che apre l'esempio e dice dov'è casa. */
private fun opening(home: Int) = strum(BluesChord.ONE.notes.map { board(home).tonic + it }, 1.0)

/** Note sulla tastiera una dopo l'altra, in semitoni sopra l'1. Restano segnate le note di [shown]. */
private fun frets(label: Words, order: List<Int>, shown: List<Int> = order.distinct().sorted(), home: Int = HOME_FRET, opened: Boolean = false): TheoryExample {
    val notes = picked(order.map { board(home).tonic + it }, 0.42, order.map { board(home).at(it).cue })
    return TheoryExample(label, if (opened) opening(home).then(notes, 0.2) else notes, dots = dots(shown, home))
}

/** Una scala in salita, dall'1 all'1 dopo. */
private fun scaleUp(label: Words, notes: List<BluesNote>, home: Int = HOME_FRET) = frets(label, notes.map { it.semitones } + 12, home = home)

/** Un modo sopra la nota di fondo. */
private fun mode(label: Words, mode: GuitarMode): TheoryExample {
    val steps = (0..7).map(mode::semitones)
    val notes = picked(steps.map { board().tonic + it }, 0.45, steps.map { board().at(it).cue })
    return TheoryExample(label, overGround(board().tonic, notes), dots = dots(steps).copy(mode = mode))
}

/** Le corde di un accordo una alla volta e poi insieme. */
private fun shape(label: Words, notes: List<Int>, together: Score = strum(notes.map { board().tonic + it }, 1.8)) =
    TheoryExample(label, picked(notes.map { board().tonic + it }, 0.3, notes.map { board().at(it).cue }, last = 0.5).then(together, 0.1), dots = dots(notes))

private fun bluesChord(chord: BluesChord) =
    TheoryExample(chord.label en chord.label, strum(chord.notes.map { board().tonic + it }, 1.8, cue = chord.root.step), listOf(chord.root.step))

private fun bending(label: Words, semitones: Int) =
    TheoryExample(label, bent(board().tonic + 5, semitones).withCue(board().at(5).cue), dots = dots(listOf(5, 5 + semitones)))

/** Le tre note di un power chord, con la fondamentale sulla corda [string]. */
private fun power(label: Words, string: Int, fret: Int): TheoryExample {
    val positions = listOf(Position(string, fret), Position(string - 1, fret + 2), Position(string - 2, fret + 2))
    return TheoryExample(label, powerChord(positions.first().midi, 1.8, positions.first().cue), dots = Dots(HOME_FRET, positions))
}

internal val BLUES_CHORD_PAGES = arrayOf(
    TheoryPage(
        "La settima nel blues" en "Sevenths in the blues",
        "Nel blues anche l’accordo di riposo ha la *settima*: a 1, 3 e 5 si aggiunge il *♭7*, che rende il suono più ruvido." en
            "In the blues even the chord of rest has a *seventh*: the *♭7* joins 1, 3 and 5 and makes the sound rougher.",
        Picture.BOARD, shape("Maggiore" en "Major", listOf(0, 7, 12, 16, 19)), shape("Di settima" en "Seventh", listOf(0, 7, 10, 16, 19)),
    ),
    TheoryPage(
        "I7, IV7 e V7" en "I7, IV7 and V7",
        "Gli accordi stanno sempre sull’1, sul 4 e sul 5, ma sono *tutti di settima*. Per questo si scrivono *I7*, *IV7* e *V7*." en
            "The chords are still on the 1, the 4 and the 5, but they’re *all seventh chords*. That’s why they’re written *I7*, *IV7* and *V7*.",
        Picture.STEPS, *BluesChord.entries.map(::bluesChord).toTypedArray(),
    ),
)

internal val TWELVE_BAR_PAGES = arrayOf(
    TheoryPage(
        "Tre righe da quattro" en "Three rows of four",
        "Il blues più comune dura *12 battute*. La prima riga resta sul I, la seconda comincia dal *IV*, la terza dal *V*." en
            "The most common blues lasts *12 bars*. The first row stays on the I, the second starts on the *IV*, the third on the *V*.",
        Picture.TWELVE_BARS,
        *listOf("Prima riga" en "First row", "Seconda" en "Second", "Terza" en "Third").mapIndexed { i, label -> TheoryExample(label, barsOf(board().tonic, i * 4 + 1..i * 4 + 4)) }.toTypedArray(),
    ),
    TheoryPage(
        "E poi si ricomincia" en "Then it starts over",
        "L’ultima battuta è sul *V*, che vuole tornare al I. È lei a *riportare all’inizio*: il giro si può ripetere quanto si vuole." en
            "The last bar is on the *V*, which wants to go back to the I. It *leads back to the start*: the form can repeat as long as you like.",
        Picture.TWELVE_BARS, TheoryExample("Dalla battuta 11 alla 1" en "From bar 11 to bar 1", barsOf(board().tonic, 11..12).then(barsOf(board().tonic, 1..1), 0.0)),
    ),
)

/** Il re a vuoto: qui tra un accordo e l'altro cambia solo la corda più sottile. */
private const val OPEN_D = 50

private fun sus(option: Option) = TheoryExample(SusChords.open(option).root, SusChords.spelled(OPEN_D, option, inner = false), sus = listOf(option))

/** Due battute di pennate: la nota al centro si muove. */
private fun move(label: Words, vararg options: Option) = TheoryExample(
    label, options.mapIndexed { i, option -> strummedBar(SusChords.notes(OPEN_D, option, inner = false), i) }.reduce { all, next -> all.then(next, 0.0) }, sus = options.toList(),
)

internal val SUS_PAGES = arrayOf(
    TheoryPage(
        "Il 4 al posto del 3" en "The 4 instead of the 3",
        "Un accordo maggiore è fatto di 1, 3 e 5. Se il 3 lascia il posto al 4 diventa un *sus4*, né maggiore né minore. In re cambia una corda sola." en
            "A major chord is made of 1, 3 and 5. If the 4 replaces the 3 it becomes a *sus4*, neither major nor minor. In D only one string changes.",
        Picture.NONE, sus(Option.MAJOR), sus(Option.SUS4), start = 1,
    ),
    TheoryPage(
        "Il 2 al posto del 3" en "The 2 instead of the 3",
        "Se al posto del 3 c’è il 2, l’accordo è un *sus2*. È più calmo del sus4, con un suono aperto e un po’ vuoto." en
            "If the 2 replaces the 3, the chord is a *sus2*. It’s calmer than a sus4, with an open and slightly empty sound.",
        Picture.NONE, sus(Option.MAJOR), sus(Option.SUS2), start = 1,
    ),
    // Suspended_chord, su Wikipedia in inglese: «Pinball Wizard» si apre con un sus4 che si risolve.
    TheoryPage(
        "Torna o resta lì" en "Back home, or not",
        "*Sus* sta per «sospeso»: qui aspetta una nota, non la frase. Spesso torna al 3, come all’inizio di «Pinball Wizard» degli Who. Nel rock può anche restare lì." en
            "*Sus* is short for “suspended”: a note is waiting, not the phrase. It often goes back to the 3, as at the start of “Pinball Wizard” by The Who. In rock it can also stay put.",
        Picture.NONE, move("Il 4 scende al 3" en "The 4 comes down to the 3", Option.SUS4, Option.MAJOR), move("Il 2 sale al 3" en "The 2 goes up to the 3", Option.SUS2, Option.MAJOR),
    ),
)

internal val PENTATONIC_PAGES = arrayOf(
    TheoryPage(
        "Cinque note" en "Five notes",
        "La *pentatonica minore* ha cinque note invece di sette: 1, ♭3, 4, 5 e ♭7. È la scala minore senza il 2 e il ♭6." en
            "The *minor pentatonic* has five notes instead of seven: 1, ♭3, 4, 5 and ♭7. It’s the minor scale without the 2 and the ♭6.",
        Picture.BOARD, scaleUp(AGAIN, BluesNote.MINOR_PENTATONIC),
    ),
    TheoryPage(
        "La forma non cambia" en "The shape stays the same",
        "Un *tasto* della chitarra è mezzo tono. Se la mano si sposta, la *forma* resta uguale: cambia solo la tonalità." en
            "One *fret* on the guitar is a half step. If your hand moves, the *shape* stays the same: only the key changes.",
        Picture.BOARD, scaleUp("In la, tasto 5" en "In A, fret 5", BluesNote.MINOR_PENTATONIC), scaleUp("In do, tasto 8" en "In C, fret 8", BluesNote.MINOR_PENTATONIC, home = 8),
    ),
    TheoryPage(
        "Minore e maggiore" en "Minor and major",
        "C’è anche la *pentatonica maggiore*: 1, 2, 3, 5 e 6. Ha il *3* al posto del *♭3*, e per questo è più luminosa." en
            "There’s a *major pentatonic* too: 1, 2, 3, 5 and 6. It has the *3* instead of the *♭3*, and that makes it brighter.",
        Picture.BOARD, scaleUp("Minore" en "Minor", BluesNote.MINOR_PENTATONIC), scaleUp("Maggiore" en "Major", BluesNote.MAJOR_PENTATONIC),
    ),
)

internal val BLUE_NOTE_PAGES = arrayOf(
    TheoryPage(
        "La blue note" en "The blue note",
        "Tra il 4 e il 5 il blues mette una nota in più, il *♭5*. È la *blue note*: graffia, e di solito è solo di passaggio." en
            "Between the 4 and the 5 the blues adds an extra note, the *♭5*. It’s the *blue note*: gritty, and usually just passing through.",
        Picture.BOARD, frets("Senza" en "Without", listOf(12, 10, 7, 5, 3, 0), opened = true), frets("Con il ♭5" en "With the ♭5", listOf(12, 10, 7, 6, 5, 3, 0), opened = true),
    ),
    TheoryPage(
        "Il bending" en "Bending",
        "Nel *bending* il dito tira la corda e la nota sale, senza cambiare tasto. Dal 4 si arriva al *♭5* o, tirando di più, al *5*." en
            "In a *bend* your finger pulls the string and the note rises, without changing fret. From the 4 you reach the *♭5* or, pulling harder, the *5*.",
        Picture.BOARD, bending("Mezzo tono" en "Half step", 1), bending("Un tono" en "Whole step", 2),
    ),
)

internal val MAJOR_BLUES_PAGES = arrayOf(
    TheoryPage(
        "Due scale blues" en "Two blues scales",
        "La *scala blues minore* è la pentatonica minore con il ♭5. La *scala blues maggiore* è la pentatonica maggiore con il ♭3." en
            "The *minor blues scale* is the minor pentatonic plus the ♭5. The *major blues scale* is the major pentatonic plus the ♭3.",
        Picture.BOARD, scaleUp("Minore" en "Minor", BluesNote.BLUES), scaleUp("Maggiore" en "Major", BluesNote.MAJOR_BLUES),
    ),
    TheoryPage(
        "Dal ♭3 al 3" en "From ♭3 to 3",
        "Nella scala blues maggiore la blue note è il ♭3. *Sale di mezzo tono al 3*: è questo scivolo a darle il suo colore dolce." en
            "In the major blues scale the blue note is the ♭3. It *rises a half step to the 3*: that little slide gives it its sweet color.",
        Picture.BOARD, frets("Solo il 3" en "Just the 3", listOf(0, 2, 4, 7, 4, 2, 0), opened = true), frets("Dal ♭3 al 3" en "♭3 to 3", listOf(0, 2, 3, 4, 7, 3, 4, 0), opened = true),
    ),
)

internal val MODE_PAGES = arrayOf(
    TheoryPage(
        "Che cos’è un modo" en "What a mode is",
        "Un *modo* è una scala con un colore suo. L’1 non cambia: lo tiene la *nota di fondo*, che suona sempre sotto." en
            "A *mode* is a scale with its own color. The 1 doesn’t change: the *drone* holds it, always playing underneath.",
        Picture.BOARD, mode("Maggiore" en "Major", GuitarMode.MAJOR), mode("Minore" en "Minor", GuitarMode.MINOR),
    ),
    TheoryPage(
        "Il dorico" en "Dorian",
        "Il *dorico* è una scala minore con il *6* al posto del ♭6. Basta questa nota per renderlo meno scuro." en
            "*Dorian* is a minor scale with the *6* instead of the ♭6. That one note is enough to make it less dark.",
        Picture.BOARD, mode("Minore" en "Minor", GuitarMode.MINOR), mode("Dorico" en "Dorian", GuitarMode.DORIAN), start = 1,
    ),
    TheoryPage(
        "Il misolidio" en "Mixolydian",
        "Il *misolidio* è una scala maggiore con il *♭7* al posto del 7. È lo stesso ♭7 degli accordi del blues." en
            "*Mixolydian* is a major scale with the *♭7* instead of the 7. It’s the same ♭7 you find in blues chords.",
        Picture.BOARD, mode("Maggiore" en "Major", GuitarMode.MAJOR), mode("Misolidio" en "Mixolydian", GuitarMode.MIXOLYDIAN), start = 1,
    ),
)

internal val MORE_MODE_PAGES = arrayOf(
    TheoryPage(
        "Il frigio" en "Phrygian",
        "Il *frigio* è una scala minore con il *♭2*, mezzo tono sopra l’1. È il suono del flamenco." en
            "*Phrygian* is a minor scale with a *♭2*, a half step above the 1. It’s the sound of flamenco.",
        Picture.BOARD, mode("Minore" en "Minor", GuitarMode.MINOR), mode("Frigio" en "Phrygian", GuitarMode.PHRYGIAN), start = 1,
    ),
    TheoryPage(
        "Il lidio" en "Lydian",
        "Il *lidio* è una scala maggiore con il *♯4* al posto del 4. È il modo più luminoso, e resta come sospeso." en
            "*Lydian* is a major scale with the *♯4* instead of the 4. It’s the brightest mode, and it seems to float.",
        Picture.BOARD, mode("Maggiore" en "Major", GuitarMode.MAJOR), mode("Lidio" en "Lydian", GuitarMode.LYDIAN), start = 1,
    ),
    TheoryPage(
        "Il locrio" en "Locrian",
        "Il *locrio* è come il frigio, ma con il *♭5*. Senza il 5 l’1 non ha un appoggio, e il modo non trova riposo." en
            "*Locrian* is like Phrygian, but with the *♭5*. Without the 5 the 1 has no support, and the mode never comes to rest.",
        Picture.BOARD, mode("Frigio" en "Phrygian", GuitarMode.PHRYGIAN), mode("Locrio" en "Locrian", GuitarMode.LOCRIAN), start = 1,
    ),
)

/** Quattro battute in 3 o in 4, sempre le stesse. */
private fun tune(count: Int) = CountedTune(
    count, 126, THEORY_TONIC, listOf(0, 3, 4, 0),
    (if (count == 3) listOf(listOf(2 to 1, 1 to 2), listOf(1 to 0, 1 to 1, 1 to 2), listOf(2 to 1, 1 to 0), listOf(3 to 0)) else listOf(listOf(2 to 1, 1 to 2, 1 to 1), listOf(1 to 0, 1 to 1, 2 to 2), listOf(2 to 1, 1 to 1, 1 to 0), listOf(4 to 0))),
    lightBass = false,
)

private fun counted(label: Words, count: Int) = TheoryExample(label, tune(count).counted(count), beats = count)

/** Il basso suona una volta per battuta, sull'1: sono le sole note lunghe quasi quanto la battuta. */
private fun bassOnly(label: Words, count: Int) = tune(count).let { tune ->
    val beats = tune.counted(count).events.filter { it.gain == 0f }
    TheoryExample(label, Score(tune.score.events.filter { it.midi < THEORY_TONIC && it.gain == 0.85f } + beats), beats = count)
}

private fun held(label: Words, vararg cells: Cell) = TheoryExample(label, HeldBar(80, 67).play(cells.toList()), cells = Cells(cells.toList()))

/** L'ultimo segnale dice solo che la battuta è finita: qui non serve. */
private fun Score.withoutEnd() = Score(events.dropLast(1))

private val EVEN = SplitBar(66, List(BEATS_PER_BAR) { 67 })

private fun split(label: Words, vararg cells: Cell, bar: SplitBar = EVEN) = TheoryExample(label, bar.play(cells.toList()).withoutEnd(), cells = Cells(cells.toList()))

private fun metered(meter: Meter, cell: Cell) = List(meter.beats * 2) { cell }.let { cells ->
    TheoryExample("In ${meter.label}" en "In ${meter.label}", MeterBar(meter, 0.3, List(12) { 67 }).play(cells).withoutEnd(), cells = Cells(cells, meter.beats))
}

/** La stessa melodia di sole crome, contata in due modi. */
private val SIX_EIGHTHS = SixEighthsTune(
    0.29, THEORY_TONIC, listOf(0, 3, 4, 0), List(3) { listOf(0, 1, 2, 1, 2, 1).map { 1 to it } } + listOf(listOf(6 to 0)), chorded = true, lightBass = false,
)

internal val COUNTING_PAGES = arrayOf(
    TheoryPage(
        "Battute da 4 e da 3" en "Bars of 4 and of 3",
        "Il primo battito della *battuta* pesa di più: è l’1. Quasi tutte le canzoni si contano in *4*, il valzer in *3*." en
            "The first beat of a *bar* is the heaviest: it’s the 1. Most songs are counted in *4*, the waltz in *3*.",
        Picture.BEATS, counted("In 4" en "In 4", 4), counted("In 3" en "In 3", 3),
    ),
    TheoryPage(
        "Come trovare l’1" en "How to find the 1",
        "Per trovare l’1 segui il *basso*, la nota più grave: di solito arriva proprio lì. Poi conta finché torna." en
            "To find the 1 follow the *bass*, the lowest note: it usually lands right there. Then count until it comes back.",
        Picture.BEATS, bassOnly("Solo il basso" en "Just the bass", 3), counted("Con la musica" en "With the music", 3),
    ),
)

internal val LONG_NOTE_PAGES = arrayOf(
    TheoryPage(
        "Note lunghe" en "Long notes",
        "La *semiminima* dura un battito, la *minima* due, la *semibreve* quattro. La nota continua mentre passano i clic." en
            "A *quarter note* lasts one beat, a *half note* two, a *whole note* four. The note goes on while the clicks go by.",
        Picture.NONE, held("Semiminime" en "Quarter notes", *Array(4) { Cell.QUARTER }), held("Minime" en "Half notes", Cell.HALF, Cell.HALF), held("Semibreve" en "Whole note", Cell.WHOLE),
    ),
    TheoryPage(
        "Il punto" en "The dot",
        "Un *punto* accanto alla nota la allunga della metà. La minima dura due battiti, la *minima puntata* tre." en
            "A *dot* next to a note makes it half as long again. A half note lasts two beats, a *dotted half note* three.",
        Picture.NONE, held("Minima" en "Half note", Cell.HALF, Cell.QUARTER, Cell.QUARTER), held("Minima puntata" en "Dotted half note", Cell.DOTTED_HALF, Cell.QUARTER),
    ),
    TheoryPage(
        "La pausa" en "Rests",
        "Anche il silenzio si conta e si scrive. Il suo segno è la *pausa*: questa dura un battito, e si sente solo il clic." en
            "Silence is counted and written too. Its sign is the *rest*: this one lasts one beat, and you only hear the click.",
        Picture.NONE, held("Senza pause" en "Without rests", *Array(4) { Cell.QUARTER }), held("Con due pause" en "With two rests", Cell.QUARTER, Cell.REST, Cell.QUARTER, Cell.REST), start = 1,
    ),
)

internal val SPLIT_PAGES = arrayOf(
    TheoryPage(
        "In due e in quattro" en "In two and in four",
        "Un battito si può dividere. In due parti sono due *crome*, in quattro sono quattro *semicrome*, veloci il doppio." en
            "A beat can be split. Two parts are two *eighth notes*, four parts are four *sixteenth notes*, twice as fast.",
        Picture.NONE, split("Crome" en "Eighth notes", *Array(4) { Cell.EIGHTHS }), split("Semicrome" en "Sixteenth notes", *Array(4) { Cell.SIXTEENTHS }),
    ),
    TheoryPage(
        "La terzina" en "The triplet",
        "Se le parti sono tre è una *terzina*: tre note uguali nello spazio di un battito. Si riconosce dal *3* scritto sopra." en
            "Three parts make a *triplet*: three equal notes in the space of one beat. You can tell it by the *3* written above.",
        Picture.NONE, split("Terzine" en "Triplets", *Array(4) { Cell.TRIPLET }), split("Crome, per confronto" en "Eighth notes, to compare", *Array(4) { Cell.EIGHTHS }),
    ),
)

internal val OFFBEAT_PAGES = arrayOf(
    TheoryPage(
        "In levare" en "Off the beat",
        "Una nota *sul battito* cade insieme al clic. Una nota *in levare* arriva a metà strada, tra un clic e l’altro." en
            "A note *on the beat* comes together with the click. A note *off the beat* comes halfway, between one click and the next.",
        Picture.BEATS,
        *listOf(("Sul battito" en "On the beat") to 0.0, ("In levare" en "Off the beat") to 0.5)
            .map { (label, at) -> TheoryExample(label, EVEN.loose(List(BEATS_PER_BAR) { Held(it + at, 0.5) }, 0).withoutEnd()) }.toTypedArray(),
    ),
    TheoryPage(
        "La sincope" en "Syncopation",
        "Nella *sincope* una nota parte in levare e *scavalca il battito dopo*. L’accento si sposta, e il ritmo prende slancio." en
            "In a *syncopation* a note starts off the beat and *carries over the next one*. The accent shifts, and the rhythm gets a push.",
        Picture.NONE, split("Con la sincope" en "With syncopation", Cell.SYNCOPATION, Cell.SYNCOPATION, bar = EVEN.copy(bpm = 76)),
        split("Senza sincope" en "Without syncopation", Cell.EIGHTHS, Cell.QUARTER, Cell.EIGHTHS, Cell.QUARTER, bar = EVEN.copy(bpm = 76)),
    ),
)

internal val METER_PAGES = arrayOf(
    TheoryPage(
        "Che cosa dicono i numeri" en "What the numbers mean",
        "Il numero sopra dice *quante figure* ci sono in una battuta, quello sotto *quali*: 4 è la semiminima, 8 la croma." en
            "The top number says *how many notes* fit in a bar, the bottom one says *which kind*: 4 is the quarter note, 8 the eighth note.",
        Picture.NONE, metered(Meter.THREE_FOUR, Cell.QUARTER), metered(Meter.SIX_EIGHT, Cell.THREE_EIGHTHS),
    ),
    TheoryPage(
        "Sei crome, due modi" en "Six eighth notes, two ways",
        "In tutti e due ci stanno sei crome. In 3/4 vanno *a due a due* e si conta fino a 3, in 6/8 *a tre a tre* e si conta fino a 2." en
            "Both have room for six eighth notes. In 3/4 they go *two by two* and you count to 3, in 6/8 *three by three* and you count to 2.",
        Picture.BEATS, *Meter.entries.map { TheoryExample("In ${it.label}" en "In ${it.label}", SIX_EIGHTHS.counted(it), beats = it.beats) }.toTypedArray(),
    ),
)

/** Un giro, con il ritmo di una canzone. */
private fun loop(label: Words, text: String) = Loops.of(text).let { loop: Loop ->
    TheoryExample(label, loop.mapIndexed { i, chord -> Voicing.close(chord).strummed(THEORY_TONIC, 1.6, i) }.reduce { all, next -> all.then(next, 0.0) }, chords = loop)
}

/** I, IV e V alla chitarra, con il disegno delle dita. */
private fun strings(label: Words, key: GuitarKey, capo: Int = 0) = Harmony.MAIN.let { chords ->
    TheoryExample(label, chords.mapIndexed { i, chord -> key.chord(chord).bar(capo, false, i) }.reduce { all, next -> all.then(next, 0.0) }, guitar = GuitarShapes(key, chords))
}

internal val LOOP_PAGES = arrayOf(
    TheoryPage(
        "Accordi che girano" en "Chords going around",
        "Un *giro* è una fila di accordi che si ripete, spesso per tutta la canzone. Di solito ne bastano *quattro*." en
            "A *loop* is a series of chords that repeats, often for a whole song. Usually *four* are enough.",
        Picture.NONE, loop("Un giro" en "One loop", "I V vi IV"), loop("Un altro" en "Another one", "I vi IV V"),
    ),
    TheoryPage(
        "Da dove si parte" en "Where it starts",
        "Gli stessi accordi, *partendo da un altro*, danno un giro diverso: il riposo del I arriva in un altro punto." en
            "The same chords, *starting from another one*, make a different loop: the rest on the I comes at a different point.",
        Picture.NONE, loop("Parte dal I" en "Starts on the I", "I V vi IV"), loop("Parte dal vi" en "Starts on the vi", "vi IV I V"),
    ),
)

internal val NEW_CHORD_PAGES = arrayOf(
    TheoryPage(
        "Il iii" en "The iii",
        "Il *iii* è l’accordo minore costruito sul 3. Ha *due note in comune* con il I, e per questo è facile confonderli." en
            "The *iii* is the minor chord built on the 3. It shares *two notes* with the I, so they’re easy to mix up.",
        Picture.KEYS, chord("I" en "I", 0, 4, 7), chord("iii" en "iii", 4, 7, 11),
    ),
    TheoryPage(
        "Il ♭VII" en "The ♭VII",
        "Il *♭VII* sta un tono sotto il I, sul 7 abbassato. Viene da *fuori della scala maggiore*, e nel rock si sente spesso." en
            "The *♭VII* is a whole step below the I, on the lowered 7. It comes from *outside the major scale*, and rock uses it a lot.",
        Picture.NONE, loop("Con il V" en "With the V", "I V IV I"), loop("Con il ♭VII" en "With the ♭VII", "I ♭VII IV I"), start = 1,
    ),
)

internal val SECONDARY_PAGES = arrayOf(
    TheoryPage(
        "Un V per ogni accordo" en "A V for every chord",
        "Il V tira verso il I. Anche un altro accordo può avere la dominante che tira verso di lui: è una *dominante secondaria*." en
            "The V pulls toward the I. Another chord can have its own dominant pulling toward it: that’s a *secondary dominant*.",
        Picture.NONE, loop("Verso il I" en "Toward the I", "I IV V I"), loop("Verso il V" en "Toward the V", "I IV V7/V V"), start = 1,
    ),
    TheoryPage(
        "Come si riconosce" en "How to recognize it",
        "*V7/V* si legge «dominante del V». Somiglia al ii7, ma ha la terza *mezzo tono più alta*, che esce dalla scala." en
            "*V7/V* reads “five of five”. It resembles the ii7, but its third is *a half step higher*, outside the scale.",
        Picture.KEYS, chord("ii7" en "ii7", 2, 5, 9, 12), chord("V7/V" en "V7/V", 2, 6, 9, 12),
    ),
)

internal val GUITAR_CHORD_PAGES = arrayOf(
    TheoryPage(
        "Dai numeri agli accordi" en "From numbers to chords",
        "In ogni tonalità i numeri diventano *accordi veri*. I, IV e V in sol sono Sol, Do e Re, in re sono Re, Sol e La." en
            "In every key the numbers become *real chords*. I, IV and V are G, C and D in the key of G, and D, G and A in the key of D.",
        Picture.NONE, strings("In sol" en "In G", GuitarKey.G), strings("In re" en "In D", GuitarKey.D),
    ),
    TheoryPage(
        "Il capotasto" en "The capo",
        "Il *capotasto* alza tutte le corde insieme. Le dita fanno le *stesse forme* e i numeri non cambiano: sale solo la tonalità." en
            "A *capo* raises all the strings together. Your fingers make the *same shapes* and the numbers don’t change: only the key goes up.",
        Picture.NONE, strings("Senza capotasto" en "Without a capo", GuitarKey.G), strings("Capotasto al 2" en "Capo on fret 2", GuitarKey.G, capo = 2),
    ),
)

internal val POWER_CHORD_PAGES = arrayOf(
    TheoryPage(
        "Senza la terza" en "Without the third",
        "Un *power chord* ha solo la fondamentale e la *quinta*. Senza la terza non è né maggiore né minore." en
            "A *power chord* has only the root and the *fifth*. Without the third it’s neither major nor minor.",
        Picture.BOARD, shape("Maggiore" en "Major", listOf(0, 7, 12, 16, 19)), shape("Power chord" en "Power chord", listOf(0, 7, 12), powerChord(board().tonic, 1.8, null)), start = 1,
    ),
    TheoryPage(
        "La forma si sposta" en "The shape moves",
        "La forma è *sempre la stessa*: si sposta sulla tastiera, e la nota più grave ti dice su quale grado sei." en
            "The shape is *always the same*: it moves around the fretboard, and the lowest note tells you which degree you’re on.",
        Picture.BOARD, power("Sull’1" en "On the 1", 5, 5), power("Sul 4" en "On the 4", 4, 5), power("Sul 5" en "On the 5", 4, 7),
    ),
)

/** Note tenute dal clarinetto, spostate di qualche centesimo dal do centrale. */
private fun tuned(label: Words, vararg cents: Int) =
    TheoryExample(label, Score(cents.mapIndexed { i, value -> SoundEvent(i * 1.3, 1.3, THEORY_TONIC, 0.7f, instrument = Instrument.CLARINET, cents = value) }))

internal val TUNING_PAGES = arrayOf(
    TheoryPage(
        "Nel punto giusto" en "Right on pitch",
        "Una nota è *intonata* quando sta nel punto giusto. Se sta un po’ sotto è *calante*, se sta un po’ sopra è *crescente*." en
            "A note is *in tune* when it’s right on pitch. A little too low and it’s *flat*, a little too high and it’s *sharp*.",
        Picture.NONE, tuned("Calante" en "Flat", 0, -50), tuned("Intonata" en "In tune", 0, 0), tuned("Crescente" en "Sharp", 0, 50), start = 1,
    ),
    TheoryPage(
        "I centesimi" en "Cents",
        "Tra due tasti vicini del pianoforte c’è mezzo tono, cioè *100 centesimi*. Un *quarto di tono* sono 50: sta a metà tra i due." en
            "Two neighboring piano keys are a half step apart, or *100 cents*. A *quarter tone* is 50: right in the middle between them.",
        Picture.NONE, tuned("100 centesimi" en "100 cents", 0, 100), tuned("50 centesimi" en "50 cents", 0, 50), tuned("20 centesimi" en "20 cents", 0, 20),
    ),
)

internal val SINGING_PAGES = arrayOf(
    TheoryPage(
        "Prima nella testa" en "First in your head",
        "Prima di cantare una nota, *immaginala*. Se la senti già nella testa, la voce sa *dove andare*." en
            "Before you sing a note, *imagine it*. If you can already hear it in your head, your voice knows *where to go*.",
        Picture.STEPS, steps("Il 3" en "The 3", 0, 2, inKey = true), steps("Il 5" en "The 5", 0, 4, inKey = true),
    ),
    TheoryPage(
        "La strada dall’1" en "The way from the 1",
        "Se la nota non arriva, *parti dall’1* e cammina sulla scala fino a lei. Con il tempo la strada *non serve più*." en
            "If the note won’t come, *start from the 1* and walk along the scale to reach it. In time you *won’t need* the walk.",
        Picture.STEPS, steps("Fino al 3" en "Up to the 3", 0, 1, 2), steps("Fino al 5" en "Up to the 5", 0, 1, 2, 3, 4),
    ),
    TheoryPage(
        "L’ottava che vuoi" en "Any octave you like",
        "Le voci sono più gravi o più acute. Canta dove ti viene *comodo*: un 3 in un’altra ottava *resta un 3*." en
            "Some voices are lower, some are higher. Sing where it’s *comfortable*: a 3 in another octave is *still a 3*.",
        Picture.STEPS, steps("Un 3 acuto" en "A high 3", 0, 2), steps("Un 3 grave" en "A low 3", 0, 2, tonic = THEORY_TONIC - 12),
    ),
)

/** Una melodia in do. Le note di [silent] si vedono ma non si sentono. */
private fun imagined(label: Words, steps: List<Int>, silent: IntRange = IntRange.EMPTY) = steps.map { THEORY_TONIC + scale(it) }.let { notes ->
    TheoryExample(label, Score(melody(notes, ContinueQuestion.BEAT).events.mapIndexed { i, note -> if (i in silent) note.copy(gain = 0f) else note }), line = Line(notes, THEORY_TONIC))
}

internal val IMAGINING_PAGES = arrayOf(
    TheoryPage(
        "Una melodia senza suono" en "A melody without sound",
        "Se il suono si ferma, la melodia può andare avanti *nella tua testa*. È l’*orecchio interiore*, quello che usi quando ricordi una canzone." en
            "When the sound stops, a melody can carry on *in your head*. That’s your *inner ear*, the one you use when you remember a song.",
        Picture.NONE, imagined("Con il silenzio" en "With the silence", listOf(0, 1, 2, 3, 4, 3, 2), 3..5), imagined("Tutta intera" en "All of it", listOf(0, 1, 2, 3, 4, 3, 2)),
    ),
    TheoryPage(
        "Una nota per battito" en "One note per beat",
        "Tieni il tempo anche nel silenzio e immagina *una nota per battito*. Così, quando suona l’ultima, sai già *come deve essere*." en
            "Keep the beat through the silence and imagine *one note per beat*. Then, when the last one plays, you already know *how it should sound*.",
        Picture.NONE, imagined("La fine giusta" en "The right ending", listOf(4, 3, 2, 1, 0), 3..3), imagined("Una sbagliata" en "A wrong one", listOf(4, 3, 2, 1, -1), 3..3),
    ),
)
