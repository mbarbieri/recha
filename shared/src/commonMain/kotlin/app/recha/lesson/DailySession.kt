package app.recha.lesson

import app.recha.exercise.Exercise
import app.recha.exercise.Track
import app.recha.music.Instrument
import app.recha.text.Words
import app.recha.text.en
import app.recha.text.midSentence
import app.recha.text.plusDays
import app.recha.text.tr
import kotlin.random.Random
import kotlinx.datetime.LocalDate

/** Gli argomenti della sessione quotidiana. I progressi sono salvati con il nome della costante: non va cambiato. */
enum class Theme(val words: Words) {
    INTERVALS("Intervalli" en "Intervals"),
    DEGREES("Gradi della scala" en "Scale degrees"),
    MELODY("Melodie" en "Melodies"),
    CHORDS("Accordi" en "Chords"),
    BASS("Basso" en "Bass"),
    MODE("Maggiore e minore" en "Major and minor"),
    KEY("Tonica e tonalità" en "Home and key"),
    RHYTHM("Ritmo" en "Rhythm"),
    ;

    val label get() = words.text

    companion object {
        /** Null per gli esercizi dei percorsi facoltativi, che non seguono i temi della settimana. */
        fun of(exercise: Exercise): Theme? = when (exercise) {
            Exercise.SAME, Exercise.DIRECTION, Exercise.STEP, Exercise.WIDER, Exercise.INTERVALS_UP, Exercise.INTERVALS_DOWN,
            Exercise.INTERVALS_IN_KEY, Exercise.FIND_INTERVAL, Exercise.INTERVALS_TOGETHER,
            -> INTERVALS
            Exercise.HOME_OR_NOT, Exercise.NUMBER, Exercise.DEGREES, Exercise.PULL, Exercise.SCALE_DEGREES, Exercise.MISSING,
            Exercise.CHROMATIC,
            -> DEGREES
            Exercise.SHAPE, Exercise.MEMORY, Exercise.MELODY, Exercise.REBUILD, Exercise.DEGREE_MELODY, Exercise.CHANGED,
            Exercise.SCALE_MELODY, Exercise.CHANGED_BAR, Exercise.TRANSCRIBE,
            -> MELODY
            Exercise.TOP_VOICE, Exercise.CHORDS, Exercise.CHORD_NOTE, Exercise.PROGRESSION, Exercise.CHORD_TYPES, Exercise.COLOR_CHORDS, Exercise.ENDING, Exercise.MINOR_CHORDS, Exercise.COMPLETE -> CHORDS
            Exercise.BASS_VOICE, Exercise.BASS_LINE, Exercise.INVERSIONS -> BASS
            Exercise.CHORD_QUALITY, Exercise.MODE, Exercise.MINOR_DEGREES, Exercise.MINOR_MELODY -> MODE
            Exercise.RESOLVED, Exercise.FIND_HOME, Exercise.SING, Exercise.OUTSIDE, Exercise.KEY_CHANGE, Exercise.NEW_KEY -> KEY
            Exercise.ON_BEAT, Exercise.TAP, Exercise.RHYTHM, Exercise.COMPOSE, Exercise.TAP_RHYTHM -> RHYTHM
            Exercise.BLUES_SEVENTH, Exercise.BLUES_CHORDS, Exercise.TWELVE_BARS, Exercise.SUS, Exercise.FIND_NOTE, Exercise.BLUE_NOTE, Exercise.PENTATONIC,
            Exercise.BENDING, Exercise.LICK, Exercise.BLUES_SCALES, Exercise.MAJOR_NOTE, Exercise.MAJOR_LICK, Exercise.MODE_COLOR, Exercise.MODES, Exercise.MODE_NOTE, Exercise.MORE_COLORS, Exercise.ALL_MODES,
            Exercise.MODE_PHRASE, Exercise.METER, Exercise.LENGTH, Exercise.RESTS, Exercise.SPLIT, Exercise.GROUPS, Exercise.TAP_GROUPS,
            Exercise.OFFBEAT, Exercise.SYNCOPATIONS, Exercise.BUILD_SYNCOPATION,
            Exercise.COMPOUND, Exercise.BUILD_METERS, Exercise.TAP_METERS, Exercise.LOOP, Exercise.LOOP_START, Exercise.WRITE_LOOP,
            Exercise.THIRD_CHORD, Exercise.FLAT_SEVEN_CHORD, Exercise.MISSING_CHORD,
            Exercise.MINOR_OR_DOMINANT, Exercise.DOMINANT_PULL, Exercise.WRITE_DOMINANTS,
            Exercise.GUITAR_CHORD, Exercise.WRITE_GUITAR_LOOP, Exercise.POWER_CHORDS,
            Exercise.IN_TUNE, Exercise.SING_DEGREE, Exercise.CONTINUE,
            -> null
        }
    }
}

/**
 * Quanto sono difficili le domande di un tema: si sale dopo tre risposte giuste di fila, si scende a ogni errore.
 * Così ci si assesta intorno a quattro risposte giuste su cinque. [run] conta le giuste dall'ultimo cambio.
 */
data class Ladder(val step: Int = 1, val run: Int = 0) {
    fun after(correct: Boolean) = when {
        !correct -> Ladder((step - 1).coerceAtLeast(1))
        run + 1 < RISE -> copy(run = run + 1)
        else -> Ladder((step + 1).coerceAtMost(STEPS.size))
    }

    companion object {
        private const val RISE = 3
        val STEPS get() = listOf(tr("Come nel percorso", "Same as the path"), tr("Più veloce", "Faster"), tr("Un passo oltre", "One step further"), tr("Oltre e più veloce", "Further and faster"))
    }
}

/** Come cambia una domanda della sessione, o un ripasso delle lezioni. Con [beyond] è più lunga, o più fine, dell'ultimo gradino del percorso. */
data class Variation(val instrument: Instrument, val speed: Double, val beyond: Boolean) {
    companion object {
        private val SPEEDS = listOf(1.0, 1.25, 1.4, 1.6)

        /** Per seguire il tempo serve un attacco netto. */
        private fun instrument(exercise: Exercise, random: Random) =
            (Instrument.VARIED - setOfNotNull(Instrument.CLARINET.takeIf { Theme.of(exercise) == Theme.RHYTHM })).random(random)

        /** In un ripasso delle lezioni cambia solo lo strumento: si riconosce la musica, non il suono del pianoforte. */
        fun review(exercise: Exercise, random: Random) = Variation(instrument(exercise, random), speed = 1.0, beyond = false)

        fun of(exercise: Exercise, step: Int, random: Random): Variation {
            val beyond = step >= 3 && exercise.goesBeyond
            return Variation(
                instrument = instrument(exercise, random),
                speed = when {
                    // La velocità di chi batte si misura su quella scritta nella domanda.
                    exercise.tapping -> 1.0
                    beyond -> if (step == 4) SPEEDS[1] else 1.0
                    else -> SPEEDS[step - 1]
                },
                beyond = beyond,
            )
        }
    }
}

/**
 * La sessione di chi ha finito il percorso: ogni giorno 12 domande nuove, senza fine.
 * [extra] sono le domande del percorso facoltativo di turno, se ce n'è uno acceso: prendono il posto delle miste, di un ripasso e di una sul tema.
 */
class SessionPlan(
    all: List<Skill>, private val theme: Theme, private val today: LocalDate, skipsTapping: Boolean = false, private val random: Random = Random.Default,
    private val extra: List<Step> = emptyList(),
) {
    private val skills = all.filter { it.introduced && it.exercise.track == Track.MAIN && !it.exercise.optional && !(skipsTapping && it.exercise.tapping) }

    /** Prima ciò che si è sbagliato, poi ciò che non si sente da più tempo. */
    private val byNeed = skills.shuffled(random).sortedWith(compareBy({ it.acquired }, { !it.lastWrong }, { it.lastHeard }))

    /** Quattro ripassi, quattro domande sul tema della settimana, due miste e due di musica reale. */
    fun steps(): List<Step> {
        val real = REAL_MUSIC.filter { exercise -> skills.any { it.exercise == exercise } }
        val shorter = if (extra.isEmpty()) 0 else 1
        val reviews = reviews(real, REVIEWS - shorter)
        // «Batti il tempo» dura molto: al massimo una volta.
        val tapped = setOfNotNull(Exercise.TAP.takeIf { it in reviews })
        val ofTheme = byNeed.map { it.exercise }.filter { Theme.of(it) == theme && it !in real && it !in tapped }
        val themed = List(if (ofTheme.isEmpty()) 0 else THEMED - shorter) { i ->
            if (i < ofTheme.size) ofTheme[i] else (ofTheme - Exercise.TAP).ifEmpty { ofTheme }.let { it[i % it.size] }
        }
        val rest = byNeed.map { it.exercise }.filter { it !in real && it !in reviews && it !in themed }
        // Un argomento diverso per ogni domanda mista, finché ce ne sono.
        val mixed = (rest.filter { Theme.of(it) != theme }.distinctBy(Theme::of) + rest).distinct()
            .take(QUESTIONS - reviews.size - themed.size - real.size - extra.count { it is Ask })
        return reviews.map { Ask(LessonPlan.REVIEW, it) } +
            spread(themed, random).map { Ask(phase(theme), it) } +
            extra +
            mixed.map { Ask(LessonPlan.MIXED, it) } +
            real.map { Ask(REAL, it) }
    }

    /** Al massimo due abilità calate, così resta posto per i ripassi in scadenza. */
    private fun reviews(real: List<Exercise>, count: Int): List<Exercise> {
        val others = byNeed.filter { it.exercise !in real }
        val fallen = others.filter { !it.acquired }.take(2)
        val due = others.filter { it.due != null && it.due <= today }.sortedBy { it.due }
        return (fallen + due + others).map { it.exercise }.distinct().take(count)
    }

    companion object {
        const val QUESTIONS = 12
        private const val REVIEWS = 4
        private const val THEMED = 4

        /** L'etichetta delle domande su un tema. */
        fun phase(theme: Theme) = "Tema: ${theme.words.it.midSentence()}" en "Theme: ${theme.words.en.midSentence()}"

        val REAL = "Musica vera" en "Real music"

        /** Un frammento da trascrivere e un giro di accordi, ogni giorno. */
        val REAL_MUSIC = listOf(Exercise.TRANSCRIBE, Exercise.COMPLETE)

        /** Come se tutto il percorso fosse finito: serve a provare la sessione senza toccare i progressi. */
        fun trialSkills(today: LocalDate) = Exercise.path.map {
            Skill(it, it.required, introduced = true, mastery = 20, acquired = true, due = today.plusDays(7), stuck = false, lastWrong = false, fromTest = false)
        }
    }
}
