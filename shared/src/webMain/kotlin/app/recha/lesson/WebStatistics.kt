package app.recha.lesson

import app.recha.Bridge
import app.recha.exercise.Track

/** Le statistiche di Umami, che si leggono su cloud.umami.is. I nomi degli eventi sono quelli che compaiono lì. */
class WebStatistics : Statistics {
    override fun turn(on: Boolean) = Bridge.setStatistics(on)

    override fun send(event: LessonEvent) = Bridge.sendStatistic(
        if (event.finished) "lezione finita" else "lezione iniziata",
        event.kind,
        event.track?.let(::name).orEmpty(),
        event.stage ?: 0,
    )

    private fun name(track: Track) = when (track) {
        Track.MAIN -> "principale"
        Track.GUITAR -> "chitarra"
        Track.RHYTHM -> "ritmo"
        Track.LOOPS -> "giri di accordi"
        Track.INNER_EAR -> "orecchio interiore"
    }
}
