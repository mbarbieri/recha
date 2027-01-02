package app.recha.exercise

import app.recha.music.BEATS_PER_BAR
import app.recha.music.Bar
import app.recha.music.Cell
import app.recha.music.CountedTune
import app.recha.music.Degree
import app.recha.music.Figure
import app.recha.music.Harmony
import app.recha.music.Held
import app.recha.music.HeldBar
import app.recha.music.Instrument
import app.recha.music.Interval
import app.recha.music.Meter
import app.recha.music.MeterBar
import app.recha.music.Mode
import app.recha.music.Rhythm
import app.recha.music.Score
import app.recha.music.SixEighthsTune
import app.recha.music.SoundEvent
import app.recha.music.SplitBar
import app.recha.music.Tune
import app.recha.music.Voice
import app.recha.music.Voicing
import app.recha.music.beats
import app.recha.music.cadence
import app.recha.music.chords
import app.recha.music.drone
import app.recha.music.held
import app.recha.music.fromHome
import app.recha.music.melody
import app.recha.music.pair
import app.recha.music.phrase
import app.recha.music.scale
import app.recha.music.walk
import app.recha.text.Words
import app.recha.text.en
import app.recha.text.tr
import kotlin.math.abs

/**
 * Gli esercizi nell'ordine del percorso, con i nomi dei loro gradini di difficoltà.
 * I progressi sono salvati con il nome della costante: non va cambiato.
 *
 * @param stage livello del percorso: 1 = Suoni, 2 = Casa, 3 = Primi gradi, 4 = Scala maggiore, 5 = Intervalli, 6 = Accordi, 7 = Minore e colori,
 * 8 = Musica vera.
 * @param required ultimo gradino richiesto; quelli dopo sono facoltativi.
 * Il percorso [Track.GUITAR] è facoltativo e ha cinque tappe: 9 = Accordi e giro, 10 = Le note, 11 = Blues maggiore,
 * 12 = Dorico e misolidio, 13 = Frigio, lidio e locrio.
 * Anche [Track.RHYTHM] è facoltativo: 14 = Note lunghe e pause, 15 = Dentro il battito, 16 = Le sincopi, 17 = 3/4 e 6/8.
 * Il terzo facoltativo è [Track.LOOPS]: 18 = I giri più comuni, 19 = iii e ♭VII, 20 = Le dominanti secondarie,
 * 21 = Alla chitarra, che entra nelle lezioni solo se è acceso anche il percorso chitarra.
 * L'ultimo facoltativo è [Track.INNER_EAR]: 22 = Intonazione e voce, 23 = Melodie immaginate, che usa tutta la scala e quindi aspetta il livello 4.
 * @param optional non entra nelle lezioni e non serve a completare il livello.
 */
enum class Exercise(
    val stage: Int,
    private val words: Words,
    val levelWords: List<Words>,
    val required: Int = levelWords.size,
    val optional: Boolean = false,
    val track: Track = Track.MAIN,
) {
    SAME(
        1, "Uguale o diverso?" en "Same or different?",
        listOf("Salto ampio" en "Wide leap", "Salto medio" en "Medium leap", "Un tono" en "Whole step", "Mezzo tono" en "Half step"),
    ),
    DIRECTION(
        1, "Sale o scende?" en "Up or down?",
        listOf("Un’ottava" en "An octave", "Salto ampio" en "Wide leap", "Salto medio" en "Medium leap", "Un tono" en "Whole step", "Mezzo tono (facoltativo)" en "Half step (optional)"), required = 4,
    ),
    SHAPE(1, "Che forma ha?" en "What shape is it?", listOf("Salti ampi" en "Wide leaps", "Salti medi" en "Medium leaps", "Passi piccoli" en "Small steps")),
    MEMORY(1, "C’era questa nota?" en "Was this note there?", listOf("Due note" en "Two notes", "Tre note" en "Three notes", "Quattro note" en "Four notes")),
    MELODY(
        1, "Stessa melodia?" en "Same melody?",
        listOf("Cambia la forma" en "The shape changes", "Una nota su quattro" en "One note in four", "Una nota su cinque" en "One note in five"),
    ),
    ON_BEAT(
        1, "A tempo o no?" en "On the beat or not?",
        listOf("Molto fuori tempo" en "Far off", "Abbastanza fuori tempo" en "Less far off", "Appena fuori tempo" en "Slightly off"),
    ),
    TAP(
        1, "Batti il tempo" en "Tap the beat",
        listOf("Con il clic" en "With the click", "Il clic sparisce" en "The click fades out", "Solo musica" en "Music only"),
    ),
    RESOLVED(
        2, "È tornata a casa?" en "Did it come home?",
        listOf("Sospesa sul 7" en "Hanging on 7", "Sospesa sul 4" en "Hanging on 4", "Sospesa sul 2" en "Hanging on 2"),
    ),
    FIND_HOME(2, "Trova la nota di casa" en "Find home", listOf("Finisce a casa" en "Ends at home", "Passa da casa" en "Passes through home")),
    HOME_OR_NOT(
        2, "È la nota di casa?" en "Home or not?",
        listOf("1, 4 o 7" en "Against 7 and 4", "1 o 2" en "Against 2", "1, 3 o 5" en "Against 3 and 5", "In due ottave" en "Over two octaves"),
    ),
    NUMBER(2, "Che numero è?" en "Which number is it?", listOf("1 o 5" en "1 or 5", "1, 3 o 5" en "1, 3 or 5", "In due ottave" en "Over two octaves")),
    REBUILD(2, "Ricostruisci" en "Rebuild it", listOf("Due note" en "Two notes", "Tre note" en "Three notes", "Quattro note" en "Four notes")),
    SING(2, "Canta la nota di casa" en "Sing home", listOf("Con la nota da imitare" en "With the note given", "Senza aiuto" en "Without the note"), optional = true),
    STEP(3, "Passo o salto?" en "Step or leap?", listOf("Salto ampio" en "Wide leap", "Salto medio" en "Medium leap", "Salto piccolo" en "Small leap")),
    DEGREES(
        3, "Da 1 a 5" en "From 1 to 5",
        listOf("1, 2 o 3" en "1, 2 or 3", "3, 4 o 5" en "3, 4 or 5", "Da 1 a 5" en "From 1 to 5", "In due ottave" en "Over two octaves"),
    ),
    RHYTHM(
        3, "Quale ritmo?" en "Which rhythm?",
        listOf("Ritmi molto diversi" en "Very different rhythms", "Cambia un battito" en "One beat changes", "Cambia solo l’ordine" en "Only the order changes"),
    ),
    DEGREE_MELODY(
        3, "Scrivi la melodia" en "Write the melody",
        listOf("Tre note vicine" en "Three neighboring notes", "Tre note con un salto" en "Three notes with a leap", "Quattro note" en "Four notes"),
    ),
    COMPOSE(
        3, "Componi il ritmo" en "Build the rhythm",
        listOf("Con il clic" en "With the click", "Senza clic" en "Without the click", "Dentro una melodia" en "Inside a melody"),
    ),
    TAP_RHYTHM(
        3, "Batti il ritmo" en "Tap the rhythm",
        listOf("Una coppia di crome" en "One pair of eighth notes", "Due o tre coppie" en "Two or three pairs", "Dentro una melodia" en "Inside a melody"),
    ),
    PULL(4, "Dove vuole andare?" en "Where does it want to go?", listOf("7 o 4" en "7 or 4", "7 o 2" en "7 or 2", "7 o 6" en "7 or 6")),
    SCALE_DEGREES(
        4, "Da 1 a 7" en "From 1 to 7",
        listOf("4, 5 o 6" en "4, 5 or 6", "5, 6 o 7" en "5, 6 or 7", "Da 1 a 7" en "From 1 to 7", "In due ottave" en "Over two octaves"),
    ),
    CHANGED(
        4, "Quale nota cambia?" en "Which note changes?",
        listOf("Tre note" en "Three notes", "Quattro note" en "Four notes", "Cinque note" en "Five notes"),
    ),
    MISSING(
        4, "Quale nota manca?" en "Which note is missing?",
        listOf("La scala sale" en "The scale goes up", "La scala scende" en "The scale goes down", "Solo un pezzo di scala" en "Just part of the scale"),
    ),
    SCALE_MELODY(
        4, "Ricostruisci la melodia" en "Rebuild the melody",
        listOf("Tre note" en "Three notes", "Quattro note" en "Four notes", "Cinque note" en "Five notes"),
    ),
    WIDER(
        5, "Qual è più ampio?" en "Which one is wider?",
        listOf("Differenza grande" en "Big difference", "Differenza media" en "Medium difference", "Un tono di differenza" en "A whole step apart"),
    ),
    INTERVALS_IN_KEY(
        5, "Intervalli nella scala" en "Intervals in the scale",
        listOf("Partendo dall’1" en "Starting from home", "Da ogni grado" en "From any degree", "In salita e in discesa" en "Going up and down"),
    ),
    INTERVALS_UP(5, "Intervalli in salita" en "Intervals going up", INTERVAL_LEVELS + ("Tutti e dodici (facoltativo)" en "All twelve (optional)"), required = 4),
    INTERVALS_DOWN(5, "Intervalli in discesa" en "Intervals going down", INTERVAL_LEVELS + ("Tutti e dodici (facoltativo)" en "All twelve (optional)"), required = 4),
    FIND_INTERVAL(
        5, "Trova l’intervallo" en "Find the interval",
        listOf("Molto diversi" en "Very different sizes", "Poco diversi" en "Similar sizes", "Mezzo tono di differenza" en "A half step apart"),
    ),
    INTERVALS_TOGETHER(
        5, "Due note insieme" en "Two notes together", INTERVAL_LEVELS.dropLast(1) + listOf("Intervalli ampi (facoltativo)" en "Wide intervals (optional)", "Tutti e dodici (facoltativo)" en "All twelve (optional)"), required = 3,
    ),
    CHORD_QUALITY(
        6, "Maggiore o minore?" en "Major or minor?",
        listOf("Una nota alla volta" en "One note at a time", "Tutte insieme" en "All together", "Con il basso" en "With the bass"),
    ),
    TOP_VOICE(
        6, "Segui la voce acuta" en "Follow the top voice",
        listOf("Salti ampi" en "Wide leaps", "Passi piccoli" en "Small steps", "Il basso va al contrario" en "The bass moves the other way"),
    ),
    BASS_VOICE(
        6, "Segui il basso" en "Follow the bass",
        listOf("Basso in primo piano" en "Bass up front", "Volume normale" en "Normal volume", "La voce acuta va al contrario" en "The top voice moves the other way"),
    ),
    CHORDS(
        6, "Quale accordo è?" en "Which chord is it?",
        listOf("I o V" en "I or V", "I, IV o V" en "I, IV or V", "Note sopra il basso in ordine diverso" en "Different positions"),
    ),
    BASS_LINE(
        6, "Scrivi il basso" en "Write the bass line",
        listOf("Basso in primo piano" en "Bass up front", "Volume normale" en "Normal volume", "Quattro accordi" en "Four chords"),
    ),
    PROGRESSION(
        6, "Ricostruisci il giro" en "Rebuild the progression",
        listOf("Tre accordi" en "Three chords", "Quattro accordi" en "Four chords", "Note sopra il basso in ordine diverso" en "Different positions"),
    ),
    CHORD_NOTE(
        6, "Che nota è sull’accordo?" en "Which note is over the chord?",
        listOf("Sull’accordo I" en "Over the I chord", "Sul I, sul IV o sul V" en "Over I, IV or V", "Anche note estranee" en "Notes outside the chord too", "L’accordo cambia (facoltativo)" en "The chord changes (optional)"),
        required = 3,
    ),
    MODE(
        7, "Che colore ha?" en "What color is it?",
        listOf("Gli accordi" en "The chords", "Melodia e accordo" en "Melody and chord", "Solo la melodia" en "Melody only"),
    ),
    MINOR_DEGREES(7, "I gradi in minore" en "Minor scale degrees", listOf("1, ♭3 o 5" en "1, ♭3 or 5", "5, ♭6 o ♭7" en "5, ♭6 or ♭7", "Tutta la scala" en "The whole scale")),
    MINOR_MELODY(
        7, "Melodia in minore" en "Melody in minor",
        listOf("Tre note" en "Three notes", "Quattro note" en "Four notes", "Cinque note" en "Five notes"),
    ),
    CHORD_TYPES(
        7, "Che tipo di accordo è?" en "What type of chord is it?",
        listOf("Maggiore, minore, settima" en "Major, minor, seventh", "Tre accordi di settima" en "Three seventh chords", "Tutti e cinque" en "All five"),
    ),
    INVERSIONS(
        7, "Chi sta al basso?" en "What’s in the bass?",
        listOf("Basso in primo piano" en "Bass up front", "Volume normale" en "Normal volume", "Anche accordi minori" en "Minor chords too"),
    ),
    COLOR_CHORDS(7, "Cinque accordi" en "Five chords", listOf("I, V o vi" en "I, V or vi", "ii, IV o V" en "ii, IV or V", "Tutti e cinque" en "All five")),
    ENDING(
        7, "Come finisce?" en "How does it end?",
        listOf("Si chiude o resta sospesa" en "Closed or left hanging", "Anche la sorpresa" en "The surprise too", "Tutti e quattro i finali" en "All four endings"),
    ),
    MINOR_CHORDS(7, "Accordi in minore" en "Chords in minor", listOf("i, V o ♭VI" en "i, V or ♭VI", "iv, V o ♭VII" en "iv, V or ♭VII", "Tutti e cinque" en "All five")),
    COMPLETE(
        7, "Completa il giro" en "Complete the progression",
        listOf("In maggiore" en "In major", "In minore" en "In minor", "Con i rivolti" en "With inversions"),
    ),
    OUTSIDE(
        8, "Dentro o fuori?" en "Inside or outside?",
        listOf("Una nota" en "One note", "Melodia di quattro note" en "Four-note melody", "Melodia di sei note" en "Six-note melody"),
    ),
    CHROMATIC(
        8, "Tra un grado e l’altro" en "Between the degrees",
        listOf("♭3, ♯4 o ♭7" en "♭3, ♯4 or ♭7", "Tutti e cinque" en "All five", "Dentro una melodia" en "Inside a melody"),
    ),
    KEY_CHANGE(
        8, "Cambia tonalità?" en "Does home change?",
        listOf("Tonalità lontana" en "Home far away", "Tonalità vicina" en "Home nearby", "Solo la melodia" en "Melody only"),
    ),
    NEW_KEY(
        8, "Dove va la tonalità?" en "Where does home go?",
        listOf("Sul 4 o sul 5" en "To 4 or 5", "Sul 4, sul 5 o sul 6" en "To 4, 5 or 6", "Dal 2 al 6" en "From 2 to 6"),
    ),
    CHANGED_BAR(
        8, "Quale battuta cambia?" en "Which bar changes?",
        listOf("Due battute" en "Two bars", "Tre battute" en "Three bars", "Quattro battute" en "Four bars"),
    ),
    TRANSCRIBE(
        8, "Trascrivi il frammento" en "Write down the tune",
        listOf("Cinque o sei note" en "Five or six notes", "Sette o otto note" en "Seven or eight notes", "Con l’accompagnamento" en "With accompaniment"),
    ),
    BLUES_SEVENTH(
        9, "Maggiore o settima?" en "Major or seventh?",
        listOf("Una nota alla volta" en "One note at a time", "Tutte insieme" en "All together", "Dentro un ritmo shuffle" en "Inside a shuffle rhythm"), track = Track.GUITAR,
    ),
    BLUES_CHORDS(
        9, "Quale accordo del blues?" en "Which blues chord?",
        listOf("I7 o IV7" en "I7 or IV7", "I7, IV7 o V7" en "I7, IV7 or V7", "Dentro un ritmo shuffle" en "Inside a shuffle rhythm"), track = Track.GUITAR,
    ),
    TWELVE_BARS(
        9, "A che punto sei?" en "Where are you?",
        listOf("Quale riga" en "Which row", "Con il punto di partenza" en "Start marked", "Dall’inizio" en "From the top"), track = Track.GUITAR,
    ),
    SUS(
        9, "Maggiore o sus?" en "Major or sus?",
        listOf("Maggiore o sus4, nota per nota" en "Major or sus4, note by note", "Anche il sus2, tutto insieme" en "Sus2 too, all together", "Dentro un ritmo di pennate" en "Inside a strumming pattern"), track = Track.GUITAR,
    ),
    FIND_NOTE(
        10, "Trova la nota" en "Find the note",
        listOf("1, ♭3 o 4" en "1, ♭3 or 4", "4, 5 o ♭7" en "4, 5 or ♭7", "Tutte e cinque, senza numeri" en "All five, no numbers", "Tastiera vuota" en "Empty fretboard"), track = Track.GUITAR,
    ),
    BLUE_NOTE(
        10, "C’è la blue note?" en "Is the blue note there?",
        listOf("Tenuta a lungo" en "Held for a while", "Di passaggio" en "In passing", "Frase di sei note" en "Six-note phrase"), track = Track.GUITAR,
    ),
    PENTATONIC(
        10, "Quale pentatonica?" en "Which pentatonic?",
        listOf("La scala in fila" en "The scale in order", "Frase di sei note" en "Six-note phrase", "Frase di quattro note" en "Four-note phrase"), track = Track.GUITAR,
    ),
    BENDING(
        10, "Di quanto sale la nota?" en "How far does the bend go?",
        listOf("Si sente l’arrivo" en "You hear the target", "Solo il bending" en "Just the bend", "Dentro un lick" en "Inside a lick"), track = Track.GUITAR,
    ),
    LICK(
        10, "Ripeti il lick" en "Repeat the lick",
        listOf("Tre note" en "Three notes", "Quattro note" en "Four notes", "Cinque note con il ♭5" en "Five notes with the ♭5"), track = Track.GUITAR,
    ),
    BLUES_SCALES(
        11, "Quale scala blues?" en "Which blues scale?",
        listOf("La scala in fila" en "The scale in order", "Frase di sei note" en "Six-note phrase", "Frase di quattro note" en "Four-note phrase"), track = Track.GUITAR,
    ),
    MAJOR_NOTE(
        11, "Trova la nota, in maggiore" en "Find the note, in major",
        listOf("1, 2 o 3" en "1, 2 or 3", "♭3, 3 o 6" en "♭3, 3 or 6", "Tutte e sei, senza numeri" en "All six, no numbers", "Tastiera vuota" en "Empty fretboard"),
        track = Track.GUITAR,
    ),
    MAJOR_LICK(
        11, "Ripeti il lick maggiore" en "Repeat the major lick",
        listOf("Tre note" en "Three notes", "Quattro note" en "Four notes", "Cinque note" en "Five notes"), track = Track.GUITAR,
    ),
    MODE_COLOR(
        12, "La nota che cambia" en "The note that changes",
        listOf("6 o ♭6" en "6 or ♭6", "7 o ♭7" en "7 or ♭7", "Dentro una frase" en "Inside a phrase"), track = Track.GUITAR,
    ),
    MODES(
        12, "Che modo è?" en "Which mode is it?",
        listOf("Dorico o misolidio" en "Dorian or Mixolydian", "Anche maggiore e minore" en "Major and minor too", "Una frase" en "A phrase"), track = Track.GUITAR,
    ),
    MODE_NOTE(
        12, "Trova la nota del modo" en "Find the note in the mode",
        listOf("Nel dorico" en "In Dorian", "Nel misolidio" en "In Mixolydian", "Tutti e due, senza numeri" en "Both, no numbers", "Tastiera vuota" en "Empty fretboard"), track = Track.GUITAR,
    ),
    MORE_COLORS(
        13, "Altre note che cambiano" en "More notes that change",
        listOf("2 o ♭2" en "2 or ♭2", "4 o ♯4" en "4 or ♯4", "5 o ♭5" en "5 or ♭5", "Dentro una frase" en "Inside a phrase"), track = Track.GUITAR,
    ),
    ALL_MODES(
        13, "Tutti i modi" en "All the modes",
        listOf("Frigio o lidio" en "Phrygian or Lydian", "Quattro modi" en "Four modes", "Anche il locrio" en "Locrian too", "Tutti e sette (facoltativo)" en "All seven (optional)"), required = 3, track = Track.GUITAR,
    ),
    MODE_PHRASE(
        13, "Ripeti la frase" en "Repeat the phrase",
        listOf("Tre note, dorico o misolidio" en "Three notes, Dorian or Mixolydian", "Quattro note, frigio o lidio" en "Four notes, Phrygian or Lydian", "Cinque note, tutti i modi" en "Five notes, all the modes"), track = Track.GUITAR,
    ),
    METER(
        14, "In quanto si conta?" en "What’s the count?",
        listOf("Con il clic" en "With the click", "Solo musica" en "Music only", "Basso leggero" en "Light bass"), track = Track.RHYTHM,
    ),
    LENGTH(
        14, "Quanto dura?" en "How long is it?",
        listOf("1, 2 o 4 battiti" en "1, 2 or 4 beats", "Da 1 a 4 battiti" en "From 1 to 4 beats", "Dentro una melodia" en "Inside a melody"), track = Track.RHYTHM,
    ),
    RESTS(
        14, "Componi con le pause" en "Build it with rests",
        listOf("Con la minima" en "With the half note", "Con la pausa" en "With the rest", "Con la semiminima puntata" en "With the dotted quarter"), track = Track.RHYTHM,
    ),
    SPLIT(
        15, "Due, tre o quattro?" en "Two, three or four?",
        listOf("Tutta la battuta" en "The whole bar", "Un battito solo" en "Just one beat", "Dentro una melodia" en "Inside a melody"), track = Track.RHYTHM,
    ),
    GROUPS(
        15, "Quale gruppo?" en "Which group?",
        listOf("Due gruppi" en "Two groups", "Tre gruppi" en "Three groups", "Con la croma puntata" en "With the dotted eighth"), track = Track.RHYTHM,
    ),
    TAP_GROUPS(
        15, "Batti le note veloci" en "Tap the fast notes",
        listOf("Quattro semicrome" en "Four sixteenth notes", "Una terzina" en "A triplet", "Gruppi misti" en "Mixed groups"), track = Track.RHYTHM,
    ),
    OFFBEAT(
        16, "Sul battito o in levare?" en "On or off the beat?",
        listOf("Tutte le note" en "All the notes", "Solo l’ultima" en "Just the last one", "Dentro una melodia" en "Inside a melody"), track = Track.RHYTHM,
    ),
    SYNCOPATIONS(
        16, "Quale sincope?" en "Which syncopation?",
        listOf("Con o senza sincope" en "With or without syncopation", "Cambia il punto" en "The spot changes", "Con le crome legate" en "With tied eighth notes"), track = Track.RHYTHM,
    ),
    BUILD_SYNCOPATION(
        16, "Componi la sincope" en "Build the syncopation",
        listOf("Con il clic" en "With the click", "Senza clic" en "Without the click", "Dentro una melodia" en "Inside a melody"), track = Track.RHYTHM,
    ),
    COMPOUND(
        17, "3/4 o 6/8?" en "3/4 or 6/8?",
        listOf("Con basso e accordi" en "With bass and chords", "Solo il basso" en "Just the bass", "Con ritmi vari" en "With varied rhythms"), track = Track.RHYTHM,
    ),
    BUILD_METERS(
        17, "Componi in 3/4 e in 6/8" en "Build in 3/4 and 6/8",
        listOf("In 3/4" en "In 3/4", "In 6/8" en "In 6/8", "Dentro una melodia" en "Inside a melody"), track = Track.RHYTHM,
    ),
    TAP_METERS(
        17, "Batti in 3/4 e in 6/8" en "Tap in 3/4 and 6/8",
        listOf("In 3/4" en "In 3/4", "In 6/8" en "In 6/8", "Dentro una melodia" en "Inside a melody"), track = Track.RHYTHM,
    ),
    LOOP(
        18, "Quale giro?" en "Which loop?",
        listOf("Cambia il secondo accordo" en "The second chord changes", "Cambia solo il terzo" en "Only the third changes", "Con un ritmo da canzone" en "With a song’s rhythm"), track = Track.LOOPS,
    ),
    LOOP_START(
        18, "Da dove parte?" en "Where does it start?",
        listOf("I o vi" en "I or vi", "I, IV o vi" en "I, IV or vi", "Tutti e quattro" en "All four"), track = Track.LOOPS,
    ),
    WRITE_LOOP(
        18, "Scrivi il giro" en "Write the loop",
        listOf("Un accordo per battuta" en "One chord per bar", "Due accordi in una battuta" en "Two chords in one bar", "Otto battute" en "Eight bars"), track = Track.LOOPS,
    ),
    THIRD_CHORD(
        19, "I, iii o vi?" en "I, iii or vi?",
        listOf("I o iii" en "I or iii", "I, iii o vi" en "I, iii or vi", "Anche il I con il 3 al basso" en "Also the I with the 3 in the bass"), track = Track.LOOPS,
    ),
    FLAT_SEVEN_CHORD(
        19, "V o ♭VII?" en "V or ♭VII?",
        listOf("V o ♭VII" en "V or ♭VII", "IV, V o ♭VII" en "IV, V or ♭VII", "Dentro un giro" en "Inside a loop"), track = Track.LOOPS,
    ),
    MISSING_CHORD(
        19, "Quale accordo manca?" en "Which chord is missing?",
        listOf("Con il iii" en "With the iii", "Con il ♭VII" en "With the ♭VII", "In minore, con il ♭III" en "In minor, with the ♭III"), track = Track.LOOPS,
    ),
    MINOR_OR_DOMINANT(
        20, "Minore o dominante?" en "Minor or dominant?",
        listOf("ii7 o V7/V" en "ii7 or V7/V", "Tutte le coppie" en "Every pair", "Dentro un giro" en "Inside a loop"), track = Track.LOOPS,
    ),
    DOMINANT_PULL(
        20, "Dove tira?" en "Where does it pull?",
        listOf("V o vi" en "V or vi", "IV, V o vi" en "IV, V or vi", "ii, IV, V o vi" en "ii, IV, V or vi"), track = Track.LOOPS,
    ),
    WRITE_DOMINANTS(
        20, "Scrivi il giro con le dominanti" en "Write the loop with dominants",
        listOf("Una dominante, posto segnato" en "One dominant, spot marked", "Una dominante, posto libero" en "One dominant, anywhere", "Due dominanti di fila" en "Two dominants in a row"), track = Track.LOOPS,
    ),
    GUITAR_CHORD(
        21, "Quale accordo suoni?" en "Which chord do you play?",
        listOf("In sol" en "In G", "In do, re e la" en "In C, D and A", "Con ♭VII e dominanti" en "With ♭VII and dominants"), track = Track.LOOPS,
    ),
    WRITE_GUITAR_LOOP(
        21, "Scrivi gli accordi" en "Write the chords",
        listOf("Una pennata per accordo" en "One strum per chord", "Con un ritmo di pennate" en "With a strumming pattern", "Con il capotasto" en "With a capo"), track = Track.LOOPS,
    ),
    POWER_CHORDS(
        21, "Segui i power chord" en "Follow the power chords",
        listOf("1, 4 e 5" en "1, 4 and 5", "Anche ♭3 e ♭7" en "♭3 and ♭7 too", "Anche ♭6, senza numeri" en "♭6 too, no numbers"), track = Track.LOOPS,
    ),
    IN_TUNE(
        22, "È intonata?" en "Is it in tune?",
        listOf("50 centesimi, un quarto di tono" en "50 cents, a quarter tone", "35 centesimi" en "35 cents", "20 centesimi" en "20 cents", "12 centesimi (facoltativo)" en "12 cents (optional)"), required = 3, track = Track.INNER_EAR,
    ),
    SING_DEGREE(
        22, "Canta il grado" en "Sing the degree",
        listOf("3 o 5, con la riga da raggiungere" en "3 or 5, with a line to reach", "3 o 5, a orecchio" en "3 or 5, by ear", "Dal 2 al 5" en "From 2 to 5", "Dal 2 al 7 (facoltativo)" en "From 2 to 7 (optional)"), required = 3, track = Track.INNER_EAR,
    ),
    CONTINUE(
        23, "Continua nella testa" en "Carry on in your head",
        listOf("Due note nella testa" en "Two notes in your head", "Tre note, con un salto" en "Three notes, with a leap", "Tre note, senza numeri" en "Three notes, no numbers"), track = Track.INNER_EAR,
    ),
    ;

    val title get() = words.text

    /** I nomi dei gradini. */
    val levels get() = levelWords.map { it.text }

    /** Un altro modo di allenare la stessa abilità, per chi resta fermo. */
    val sibling: Exercise
        get() = when (this) {
            SAME -> DIRECTION
            DIRECTION -> SHAPE
            SHAPE -> DIRECTION
            MEMORY -> MELODY
            MELODY -> MEMORY
            ON_BEAT -> TAP
            TAP -> ON_BEAT
            RESOLVED -> FIND_HOME
            FIND_HOME -> RESOLVED
            HOME_OR_NOT -> RESOLVED
            NUMBER -> REBUILD
            REBUILD -> NUMBER
            SING -> FIND_HOME
            STEP -> DEGREES
            DEGREES -> DEGREE_MELODY
            RHYTHM -> COMPOSE
            DEGREE_MELODY -> DEGREES
            COMPOSE -> RHYTHM
            TAP_RHYTHM -> COMPOSE
            PULL -> SCALE_DEGREES
            SCALE_DEGREES -> MISSING
            CHANGED -> SCALE_MELODY
            MISSING -> SCALE_DEGREES
            SCALE_MELODY -> CHANGED
            WIDER -> INTERVALS_UP
            INTERVALS_UP -> FIND_INTERVAL
            INTERVALS_DOWN -> FIND_INTERVAL
            INTERVALS_IN_KEY -> INTERVALS_UP
            FIND_INTERVAL -> INTERVALS_UP
            INTERVALS_TOGETHER -> FIND_INTERVAL
            CHORD_QUALITY -> INTERVALS_TOGETHER
            TOP_VOICE -> BASS_VOICE
            BASS_VOICE -> TOP_VOICE
            CHORDS -> BASS_LINE
            CHORD_NOTE -> CHORDS
            BASS_LINE -> CHORDS
            PROGRESSION -> BASS_LINE
            MODE -> MINOR_DEGREES
            MINOR_DEGREES -> MODE
            MINOR_MELODY -> MINOR_DEGREES
            CHORD_TYPES -> MODE
            INVERSIONS -> COLOR_CHORDS
            COLOR_CHORDS -> COMPLETE
            ENDING -> COLOR_CHORDS
            MINOR_CHORDS -> COLOR_CHORDS
            COMPLETE -> COLOR_CHORDS
            OUTSIDE -> CHROMATIC
            CHROMATIC -> OUTSIDE
            KEY_CHANGE -> NEW_KEY
            NEW_KEY -> KEY_CHANGE
            CHANGED_BAR -> TRANSCRIBE
            TRANSCRIBE -> CHANGED_BAR
            BLUES_SEVENTH -> BLUES_CHORDS
            BLUES_CHORDS -> TWELVE_BARS
            TWELVE_BARS -> BLUES_CHORDS
            SUS -> BLUES_SEVENTH
            FIND_NOTE -> LICK
            BLUE_NOTE -> PENTATONIC
            PENTATONIC -> BLUE_NOTE
            BENDING -> FIND_NOTE
            LICK -> FIND_NOTE
            BLUES_SCALES -> PENTATONIC
            MAJOR_NOTE -> MAJOR_LICK
            MAJOR_LICK -> MAJOR_NOTE
            MODE_COLOR -> MODES
            MODES -> MODE_COLOR
            MODE_NOTE -> MODE_COLOR
            MORE_COLORS -> ALL_MODES
            ALL_MODES -> MORE_COLORS
            MODE_PHRASE -> MODE_NOTE
            METER -> LENGTH
            LENGTH -> RESTS
            RESTS -> LENGTH
            SPLIT -> GROUPS
            GROUPS -> SPLIT
            TAP_GROUPS -> GROUPS
            OFFBEAT -> SYNCOPATIONS
            SYNCOPATIONS -> BUILD_SYNCOPATION
            BUILD_SYNCOPATION -> SYNCOPATIONS
            COMPOUND -> BUILD_METERS
            BUILD_METERS -> COMPOUND
            TAP_METERS -> BUILD_METERS
            LOOP -> LOOP_START
            LOOP_START -> LOOP
            WRITE_LOOP -> LOOP
            THIRD_CHORD -> MISSING_CHORD
            FLAT_SEVEN_CHORD -> MISSING_CHORD
            MISSING_CHORD -> FLAT_SEVEN_CHORD
            MINOR_OR_DOMINANT -> DOMINANT_PULL
            DOMINANT_PULL -> MINOR_OR_DOMINANT
            WRITE_DOMINANTS -> DOMINANT_PULL
            GUITAR_CHORD -> WRITE_GUITAR_LOOP
            WRITE_GUITAR_LOOP -> GUITAR_CHORD
            POWER_CHORDS -> WRITE_GUITAR_LOOP
            IN_TUNE -> SING_DEGREE
            SING_DEGREE -> IN_TUNE
            CONTINUE -> SING_DEGREE
        }

    /** Il gradino senza il quale il livello dopo non si apre, nemmeno da fermi: «Da 1 a 7» parte dal 4 e dal 5, che arrivano in «Da 1 a 5». */
    val foundation get() = if (this == DEGREES) 3 else 1

    /** Si risponde toccando a tempo: chi non può farlo usa il [sibling]. */
    val tapping get() = this == TAP || this == TAP_RHYTHM || this == TAP_GROUPS || this == TAP_METERS

    /** Si risponde cantando, con il microfono: in una lezione chi non può usa il [sibling]. */
    val singing get() = this == SING || this == SING_DEGREE

    /** Dopo il percorso può farsi più lungo o più fine dell'ultimo gradino richiesto. */
    val goesBeyond
        get() = levelWords.size > required ||
            this in setOf(MEMORY, MELODY, REBUILD, DEGREE_MELODY, CHANGED, SCALE_MELODY, MINOR_MELODY, BASS_LINE, PROGRESSION, OUTSIDE)

    /** Un esercizio sui modi, sopra la nota di fondo. */
    val modal get() = stage in 12..13

    /** Un giro alla chitarra: entra nelle lezioni solo per chi ha acceso anche il percorso chitarra. */
    val needsGuitar get() = stage == 21

    /** A ogni gradino arrivano intervalli, modi, figure o accordi nuovi: prima di rispondere si ascoltano. */
    val listensAtEveryLevel get() = stage == 5 && this != WIDER || modal || this == RESTS || this == GROUPS || this == SYNCOPATIONS || this == BUILD_METERS || stage in 19..21 || this == IN_TUNE || this == CHORD_NOTE || this == ENDING || this == SUS

    /** Al secondo gradino presenta un grado, un accordo o una tonalità mai sentiti. */
    val newAtTwo
        get() = this in setOf(
            NUMBER, DEGREES, SCALE_DEGREES, CHORDS, MINOR_DEGREES, CHORD_TYPES, COLOR_CHORDS, MINOR_CHORDS, COMPLETE, CHROMATIC, NEW_KEY,
            BLUES_CHORDS, FIND_NOTE, MAJOR_NOTE,
        )

    companion object {
        /** Gli esercizi degli otto livelli che entrano in lezioni, ripassi e sfide. */
        val path = entries.filter { !it.optional && it.track == Track.MAIN }

        /** Gli esercizi del percorso chitarra, che ci entrano solo se lo si accende. */
        val guitar = entries.filter { it.track == Track.GUITAR }

        /** Gli esercizi del percorso ritmo, con la stessa regola. */
        val rhythm = entries.filter { it.track == Track.RHYTHM }

        /** Gli esercizi dei giri di accordi, con la stessa regola. */
        val loops = entries.filter { it.track == Track.LOOPS }

        /** Gli esercizi dell'orecchio interiore, con la stessa regola. */
        val innerEar = entries.filter { it.track == Track.INNER_EAR }
        val stages get() = listOf(tr("Suoni", "Sounds"), tr("La nota di casa", "Home"), tr("Primi gradi", "First degrees"), tr("Scala maggiore", "Major scale"), tr("Intervalli", "Intervals"), tr("Accordi", "Chords"), tr("Minore e colori", "Minor and color"), tr("Musica vera", "Real music"))
    }
}

/** Il percorso di tutti e quelli facoltativi, nell'ordine in cui si danno il turno. Il nome si salva nei progressi: non va cambiato. */
enum class Track {
    MAIN, GUITAR, RHYTHM, LOOPS, INNER_EAR;

    /** I suoi livelli, o le sue tappe. */
    val stages get() = Exercise.entries.filter { it.track == this }.let { it.first().stage..it.last().stage }
}

/** I gradini degli esercizi in cui si nominano gli intervalli, nell'ordine di [Interval.GROUPS]. */
private val INTERVAL_LEVELS = listOf("Tre intervalli" en "Three intervals", "Cinque intervalli" en "Five intervals", "Intervalli stretti" en "Narrow intervals", "Intervalli ampi" en "Wide intervals")

enum class Shape(private val words: Words, val first: Int, val second: Int) {
    UP("Sale" en "Up", 1, 1),
    DOWN("Scende" en "Down", -1, -1),
    UP_DOWN("Sale e scende" en "Up, then down", 1, -1),
    DOWN_UP("Scende e sale" en "Down, then up", -1, 1),
    ;

    val label get() = words.text
}

/** Le risposte degli esercizi con poche scelte fisse. */
enum class Option(private val words: Words) {
    SAME("Uguale" en "Same"), DIFFERENT("Diverso" en "Different"),
    UP("Sale" en "Up"), DOWN("Scende" en "Down"),
    YES("Sì" en "Yes"), NO("No" en "No"),
    SAME_MELODY("Uguali" en "Same"), DIFFERENT_MELODY("Diverse" en "Different"),
    ON_TIME("A tempo" en "On the beat"), OFF_TIME("Fuori tempo" en "Off the beat"),
    RESOLVED("A casa" en "At home"), SUSPENDED("Sospesa" en "Hanging"),
    HOME("Nota di casa" en "Home"), NOT_HOME("Altra nota" en "Not home"),
    STEP("Passo" en "Step"), LEAP("Salto" en "Leap"),
    FIRST("Il primo" en "The first"), SECOND("Il secondo" en "The second"),
    MAJOR("Maggiore" en "Major"), MINOR("Minore" en "Minor"),
    STILL("Resta" en "Stays"),
    ROOT("Fondamentale" en "Root"), THIRD("Terza" en "Third"), FIFTH("Quinta" en "Fifth"), FOREIGN("Estranea" en "Outside"),
    PERFECT("Perfetta" en "Perfect"), PLAGAL("Plagale" en "Plagal"), HALF("Sospesa" en "Half"), DECEPTIVE("D’inganno" en "Deceptive"),
    INSIDE("Nella scala" en "In the scale"), OUTSIDE("Fuori" en "Outside"),
    SAME_KEY("Stessa tonalità" en "Same home"), NEW_KEY("Tonalità nuova" en "New home"),
    SEVENTH("Settima" en "Seventh"),
    SUS2("sus2" en "sus2"), SUS4("sus4" en "sus4"),
    BLUE("C’è" en "It’s there"), NOT_BLUE("Non c’è" en "Not there"),
    HALF_STEP("Mezzo tono" en "Half step"), WHOLE_STEP("Un tono" en "Whole step"),
    THREE("In 3" en "In 3"), FOUR("In 4" en "In 4"),
    THREE_FOUR("3/4" en "3/4"), SIX_EIGHT("6/8" en "6/8"),
    ON_CLICK("Sul battito" en "On the beat"), OFF_CLICK("In levare" en "Off the beat"),
    FLAT("Calante" en "Flat"), TUNED("Intonata" en "In tune"), SHARP("Crescente" en "Sharp"),
    ;

    val label get() = words.text

    companion object {
        /** Le scelte di un esercizio, o null se si risponde in un altro modo. */
        fun of(exercise: Exercise): List<Option>? = when (exercise) {
            Exercise.SAME -> listOf(SAME, DIFFERENT)
            Exercise.DIRECTION -> listOf(UP, DOWN)
            Exercise.MEMORY -> listOf(YES, NO)
            Exercise.MELODY -> listOf(SAME_MELODY, DIFFERENT_MELODY)
            Exercise.ON_BEAT -> listOf(ON_TIME, OFF_TIME)
            Exercise.RESOLVED -> listOf(RESOLVED, SUSPENDED)
            Exercise.HOME_OR_NOT -> listOf(HOME, NOT_HOME)
            Exercise.STEP -> listOf(STEP, LEAP)
            Exercise.PULL -> listOf(UP, DOWN)
            Exercise.WIDER -> listOf(FIRST, SECOND)
            Exercise.CHORD_QUALITY -> listOf(MAJOR, MINOR)
            Exercise.TOP_VOICE, Exercise.BASS_VOICE -> listOf(UP, STILL, DOWN)
            Exercise.CHORD_NOTE -> listOf(ROOT, THIRD, FIFTH, FOREIGN)
            Exercise.MODE -> listOf(MAJOR, MINOR)
            Exercise.INVERSIONS -> listOf(ROOT, THIRD, FIFTH)
            Exercise.ENDING -> listOf(PERFECT, PLAGAL, HALF, DECEPTIVE)
            Exercise.OUTSIDE -> listOf(INSIDE, OUTSIDE)
            Exercise.KEY_CHANGE -> listOf(SAME_KEY, NEW_KEY)
            Exercise.BLUES_SEVENTH -> listOf(MAJOR, SEVENTH)
            Exercise.SUS -> listOf(SUS2, MAJOR, SUS4)
            Exercise.BLUE_NOTE -> listOf(BLUE, NOT_BLUE)
            Exercise.PENTATONIC, Exercise.BLUES_SCALES -> listOf(MINOR, MAJOR)
            Exercise.BENDING -> listOf(HALF_STEP, WHOLE_STEP)
            Exercise.METER -> listOf(THREE, FOUR)
            Exercise.COMPOUND -> listOf(THREE_FOUR, SIX_EIGHT)
            Exercise.OFFBEAT -> listOf(ON_CLICK, OFF_CLICK)
            Exercise.IN_TUNE -> listOf(FLAT, TUNED, SHARP)
            Exercise.CONTINUE -> listOf(YES, NO)
            else -> null
        }
    }
}

/** Una domanda già generata. [answer] è la risposta giusta, del tipo previsto dall'esercizio. */
sealed interface Question {
    val exercise: Exercise
    val answer: Any
    val sound: Score

    /** Ciò che si sente quando l'aiuto è visibile. */
    val aidedSound: Score get() = sound
}

/** Domanda con scelte fisse, da due a quattro. */
sealed interface OptionQuestion : Question {
    override val answer: Option
    val options get() = Option.of(exercise)!!
}

/** Si risponde mettendo in fila delle tessere. */
sealed interface TileQuestion : Question {
    override val answer: List<Any>

    /** Le prime tessere già al loro posto: non si possono togliere. */
    val given: List<Any> get() = emptyList()

    /** Come suona una tessera da sola. */
    fun tile(tile: Any): Score

    /** Quanti posti occupa una tessera. */
    fun size(tile: Any) = 1
}

data class SameQuestion(val first: Int, val second: Int, val distance: Int) : OptionQuestion {
    override val exercise get() = Exercise.SAME
    override val answer get() = if (first == second) Option.SAME else Option.DIFFERENT
    override val sound get() = melody(listOf(first, second))
}

data class DirectionQuestion(val first: Int, val second: Int) : OptionQuestion {
    override val exercise get() = Exercise.DIRECTION
    override val answer get() = if (second > first) Option.UP else Option.DOWN
    override val sound get() = melody(listOf(first, second))
}

data class ShapeQuestion(val start: Int, val firstJump: Int, val secondJump: Int, override val answer: Shape) : Question {
    override val exercise get() = Exercise.SHAPE
    val notes = notesFor(answer)
    override val sound get() = melody(notes)

    /** La stessa melodia con un'altra forma: serve a confrontare la risposta data con quella giusta. */
    fun notesFor(shape: Shape): List<Int> {
        val second = start + shape.first * firstJump
        return listOf(start, second, second + shape.second * secondJump)
    }
}

data class MemoryQuestion(val notes: List<Int>, val probe: Int) : OptionQuestion {
    override val exercise get() = Exercise.MEMORY
    override val answer get() = if (probe in notes) Option.YES else Option.NO
    override val sound get() = melody(notes).then(melody(listOf(probe), cues = listOf(notes.size)), 0.8)
}

data class MelodyQuestion(val first: List<Int>, val second: List<Int>) : OptionQuestion {
    override val exercise get() = Exercise.MELODY
    override val answer get() = if (first == second) Option.SAME_MELODY else Option.DIFFERENT_MELODY

    /** Il cue della seconda melodia continua dopo quello della prima. */
    fun play(version: Int, from: Int = 0, until: Int = first.size) =
        (if (version == 0) first else second).let { notes ->
            melody(notes.subList(from, until), 0.55, (from until until).map { it + version * notes.size })
        }
    override val sound get() = play(0).then(play(1), 0.9)
}

/** [offset] è lo spostamento del clic, in frazioni di battito: 0 = a tempo. */
data class BeatQuestion(val tune: Tune, val offset: Double, val levelOffset: Double) : OptionQuestion {
    override val exercise get() = Exercise.ON_BEAT
    override val answer get() = if (offset == 0.0) Option.ON_TIME else Option.OFF_TIME
    fun play(bars: Int, from: Int, offset: Double) =
        tune.score(bars).with(tune.clicks(from, bars * BEATS_PER_BAR, offset))

    /** La prima battuta è senza clic, per far sentire la pulsazione della musica. */
    override val sound get() = play(3, BEATS_PER_BAR, offset)
}

data class TapQuestion(val tune: Tune, val clicksUntil: Int) : Question {
    override val exercise get() = Exercise.TAP
    override val answer get() = TAPS
    override val sound get() = tune.score(BARS).let { if (clicksUntil > 0) it.with(tune.clicks(0, clicksUntil)) else it }

    companion object {
        const val TAPS = 16
        const val BARS = 8
    }
}

const val PAUSE_AFTER_CADENCE = 0.4

/** [steps] sono gradini della scala sopra [tonic]. */
data class ResolvedQuestion(val tonic: Int, val steps: List<Int>, val suspendedOn: Int) : OptionQuestion {
    override val exercise get() = Exercise.RESOLVED
    override val answer get() = if (steps.last() == 0) Option.RESOLVED else Option.SUSPENDED
    fun play(steps: List<Int>) = phrase(steps.map { tonic + scale(it) })
    override val sound get() = play(steps)
    override val aidedSound get() = sound.then(melody(listOf(tonic), 1.0, listOf(0)), 0.5)
}

/** [choices] sono tre gradini della scala, uno solo è casa. [answer] è la sua posizione. */
data class FindHomeQuestion(val tonic: Int, val steps: List<Int>, val choices: List<Int>) : Question {
    override val exercise get() = Exercise.FIND_HOME
    override val answer get() = choices.indexOf(0)
    fun choice(i: Int) = melody(listOf(tonic + scale(choices[i])), 0.9, listOf(i))
    override val sound: Score
        get() = choices.indices.fold(phrase(steps.map { tonic + scale(it) })) { score, i ->
            score.then(choice(i), if (i == 0) 0.7 else 0.2)
        }
    override val aidedSound get() = sound.let { it.with(drone(tonic - 12, it.duration)) }
}

/** [step] è il gradino della nota; dal 7 in su è nell'ottava alta. */
data class HomeOrNotQuestion(val tonic: Int, val step: Int) : OptionQuestion {
    override val exercise get() = Exercise.HOME_OR_NOT
    override val answer get() = if (step % 7 == 0) Option.HOME else Option.NOT_HOME

    /** Dal 7 si sale a casa, dagli altri gradi si scende. */
    private val home get() = (step + 1).floorDiv(7) * 7
    val walkHome get() = walk(tonic, step, home).withCue(null)
    val note get() = melody(listOf(tonic + scale(step)), 1.0, listOf(null))
    val inKey get() = cadence(tonic).then(note, PAUSE_AFTER_CADENCE)
    override val sound get() = inKey
    override val aidedSound get() = inKey.then(walkHome, 0.5)
}

/** [octave] sposta la nota di un’ottava sopra (1) o sotto (-1). */
data class NumberQuestion(
    val tonic: Int,
    override val answer: Degree,
    val octave: Int,
    val choices: List<Degree>,
    override val exercise: Exercise = Exercise.NUMBER,
    val mode: Mode = Mode.MAJOR,
) : Question {

    /** La casa da cui comincia l’ottava della nota suonata. */
    val home get() = tonic + 12 * octave
    override val sound
        get() = cadence(tonic, mode).then(melody(listOf(home + scale(answer.step, mode)), 1.0, listOf(null)), PAUSE_AFTER_CADENCE)

    /** Dopo la nota, le distanze dall'1 tra cui scegliere, una alla volta. */
    override val aidedSound get() = choices.filter { it != Degree.ONE }.fold(sound) { all, degree -> all.then(fromHome(home, degree.step, mode), 0.5) }
}

data class RebuildQuestion(
    val tonic: Int,
    override val answer: List<Degree>,
    val choices: List<Degree>,
    override val exercise: Exercise = Exercise.REBUILD,
    val mode: Mode = Mode.MAJOR,
) : TileQuestion {
    override fun tile(tile: Any) = (tile as Degree).let { melody(listOf(tonic + scale(it.step, mode)), cues = listOf(it.step)) }
    fun play(degrees: List<Degree>) = melody(degrees.map { tonic + scale(it.step, mode) })
    override val sound get() = cadence(tonic, mode).then(play(answer), PAUSE_AFTER_CADENCE)
}

/** Si risponde con l'altezza cantata, in semitoni MIDI. [answer] è la tonica: vale in ogni ottava. */
data class SingQuestion(val tonic: Int, val steps: List<Int>, val noteGiven: Boolean) : SungQuestion {
    override val exercise get() = Exercise.SING
    override val answer get() = tonic
    val home get() = melody(listOf(tonic), 1.2, listOf(null))
    override val sound
        get() = phrase(steps.map { tonic + scale(it) }).let { if (noteGiven) it.then(home, 0.6) else it }

    override fun height(midi: Double) = distance(midi)
    override fun distance(midi: Double) = (midi - tonic + 6).mod(12.0) - 6
}

/** Due gradini della scala, da 0 a 4. [leap] è l'ampiezza dei salti di questo gradino di difficoltà. */
data class StepQuestion(val tonic: Int, val first: Int, val second: Int, val leap: Int) : OptionQuestion {
    override val exercise get() = Exercise.STEP
    override val answer get() = if (abs(second - first) == 1) Option.STEP else Option.LEAP
    fun note(step: Int) = tonic + scale(step)
    override val sound get() = cadence(tonic).then(melody(listOf(note(first), note(second))), PAUSE_AFTER_CADENCE)
}

/** Si sceglie il disegno del ritmo sentito. */
data class RhythmQuestion(val bar: Bar, override val answer: Rhythm, val choices: List<Rhythm>) : Question {
    override val exercise get() = Exercise.RHYTHM
    override val sound get() = bar.question(answer)
}

/** Si compone il ritmo sentito, un battito per tessera. */
data class ComposeQuestion(val bar: Bar, override val answer: Rhythm) : TileQuestion {
    override val exercise get() = Exercise.COMPOSE
    override val sound get() = bar.question(answer)
    override fun tile(tile: Any) = bar.single(tile as Figure)
}

/** Si ripete un ritmo toccando lo schermo dopo averlo sentito; si risponde con gli istanti dei tocchi. */
sealed interface RepeatQuestion : Question {
    /** La durata di un battito, in secondi. */
    val beat: Double
}

/** Semiminime e coppie di crome da ripetere. */
data class TapRhythmQuestion(val bar: Bar, override val answer: Rhythm) : RepeatQuestion {
    override val exercise get() = Exercise.TAP_RHYTHM
    override val beat get() = bar.beat
    override val sound get() = bar.question(answer)
}

/** Musica in 3 o in 4. Mai «2 o 4»: all'ascolto spesso valgono tutti e due. */
data class MeterQuestion(val tune: CountedTune, val clicked: Boolean) : OptionQuestion {
    override val exercise get() = Exercise.METER
    override val answer get() = if (tune.count == 3) Option.THREE else Option.FOUR
    override val sound get() = if (clicked) tune.score.with(tune.clicks) else tune.score
    override val aidedSound get() = sound.with(tune.ones)
}

/** Si contano i battiti di una nota tenuta. Con [before] è l'ultima di una melodia di semiminime, una battuta esatta. */
data class LengthQuestion(val bar: HeldBar, val before: List<Int>, override val answer: Int, val choices: List<Int>) : Question {
    override val exercise get() = Exercise.LENGTH
    override val sound: Score
        get() {
            // Le note prima non hanno cue: si illuminano solo i battiti da contare.
            val melody = before.mapIndexed { i, midi ->
                SoundEvent((BEATS_PER_BAR + i) * bar.beat, bar.beat - HeldBar.GAP, midi, instrument = Instrument.CLARINET)
            }
            return Score(clicks(0, BEATS_PER_BAR + before.size) + melody + shifted(play(answer), BEATS_PER_BAR + before.size))
        }

    /** La nota tenuta per [beats] battiti. I clic sono sempre cinque, così non dicono quando finisce. */
    fun play(beats: Int) = bar.play(listOf(Cell.lasting(beats))).let { note ->
        Score(note.events.filter { it.instrument != Instrument.CLICK } + clicks(0, BEATS_PER_BAR + 1))
    }

    private fun clicks(from: Int, until: Int) =
        (from until until).map { SoundEvent(it * bar.beat, 0.08, 0, HeldBar.CLICK_GAIN, instrument = Instrument.CLICK) }

    private fun shifted(score: Score, beats: Int) = score.events.map { it.copy(start = it.start + beats * bar.beat) }
}

/** Si compone una battuta con tessere larghe quanto durano. */
sealed interface CellsQuestion : TileQuestion {
    override val answer: List<Cell>
    val tiles: List<Cell>

    /** Un'altra battuta con gli stessi suoni, per confrontarla. */
    fun play(cells: List<Cell>): Score
    override fun size(tile: Any) = (tile as Cell).beats
}

/** Comprende minime e pause. */
data class RestsQuestion(val bar: HeldBar, override val answer: List<Cell>, override val tiles: List<Cell>) : CellsQuestion {
    override val exercise get() = Exercise.RESTS
    override val sound get() = bar.question(answer)
    override fun play(cells: List<Cell>) = bar.play(cells)
    override fun tile(tile: Any) = bar.single(tile as Cell)
}

/** Una battuta con una sincope. */
data class BuildSyncopationQuestion(val bar: SplitBar, override val answer: List<Cell>) : CellsQuestion {
    override val exercise get() = Exercise.BUILD_SYNCOPATION
    override val tiles get() = Cell.SYNCOPATED_TILES
    override val sound get() = bar.question(answer)
    override fun play(cells: List<Cell>) = bar.play(cells)
    override fun tile(tile: Any) = bar.single(tile as Cell)
}

/** Un ritmo in 3/4 o in 6/8. */
data class BuildMetersQuestion(val bar: MeterBar, override val answer: List<Cell>) : CellsQuestion {
    override val exercise get() = Exercise.BUILD_METERS
    override val tiles get() = bar.meter.tiles
    override val sound get() = bar.question(answer)
    override fun play(cells: List<Cell>) = bar.play(cells)
    override fun tile(tile: Any) = bar.single(tile as Cell)
}

/** 3/4 o 6/8, con le crome sempre alla stessa velocità: cambia solo come le raggruppa il basso. */
data class CompoundQuestion(val tune: SixEighthsTune, val meter: Meter) : OptionQuestion {
    override val exercise get() = Exercise.COMPOUND
    override val answer get() = if (meter == Meter.THREE_FOUR) Option.THREE_FOUR else Option.SIX_EIGHT
    override val sound get() = tune.play(meter)
    override val aidedSound get() = tune.play(meter, strongBass = true).with(tune.strokes(meter))
}

/** Note brevi insieme al clic, oppure a metà tra un clic e l'altro. Con [before] si chiede solo dell'ultima, dopo tre battiti di altre figure. */
data class OffbeatQuestion(val bar: SplitBar, val before: List<Cell>, override val answer: Option) : OptionQuestion {
    override val exercise get() = Exercise.OFFBEAT
    fun notes(option: Option): List<Held> {
        val shift = if (option == Option.ON_CLICK) 0.0 else 0.5
        return before.held() + (before.beats until BEATS_PER_BAR).map { Held(it + shift, 0.5) }
    }
    fun play(option: Option) = bar.loose(notes(option), 0)
    override val sound get() = bar.loose(notes(answer), BEATS_PER_BAR)

    /** Una luce breve a ogni clic. */
    override val aidedSound: Score
        get() = sound.events.map { it.copy(cue = null) }.let { events ->
            Score(events + events.filter { it.instrument == Instrument.CLICK }.map { SoundEvent(it.start, bar.beat * 0.3, bar.pitches.first(), gain = 0f, cue = 0) })
        }
}

/** Si sceglie tra tre battute scritte, simili tra loro. */
data class SyncopationQuestion(val bar: SplitBar, override val answer: List<Cell>, val choices: List<List<Cell>>) : Question {
    override val exercise get() = Exercise.SYNCOPATIONS
    override val sound get() = bar.question(answer)
}

/**
 * Una battuta con una figura da riconoscere: sta nei battiti che in [template] sono null.
 * In «Due, tre o quattro?» il battito è diviso in parti uguali. Mai chiedere il tempo: le terzine e i 6/8 all'ascolto sono la stessa cosa.
 */
data class GroupQuestion(override val exercise: Exercise, val bar: SplitBar, val template: List<Cell?>, override val answer: Cell, val choices: List<Cell>) : Question {
    /** Il primo battito con la figura da riconoscere. */
    val at get() = template.indexOf(null)
    fun cells(cell: Cell) = template.map { it ?: cell }
    override val sound get() = bar.question(cells(answer))

    /** Si accende una luce per ogni nota, oppure si sente tutto più lento. */
    override val aidedSound get() = if (exercise == Exercise.SPLIT) bar.counted(cells(answer), at) else bar.copy(bpm = SLOW).question(cells(answer))
    private companion object { const val SLOW = 40 }
}

/** Una battuta con semicrome o terzine da ripetere toccando lo schermo. */
data class TapGroupsQuestion(val bar: SplitBar, override val answer: List<Cell>) : RepeatQuestion {
    override val exercise get() = Exercise.TAP_GROUPS
    override val beat get() = bar.beat
    override val sound get() = bar.question(answer)
}

/** Un ritmo in 3/4 o in 6/8 da ripetere toccando lo schermo. */
data class TapMetersQuestion(val bar: MeterBar, override val answer: List<Cell>) : RepeatQuestion {
    override val exercise get() = Exercise.TAP_METERS
    override val beat get() = bar.beat
    override val sound get() = bar.question(answer)
}

/** Una nota instabile: il 7 sale a casa, il 2, il 4 e il 6 scendono al gradino sotto. [step] può essere sotto casa. */
data class PullQuestion(val tonic: Int, val step: Int) : OptionQuestion {
    override val exercise get() = Exercise.PULL
    override val answer get() = if (degree == Degree.SEVEN) Option.UP else Option.DOWN
    val degree get() = Degree.at(step)
    val goal get() = if (answer == Option.UP) step + 1 else step - 1
    val note get() = melody(listOf(tonic + scale(step)), 1.0, listOf(null))
    val resolution get() = melody(listOf(step, goal).map { tonic + scale(it) }, 1.0, listOf(null, null))
    override val sound get() = cadence(tonic).then(note, PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(resolution, 0.5)
}

/** Due melodie uguali tranne una nota, in gradini della scala. [answer] è la posizione della nota che cambia. */
data class ChangedQuestion(val tonic: Int, val first: List<Int>, val second: List<Int>) : Question {
    override val exercise get() = Exercise.CHANGED
    override val answer get() = first.indices.first { first[it] != second[it] }
    val notes get() = (first + second).map { tonic + scale(it) }

    /** Il cue della seconda melodia continua dopo quello della prima. */
    fun play(version: Int) = (version * first.size).let { from ->
        melody(notes.subList(from, from + first.size), 0.6, first.indices.map { from + it })
    }
    override val sound get() = cadence(tonic).then(play(0), PAUSE_AFTER_CADENCE).then(play(1), 0.9)
}

/** Una scala a cui manca un grado. [steps] sono tutti i gradini, nell'ordine in cui si percorrono. */
data class MissingQuestion(val tonic: Int, val steps: List<Int>, override val answer: Degree) : Question {
    override val exercise get() = Exercise.MISSING
    val choices get() = Degree.entries - Degree.ONE

    /** La scala allungata, se serve, fino ai gradini intorno a [degree]: togliendolo si sente un vuoto. */
    fun reaching(degree: Degree): MissingQuestion {
        val all = (minOf(steps.min(), degree.step - 1)..maxOf(steps.max(), degree.step + 1)).toList()
        return copy(steps = if (steps.first() > steps.last()) all.reversed() else all)
    }

    fun without(degree: Degree) = (steps - degree.step).let { left -> melody(left.map { tonic + scale(it) }, 0.5, left) }
    override val sound get() = cadence(tonic).then(without(answer), PAUSE_AFTER_CADENCE)
}

/** Due intervalli nella stessa direzione, da due note di partenza diverse. */
data class WiderQuestion(val starts: List<Int>, val intervals: List<Interval>, val up: Boolean) : OptionQuestion {
    override val exercise get() = Exercise.WIDER
    override val answer get() = if (intervals[0].semitones > intervals[1].semitones) Option.FIRST else Option.SECOND
    val notes get() = starts.zip(intervals).flatMap { (start, interval) -> listOf(start, start + if (up) interval.semitones else -interval.semitones) }

    /** Il cue del secondo intervallo continua dopo quello del primo. */
    fun play(i: Int, start: Int = starts[i]) = pair(start, intervals[i], up, cues = listOf(i * 2, i * 2 + 1))
    override val sound get() = play(0).then(play(1), 0.7)
}

/** Si risponde con il nome dell'intervallo tra due note. */
sealed interface IntervalQuestion : Question {
    override val answer: Interval
    val choices: List<Interval>
}

/** Due note senza tonalità, in fila oppure insieme. */
data class IsolatedIntervalQuestion(
    override val exercise: Exercise,
    val first: Int,
    override val answer: Interval,
    val up: Boolean,
    override val choices: List<Interval>,
) : IntervalQuestion {
    val together get() = exercise == Exercise.INTERVALS_TOGETHER
    val notes get() = play(answer).events.map { it.midi }

    /** Un intervallo a partire dalla stessa nota della domanda. */
    fun play(interval: Interval, cues: List<Int?> = listOf(0, 1)) = pair(first, interval, up, together, cues)

    /** Le due note insieme e poi una alla volta. */
    fun split(interval: Interval, cues: List<Int?> = listOf(0, 1)) = play(interval, cues).then(pair(first, interval, up, cues = cues), 0.3)
    override val sound get() = play(answer)
    override val aidedSound get() = if (together) split(answer) else sound
}

/** Due note della scala, dopo la cadenza. [from] e [to] sono gradini da 0 a 7. */
data class KeyIntervalQuestion(val tonic: Int, val from: Int, val to: Int, override val choices: List<Interval>) : IntervalQuestion {
    override val exercise get() = Exercise.INTERVALS_IN_KEY
    override val answer get() = Interval.of(scale(to) - scale(from))
    override val sound
        get() = cadence(tonic).then(melody(listOf(from, to).map { tonic + scale(it) }, cues = listOf(from, to)), PAUSE_AFTER_CADENCE)
}

/** Tre coppie con la stessa prima nota. [answer] è la posizione di quella che contiene [target]. */
data class FindIntervalQuestion(
    val first: Int,
    val up: Boolean,
    val candidates: List<Interval>,
    override val answer: Int,
    /** Da dove si sente l'intervallo chiesto, come aiuto. */
    val referenceStart: Int,
) : Question {
    override val exercise get() = Exercise.FIND_INTERVAL
    val target get() = candidates[answer]
    val reference get() = pair(referenceStart, target, up, cues = listOf(null, null))
    fun candidate(i: Int) = pair(first, candidates[i], up, cues = listOf(i, i))
    override val sound get() = candidates.indices.map(::candidate).reduce { all, next -> all.then(next, 0.5) }
}

/**
 * Un accordo fuori tonalità. [position] dice quante note, a partire dalla fondamentale, salgono di un'ottava;
 * [bass] aggiunge la fondamentale un'ottava sotto.
 */
data class ChordQualityQuestion(
    val root: Int,
    override val answer: Option,
    val broken: Boolean,
    val position: Int = 0,
    val bass: Boolean = false,
) : OptionQuestion {
    override val exercise get() = Exercise.CHORD_QUALITY
    val notes get() = notesFor(answer)

    fun third(quality: Option) = if (quality == Option.MAJOR) 4 else 3

    /** Le note dalla più bassa. Cambiando [quality] si muove solo la terza. */
    fun notesFor(quality: Option): List<Int> {
        val triad = listOf(0, third(quality), 7).mapIndexed { i, note -> root + note + if (i < position) 12 else 0 }.sorted()
        return if (bass) listOf(root - 12) + triad else triad
    }

    fun together(quality: Option) = notesFor(quality).let { notes ->
        Score(notes.mapIndexed { i, midi -> SoundEvent(0.0, 1.6, midi, if (bass && i == 0) 0.55f else 0.45f) })
    }

    /** Le note una alla volta e poi insieme. Senza [lit] il disegno resta spento. */
    fun split(quality: Option, lit: Boolean = true) = notesFor(quality).let { notes ->
        melody(notes, 0.5, notes.indices.map { it.takeIf { lit } }).then(together(quality), 0.05)
    }

    /** Solo fondamentale e terza: è la distanza che distingue i due accordi. */
    fun thirds(quality: Option) = melody(listOf(root, root + third(quality)), 0.8, listOf(null, null))
    override val sound get() = if (broken) split(answer) else together(answer)
    override val aidedSound get() = sound.then(thirds(answer), 0.4)
}

const val CHORD_SECONDS = 1.2

/** Due accordi della stessa tonalità, di cui si segue una sola [voice]. Il cue è la posizione dell'accordo. */
data class VoiceQuestion(val tonic: Int, val chords: List<Voicing>, val voice: Voice, val strongBass: Boolean) : OptionQuestion {
    override val exercise get() = if (voice == Voice.TOP) Exercise.TOP_VOICE else Exercise.BASS_VOICE
    val notes get() = notes(voice)
    override val answer get() = notes.let { (a, b) -> if (b > a) Option.UP else if (b < a) Option.DOWN else Option.STILL }
    fun notes(voice: Voice) = chords.map { it.voice(voice, tonic) }

    /** Solo la voce da seguire. */
    val alone get() = melody(notes, 0.9)
    override val sound get() = chords(chords, tonic, CHORD_SECONDS, strongBass)
    override val aidedSound get() = sound.then(alone, 0.5)
}

/** Cadenza, poi un accordo della tonalità. Il cue è il gradino del basso. */
data class ChordQuestion(
    val tonic: Int,
    val chord: Voicing,
    val choices: List<Harmony>,
    override val exercise: Exercise = Exercise.CHORDS,
) : Question {
    override val answer get() = chord.harmony
    val mode get() = if (exercise == Exercise.MINOR_CHORDS) Mode.MINOR else Mode.MAJOR

    /** Un accordo e poi il suo basso da solo. */
    fun withBass(chord: Voicing) = chord.harmony.root.step.let { step ->
        chord.score(tonic, 1.6, step).then(melody(listOf(chord.bass(tonic)), 1.0, listOf(step)), 0.3)
    }
    override val sound get() = cadence(tonic, mode).then(chord.score(tonic, 1.6, null), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = cadence(tonic, mode).then(withBass(chord), PAUSE_AFTER_CADENCE)
}

/** Cadenza, poi tre o quattro accordi da rimettere in fila: solo il loro basso in «Scrivi il basso», interi nell'altro esercizio. */
data class ProgressionQuestion(
    override val exercise: Exercise,
    val tonic: Int,
    val chords: List<Voicing>,
    val strongBass: Boolean = false,
) : TileQuestion {
    override val answer get() = chords.map { it.harmony }
    val bassOnly get() = exercise == Exercise.BASS_LINE

    /** Una tessera suona come ciò che si scrive: una nota o un accordo. */
    override fun tile(tile: Any) = Voicing.close(tile as Harmony).let {
        if (bassOnly) melody(listOf(it.bass(tonic)), cues = listOf(null)) else it.score(tonic, 0.9, null)
    }
    fun play(chords: List<Voicing>) = chords(chords, tonic, CHORD_SECONDS, strongBass)
    fun bassLine(chords: List<Voicing>) = melody(chords.map { it.bass(tonic) })

    /** Gli accordi [given] messi al posto di quelli sentiti: dove sono giusti suonano identici. */
    fun replaced(given: List<Harmony>) = given.zip(chords) { harmony, chord -> if (harmony == chord.harmony) chord else Voicing.close(harmony) }
    override val sound get() = cadence(tonic).then(play(chords), PAUSE_AFTER_CADENCE)
    override val aidedSound get() = sound.then(bassLine(chords), 0.5)
}

/** I tocchi come clic, per riascoltarsi. */
fun tapsScore(millis: List<Long>): Score =
    Score(millis.map { SoundEvent((it - millis.first()) / 1000.0, 0.08, 0, instrument = Instrument.CLICK) })
