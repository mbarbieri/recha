package app.recha.lesson

import app.recha.exercise.Track

/** Statistiche anonime sull'uso dell'app. Mai risposte, punteggi o progressi: solo che cosa si apre e quando. */
interface Statistics {
    /** Spente non inviano niente. */
    fun turn(on: Boolean)

    fun send(event: LessonEvent)
}

/** L'inizio o la fine di una lezione. [stage] c'è solo se la lezione riguarda un livello preciso del percorso normale. */
data class LessonEvent(val finished: Boolean, val kind: String, val track: Track?, val stage: Int?)
