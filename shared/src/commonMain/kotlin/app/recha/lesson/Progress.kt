package app.recha.lesson

import app.recha.exercise.Exercise
import app.recha.exercise.Track
import app.recha.music.Degree
import app.recha.text.Language
import app.recha.text.LanguageChoice
import app.recha.text.currentDay
import app.recha.text.minusDays
import app.recha.text.plusDays
import kotlin.random.Random
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

enum class LevelChange { UP, DOWN, ACQUIRED }

/** Come sta andando un esercizio. [mastery] conta le risposte giuste tra le ultime 20 all'ultimo gradino richiesto. */
data class Skill(
    val exercise: Exercise,
    val level: Int,
    val introduced: Boolean,
    val mastery: Int,
    val acquired: Boolean,
    /** Giorno del prossimo ripasso, solo per le abilità acquisite. */
    val due: LocalDate?,
    /** Tre lezioni sullo stesso gradino senza salire. */
    val stuck: Boolean,
    val lastWrong: Boolean,
    /** Acquisita con il test iniziale, senza ancora 20 risposte nelle lezioni. */
    val fromTest: Boolean,
    /** L'ultimo giorno in cui si è risposto senza aiuti. */
    val lastHeard: LocalDate? = null,
    /** Oltre il livello a cui si è arrivati: si può provare, ma non cambia niente. */
    val ahead: Boolean = false,
    /** Aggiunto quando il percorso era già finito, e ancora da imparare. */
    val added: Boolean = false,
    /** Salita al secondo gradino, che ha un grado o un accordo nuovo non ancora presentato. */
    val unheard: Boolean = false,
    /** Le lezioni su questo gradino senza salire. */
    val lessons: Int = 0,
    /** Si sono già viste le pagine che dicono che cosa fare, oppure si è già risposto a domande dello stesso tipo. */
    val explained: Boolean = true,
)

/** Il tema di questa settimana, suggerito dai punti deboli o [chosen] da chi usa l'app. */
data class WeekTheme(val theme: Theme, val chosen: Boolean)

/** A che gradino è un tema, e a quale era quattro settimane fa se c'era già. */
data class ThemeProgress(val step: Int, val before: Int?)

enum class DayState { PRACTISED, REST, EMPTY }

/** Gradini raggiunti, ripassi, giorni di esercizio e risultati, salvati solo sul dispositivo. */
class Progress(private val store: Store, val today: () -> LocalDate = ::currentDay) {

    /** Il livello, o la tappa, a cui si è arrivati in un percorso. Non torna indietro se un'abilità cala. Null finché non si chiama [startStages]. */
    private fun reached(track: Track) = store.getInt("$REACHED${track.name}", -1).takeIf { it >= 0 }

    /** Un esercizio oltre il proprio livello si può provare, ma non si salva e non dà punti: per saltare avanti c'è il test. */
    fun isAhead(exercise: Exercise) = reached(exercise.track).let { it != null && exercise.stage > it }

    /**
     * Fino alla 0.44 una prova valeva come un esercizio cominciato. Le lezioni li presentano in ordine: ciò che viene dopo il primo
     * mai incontrato è solo una prova. Le risposte già salvate restano, e tornano a valere quando ci si arriva.
     */
    fun startStages() = Track.entries.filter { reached(it) == null }.forEach { track ->
        // Chi ha riacceso gli esercizi da battere può non averli mai incontrati.
        val met = Exercise.entries.filter { it.track == track && !it.optional && !it.tapping && !it.singing }.takeWhile(::isMet)
        val stage = if (track == Track.MAIN && pathFinished) track.stages.last else met.lastOrNull()?.stage ?: (track.stages.first - 1)
        store.edit { putInt("$REACHED${track.name}", stage) }
    }

    /** Un percorso è arrivato almeno a [stage]. */
    fun reach(track: Track, stage: Int) {
        val now = reached(track) ?: return
        val next = stage.coerceAtMost(track.stages.last)
        if (next > now) store.edit { putInt("$REACHED${track.name}", next) }
    }

    fun level(exercise: Exercise) = if (isAhead(exercise)) 1 else store.getInt("gradino_${exercise.name}", 1).coerceIn(1, exercise.levels.size)

    fun setLevel(exercise: Exercise, level: Int) = store.edit {
        putInt("gradino_${exercise.name}", level)
        remove("risposte_${exercise.name}")
        remove("lezioni_${exercise.name}")
    }

    /**
     * Chi usa l'app sceglie da che gradino partire. Salire senza aver risposto non deve dare punti:
     * delle risposte giuste restano solo quelle che valgono altrettanto al gradino nuovo.
     */
    fun chooseLevel(exercise: Exercise, level: Int) {
        markHeard(exercise)
        val before = minOf(level(exercise), exercise.required)
        val after = minOf(level, exercise.required)
        val answers = answers(exercise).let { if (after > before) "1".repeat(it.count { right -> right == '1' } * before / after) else it }
        store.edit { putString("ultime_${exercise.name}", answers) }
        setLevel(exercise, level)
    }

    /** Le chiavi «gradino» e «risposte» esistono già nei progressi salvati dalla versione 0.2. */
    private fun isMet(exercise: Exercise) = listOf("incontrato", "gradino", "risposte").any { store.contains("${it}_${exercise.name}") }

    fun skill(exercise: Exercise): Skill {
        if (isAhead(exercise)) return Skill(exercise, 1, introduced = false, mastery = 0, acquired = false, due = null, stuck = false, lastWrong = false, fromTest = false, ahead = true, explained = isExplained(exercise))
        val name = exercise.name
        val due = store.getString("ripasso_$name", null)?.let(LocalDate::parse)
        val history = history(exercise)
        return Skill(
            exercise = exercise,
            level = level(exercise),
            introduced = isMet(exercise),
            mastery = history.count { it.second },
            acquired = due != null,
            due = due,
            stuck = due == null && store.getInt("lezioni_$name", 0) >= STUCK_LESSONS,
            lastWrong = store.getString("risposte_$name", "")!!.endsWith("0"),
            fromTest = due != null && store.getBoolean("dal_test_$name", false) && history.size < MASTERY_WINDOW,
            lastHeard = store.getString("sentito_$name", null)?.let(LocalDate::parse),
            unheard = isUnheard(exercise),
            lessons = store.getInt("lezioni_$name", 0),
            added = due == null && store.getBoolean("aggiunto_$name", false),
            explained = isExplained(exercise),
        )
    }

    /**
     * Chi è salito con una versione precedente ha già risposto al secondo gradino, e quindi conosce la novità.
     * A percorso finito non c'è più una lezione che la presenti.
     */
    private fun isUnheard(exercise: Exercise) = exercise.newAtTwo && level(exercise) == 2 && !store.getBoolean("presentato_${exercise.name}", false) &&
        store.getString("risposte_${exercise.name}", "")!!.isEmpty() && !(exercise.track == Track.MAIN && pathFinished)

    private fun isExplained(exercise: Exercise) =
        Topic.explaining(exercise).let { topic -> topic == null || store.getBoolean("spiegato_${topic.name}", false) || topic.explains.any { if (topic.alsoBegun) store.contains("ripasso_${it.name}") else isMet(it) } }

    /** Si sono viste, o saltate, le pagine che dicono che cosa fare. Vale anche nel test e nelle prove. */
    fun markExplained(topic: Topic) {
        if (topic.explains.isNotEmpty()) store.edit { putBoolean("spiegato_${topic.name}", true) }
    }

    /** Si sono ascoltati gli esempi del gradino attuale. */
    fun markHeard(exercise: Exercise) {
        if (exercise.newAtTwo && level(exercise) >= 2) store.edit { putBoolean("presentato_${exercise.name}", true) }
    }

    /** Il gradino delle domande: finché la novità del secondo non è stata presentata si resta al primo. */
    fun askedLevel(exercise: Exercise) = if (isUnheard(exercise)) 1 else level(exercise)

    fun skills() = Exercise.entries.map(::skill)

    /** Il percorso era già finito e la sessione comincia a insegnare questo esercizio. */
    fun markAdded(exercise: Exercise) = store.edit { putBoolean("aggiunto_${exercise.name}", true) }

    /** L'esercizio è stato incontrato, anche solo rispondendo con un aiuto. */
    fun markIntroduced(exercise: Exercise) = store.edit { putBoolean("incontrato_${exercise.name}", true) }

    /**
     * Registra una risposta data senza aiuti al gradino attuale. Si sale con almeno 8 giuste sulle ultime 10,
     * si scende con meno di 6; il cambio arriva appena l'esito è certo.
     * L'abilità è acquisita con 17 giuste su 20 all'ultimo gradino richiesto, in almeno due giorni diversi.
     * Una domanda [asked] a un gradino più basso, prima di presentare la novità di questo, non dice niente sul gradino attuale.
     */
    fun record(exercise: Exercise, correct: Boolean, asked: Int = level(exercise)): LevelChange? {
        val name = exercise.name
        val level = level(exercise)
        // Prima del resto: la prima volta si ricavano dai progressi delle versioni precedenti.
        val answers = answers(exercise)
        store.edit { putString("ultime_$name", (answers + if (correct) "1" else "0").takeLast(Rating.ANSWERS)) }
        if (asked < level) {
            store.edit { putString("sentito_$name", today().toString()) }
            return null
        }
        val recent = (store.getString("risposte_$name", "") + if (correct) "1" else "0").takeLast(WINDOW)
        store.edit { putString("risposte_$name", recent); putString("sentito_$name", today().toString()) }
        val due = skill(exercise).due
        if (due != null) review(exercise, due, correct)

        if (recent.count { it == '0' } > WINDOW - 6 && level > 1) {
            markHeard(exercise)
            setLevel(exercise, level - 1)
            if (level - 1 < exercise.required) store.edit { remove("storico_$name"); remove("ripasso_$name"); remove("intervallo_$name"); remove("dal_test_$name") }
            return LevelChange.DOWN
        }
        if (level < exercise.required) {
            if (recent.count { it == '1' } < 8) return null
            setLevel(exercise, level + 1)
            return LevelChange.UP
        }
        val history = (history(exercise) + (today() to correct)).takeLast(MASTERY_WINDOW)
        store.edit { putString("storico_$name", history.joinToString(",") { (day, right) -> "$day:${if (right) 1 else 0}" }) }
        if (due == null && history.count { it.second } >= MASTERY && history.map { it.first }.toSet().size >= 2) {
            schedule(exercise, 0)
            return LevelChange.ACQUIRED
        }
        return null
    }

    /** Vero da quando tutte le abilità sono state acquisite, anche se poi qualcuna cala: ogni giorno c'è la sessione. */
    var pathFinished: Boolean
        get() = store.getBoolean("percorso_finito", false)
        set(value) = store.edit { putBoolean("percorso_finito", value) }

    /**
     * Registra una risposta della sessione. Se la domanda andava oltre il percorso, un errore non fa perdere l'abilità:
     * la riporta soltanto al ripasso di domani, e non toglie punti di bravura. Un'abilità calata si recupera al suo gradino e non sposta il tema.
     */
    fun recordSession(exercise: Exercise, correct: Boolean, asked: Int = level(exercise)): LevelChange? {
        val theme = Theme.of(exercise) ?: return record(exercise, correct, asked)
        val ladder = ladder(theme)
        val acquired = skill(exercise).acquired
        val change = if (correct || !acquired || ladder.step == 1) {
            record(exercise, correct)
        } else {
            schedule(exercise, 0)
            store.edit { putString("sentito_${exercise.name}", today().toString()) }
            null
        }
        val next = if (acquired) ladder.after(correct) else ladder
        val (right, total) = answers(theme, monday())
        store.edit {
            putString("tema_${theme.name}", "${next.step}/${next.run}")
            putString("settimana_${monday()}_${theme.name}", "${right + if (correct) 1 else 0}/${total + 1}/${next.step}")
        }
        return change
    }

    fun ladder(theme: Theme): Ladder =
        store.getString("tema_${theme.name}", null)?.split("/")?.map(String::toInt)?.let { (step, run) -> Ladder(step, run) } ?: Ladder()

    private fun monday() = today().let { it.minusDays(it.dayOfWeek.ordinal) }

    /** Risposte giuste, risposte totali e ultimo gradino di un tema in una settimana. */
    private fun week(theme: Theme, monday: LocalDate) =
        store.getString("settimana_${monday}_${theme.name}", null)?.split("/")?.map(String::toInt)

    private fun answers(theme: Theme, monday: LocalDate) = week(theme, monday)?.let { it[0] to it[1] } ?: (0 to 0)

    fun themes(): Map<Theme, ThemeProgress> = Theme.entries.associateWith { theme ->
        // Se quella settimana il tema non è uscito vale la settimana prima.
        val before = (4..12).firstNotNullOfOrNull { week(theme, monday().minusDays(7 * it)) }?.get(2)
        ThemeProgress(ladder(theme).step, before)
    }

    /** Il tema suggerito si fissa la prima volta che serve e resta fino a domenica. */
    fun weekTheme(): WeekTheme {
        themeOf(monday())?.let { return WeekTheme(it, store.getBoolean("tema_scelto_${monday()}", false)) }
        return WeekTheme(suggestTheme(), chosen = false).also { suggested -> store.edit { putString("tema_del_${monday()}", suggested.theme.name) } }
    }

    fun chooseTheme(theme: Theme) = store.edit {
        putString("tema_del_${monday()}", theme.name)
        putBoolean("tema_scelto_${monday()}", true)
    }

    private fun themeOf(monday: LocalDate) = store.getString("tema_del_$monday", null)?.let(Theme::valueOf)

    /** Il tema più debole tra quelli che non sono già usciti nelle ultime due settimane. */
    private fun suggestTheme(): Theme {
        val recent = (1..2).mapNotNull { themeOf(monday().minusDays(7 * it)) }
        val fallen = skills().filter { it.exercise.track == Track.MAIN && it.introduced && !it.acquired && !it.exercise.optional && !(skipsTapping && it.exercise.tapping) }.map { Theme.of(it.exercise) }
        fun accuracy(theme: Theme): Double {
            val weeks = (1..4).map { answers(theme, monday().minusDays(7 * it)) }
            val answers = weeks.sumOf { it.second }
            if (answers > 0) return weeks.sumOf { it.first }.toDouble() / answers
            // Alla prima settimana contano le ultime risposte delle lezioni.
            val lessons = Exercise.path.filter { Theme.of(it) == theme }.flatMap(::history)
            return if (lessons.isEmpty()) 1.0 else lessons.count { it.second }.toDouble() / lessons.size
        }
        return (Theme.entries - recent.toSet()).minWith(compareBy({ it !in fallen }, { ladder(it).step }, ::accuracy))
    }

    private fun history(exercise: Exercise): List<Pair<LocalDate, Boolean>> =
        store.getString("storico_${exercise.name}", "")!!.split(",").filter { it.isNotEmpty() }
            .map { LocalDate.parse(it.substringBefore(":")) to it.endsWith("1") }

    /** Un errore riporta al ripasso del giorno dopo; una risposta giusta conta solo se il ripasso è in scadenza. */
    private fun review(exercise: Exercise, due: LocalDate, correct: Boolean) {
        if (!correct) {
            schedule(exercise, 0)
        } else if (due <= today()) {
            schedule(exercise, (store.getInt("intervallo_${exercise.name}", 0) + 1).coerceAtMost(INTERVALS.lastIndex))
        }
    }

    private fun schedule(exercise: Exercise, interval: Int) = store.edit {
        putInt("intervallo_${exercise.name}", interval)
        putString("ripasso_${exercise.name}", today().plusDays(INTERVALS[interval]).toString())
    }

    /**
     * Il test ha dimostrato che questi esercizi si sanno già: diventano abilità acquisite, senza toccare quelle che lo erano.
     * I ripassi partono da domani, due al giorno e nell'ordine dato: chi è passato per fortuna torna indietro da lì.
     */
    fun acquireFromTest(exercises: List<Exercise>) {
        exercises.forEach { reach(it.track, it.stage) }
        exercises.filter { !skill(it).acquired }.forEachIndexed { i, exercise ->
            // Chi era già andato meglio del minimo non perde punti.
            val answers = answers(exercise)
            val better = Rating.share(exercise, level(exercise), answers) > Rating.share(exercise, exercise.required, Rating.PASSED)
            setLevel(exercise, maxOf(level(exercise), exercise.required))
            schedule(exercise, 0)
            store.edit {
                putString("ripasso_${exercise.name}", today().plusDays(1 + i / 2).toString())
                putBoolean("dal_test_${exercise.name}", true)
                putString("ultime_${exercise.name}", if (better) answers else Rating.PASSED)
            }
        }
    }

    /**
     * Le ultime 20 risposte, dalla più vecchia, a qualsiasi gradino. Fino alla 0.24 si salvavano solo quelle al gradino attuale:
     * quelle che mancano a chi è già salito si suppongono come le ha chi supera un esercizio con il minimo.
     */
    private fun answers(exercise: Exercise): String {
        store.getString("ultime_${exercise.name}", null)?.let { return it }
        val known = history(exercise).joinToString("") { if (it.second) "1" else "0" }.ifEmpty { store.getString("risposte_${exercise.name}", "")!! }
        return if (level(exercise) > 1 || skill(exercise).acquired) Rating.PASSED.drop(known.length) + known else known
    }

    private fun points(max: Int, all: List<Exercise>): Int {
        // Chi non può battere il tempo deve poter arrivare comunque al massimo, e così chi non suona la chitarra.
        val exercises = all.filter { !(skipsTapping && it.tapping) && !(skipsSinging && it.singing) }
        return Rating.points(max, exercises.map { if (isAhead(it)) 0.0 else Rating.share(it, level(it), answers(it)) }, exercises.count { !it.needsGuitar })
    }

    /** I punti extra dei percorsi facoltativi accesi o già cominciati: accenderne o spegnerne uno non ne toglie. */
    private fun extras() = (Track.entries - Track.MAIN)
        .associateWith { track -> points(Rating.EXTRA_MAX, Exercise.entries.filter { it.track == track }) }
        .filter { (track, points) -> points > 0 || track in extraTracks }

    private fun ratingDays() = store.keys().filter { it.startsWith(RATING_DAY) && it != MILESTONE }.map { LocalDate.parse(it.removePrefix(RATING_DAY)) }

    /** Il punteggio di bravura. I giorni di pausa non lo cambiano. */
    fun rating(): Rating {
        val stages = Rating.STAGE_POINTS.mapIndexed { i, max -> StageRating(i + 1, points(max, Exercise.path.filter { it.stage == i + 1 }), max) }
        val days = ratingDays()
        fun past(day: LocalDate?) = day?.let { PastRating(it, store.getInt("$RATING_DAY$it", 0)) }
        return Rating(
            today(), stages,
            Milestone.of(maxOf(stages.sumOf { it.points }, store.getInt(MILESTONE, 0))),
            past(days.filter { it < today() }.maxOrNull()),
            past(days.filter { it.daysUntil(today()) in 30..60 }.maxOrNull()),
            extras(),
        )
    }

    /** Salva il punteggio di oggi e restituisce il traguardo se è nuovo. */
    fun saveRating(): Milestone? {
        val points = rating().points
        val before = store.getInt(MILESTONE, 0)
        store.edit { putInt("$RATING_DAY${today()}", points); putInt(MILESTONE, maxOf(before, points)) }
        return Milestone.of(points)?.takeIf { it.points > before }
    }

    /** Chi arriva da una versione senza punteggio ha già i suoi traguardi: non si festeggiano alla prossima lezione. */
    fun startRating() {
        if (!isEmpty() && !store.contains(MILESTONE)) saveRating()
    }

    /** Vero finché non si è scelto da dove partire. Chi ha già dei progressi non vede il benvenuto. */
    fun isNew() = !store.getBoolean("benvenuto_visto", false) && isEmpty()

    fun isEmpty() = days().isEmpty() && skills().none { it.introduced }

    fun summary() = Summary(days().size, skills().count { it.acquired })

    fun backup() = Backup.of(store)

    fun restore(backup: Backup) = backup.restore(store)

    /** Come appena installata, ma restano le scelte del dispositivo. */
    fun reset() = store.edit { (store.keys() - DEVICE).forEach(::remove) }

    fun markWelcomed() = store.edit { putBoolean("benvenuto_visto", true) }

    /** Una lezione finita sull'esercizio senza cambiare gradino. */
    fun countLesson(exercise: Exercise) = store.edit {
        putInt("lezioni_${exercise.name}", store.getInt("lezioni_${exercise.name}", 0) + 1)
    }

    /** Chi non può battere il tempo completa il livello con «A tempo o no?». */
    var skipsTapping: Boolean
        get() = store.getBoolean("senza_battere", false)
        set(value) = store.edit { putBoolean("senza_battere", value) }

    /** Chi non vuole cantare completa il suo percorso con gli altri esercizi. */
    var skipsSinging: Boolean
        get() = store.getBoolean("senza_cantare", false)
        set(value) = store.edit { putBoolean("senza_cantare", value) }

    /** Il percorso chitarra è acceso. Spegnerlo non cancella niente. */
    var guitar: Boolean
        get() = store.getBoolean("chitarra", false)
        set(value) = store.edit { putBoolean("chitarra", value) }

    /** Il percorso ritmo è acceso. Spegnerlo non cancella niente. */
    var rhythm: Boolean
        get() = store.getBoolean("percorso_ritmo", false)
        set(value) = store.edit { putBoolean("percorso_ritmo", value) }

    /** La schermata che propone il percorso ritmo si è già vista: compare una volta sola. */
    var rhythmOffered: Boolean
        get() = store.getBoolean("ritmo_proposto", false)
        set(value) = store.edit { putBoolean("ritmo_proposto", value) }

    /** I giri di accordi sono accesi. Spegnerli non cancella niente. */
    var loops: Boolean
        get() = store.getBoolean("percorso_giri", false)
        set(value) = store.edit { putBoolean("percorso_giri", value) }

    /** Il percorso dell'orecchio interiore è acceso. Spegnerlo non cancella niente. */
    var innerEar: Boolean
        get() = store.getBoolean("percorso_interiore", false)
        set(value) = store.edit { putBoolean("percorso_interiore", value) }

    /** I percorsi facoltativi accesi. */
    val extraTracks
        get() = setOfNotNull(Track.GUITAR.takeIf { guitar }, Track.RHYTHM.takeIf { rhythm }, Track.LOOPS.takeIf { loops }, Track.INNER_EAR.takeIf { innerEar })

    /** Il percorso dell'ultima lezione: la prossima tocca a un altro. Fino alla 0.19 si salvava solo se era quello per chitarra. */
    var lastTrack: Track
        get() = store.getString("ultimo_percorso", null)?.let(Track::valueOf) ?: if (store.getBoolean("ultima_blues", false)) Track.GUITAR else Track.MAIN
        set(value) = store.edit { putString("ultimo_percorso", value.name) }

    /** Tastiera specchiata, per chi suona da mancino. */
    var leftHanded: Boolean
        get() = store.getBoolean("mancino", false)
        set(value) = store.edit { putBoolean("mancino", value) }

    /** La lingua dei testi. Finché non la si sceglie è quella del telefono. */
    var languageChoice: LanguageChoice
        get() = LanguageChoice.valueOf(store.getString(LANGUAGE, LanguageChoice.PHONE.name)!!)
        set(value) = store.edit { putString(LANGUAGE, value.name) }

    /** Tema chiaro o scuro. Finché non lo si sceglie è quello del telefono. */
    var appearance: Appearance
        get() = Appearance.valueOf(store.getString(APPEARANCE, Appearance.PHONE.name)!!)
        set(value) = store.edit { putString(APPEARANCE, value.name) }

    /** Le statistiche anonime si inviano. Chi le spegne non le ritrova accese dopo aver azzerato o importato i progressi. */
    var statistics: Boolean
        get() = store.getBoolean(STATISTICS, true)
        set(value) = store.edit { putBoolean(STATISTICS, value) }

    /** La lingua da usare adesso. */
    fun language(): Language = languageChoice.language ?: Language.of(store.phoneLanguages())

    fun markToday() {
        // Prima di aggiungere oggi: vedi [lessons].
        val lessons = lessons()
        val days = days() + today()
        store.edit {
            putInt(LESSONS, lessons)
            putStringSet("giorni", days.map { it.toString() }.toSet())
        }
    }

    /** Le lezioni finite. Fino alla 0.42 non si contavano: di quelle si sa solo che ce n'è stata circa una per ogni giorno di esercizio. */
    private fun lessons() = store.getInt(LESSONS, days().size)

    /** Una lezione finita, dopo [markToday]. */
    fun countFinished() = store.edit { putInt(LESSONS, lessons() + 1) }

    /** A quale grado si è risposto quando si sentiva [asked]. */
    fun recordDegree(asked: Degree, given: Degree) =
        store.edit { putString("grado_${asked.name}", (store.getString("grado_${asked.name}", "") + (given.step + 1)).takeLast(DegreeStats.ANSWERS)) }

    fun stats(): Stats {
        val given = Degree.entries.map { degree -> DegreeStats(degree, store.getString("grado_${degree.name}", "")!!.map { Degree.at(it.digitToInt() - 1) }) }
            .filter { it.given.isNotEmpty() }
        val known = given.map { it.degree }.toSet()
        return Stats(
            ratingDays().sorted().map { PastRating(it, store.getInt("$RATING_DAY$it", 0)) },
            lessons(), days().size, Stats.longestStreak(days()), given,
            Degree.entries.filter { it !in known && !skill(Stats.first(it)).introduced }.groupBy { Stats.first(it).stage },
        )
    }

    private data class Streak(val count: Int, val rests: Set<LocalDate>)

    /**
     * Si contano i giorni di esercizio all'indietro da oggi. Un giorno saltato non interrompe la serie
     * se il giorno prima ci si era esercitati e se non ce n'è un altro negli stessi sette giorni.
     */
    private fun computeStreak(): Streak {
        val days = days()
        var day = if (today() in days) today() else today().minusDays(1)
        val rests = mutableListOf<LocalDate>()
        var count = 0
        while (true) {
            if (day in days) {
                count++
            } else {
                val allowed = rests.isEmpty() || day.daysUntil(rests.last()) >= 7
                if (!allowed || day.minusDays(1) !in days) break
                rests += day
            }
            day = day.minusDays(1)
        }
        return Streak(count, rests.toSet())
    }

    fun streak() = computeStreak().count

    /** Oggi ricomincia una serie, ma non è la prima volta che ci si esercita. */
    fun isBack() = days().size > 1 && streak() == 1

    fun practisedToday() = today() in days()

    /** Ieri si è saltato: esercitandosi oggi la serie resta intatta. */
    fun canRepair() = !practisedToday() && today().minusDays(1) in computeStreak().rests

    /** Gli ultimi sette giorni, oggi compreso. */
    fun week(): List<Pair<LocalDate, DayState>> {
        val days = days()
        val rests = computeStreak().rests
        return lastWeek().map { day ->
            day to if (day in days) DayState.PRACTISED else if (day in rests) DayState.REST else DayState.EMPTY
        }
    }

    private fun lastWeek() = (6 downTo 0).map { today().minusDays(it) }

    private fun days() = store.getStringSet("giorni", emptySet()).map(LocalDate::parse).toSet()

    /**
     * Una curiosità non ancora letta, se si può legata agli esercizi appena fatti: prima [focus], poi [others], poi lo stesso livello.
     * Finite tutte, si ricomincia.
     */
    fun nextCuriosity(focus: Exercise?, others: Set<Exercise>, random: Random): Curiosity {
        val read = store.getStringSet("curiosita", emptySet())
        val unread = Curiosity.entries.filter { it.name !in read }
        val candidates = unread.ifEmpty { Curiosity.entries }
        val asked = others + listOfNotNull(focus)
        val stages = asked.map { it.stage }.toSet()
        val curiosity = candidates.filter { focus in it.exercises }
            .ifEmpty { candidates.filter { it.exercises.any(asked::contains) } }
            .ifEmpty { candidates.filter { curiosity -> curiosity.exercises.any { it.stage in stages } } }
            .ifEmpty { candidates }
            .random(random)
        store.edit { putStringSet("curiosita", (if (unread.isEmpty()) emptySet() else read) + curiosity.name) }
        return curiosity
    }

    /** Risposte giuste nella sfida di un giorno, o null se non è stata fatta. */
    fun challenge(day: LocalDate): Int? = store.getInt("sfida_$day", -1).takeIf { it >= 0 }

    fun saveChallenge(right: Int) = store.edit { putInt("sfida_${today()}", right) }

    fun challengeWeek(): List<Pair<LocalDate, Int?>> = lastWeek().map { it to challenge(it) }

    /** Restituisce il risultato della volta precedente e salva quello nuovo. */
    fun saveResult(mode: String, right: Int): Int? {
        val previous = store.getInt("risultato_$mode", -1).takeIf { it >= 0 }
        store.edit { putInt("risultato_$mode", right) }
        return previous
    }

    companion object {
        const val LANGUAGE = "lingua"
        const val STATISTICS = "statistiche"
        const val APPEARANCE = "aspetto"

        /** Scelte del dispositivo: non sono progressi, quindi non si esportano, non si importano e non si azzerano. */
        val DEVICE = setOf(LANGUAGE, STATISTICS, APPEARANCE)
        private const val MILESTONE = "bravura_massima"
        private const val REACHED = "arrivato_"
        private const val LESSONS = "lezioni_fatte"
        private const val RATING_DAY = "bravura_"
        val INTERVALS = listOf(1, 3, 7, 14, 30)
        private const val WINDOW = 10
        private const val MASTERY_WINDOW = 20
        private const val MASTERY = 17
        private const val STUCK_LESSONS = 3
    }
}
