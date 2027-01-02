package app.recha.lesson

import app.recha.exercise.Exercise
import app.recha.exercise.Option
import app.recha.exercise.Track
import app.recha.text.Words
import app.recha.text.en
import kotlin.random.Random
import kotlinx.datetime.LocalDate

sealed interface Step {
    val phase: Words
}

/** Esempi da ascoltare senza rispondere. */
data class GuidedListening(val exercise: Exercise) : Step {
    override val phase = "Ascolto guidato" en "Guided listening"
}

/** Le pagine di teoria su un argomento, prima del suo primo esercizio, oppure quelle che dicono che cosa fare. */
data class Study(val topic: Topic) : Step {
    override val phase = topic.phase
}

/** Una domanda ancora da generare. [forced] ripropone la risposta di un errore precedente. */
data class Ask(
    override val phase: Words,
    val exercise: Exercise,
    val aidVisible: Boolean = false,
    val forced: Any? = null,
) : Step

private val THEORY = "Teoria" en "Theory"
private val TASK = "Prima delle domande" en "Before the questions"
internal val Topic.phase get() = if (explains.isEmpty()) THEORY else TASK

/** Mescola evitando, se si può, due domande uguali di seguito. */
internal fun spread(exercises: List<Exercise>, random: Random): List<Exercise> {
    fun repeats(list: List<Exercise>) = list.zipWithNext().count { (a, b) -> a == b }
    return List(40) { exercises.shuffled(random) }.minBy(::repeats)
}

/**
 * Sceglie che cosa fare oggi in base ai progressi. Ripassi e domande miste comprendono anche i percorsi facoltativi accesi, [extra].
 * Al centro della lezione i percorsi si danno il turno: tocca al primo dopo [last] che ha ancora qualcosa da imparare.
 */
class LessonPlan(
    all: List<Skill>, private val today: LocalDate, skipsTapping: Boolean = false, private val random: Random = Random.Default,
    extra: Set<Track> = emptySet(), last: Track = Track.MAIN, skipsSinging: Boolean = false,
) {
    private val main = all.filter { it.exercise.track == Track.MAIN && !it.exercise.optional && !(skipsTapping && it.exercise.tapping) }
    private val extraSkills = extra.associateWith { track -> all.filter { it.exercise.track == track && !(skipsTapping && it.exercise.tapping) && !(skipsSinging && it.exercise.singing) && (Track.GUITAR in extra || !it.exercise.needsGuitar) } }
    private val skills = main + extraSkills.values.flatten()

    /**
     * Su questo esercizio si appoggia il livello dopo, e non è ancora al gradino che serve: anche da fermo non si lascia indietro.
     * Chi è già arrivato due livelli più in là non torna indietro se l'abilità cala.
     */
    private val foundation = main.firstOrNull { it.introduced && !it.acquired && it.level < it.exercise.foundation }
        ?.takeIf { base -> main.none { it.introduced && it.exercise.stage > base.exercise.stage + 1 } }

    /** Se intanto il livello dopo era già cominciato, i suoi esercizi aspettano, con i loro progressi. */
    private fun waits(skill: Skill) = foundation != null && !skill.acquired && skill.exercise.track == Track.MAIN && skill.exercise.stage > foundation.exercise.stage

    private val introduced = skills.filter { it.introduced && !waits(it) }
    private val inProgress = introduced.filter { !it.acquired }
    private val due = introduced.filter { it.due != null && it.due <= today }.sortedBy { it.due }

    /**
     * L'ultimo livello aperto: si apre quando in quelli prima tutto è all'ultimo gradino richiesto, o fermo da tre lezioni.
     * Fermi se ne possono lasciare indietro al massimo [LEFT_BEHIND], e mai [foundation]: altrimenti il livello dopo si appoggerebbe sul vuoto.
     */
    private fun openStage(track: List<Skill>, leftBehind: Int = LEFT_BEHIND): Int {
        val missing = track.filterNot { it.introduced && (it.acquired || it.level >= it.exercise.required) }
        return (missing.filterNot { it.introduced && it.stuck && it != foundation } + missing.drop(leftBehind)).minOfOrNull { it.exercise.stage } ?: Int.MAX_VALUE
    }

    /** Le note sulla tastiera arrivano presto: basta riconoscere gli accordi del blues, senza aspettare tutta la prima tappa. I modi aspettano tutto il blues. */
    private fun openExtraStage(track: List<Skill>) = openStage(track).let { stage ->
        if (stage == 9 && track.any { it.exercise == Exercise.BLUES_CHORDS && (it.acquired || it.stuck) }) 10 else stage
    }.let { stage ->
        // Le melodie da immaginare usano tutta la scala. Un livello già raggiunto non si richiude se un'abilità cala.
        if (stage > 22 && track.any { it.exercise.stage == 22 } && openStage(main) <= 4 && main.none { it.exercise.stage == 5 && it.introduced }) 22 else stage
    }

    private fun waitingFor(next: Skill) = inProgress.firstOrNull {
        it.exercise.stage == next.exercise.stage && it.exercise < next.exercise && it.level == 1 && !it.stuck
    }

    /**
     * Prima una novità del secondo gradino ancora da presentare, poi un esercizio mai incontrato, se il precedente ha già superato
     * il primo gradino, poi quello più indietro. Chi è già all'ultimo gradino viene dopo i fermi, tra i quali si fa a turno. Un livello già cominciato si continua anche con più esercizi fermi indietro.
     */
    private fun focus(track: List<Skill>, openStage: Int): Exercise? {
        inProgress.firstOrNull { it in track && it.unheard }?.let { return it.exercise }
        val unknown = track.firstOrNull { !it.introduced }
        val begun = minOf(track.filter { it.introduced }.maxOfOrNull { it.exercise.stage } ?: 0, openStage(track, track.size))
        val waiting = unknown?.let(::waitingFor)
        val next = unknown?.takeIf { waiting == null && it.exercise.stage <= maxOf(openStage, begun) }
        val started = inProgress.filter { it in track }
        return (next ?: waiting ?: started.minWithOrNull(compareBy({ if (it.level >= it.exercise.required) 2 else if (it.stuck) 1 else 0 }, { it.stuck }, { if (it.stuck) it.lessons else 0 }, { it.level.toDouble() / it.exercise.required }, { it.mastery })))?.exercise
    }

    /** Il livello, o la tappa, a cui si è arrivati in ogni percorso acceso. */
    val openStages: Map<Track, Int> = extraSkills.mapValues { (_, track) -> openExtraStage(track) } + (Track.MAIN to openStage(main))

    private val focuses = (extraSkills + (Track.MAIN to main)).mapValues { (track, skills) -> focus(skills, openStages.getValue(track)) }
    private val mainFocus = focuses[Track.MAIN]

    /** I percorsi nell'ordine in cui tocca a loro. */
    private val turns = Track.entries.let { it.drop(last.ordinal + 1) + it.take(last.ordinal + 1) }

    /** Il percorso facoltativo a cui tocca nella sessione quotidiana: uno acceso, con qualcosa da imparare o da ripassare. */
    val extraTrack: Track? = turns.firstOrNull { track -> track in extra && (focuses[track] != null || introduced.any { it.exercise.track == track }) }

    /** Il suo esercizio da imparare. */
    val extraFocus = focuses[extraTrack]

    /** Vero quando negli otto livelli non resta niente da imparare. */
    val pathFinished = mainFocus == null

    /**
     * Un esercizio degli otto livelli ancora da imparare quando il percorso è già finito, perché è stato aggiunto dopo: lo insegna la sessione.
     * La prima volta passa davanti ai percorsi facoltativi, poi si dà il turno con loro.
     */
    val newcomer: Exercise? = main.firstOrNull { !it.introduced || it.added }
        ?.takeIf { !it.introduced || extraTrack == null || last != Track.MAIN }?.exercise

    /** L'esercizio al centro della lezione, o null quando tutto è acquisito. */
    val focus: Exercise? = turns.firstNotNullOfOrNull { focuses[it] }

    /** Le quattro domande di [extraTrack] nella sessione quotidiana, con l'ascolto se l'esercizio è nuovo. Nessuna senza percorsi facoltativi. Prima di loro viene [newcomer]. */
    fun extraSteps(): List<Step> {
        if (newcomer != null) {
            val met = skills.first { it.exercise == newcomer }.introduced
            return (if (met) listOf(GuidedListening(newcomer)) + List(3) { Ask(TODAY, newcomer) } else novelty(newcomer)) + Ask(TODAY, newcomer)
        }
        val track = extraTrack ?: return emptyList()
        val phase = when (track) { Track.GUITAR -> GUITAR; Track.RHYTHM -> RHYTHM; Track.INNER_EAR -> INNER_EAR; else -> LOOPS }
        val known = (due + introduced.shuffled(random)).filter { it.exercise.track == track }.map { it.exercise }.distinct()
        val focus = extraFocus ?: return ask(phase, repeating(known, 4))
        return novelty(focus) + Ask(phase, known.firstOrNull { it != focus } ?: focus)
    }

    /** Ripasso, esercizio di oggi con ascolto e aiuti se è nuovo, poi domande miste senza aiuti: 12 domande. */
    fun lesson(): List<Step> {
        val focus = focus ?: return ask(REVIEW, reviews(null)) + ask(MIXED, mixed(9, pool(null), null))
        val reviews = reviews(focus)
        // Alla prima lezione non c'è niente da ripassare: si incontrano due esercizi.
        val second = if (reviews.isEmpty()) skills.map { it.exercise }.first { it != focus } else null
        return ask(REVIEW, reviews) + novelty(focus) + second?.let(::novelty).orEmpty() +
            ask(MIXED, mixed(6, if (second != null) listOf(focus, second) else pool(focus), focus))
    }

    private fun ask(phase: Words, exercises: List<Exercise>) = exercises.map { Ask(phase, it) }

    /**
     * Al primo gradino si ascoltano degli esempi e si risponde con gli aiuti. Dopo gli aiuti spariscono,
     * tranne quando arriva un grado nuovo: il 3 in «Che numero è?», il 4 in «Da 1 a 5», il 7 in «Da 1 a 7», il IV in «Quale accordo è?»,
     * e allo stesso modo i gradi, gli accordi e le case nuove dei livelli 7 e 8. Fino ad allora le altre domande restano al primo gradino.
     * Con gli intervalli, i modi, gli accordi nuovi dei giri e «Componi con le pause» resta l'ascolto a ogni gradino, ma dal secondo si risponde da soli.
     * Chi è fermo riascolta gli esempi di qualsiasi esercizio.
     */
    private fun novelty(exercise: Exercise): List<Step> {
        val skill = skills.first { it.exercise == exercise }
        val (_, level, introduced) = skill
        if (level > 1 && !(level == 2 && exercise.newAtTwo)) {
            return listOfNotNull(GuidedListening(exercise).takeIf { exercise.listensAtEveryLevel || skill.stuck }) + explain(exercise, skill.explained) + List(3) { Ask(TODAY, exercise) }
        }
        return study(exercise, introduced) + GuidedListening(exercise) + explain(exercise, skill.explained) + List(3) { Ask("Novità" en "New", exercise, aidVisible = hasAid(exercise)) }
    }

    /** Prima i ripassi in scadenza, poi gli ultimi errori, poi il resto. */
    private fun reviews(focus: Exercise?): List<Exercise> {
        val others = introduced.filter { it.exercise != focus }
        if (others.isEmpty()) return emptyList()
        val ordered = due + others.filter { it.lastWrong }.shuffled(random) + others.shuffled(random)
        return repeating(ordered.map { it.exercise }.filter { it != focus }.distinct(), 3)
    }

    private fun repeating(exercises: List<Exercise>, count: Int) = List(count) { exercises[it % exercises.size] }

    /**
     * Esercizi per le domande miste, i più urgenti per primi: due rimasti indietro, gli altri ancora da salire, poi quelli
     * all'ultimo gradino. Chi è fermo prova anche l'esercizio gemello.
     */
    private fun pool(focus: Exercise?): List<Exercise> {
        val known = introduced.map { it.exercise }
        val (top, climbing) = inProgress.shuffled(random).partition { it.level >= it.exercise.required }
        val (behind, moving) = climbing.filter { it.exercise != focus }.partition { it.stuck }
        val siblings = inProgress.filter { it.stuck }.map { it.exercise.sibling }.filter { it in known }
        val active = (behind.take(LEFT_BEHIND) + moving + behind.drop(LEFT_BEHIND)).map { it.exercise } + siblings + top.map { it.exercise }
        val rest = due.drop(3).map { it.exercise } + introduced.filter { it.acquired }.shuffled(random).map { it.exercise }
        return (listOfNotNull(focus) + active + rest).distinct()
    }

    /**
     * Metà delle domande è sull'esercizio [focus]: in tre lezioni bastano per salire di gradino.
     * «Batti il tempo» dura molto più degli altri, quindi compare meno.
     */
    private fun mixed(count: Int, pool: List<Exercise>, focus: Exercise?): List<Exercise> {
        val times = when {
            focus == null -> 0
            focus != Exercise.TAP -> 3
            else -> if (skills.first { it.exercise == focus }.level == 1) 2 else 1
        }
        val main = List(times) { focus!! }
        val others = pool.filter { it != focus }.take(count - main.size)
        val again = (pool - Exercise.TAP).ifEmpty { pool }.let { all -> (all - setOfNotNull(focus)).ifEmpty { all } }
        return spread(main + others + repeating(again, count - main.size - others.size), random)
    }

    /** Cinque domande miste senza aiuti sugli esercizi già incontrati; nessuna finché non se ne incontra uno. */
    fun challenge(): List<Step> {
        if (introduced.isEmpty()) return emptyList()
        return ask(CHALLENGE, mixed(5, introduced.shuffled(random).map { it.exercise }, null))
    }

    /** Il primo livello non ancora completo: è quello che il test può far saltare. Null quando tutto è acquisito. */
    val testStage: Int? = main.filter { !it.acquired }.minOfOrNull { it.exercise.stage }

    /**
     * Dodici domande miste su un livello, da porre all'ultimo gradino richiesto. «Batti il tempo» compare una volta sola,
     * perché dura molto; le domande in più vanno agli esercizi in cui è più difficile indovinare a caso.
     * Dal livello 2 al 4 si comincia ascoltando i gradi, perché chi sa già la musica può non conoscere questi nomi.
     * Nei livelli 6 e 7 si ascoltano gli accordi, nell'8 le note fuori scala. I nomi degli intervalli invece sono quelli di sempre.
     * Prima delle domande si dice che cosa fare, a chi non l'ha ancora letto.
     */
    fun test(stage: Int): List<Step> {
        val exercises = main.map { it.exercise }.filter { it.stage == stage }
        val tapping = exercises.filter { it == Exercise.TAP }
        val others = (exercises - Exercise.TAP).shuffled(random).sortedBy { Option.of(it) != null }
        val questions = ask("Test, livello $stage" en "Test, level $stage", spread(tapping + repeating(others, TEST_QUESTIONS - tapping.size), random))
        val names = when (stage) {
            2 -> Exercise.NUMBER
            3 -> Exercise.DEGREES
            4 -> Exercise.SCALE_DEGREES
            6 -> Exercise.CHORDS
            7 -> Exercise.COLOR_CHORDS
            8 -> Exercise.CHROMATIC
            else -> null
        }
        val tasks = main.filter { it.exercise.stage == stage }.flatMap { explain(it.exercise, it.explained) }.distinct()
        return listOfNotNull(names?.let(::GuidedListening)) + tasks + questions
    }

    companion object {
        const val TEST_QUESTIONS = 12

        /** Risposte giuste che bastano per saltare un livello. */
        const val TEST_PASS = 10

        val REVIEW = "Ripasso" en "Review"
        val TODAY = "Esercizio di oggi" en "Today’s exercise"
        val MIXED = "Domande miste" en "Mixed questions"
        val CHALLENGE = "Sfida del giorno" en "Daily challenge"
        val GUITAR = "Percorso chitarra" en "Guitar path"
        val RHYTHM = "Percorso ritmo" en "Rhythm path"
        val LOOPS = "Giri di accordi" en "Chord loops"
        val INNER_EAR = "Orecchio interiore" en "Inner ear"

        /** Le domande che un errore precedente non può sostituire. */
        private val KEPT_PHASES = setOf(REVIEW, TODAY, SessionPlan.REAL)

        /** Quanti esercizi fermi si possono lasciare indietro aprendo un livello nuovo. */
        const val LEFT_BEHIND = 2

        /** Sulla tastiera l'aiuto sono i numeri, che ai primi gradini ci sono sempre. */
        fun hasAid(exercise: Exercise) = exercise !in setOf(
            Exercise.REBUILD, Exercise.SING, Exercise.DEGREE_MELODY, Exercise.SCALE_MELODY, Exercise.MINOR_MELODY, Exercise.FIND_NOTE, Exercise.LICK,
            Exercise.MAJOR_NOTE, Exercise.MAJOR_LICK, Exercise.MODE_NOTE, Exercise.MODE_PHRASE, Exercise.POWER_CHORDS,
            Exercise.SING_DEGREE, Exercise.CONTINUE,
        )

        /** La teoria arriva una volta sola, quando si incontra l'esercizio; poi si rilegge dal Percorso. */
        private fun study(exercise: Exercise, introduced: Boolean): List<Step> =
            listOfNotNull(Topic.introducing(exercise)?.takeIf { !introduced }?.let(::Study))

        /** Che cosa fare nell'esercizio, una volta sola. */
        private fun explain(exercise: Exercise, explained: Boolean): List<Step> =
            listOfNotNull(Topic.explaining(exercise)?.takeIf { !explained }?.let(::Study))

        /** Un solo esercizio. Al primo gradino le prime tre domande hanno l'aiuto visibile. */
        fun practice(exercise: Exercise, level: Int, introduced: Boolean, unheard: Boolean = false, explained: Boolean = introduced): List<Step> {
            val count = if (exercise == Exercise.TAP || exercise.singing) 5 else 10
            val questions = List(count) { i ->
                Ask(exercise.levelWords[level - 1], exercise, aidVisible = level == 1 && i < count / 3 && hasAid(exercise))
            }
            return if (introduced && !unheard && !exercise.listensAtEveryLevel) explain(exercise, explained) + questions
            else study(exercise, introduced) + GuidedListening(exercise) + explain(exercise, explained) + questions
        }

        /**
         * Dopo un errore ripropone una domanda simile più avanti, mai subito.
         * Prende il posto di una domanda senza aiuti, così la lezione non si allunga, ma solo dove l'etichetta resta vera:
         * al posto dello stesso esercizio, tra le domande miste, o sullo stesso tema o percorso. Se non c'è posto torna nei prossimi ripassi.
         */
        fun requeue(steps: List<Step>, mistakeAt: Int, exercise: Exercise, answer: Any): List<Step> {
            fun free(i: Int) = (steps[i] as? Ask)?.let { !it.aidVisible && it.forced == null && it.phase !in KEPT_PHASES } == true
            val label = when (exercise.track) {
                Track.MAIN -> Theme.of(exercise)?.let(SessionPlan::phase)
                Track.GUITAR -> GUITAR
                Track.RHYTHM -> RHYTHM
                Track.LOOPS -> LOOPS
                Track.INNER_EAR -> INNER_EAR
            }
            fun fits(i: Int) = (steps[i] as Ask).let { it.exercise == exercise || it.phase == MIXED || it.phase == label }
            val later = (mistakeAt + 2..steps.lastIndex).filter { free(it) && fits(it) }
            val slot = later.firstOrNull { (steps[it] as Ask).exercise == exercise } ?: later.firstOrNull() ?: return steps
            return steps.toMutableList().also { it[slot] = (it[slot] as Ask).copy(exercise = exercise, forced = answer) }
        }
    }
}
