package app.recha.lesson

import app.recha.exercise.EndingQuestion
import app.recha.exercise.Exercise
import app.recha.exercise.Option
import app.recha.exercise.PAUSE_AFTER_CADENCE
import app.recha.music.BEATS_PER_BAR
import app.recha.music.Bar
import app.recha.music.Cell
import app.recha.music.Degree
import app.recha.music.Figure
import app.recha.music.GuitarKey
import app.recha.music.GuitarMode
import app.recha.music.Harmony
import app.recha.music.Instrument
import app.recha.music.Interval
import app.recha.music.Loops
import app.recha.music.Mode
import app.recha.music.Position
import app.recha.music.Rhythm
import app.recha.music.Score
import app.recha.music.SoundEvent
import app.recha.music.Tune
import app.recha.music.Voicing
import app.recha.music.beats
import app.recha.music.cadence
import app.recha.music.chords
import app.recha.music.fromHome
import app.recha.music.melody
import app.recha.music.pair
import app.recha.music.scale
import app.recha.text.Words
import app.recha.text.en

/** Il disegno sopra gli esempi di una pagina. Dice anche che cosa vuol dire il cue dei suoni. */
enum class Picture {
    NONE,

    /** I gradini della scala: il cue è il gradino, da 0 a 7. */
    STEPS,

    /** Come [STEPS], in tre tonalità una dopo l'altra, quelle di [app.recha.lesson.THREE_KEYS]: a ogni cambio il cue aumenta di 8. */
    THREE_KEYS,

    /** Come [STEPS], ma ogni gradino è un esempio e si accendono tutti quelli contati. */
    COUNTED_STEPS,

    /** La tastiera del pianoforte: il cue sono i semitoni dal do. */
    KEYS,

    /** I battiti di una battuta: il cue è il battito. */
    BEATS,

    /** La tastiera della chitarra: il cue è quello della [Position]. */
    BOARD,

    /** Le 12 battute del blues: il cue è la battuta, da 1. */
    TWELVE_BARS,
}

/** Un tasto acceso, con il colore del [degree]. */
data class Key(val semitones: Int, val label: Words, val degree: Degree)

/** Una melodia disegnata all'altezza delle sue note, che possono anche suonare [together]. [home] è la nota di casa, se va segnata. Il cue è la posizione della nota. */
data class Line(val notes: List<Int>, val home: Int? = null, val together: Boolean = false)

/** Punti segnati sulla tastiera della chitarra, con l'1 al tasto [home] della corda più grave. Con un [mode] le note hanno il nome che hanno lì. */
data class Dots(val home: Int, val positions: List<Position>, val mode: GuitarMode? = null)

/** Figure larghe quanto durano; dopo [bar] battiti comincia un'altra battuta. Il cue è il battito. */
data class Cells(val cells: List<Cell>, val bar: Int = cells.beats)

/** Accordi alla chitarra, con il disegno delle dita. Il cue è la posizione dell'accordo. */
data class GuitarShapes(val key: GuitarKey, val chords: List<Harmony>)

/** Un esempio da ascoltare. */
class TheoryExample(
    val label: Words,
    val sound: Score,
    val steps: List<Int> = emptyList(),
    val keys: List<Key> = emptyList(),
    val line: Line? = null,
    val rhythm: Rhythm? = null,
    val cells: Cells? = null,
    /** Un giro: il cue è la posizione dell'accordo. */
    val chords: List<Harmony> = emptyList(),
    val guitar: GuitarShapes? = null,
    val dots: Dots? = null,
    /** Accordi maggiori o sus: uno solo si vede in re, con le sue note; se sono di più il cue è la posizione. */
    val sus: List<Option> = emptyList(),
    /** I battiti da contare, con [Picture.BEATS]. */
    val beats: Int = BEATS_PER_BAR,
    /** Una frase su questo esempio, sotto il disegno della pagina. */
    val note: Words? = null,
    /** La risposta che si toccherebbe nell'esercizio. */
    val answer: Words? = null,
) {
    /** L'esempio ha un disegno suo, oltre al nome. */
    val drawn get() = line != null || rhythm != null || cells != null || chords.isNotEmpty() || guitar != null || sus.isNotEmpty()
}

/** Una pagina: una sola idea, con qualcosa da ascoltare. In [text] le parole da imparare stanno tra asterischi. Il primo esempio a suonare è [start]. */
class TheoryPage(val title: Words, val text: Words, val picture: Picture, vararg val examples: TheoryExample, val start: Int = 0)

/** Il do centrale: gli esempi sono sempre in do, così i tasti del pianoforte hanno il loro nome. */
const val THEORY_TONIC = 60

private const val SOL = THEORY_TONIC - 5

/** «Inno alla gioia»: la prima frase si ferma sul 2, la seconda torna all'1. */
private val ODE = listOf(2, 2, 3, 4, 4, 3, 2, 1, 0, 0, 1, 2)
private val HANGING = ODE + listOf(2, 1, 1)
private val RESTING = ODE + listOf(1, 0, 0)

private fun ode(steps: List<Int>, tonic: Int = THEORY_TONIC, mode: Mode = Mode.MAJOR): Score {
    var time = 0.0
    return Score(steps.mapIndexed { i, step ->
        val length = 0.34 * when (i) { 12 -> 1.5; 13 -> 0.5; 14 -> 2.5; else -> 1.0 }
        SoundEvent(time, length, tonic + scale(step, mode), cue = i).also { time += length }
    })
}

private fun odeExample(label: Words, steps: List<Int>, tonic: Int = THEORY_TONIC, mode: Mode = Mode.MAJOR) =
    TheoryExample(label, ode(steps, tonic, mode), line = Line(steps.map { tonic + scale(it, mode) }, tonic))

private fun line(label: Words, vararg notes: Int) = TheoryExample(label, melody(notes.toList()), line = Line(notes.toList()))

/** Gradini della scala uno dopo l'altro; si accendono quelli suonati. */
internal fun steps(label: Words, vararg steps: Int, tonic: Int = THEORY_TONIC, inKey: Boolean = false, seconds: Double = 0.7): TheoryExample {
    val notes = melody(steps.map { tonic + scale(it) }, seconds, steps.toList())
    return TheoryExample(label, if (inKey) cadence(tonic).then(notes, 0.4) else notes, steps.distinct())
}

private fun key(semitones: Int): Key = when (semitones % 12) {
    0 -> Key(semitones, "do" en "C", Degree.ONE)
    1 -> Key(semitones, "do♯" en "C♯", Degree.TWO)
    2 -> Key(semitones, "re" en "D", Degree.TWO)
    3 -> Key(semitones, "mi♭" en "E♭", Degree.THREE)
    4 -> Key(semitones, "mi" en "E", Degree.THREE)
    5 -> Key(semitones, "fa" en "F", Degree.FOUR)
    6 -> Key(semitones, "fa♯" en "F♯", Degree.FOUR)
    7 -> Key(semitones, "sol" en "G", Degree.FIVE)
    9 -> Key(semitones, "la" en "A", Degree.SIX)
    10 -> Key(semitones, "si♭" en "B♭", Degree.SEVEN)
    11 -> Key(semitones, "si" en "B", Degree.SEVEN)
    else -> error("Tasto senza nome")
}

private fun degreeKey(semitones: Int, label: String, degree: Degree) = Key(semitones, label en label, degree)

/** I tasti di una scala con i loro numeri. */
private fun scaleKeys(mode: Mode) = (0..7).map { step ->
    val lowered = scale(step, mode) < scale(step)
    degreeKey(scale(step, mode), (if (lowered) "♭" else "") + (step % 7 + 1), Degree.at(step))
}

private fun played(label: Words, keys: List<Key>, order: List<Int> = keys.map { it.semitones }, inKey: Boolean = false, seconds: Double = 0.7): TheoryExample {
    val notes = melody(order.map { THEORY_TONIC + it }, seconds, order)
    return TheoryExample(label, if (inKey) cadence(THEORY_TONIC).then(notes, 0.4) else notes, keys = keys)
}

private fun together(notes: List<Int>) = Score(notes.map { SoundEvent(0.0, 1.8, THEORY_TONIC + it, 0.55f) })

/** Le note di un accordo una alla volta e poi insieme. */
internal fun chord(label: Words, vararg notes: Int) =
    TheoryExample(label, melody(notes.map { THEORY_TONIC + it }, 0.45, notes.toList()).then(together(notes.toList()), 0.15), keys = notes.map(::key))

/** Accordi di una tonalità; si accende il gradino della fondamentale. */
private fun harmonies(label: Words, vararg harmonies: Harmony) = TheoryExample(
    label,
    harmonies.map { Voicing.close(it).score(THEORY_TONIC, 1.1, it.root.step) }.reduce { all, next -> all.then(next, 0.0) },
    harmonies.map { it.root.step }.distinct(),
)

/** Un accordo di pianoforte e sopra una nota di chitarra, che può scendere su un'altra. Sono accesi i gradini dell'accordo. */
private fun over(label: Words, harmony: Harmony, vararg notes: Int) = TheoryExample(
    label,
    Voicing.close(harmony).score(THEORY_TONIC, 3.0, null).with(Score(notes.mapIndexed { i, step ->
        SoundEvent(0.6 + i * 1.1, if (i < notes.lastIndex) 1.1 else 2.4 - i * 1.1, THEORY_TONIC + scale(step), 0.65f, step.mod(7), Instrument.ELECTRIC_GUITAR)
    })),
    listOf(0, 2, 4).map { (harmony.root.step + it).mod(7) },
)

/** Accordi in fila, scritti con i numeri romani. */
private fun progression(label: Words, text: String, mode: Mode = Mode.MAJOR) =
    Loops.of(text, mode).let { TheoryExample(label, chords(it.map(Voicing::close), THEORY_TONIC, 1.1), chords = it) }

/** Una frase di quattro accordi, tutte con lo stesso inizio. */
private fun ending(label: Words, text: String) = Loops.of(text).let { TheoryExample(label, EndingQuestion.play(it, THEORY_TONIC, listOf(0, 2, 4)), chords = it) }

/** Tre accordi di cui si disegna solo il basso. */
private fun bass(label: Words, vararg voicings: Voicing) =
    TheoryExample(label, chords(voicings.toList(), THEORY_TONIC, 1.1, strongBass = true), line = Line(voicings.map { it.bass(THEORY_TONIC) }, THEORY_TONIC - 12))

private val MUSIC = Tune(92, THEORY_TONIC - 3, listOf(0, 3, 4, 0), listOf(listOf(0, 1, 2, 1), listOf(2, 1, 0, 1)))

/** Due battute di musica con i clic spostati di [offset] battiti. Con [strongOne] il primo di ogni battuta pesa di più. */
private fun music(label: Words, offset: Double = 0.0, strongOne: Boolean = false) = TheoryExample(
    label,
    MUSIC.score(2).let { score -> Score(score.events.map { it.copy(cue = it.cue?.mod(BEATS_PER_BAR)) }) }
        .with(MUSIC.clicks(0, 2 * BEATS_PER_BAR, offset).let { clicks ->
            if (strongOne) Score(clicks.events.mapIndexed { i, click -> click.copy(gain = if (i % BEATS_PER_BAR == 0) 1f else 0.3f) }) else clicks
        }),
)

private fun rhythm(label: Words, figure: Figure) = List(BEATS_PER_BAR) { figure }.let { rhythm ->
    TheoryExample(label, Bar(84, List(2 * BEATS_PER_BAR) { THEORY_TONIC }, clicked = true).play(rhythm), rhythm = rhythm)
}

internal val AGAIN = "Riascolta" en "Listen again"

/** Come una domanda di «Che numero è?»: la cadenza e una nota. Poi la sua distanza dalla nota di casa. */
private fun numberTask(label: Words, step: Int, note: Words): TheoryExample {
    val question = cadence(THEORY_TONIC).then(melody(listOf(THEORY_TONIC + scale(step)), 1.1, listOf(step)), PAUSE_AFTER_CADENCE)
    return TheoryExample(label, if (step == 0) question else question.then(fromHome(THEORY_TONIC, step), 0.5), listOf(0, step).distinct(), note = note)
}

/** Le tonalità di [Picture.THREE_KEYS], con la loro nota di casa. */
val THREE_KEYS = listOf(("In do" en "In C") to THEORY_TONIC, ("In fa" en "In F") to THEORY_TONIC - 7, ("In la" en "In A") to THEORY_TONIC - 3)

/** Lo stesso intervallo sopra la nota di casa, in tre tonalità. */
private fun inThreeKeys(label: Words, step: Int, note: Words) = TheoryExample(
    label,
    THREE_KEYS.mapIndexed { i, (_, home) -> fromHome(home, step).let { score -> Score(score.events.map { e -> e.copy(cue = e.cue?.plus(8 * i)) }) } }.reduce { all, next -> all.then(next, 0.35) },
    listOf(0, step), note = note,
)

private val FIFTH = "Quinta" en "Fifth"

private fun fifth(label: Words, vararg notes: Int, together: Boolean = false) = TheoryExample(
    label, pair(notes[0], Interval.FIFTH, up = notes[1] > notes[0], together = together), line = Line(notes.toList(), together = together), answer = FIFTH,
)

private fun fifthInScale(label: Words, then: Score, lit: List<Int>, note: Words) =
    TheoryExample(label, pair(THEORY_TONIC, Interval.FIFTH, up = true, cues = listOf(0, 4)).then(then, 0.4), lit, note = note)

/**
 * Le lezioni di teoria, nell'ordine del percorso. Ognuna arriva la prima volta che si incontra l'esercizio [before];
 * poi si rilegge dal Percorso, sotto il nome del livello.
 * Con [explains] non è teoria: dice che cosa fare in quegli esercizi. Viene dopo l'ascolto guidato e anche nel test, subito prima delle domande.
 * Con [alsoBegun] la legge una volta anche chi ha già cominciato l'esercizio, finché non l'ha imparato.
 */
enum class Topic(val title: Words, val before: Exercise, vararg val pages: TheoryPage, val explains: List<Exercise> = emptyList(), val alsoBegun: Boolean = false) {
    PITCH(
        "Acuto e grave" en "High and low", Exercise.SAME,
        TheoryPage(
            "Acuto e grave" en "High and low",
            "Ogni nota ha un’altezza. Le note alte si dicono *acute*, come un fischio. Quelle basse si dicono *gravi*, come un tuono." en
                "Every note has a height, called *pitch*. High notes are like a whistle, low notes are like thunder.",
            Picture.NONE, line("Grave" en "Low", 45), line("Acuta" en "High", 76),
        ),
        TheoryPage(
            "Salire e scendere" en "Going up and down",
            "Se le note diventano più acute la melodia *sale*, se diventano più gravi *scende*. Se l’altezza non cambia, è sempre la stessa nota." en
                "When notes get higher the melody goes *up*, when they get lower it goes *down*. If the pitch doesn’t change, it’s the same note.",
            Picture.NONE, line("Sale" en "Up", 60, 64, 67), line("Scende" en "Down", 67, 64, 60), line("Resta uguale" en "Stays the same", 64, 64, 64),
        ),
    ),
    BEAT(
        "Il battito" en "The beat", Exercise.ON_BEAT,
        TheoryPage(
            "Il battito" en "The beat",
            "Sotto quasi ogni musica c’è un *battito* regolare: è quello che fa muovere il piede. Si chiama anche *pulsazione*." en
                "Under almost all music there’s a steady *beat*: it’s what makes your foot move. It’s also called the *pulse*.",
            Picture.BEATS, music(AGAIN),
        ),
        TheoryPage(
            "Andare a tempo" en "Staying on the beat",
            "Chi suona *a tempo* cade insieme al battito. Chi suona *fuori tempo* arriva un po’ prima o un po’ dopo. Ascolta il clic." en
                "Playing *on the beat* means landing together with it. Playing *off the beat* means coming a little before or after. Listen to the click.",
            Picture.BEATS, music("A tempo" en "On the beat"), music("Fuori tempo" en "Off the beat", offset = 0.35),
        ),
    ),
    HOME(
        "La nota di casa" en "Home", Exercise.RESOLVED,
        TheoryPage(
            "La nota di casa" en "The home note",
            "Quasi ogni melodia ha una nota su cui si riposa. Quando ci arriva, senti che è finita: è la sua *nota di casa*." en
                "Almost every melody has a note where it rests. When it gets there, you can tell it’s over: that’s its *home*.",
            Picture.NONE, odeExample("Si ferma prima" en "Stops short", HANGING), odeExample("Torna a casa" en "Comes home", RESTING),
        ),
        TheoryPage(
            "Il suo nome è tonica" en "Its name is the tonic",
            "«Casa» dice che cosa senti, *tonica* è la parola che usano i musicisti. Noi la segniamo con l’1, perché le altre note si contano da lì." en
                "“Home” says what you feel, *tonic* is the word musicians use. We mark it with a 1, because the other notes are counted from there.",
            Picture.STEPS, TheoryExample(AGAIN, melody((0..7).map { THEORY_TONIC + scale(it) }, 0.4, (0..7).toList()), listOf(0, 7)),
        ),
        TheoryPage(
            "Ogni nota può essere casa" en "Any note can be home",
            "La tonica dà il nome alla *tonalità*: se è un do siamo in do, se è un sol siamo in sol. La melodia si sposta, il riposo resta lo stesso." en
                "The tonic gives the *key* its name: if it’s a C we’re in C, if it’s a G we’re in G. The melody moves, the feeling of rest stays the same.",
            Picture.NONE, odeExample("In do" en "In C", RESTING), odeExample("In sol, più in basso" en "In G, lower down", RESTING, SOL),
        ),
    ),
    DEGREES(
        "I gradi della scala" en "Scale degrees", Exercise.NUMBER,
        TheoryPage(
            "Un numero per ogni nota" en "A number for every note",
            "Dalla nota di casa si sale di nota in nota, e dopo il 7 si ritrova l’1, più in alto. È la *scala*, e ogni sua nota è un *grado*." en
                "From home you climb note by note, and after the 7 you find the 1 again, higher up. That’s the *scale*, and each of its notes is a *degree*.",
            Picture.STEPS, steps(AGAIN, 0, 1, 2, 3, 4, 5, 6, 7, seconds = 0.45),
        ),
        TheoryPage(
            "Perché i numeri" en "Why numbers",
            "Do, re, mi dicono quale nota è. I numeri dicono *quanto è lontana da casa*: 1, 3 e 5 fanno lo stesso effetto in ogni tonalità." en
                "C, D and E tell you which note it is. Numbers tell you *how far it is from home*: 1, 3 and 5 feel the same in every key.",
            Picture.STEPS, steps("In do" en "In C", 0, 2, 4, 2, 0, seconds = 0.5), steps("In sol" en "In G", 0, 2, 4, 2, 0, tonic = SOL, seconds = 0.5),
        ),
    ),
    THIRD_AND_FIFTH(
        "Il suono di terza e quinta" en "How a third and a fifth sound", Exercise.NUMBER,
        TheoryPage(
            "Ogni distanza ha un suono" en "Every distance has a sound",
            "La distanza tra due note si chiama *intervallo*. Ognuno ha un *suono suo*, che resta uguale in ogni tonalità. Ascolta la terza e la quinta." en
                "The distance between two notes is called an *interval*. Each has *its own sound*, the same in every key. Listen to the third and the fifth.",
            Picture.THREE_KEYS,
            inThreeKeys("Terza" en "Third", 2, "Dall’1 al 3: luminosa e dolce." en "From 1 to 3: bright and sweet."),
            inThreeKeys("Quinta" en "Fifth", 4, "Dall’1 al 5: aperta e solida." en "From 1 to 5: open and solid."),
        ),
        TheoryPage(
            "Che cosa devi fare" en "What to do",
            "Senti *quattro accordi*, che ti fanno sentire la nota di casa, l’1. Poi arriva *una nota da sola*: riconosci il suono della distanza e tocca il numero." en
                "You’ll hear *four chords*, which let you hear home, the 1. Then comes *a single note*: recognize the sound of the distance and tap its number.",
            Picture.STEPS,
            numberTask("È l’1" en "It’s 1", 0, "È la nota di casa: non c’è nessuna distanza." en "It’s home: there’s no distance at all."),
            numberTask("È il 3" en "It’s 3", 2, "È una terza sopra la nota di casa." en "It’s a third above home."),
            numberTask("È il 5" en "It’s 5", 4, "È una quinta sopra la nota di casa." en "It’s a fifth above home."),
            start = 1,
        ),
        explains = listOf(Exercise.NUMBER), alsoBegun = true,
    ),
    NOTE_VALUES(
        "Le figure" en "Note values", Exercise.RHYTHM,
        TheoryPage(
            "La battuta" en "The bar",
            "I battiti si contano a gruppi. Ogni gruppo è una *battuta*, e il suo primo battito pesa un po’ di più. Qui ne contiamo quattro." en
                "Beats are counted in groups. Each group is a *bar*, and its first beat is a little heavier. Here we count four of them.",
            Picture.BEATS, music(AGAIN, strongOne = true),
        ),
        TheoryPage(
            "Semiminima e croma" en "Quarter and eighth notes",
            "Le *figure* dicono quanto dura una nota. La *semiminima* dura un battito. Due *crome* se lo dividono: sono veloci il doppio." en
                "The shape of a note tells you how long it lasts. A *quarter note* lasts one beat. Two *eighth notes* share it: they’re twice as fast.",
            Picture.NONE, rhythm("Semiminime" en "Quarter notes", Figure.QUARTER), rhythm("Crome" en "Eighth notes", Figure.EIGHTHS),
        ),
    ),
    HALF_STEPS(
        "Toni e mezzi toni" en "Whole and half steps", Exercise.PULL,
        TheoryPage(
            "Toni e mezzi toni" en "Whole and half steps",
            "Il *mezzo tono* è la distanza più piccola: da un tasto del pianoforte a quello subito accanto, bianco o nero. Due mezzi toni fanno un *tono*." en
                "A *half step* is the smallest distance: from one piano key to the very next one, white or black. Two half steps make a *whole step*.",
            Picture.KEYS, played("Mezzo tono" en "Half step", listOf(key(0), key(1))), played("Un tono" en "Whole step", listOf(key(0), key(2))),
        ),
        TheoryPage(
            "La scala maggiore" en "The major scale",
            "Nella *scala maggiore* i passi sono quasi tutti di un tono. Solo due sono di mezzo tono: dal *3 al 4* e dal *7 all’1*. Lì non c’è un tasto nero in mezzo." en
                "In the *major scale* almost every step is a whole step. Only two are half steps: from *3 to 4* and from *7 to 1*. There’s no black key between them.",
            Picture.KEYS, played("Tutta" en "All of it", scaleKeys(Mode.MAJOR), seconds = 0.45),
            played("Dal 3 al 4" en "3 to 4", scaleKeys(Mode.MAJOR).slice(2..3)), played("Dal 7 all’1" en "7 to 1", scaleKeys(Mode.MAJOR).slice(6..7)),
        ),
        TheoryPage(
            "Le note che tirano" en "Notes that pull",
            "L’1 e il 3 sono note di riposo. Chi ci sta accanto, a mezzo tono, vuole arrivarci: il *7 sale all’1*, il *4 scende al 3*." en
                "The 1 and the 3 are notes of rest. A note a half step away wants to get there: the *7 rises to the 1*, the *4 falls to the 3*.",
            Picture.STEPS, steps("Il 7 sale" en "7 rises", 6, 7, inKey = true, seconds = 1.0), steps("Il 4 scende" en "4 falls", 3, 2, inKey = true, seconds = 1.0),
        ),
    ),
    FOURTH_TO_SIXTH(
        "Il suono di quarta, quinta e sesta" en "How a fourth, a fifth and a sixth sound", Exercise.SCALE_DEGREES,
        TheoryPage(
            "Quarta, quinta e sesta" en "Fourth, fifth and sixth",
            "Dall’1 al 4 c’è una *quarta*, al 5 una *quinta*, al 6 una *sesta*. Cambia la tonalità, ma il *suono* di ognuna resta quello." en
                "From 1 to 4 is a *fourth*, to 5 a *fifth*, to 6 a *sixth*. The key changes, but the *sound* of each one stays the same.",
            Picture.THREE_KEYS,
            inThreeKeys("Quarta" en "Fourth", 3, "Dall’1 al 4: sospesa, come in attesa." en "From 1 to 4: suspended, as if waiting."),
            inThreeKeys("Quinta" en "Fifth", 4, "Dall’1 al 5: aperta e solida." en "From 1 to 5: open and solid."),
            inThreeKeys("Sesta" en "Sixth", 5, "Dall’1 al 6: ampia e calda." en "From 1 to 6: wide and warm."),
        ),
        explains = listOf(Exercise.SCALE_DEGREES), alsoBegun = true,
    ),
    INTERVALS(
        "Gli intervalli" en "Intervals", Exercise.WIDER,
        TheoryPage(
            "Da qualsiasi nota" en "From any note",
            "La terza è un intervallo *stretto*, la quinta è più *ampia*. Possono partire da qualsiasi nota, non solo dall’1: il loro suono resta quello." en
                "A third is a *narrow* interval, a fifth is *wider*. They can start from any note, not just from the 1: their sound stays the same.",
            Picture.STEPS, steps("Terza" en "Third", 0, 2), steps("Quinta" en "Fifth", 0, 4), steps("Dal 2 al 6" en "From 2 to 6", 1, 5),
        ),
        TheoryPage(
            "Il nome si conta" en "Count to find the name",
            "Conta i gradi dalla prima nota all’ultima, comprese tutte e due. Da 1 a 5 sono cinque: è una *quinta*. Tocca un altro grado." en
                "Count the degrees from the first note to the last, including both. From 1 to 5 there are five: it’s a *fifth*. Tap another degree.",
            Picture.COUNTED_STEPS,
            TheoryExample("Da qui si comincia a contare" en "Start counting here", melody(listOf(THEORY_TONIC)), listOf(0)),
            *listOf("seconda" en "second", "terza" en "third", "quarta" en "fourth", "quinta" en "fifth", "sesta" en "sixth", "settima" en "seventh", "ottava" en "octave")
                .mapIndexed { i, name ->
                    val step = i + 1
                    val label = if (step == 7) "Da 1 a 1 in alto: ${name.it}" en "From 1 to the high 1: ${name.en}" else "Da 1 a ${step + 1}: ${name.it}" en "From 1 to ${step + 1}: ${name.en}"
                    TheoryExample(label, steps(name, 0, step).sound, (0..step).toList())
                }.toTypedArray(),
            start = 4,
        ),
        TheoryPage(
            "Maggiore o minore" en "Major or minor",
            "Due terze possono avere ampiezza diversa. La più ampia è *maggiore*, l’altra è *minore*: tra loro c’è mezzo tono, cioè un tasto." en
                "Two thirds can have different sizes. The wider one is *major*, the other is *minor*: they’re a half step apart, that is, one key.",
            Picture.KEYS, played("Terza maggiore, due toni" en "Major third, two whole steps", listOf(key(0), key(4))),
            played("Terza minore, un tono e mezzo" en "Minor third, one and a half", listOf(key(0), key(3))),
        ),
    ),
    INTERVAL_TASK(
        "Come si risponde: intervalli" en "How to answer: intervals", Exercise.INTERVALS_IN_KEY,
        TheoryPage(
            "Che cosa devi fare" en "What to do",
            "Senti *due note*, a volte dopo alcuni accordi, e tocchi il nome della *distanza* tra loro. Che salgano, scendano o suonino insieme non importa." en
                "You’ll hear *two notes*, sometimes after a few chords, and tap the name of the *distance* between them. Up, down or together, it’s the same.",
            Picture.NONE, fifth("In salita" en "Going up", 60, 67), fifth("In discesa" en "Going down", 67, 60), fifth("Insieme" en "Together", 60, 67, together = true),
        ),
        TheoryPage(
            "Come si riconosce" en "How to recognize it",
            "Ascolta il *suono* della distanza. Se hai un dubbio puoi *contare i gradi* della scala, oppure ricordare una *canzone* che contiene quel salto." en
                "Listen to the *sound* of the distance. If in doubt you can *count the degrees* of the scale, or remember a *song* that contains that leap.",
            Picture.STEPS,
            fifthInScale(
                "Conta i gradi" en "Count the degrees", melody((0..4).map { THEORY_TONIC + scale(it) }, 0.45, (0..4).toList()), (0..4).toList(),
                "Da 1 a 5 sono cinque gradi: è una quinta." en "From 1 to 5 there are five degrees: it’s a fifth.",
            ),
            fifthInScale(
                "Ricorda una canzone" en "Remember a song", Interval.FIFTH.upSong!!.score(THEORY_TONIC), listOf(0, 4),
                "In «Brilla brilla la stellina», tra «brilla» e «brilla» c’è una quinta." en "In “Twinkle, Twinkle, Little Star”, from “twinkle” to “twinkle” is a fifth.",
            ),
        ),
        explains = listOf(Exercise.INTERVALS_IN_KEY, Exercise.INTERVALS_UP, Exercise.INTERVALS_DOWN, Exercise.INTERVALS_TOGETHER),
    ),
    CHORDS(
        "Gli accordi" en "Chords", Exercise.CHORD_QUALITY,
        TheoryPage(
            "Che cos’è un accordo" en "What a chord is",
            "Sono più note suonate insieme. Il più semplice ne ha tre: la *fondamentale*, che gli dà il nome, la *terza* e la *quinta*." en
                "It’s several notes played together. The simplest has three: the *root*, which gives it its name, the *third* and the *fifth*.",
            Picture.KEYS, played("Una alla volta" en "One by one", listOf(0, 4, 7).map(::key)),
            TheoryExample("Insieme" en "Together", together(listOf(0, 4, 7)), keys = listOf(0, 4, 7).map(::key)),
        ),
        TheoryPage(
            "Maggiore e minore" en "Major and minor",
            "È la terza a decidere. Con la terza maggiore l’accordo è *maggiore*, più luminoso. Con la terza minore è *minore*, più scuro." en
                "The third decides. With a major third the chord is *major*, brighter. With a minor third it’s *minor*, darker.",
            Picture.KEYS, chord("Maggiore" en "Major", 0, 4, 7), chord("Minore" en "Minor", 0, 3, 7),
        ),
    ),
    MAIN_CHORDS(
        "I, IV e V" en "I, IV and V", Exercise.CHORDS,
        TheoryPage(
            "I numeri romani" en "Roman numerals",
            "Su ogni grado della scala si può costruire un accordo. Il suo numero si scrive in *cifre romane*: I sull’1, IV sul 4, V sul 5." en
                "You can build a chord on every degree of the scale. Its number is written as a *Roman numeral*: I on the 1, IV on the 4, V on the 5.",
            Picture.STEPS, harmonies("I" en "I", Harmony.TONIC), harmonies("IV" en "IV", Harmony.SUBDOMINANT), harmonies("V" en "V", Harmony.DOMINANT),
        ),
        TheoryPage(
            "Tre accordi, tre ruoli" en "Three chords, three roles",
            "Il I è la *tonica*, il riposo. Il IV è la *sottodominante*, che se ne allontana. Il V è la *dominante*, che vuole tornare al I." en
                "The I is the *tonic*, the place of rest. The IV is the *subdominant*, which moves away. The V is the *dominant*, which wants to go back to the I.",
            Picture.STEPS, harmonies("I–IV–I" en "I–IV–I", Harmony.TONIC, Harmony.SUBDOMINANT, Harmony.TONIC),
            harmonies("I–V–I" en "I–V–I", Harmony.TONIC, Harmony.DOMINANT, Harmony.TONIC),
        ),
    ),
    CHORD_ROLES(
        "Le note sopra un accordo" en "Notes over a chord", Exercise.CHORD_NOTE,
        TheoryPage(
            "Tre note, tre ruoli" en "Three notes, three roles",
            "La *fondamentale* è ferma, è la nota su cui si costruisce l’accordo. La *terza* è dolce e dice se è maggiore o minore. La *quinta* è aperta e stabile." en
                "The *root* is firm, the note the chord is built on. The *third* is sweet and tells you if it’s major or minor. The *fifth* is open and stable.",
            Picture.STEPS, over("Fondamentale" en "Root", Harmony.TONIC, 7), over("Terza" en "Third", Harmony.TONIC, 9), over("Quinta" en "Fifth", Harmony.TONIC, 11),
        ),
        TheoryPage(
            "La stessa nota cambia ruolo" en "The same note changes role",
            "Tieni fermo l’1 e cambia l’accordo sotto. Sul I è la *fondamentale*, sul IV è la *quinta*, del V *non fa parte*. La nota è identica, l’effetto no." en
                "Hold the 1 and change the chord under it. Over the I it’s the *root*, over the IV it’s the *fifth*, and the V *doesn’t contain it*. Same note, different feeling.",
            Picture.STEPS, over("L’1 sul I" en "1 over I", Harmony.TONIC, 7), over("L’1 sul IV" en "1 over IV", Harmony.SUBDOMINANT, 7), over("L’1 sul V" en "1 over V", Harmony.DOMINANT, 7),
        ),
        TheoryPage(
            "Le note estranee" en "Notes outside the chord",
            "Una nota che non fa parte dell’accordo è *estranea*. Non è sbagliata: crea tensione, e di solito si scioglie sulla nota accanto." en
                "A note that isn’t part of the chord is *outside* it. It’s not wrong: it creates tension, and it usually resolves to the note next to it.",
            Picture.STEPS, over("Il 4, tenuto" en "The 4, held", Harmony.TONIC, 10), over("Il 4 scende al 3" en "4 falls to 3", Harmony.TONIC, 10, 9),
        ),
    ),
    MINOR(
        "La scala minore" en "The minor scale", Exercise.MODE,
        TheoryPage(
            "La scala minore" en "The minor scale",
            "Parte dalla stessa tonica, ma il 3, il 6 e il 7 scendono di mezzo tono: diventano *♭3*, *♭6* e *♭7*. Il segno ♭ si legge «bemolle». Il suono è più scuro." en
                "It starts from the same tonic, but the 3, the 6 and the 7 go down a half step: they become *♭3*, *♭6* and *♭7*. The ♭ sign is read “flat”. It sounds darker.",
            Picture.KEYS, played("Maggiore" en "Major", scaleKeys(Mode.MAJOR), seconds = 0.45), played("Minore" en "Minor", scaleKeys(Mode.MINOR), seconds = 0.45),
        ),
        TheoryPage(
            "Due tonalità, una sola casa" en "Two keys, one home",
            "*Do maggiore* e *do minore* hanno la stessa nota di casa. Cambia la scala, e con lei il colore di tutta la melodia." en
                "*C major* and *C minor* share the same home. The scale changes, and with it the color of the whole melody.",
            Picture.NONE, odeExample("Do maggiore" en "C major", RESTING), odeExample("Do minore" en "C minor", RESTING, mode = Mode.MINOR),
        ),
    ),
    SEVENTHS(
        "Gli accordi di settima" en "Seventh chords", Exercise.CHORD_TYPES,
        TheoryPage(
            "Una nota in più" en "One more note",
            "Sopra la fondamentale, la terza e la quinta si può aggiungere una quarta nota, la *settima*. L’accordo diventa più ricco e meno fermo." en
                "Above the root, the third and the fifth you can add a fourth note, the *seventh*. The chord gets richer and less settled.",
            Picture.KEYS, chord("Tre note" en "Three notes", 0, 4, 7), chord("Con la settima" en "With the seventh", 0, 4, 7, 10),
        ),
        TheoryPage(
            "Tre accordi di settima" en "Three seventh chords",
            "Cambiano la terza e la settima. La *settima* è tesa e vuole muoversi, la *minore settima* è scura ma morbida, la *settima maggiore* è luminosa e sospesa." en
                "The third and the seventh change. The *seventh* is tense and wants to move, the *minor seventh* is dark but soft, the *major seventh* is bright and floating.",
            Picture.KEYS, chord("Settima" en "Seventh", 0, 4, 7, 10), chord("Minore settima" en "Minor seventh", 0, 3, 7, 10), chord("Settima maggiore" en "Major seventh", 0, 4, 7, 11),
        ),
    ),
    INVERSIONS(
        "I rivolti" en "Inversions", Exercise.INVERSIONS,
        TheoryPage(
            "I rivolti" en "Inversions",
            "Un accordo resta lo stesso anche se al basso c’è un’altra sua nota. Con la terza al basso è un *primo rivolto*, con la quinta un *secondo rivolto*." en
                "A chord stays the same even with another of its notes in the bass. With the third in the bass it’s a *first inversion*, with the fifth a *second inversion*.",
            Picture.KEYS, chord("Fondamentale al basso" en "Root in the bass", 0, 4, 7), chord("Terza al basso" en "Third in the bass", 4, 7, 12),
            chord("Quinta al basso" en "Fifth in the bass", 7, 12, 16),
        ),
        TheoryPage(
            "A che cosa servono" en "What they’re for",
            "Con i rivolti il basso può muoversi di *un passo* invece che saltare. Gli accordi sono sempre I, V e I: segui la nota più grave." en
                "With inversions the bass can move by *one step* instead of leaping. The chords are still I, V and I: follow the lowest note.",
            Picture.NONE, bass("Il basso salta" en "The bass leaps", Voicing.close(Harmony.TONIC), Voicing.close(Harmony.DOMINANT), Voicing.close(Harmony.TONIC)),
            bass("Il basso fa un passo" en "The bass takes a step", Voicing.close(Harmony.TONIC), Voicing.close(Harmony.DOMINANT).copy(inversion = 1, lowBass = true), Voicing.close(Harmony.TONIC)),
        ),
    ),
    MINOR_IN_MAJOR(
        "Il ii e il vi" en "The ii and the vi", Exercise.COLOR_CHORDS,
        TheoryPage(
            "Il ii" en "The ii",
            "Anche una tonalità maggiore ha accordi *minori*, scritti in cifre minuscole. Il *ii* sta sul 2 e di solito prepara il V." en
                "A major key has *minor* chords too, written in lowercase numerals. The *ii* sits on the 2 and usually leads to the V.",
            Picture.NONE, progression("Dal I al V" en "From I to V", "I V I"), progression("Passando dal ii" en "By way of the ii", "I ii V I"), start = 1,
        ),
        TheoryPage(
            "Il vi" en "The vi",
            "Il *vi* sta sul 6 e ha *due note in comune* con il I: gli somiglia, ma è più scuro." en
                "The *vi* sits on the 6 and shares *two notes* with the I: it resembles it, but it’s darker.",
            Picture.NONE, progression("Dal I al vi" en "From I to vi", "I vi"), progression("Nel giro di do" en "In the ’50s progression", "I vi IV V"),
        ),
    ),
    CADENCES(
        "Le cadenze" en "Cadences", Exercise.ENDING,
        TheoryPage(
            "Il punto e la virgola" en "Full stop and comma",
            "Gli accordi che chiudono una frase formano una *cadenza*. Dal V al I è *perfetta*, come un punto. Se si ferma sul V è *sospesa*, come una virgola." en
                "The chords that end a phrase form a *cadence*. From V to I it’s *perfect*, like a full stop. If it stops on the V it’s a *half* cadence, like a comma.",
            Picture.NONE, ending("Perfetta" en "Perfect", "I IV V I"), ending("Sospesa" en "Half", "I ii IV V"),
        ),
        TheoryPage(
            "La sorpresa" en "The surprise",
            "Il V fa aspettare il I. Se al suo posto arriva il vi, la cadenza è *d’inganno*: i due accordi hanno due note in comune, ma la frase non si chiude." en
                "The V makes you expect the I. If the vi comes instead, the cadence is *deceptive*: the two chords share two notes, but the phrase doesn’t close.",
            Picture.NONE, ending("Come te lo aspetti" en "What you expect", "I IV V I"), ending("D’inganno" en "Deceptive", "I IV V vi"), start = 1,
        ),
        TheoryPage(
            "Un finale più morbido" en "A softer ending",
            "Si torna al I anche dal IV: è la cadenza *plagale*, quella dell’«Amen» cantato in chiesa. Il 7, la nota che tira verso l’1, qui non c’è." en
                "You can also come back to the I from the IV: that’s the *plagal* cadence, the “Amen” sung in church. The 7, the note that pulls to the 1, isn’t there.",
            Picture.NONE, ending("Perfetta" en "Perfect", "I vi V I"), ending("Plagale" en "Plagal", "I vi IV I"), start = 1,
        ),
    ),
    MINOR_HARMONY(
        "Gli accordi in minore" en "Chords in minor", Exercise.MINOR_CHORDS,
        TheoryPage(
            "Il V in minore" en "The V in minor",
            "Con le note della scala minore il V sarebbe minore, *v*, e tirerebbe poco verso casa. Di solito il ♭7 *sale di mezzo tono* e torna 7: così il V è maggiore." en
                "With the notes of the minor scale the V would be minor, *v*, and pull only weakly toward home. Usually the ♭7 *rises a half step* back to 7, which makes the V major.",
            Picture.NONE, progression("Con il ♭7" en "With the ♭7", "i iv v i", Mode.MINOR), progression("Con il 7" en "With the 7", "i iv V i", Mode.MINOR),
        ),
        TheoryPage(
            "Tornare a casa a passi" en "Walking back home",
            "In minore la casa è *i*, un accordo minore, come il iv. Il *♭VI* e il *♭VII* sono maggiori e stanno appena sotto casa: ci si torna un passo alla volta." en
                "In minor, home is *i*, a minor chord, and so is the iv. The *♭VI* and the *♭VII* are major and sit just below home: you walk back one step at a time.",
            Picture.NONE, progression("Con il V" en "With the V", "i iv V i", Mode.MINOR), progression("A passi" en "Step by step", "i ♭VI ♭VII i", Mode.MINOR), start = 1,
        ),
    ),
    ACCIDENTALS(
        "Diesis e bemolle" en "Sharps and flats", Exercise.OUTSIDE,
        TheoryPage(
            "Diesis e bemolle" en "Sharps and flats",
            "Tra due gradi lontani un tono c’è una nota in mezzo. Il *diesis* ♯ alza una nota di mezzo tono, il *bemolle* ♭ la abbassa." en
                "Between two degrees a whole step apart there’s a note in the middle. A *sharp* ♯ raises a note by a half step, a *flat* ♭ lowers it.",
            Picture.KEYS, played("Dal 4 al ♯4" en "4 to ♯4", listOf(degreeKey(5, "4", Degree.FOUR), degreeKey(6, "♯4", Degree.FOUR))),
            played("Dal 3 al ♭3" en "3 to ♭3", listOf(degreeKey(4, "3", Degree.THREE), degreeKey(3, "♭3", Degree.THREE))),
        ),
        TheoryPage(
            "Fuori dalla scala" en "Outside the scale",
            "Queste note *non fanno parte della scala*, e si sente: di solito sono di passaggio, dirette verso la nota accanto." en
                "These notes *aren’t part of the scale*, and you can hear it: they’re usually passing through, on their way to the next note.",
            Picture.KEYS, scaleKeys(Mode.MAJOR).let { played("Nella scala" en "In the scale", it.slice(2..4), listOf(4, 5, 7), inKey = true) },
            scaleKeys(Mode.MAJOR).let { played("Con il ♯4" en "With the ♯4", it.slice(2..4) + degreeKey(6, "♯4", Degree.FOUR), listOf(4, 5, 6, 7), inKey = true) },
        ),
    ),
    MODULATION(
        "Cambiare tonalità" en "Changing key", Exercise.KEY_CHANGE,
        TheoryPage(
            "Cambiare tonalità" en "Changing key",
            "Dentro un brano la tonica può cambiare: un’altra nota diventa quella di casa. Si chiama *modulazione*." en
                "Within a piece the tonic can change: another note becomes home. It’s called a *modulation*.",
            Picture.STEPS, TheoryExample("Resta in do" en "Stays in C", cadence(THEORY_TONIC).withCue(0).let { it.then(it, 0.3) }, listOf(0)),
            TheoryExample("Va in sol" en "Moves to G", cadence(THEORY_TONIC).withCue(0).then(cadence(THEORY_TONIC + 7).withCue(4), 0.3), listOf(0, 4)),
        ),
        TheoryPage(
            "I numeri ripartono" en "The numbers start over",
            "Se cambia la tonica cambiano anche i numeri. In do il sol è il *5*, ma in sol diventa l’*1*. La nota è la stessa, l’effetto no." en
                "If the tonic changes, so do the numbers. In C the note G is the *5*, but in G it becomes the *1*. Same note, different feeling.",
            Picture.STEPS, TheoryExample("In do è il 5" en "In C it’s the 5", cadence(THEORY_TONIC).then(melody(listOf(THEORY_TONIC + 7), 1.2, listOf(4)), 0.4), listOf(4)),
            TheoryExample("In sol è l’1" en "In G it’s the 1", cadence(THEORY_TONIC + 7).then(melody(listOf(THEORY_TONIC + 7), 1.2, listOf(0)), 0.4), listOf(0)),
        ),
    ),
    BLUES_CHORDS("Gli accordi del blues" en "The chords of the blues", Exercise.BLUES_SEVENTH, *BLUES_CHORD_PAGES),
    TWELVE_BARS("Le 12 battute" en "The 12 bars", Exercise.TWELVE_BARS, *TWELVE_BAR_PAGES),
    SUS_CHORDS("Gli accordi sus" en "Sus chords", Exercise.SUS, *SUS_PAGES),
    PENTATONIC("La pentatonica" en "The pentatonic", Exercise.FIND_NOTE, *PENTATONIC_PAGES),
    BLUE_NOTE("Blue note e bending" en "Blue note and bending", Exercise.BLUE_NOTE, *BLUE_NOTE_PAGES),
    MAJOR_BLUES("La scala blues maggiore" en "The major blues scale", Exercise.BLUES_SCALES, *MAJOR_BLUES_PAGES),
    MODES("Che cos’è un modo" en "What a mode is", Exercise.MODE_COLOR, *MODE_PAGES),
    MORE_MODES("Frigio, lidio e locrio" en "Phrygian, Lydian and Locrian", Exercise.MORE_COLORS, *MORE_MODE_PAGES),
    COUNTING("Contare in 3 e in 4" en "Counting in 3 and in 4", Exercise.METER, *COUNTING_PAGES),
    LONG_NOTES("Note lunghe e pause" en "Long notes and rests", Exercise.LENGTH, *LONG_NOTE_PAGES),
    SPLITTING("Dentro il battito" en "Inside the beat", Exercise.SPLIT, *SPLIT_PAGES),
    OFFBEAT("In levare e sincope" en "Off the beat and syncopation", Exercise.OFFBEAT, *OFFBEAT_PAGES),
    METERS("3/4 e 6/8" en "3/4 and 6/8", Exercise.COMPOUND, *METER_PAGES),
    LOOPS("Che cos’è un giro" en "What a loop is", Exercise.LOOP, *LOOP_PAGES),
    NEW_CHORDS("Il iii e il ♭VII" en "The iii and the ♭VII", Exercise.THIRD_CHORD, *NEW_CHORD_PAGES),
    SECONDARY_DOMINANTS("Le dominanti secondarie" en "Secondary dominants", Exercise.MINOR_OR_DOMINANT, *SECONDARY_PAGES),
    GUITAR_CHORDS("Accordi aperti e capotasto" en "Open chords and capo", Exercise.GUITAR_CHORD, *GUITAR_CHORD_PAGES),
    POWER_CHORDS("I power chord" en "Power chords", Exercise.POWER_CHORDS, *POWER_CHORD_PAGES),
    TUNING("Calante e crescente" en "Flat and sharp", Exercise.IN_TUNE, *TUNING_PAGES),
    SINGING("Trovare una nota con la voce" en "Finding a note with your voice", Exercise.SING_DEGREE, *SINGING_PAGES),
    IMAGINING("L’orecchio interiore" en "The inner ear", Exercise.CONTINUE, *IMAGINING_PAGES),
    ;

    /** Il livello del percorso, o la tappa di un percorso facoltativo. */
    val stage get() = before.stage

    companion object {
        /** La lezione che introduce un esercizio, se c'è. */
        fun introducing(exercise: Exercise) = entries.firstOrNull { it.before == exercise && it.explains.isEmpty() }

        /** Le pagine che dicono che cosa fare in un esercizio, se ci sono. */
        fun explaining(exercise: Exercise) = entries.firstOrNull { exercise in it.explains }
    }
}
