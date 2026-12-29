package app.recha.text

import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

fun currentDay() = Clock.System.todayIn(TimeZone.currentSystemDefault())

fun LocalDate.plusDays(days: Int) = plus(days, DateTimeUnit.DAY)
fun LocalDate.minusDays(days: Int) = plusDays(-days)

private val MONTHS = "gen feb mar apr mag giu lug ago set ott nov dic".split(" ").zip("Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec".split(" "))

/** Le prime tre lettere del mese. */
val LocalDate.shortMonth get() = MONTHS[month.ordinal].let { (italian, english) -> tr(italian, english) }

/** «28 dic», «Dec 28» */
val LocalDate.short get() = tr("$day $shortMonth", "$shortMonth $day")

/** Il nome del giorno; le prime tre lettere ne sono l'abbreviazione in entrambe le lingue. */
val DayOfWeek.label
    get() = when (this) {
        DayOfWeek.MONDAY -> tr("lunedì", "Monday")
        DayOfWeek.TUESDAY -> tr("martedì", "Tuesday")
        DayOfWeek.WEDNESDAY -> tr("mercoledì", "Wednesday")
        DayOfWeek.THURSDAY -> tr("giovedì", "Thursday")
        DayOfWeek.FRIDAY -> tr("venerdì", "Friday")
        DayOfWeek.SATURDAY -> tr("sabato", "Saturday")
        DayOfWeek.SUNDAY -> tr("domenica", "Sunday")
    }
