package app.recha.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.lesson.DegreeStats
import app.recha.lesson.HomeScreen
import app.recha.lesson.Milestone
import app.recha.lesson.MixUp
import app.recha.lesson.PastRating
import app.recha.lesson.Rating
import app.recha.lesson.Stats
import app.recha.music.Degree
import app.recha.music.DegreeNames
import app.recha.text.joined
import app.recha.text.plusDays
import app.recha.text.short
import app.recha.text.shortMonth
import app.recha.text.tr
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

private val names get() = DegreeNames.current

/** L'andamento del punteggio degli 8 livelli. Non c'è finché non se n'è salvato uno. */
@Composable
internal fun RatingChartCard(screen: HomeScreen) {
    val past = screen.stats.ratings.filter { it.day < screen.today }
    if (screen.stats.ratings.isEmpty()) return
    // L'ultimo punto è il punteggio che si legge in cima alla pagina.
    val points = past + PastRating(screen.today, screen.rating.points)
    val reached = Milestone.entries.mapNotNull { milestone -> points.indexOfFirst { it.points >= milestone.points }.takeIf { it > 0 } }
    Card {
        Text(tr("Il tuo punteggio nel tempo", "Your score over time"), style = display(21.sp))
        RatingChart(points, reached)
        Text(
            if (reached.isEmpty()) {
                tr("Un punto per ogni giorno in cui ti eserciti.", "One dot for each day you practice.")
            } else {
                tr("I pallini gialli sono i traguardi raggiunti.", "The yellow dots are the milestones you’ve reached.")
            } + tr(" Contano solo gli 8 livelli, senza punti extra.", " Only the 8 levels count, without extra points."),
            style = body(15.sp, Palette.muted),
        )
    }
}

/** La linea parte dal primo giorno e arriva a oggi; in alto c'è il prossimo traguardo. [reached] sono i punti in cui se ne è superato uno. */
@Composable
private fun RatingChart(points: List<PastRating>, reached: List<Int>) {
    val measurer = rememberTextMeasurer()
    val small = body(13.sp, Palette.muted, FontWeight.SemiBold)
    val big = display(17.sp)
    val first = points.first()
    val last = points.last()
    // Nei primi giorni la linea occupa solo l'inizio, invece di sembrare un salto.
    val end = maxOf(last.day, first.day.plusDays(13))
    val span = first.day.daysUntil(end)
    val max = points.maxOf { it.points }
    val top = Milestone.entries.firstOrNull { it.points > max }?.points ?: Rating.MAX
    val description = tr("Da ${first.points} punti, ${first.day.short}, a ${last.points} oggi.", "From ${first.points} points on ${first.day.short} to ${last.points} today.")
    val lineColor = Palette.link
    val grid = Palette.lineStrong
    val surface = Palette.card

    Canvas(Modifier.fillMaxWidth().height(184.dp).clearAndSetSemantics { contentDescription = description }) {
        fun text(value: String) = measurer.measure(value, small)
        val gap = 8.dp.toPx()
        val left = text("$top").size.width + gap
        val base = size.height - text("0").size.height - gap
        val number = measurer.measure("${last.points}", big)
        // Vicino al traguardo il numero del punteggio starebbe fuori: la riga più alta gli lascia il posto.
        val ceiling = if (last.points > top * 0.8f) number.size.height + gap else text("0").size.height / 2f
        val start = left + gap
        val right = size.width - gap
        fun x(day: LocalDate) = start + (right - start) * first.day.daysUntil(day) / span
        fun y(value: Int) = base - (base - ceiling) * value / top

        // Le righe dei traguardi, con il numero dove c'è posto.
        var free = Float.NEGATIVE_INFINITY
        for (value in (listOf(0) + Milestone.entries.map { it.points }.filter { it <= top }).reversed()) {
            val at = y(value)
            drawLine(
                grid, Offset(left, at), Offset(size.width, at), (if (value == 0) 2.dp else 1.5.dp).toPx(), StrokeCap.Round,
                if (value == 0) null else PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx())),
            )
            val label = text("$value")
            // Lo zero serve sempre: quello appena sopra gli lascia il posto.
            val fits = value == 0 || at + label.size.height / 2f <= base - label.size.height / 2f
            if (fits && at - label.size.height / 2f >= free) {
                drawText(label, topLeft = Offset(left - gap - label.size.width, at - label.size.height / 2f))
                free = at + label.size.height / 2f
            }
        }

        val spots = points.map { Offset(x(it.day), y(it.points)) }
        val path = Path().apply { spots.forEachIndexed { i, spot -> if (i == 0) moveTo(spot.x, spot.y) else lineTo(spot.x, spot.y) } }
        drawPath(path, lineColor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (points.size < 15) spots.forEach { dot(it, 4.dp, lineColor, surface) }
        reached.forEach { dot(spots[it], 6.dp, Palette.yellow, surface) }
        dot(spots.last(), 6.5.dp, lineColor, surface)

        val spot = spots.last()
        drawText(number, topLeft = Offset((spot.x - number.size.width / 2f).coerceIn(left, size.width - number.size.width), spot.y - number.size.height - gap))

        dates(first.day, last.day, left, spot.x, ::x, ::text, base + gap)
    }
}

private fun DrawScope.dot(center: Offset, radius: Dp, color: Color, surface: Color) {
    drawCircle(surface, (radius + 1.dp).toPx(), center)
    drawCircle(color, (radius - 1.dp).toPx(), center)
}

/** Il primo giorno, «oggi» e in mezzo gli inizi dei mesi che ci stanno. */
private fun DrawScope.dates(first: LocalDate, last: LocalDate, left: Float, todayX: Float, x: (LocalDate) -> Float, text: (String) -> TextLayoutResult, y: Float) {
    val space = 14.dp.toPx()
    val start = text(first.short)
    val today = text(tr("oggi", "today"))
    val todayAt = (todayX - today.size.width / 2f).coerceAtMost(size.width - today.size.width)
    drawText(start, topLeft = Offset(left, y))
    var free = left + start.size.width + space
    if (todayAt < free) return
    drawText(today, topLeft = Offset(todayAt, y))

    val long = first.daysUntil(last) > 300
    val months = generateSequence(LocalDate(first.year, first.month, 1)) { it.plusDays(32).let { next -> LocalDate(next.year, next.month, 1) } }
        .dropWhile { it <= first }.takeWhile { it < last }.toList()
    // Un mese ogni uno, due, tre, sei o dodici: il primo passo con cui le scritte non si toccano.
    val widest = months.maxOfOrNull { text(it.short).size.width } ?: return
    val step = listOf(1, 2, 3, 6, 12).firstOrNull { (x(last) - x(first)) / first.daysUntil(last) * 30 * it >= widest + space } ?: return
    for (month in months.filter { it.month.ordinal % step == 0 }) {
        val label = text(if (!long) month.short else if (month.month.ordinal == 0) "${month.year}" else month.shortMonth)
        val at = x(month) - label.size.width / 2f
        if (at >= free && at + label.size.width + space <= todayAt) {
            drawText(label, topLeft = Offset(at, y))
            free = at + label.size.width + space
        }
    }
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().height(2.dp).background(Palette.line))

/** Sotto la serie in corso: quanto ci si è esercitati finora. */
@Composable
internal fun PracticeNumbers(stats: Stats) {
    Divider()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Number(stats.lessons, if (stats.lessons == 1) tr("lezione fatta", "lesson done") else tr("lezioni fatte", "lessons done"), Modifier.weight(1f))
        Number(stats.days, if (stats.days == 1) tr("giorno di esercizio", "day of practice") else tr("giorni di esercizio", "days of practice"), Modifier.weight(1f))
        Number(stats.longestStreak, tr("serie più lunga", "longest streak"), Modifier.weight(1f))
    }
}

@Composable
private fun Number(value: Int, label: String, modifier: Modifier) =
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = display(28.sp))
        Text(label, style = body(14.sp, Palette.muted), textAlign = TextAlign.Center)
    }

/** Quali gradi si riconoscono meglio e quali si scambiano, dalle domande in cui si riconosce una nota in maggiore. */
@Composable
internal fun DegreesCard(stats: Stats) = Card {
    Text(tr("I gradi della scala", "Scale degrees"), style = display(21.sp))
    if (stats.degrees.isEmpty()) {
        Text(
            tr("Qui vedrai quali gradi riconosci meglio e quali scambi più spesso, dopo qualche risposta.", "After a few answers you’ll see here which degrees you recognize best and which ones you mix up."),
            style = body(15.sp, Palette.muted),
        )
        return@Card
    }
    Row(Modifier.fillMaxWidth()) {
        Degree.entries.forEach { degree -> DegreeColumn(degree, stats.degrees.firstOrNull { it.degree == degree }, Modifier.weight(1f)) }
    }
    Text(
        (listOf(tr("Risposte giuste nelle ultime 20 di ogni grado.", "Correct answers out of the last 20 for each degree.")) + stats.later.map { (stage, degrees) ->
            val list = degrees.map(names::withArticle).joined().replaceFirstChar { it.uppercase() }
            if (degrees.size == 1) tr("$list arriva con il livello $stage.", "$list comes with level $stage.") else tr("$list arrivano con il livello $stage.", "$list come with level $stage.")
        }).joinToString(" "),
        style = body(15.sp, Palette.muted),
    )
    if (stats.mixUps.isNotEmpty()) {
        Divider()
        Text(tr("Quelli che scambi più spesso", "The ones you mix up most"), style = body(16.sp, weight = FontWeight.Bold))
        stats.mixUps.forEach { MixUpRow(it) }
    }
}

@Composable
private fun DegreeColumn(degree: Degree, stats: DegreeStats?, modifier: Modifier) {
    val name = names.withArticle(degree)
    val description = if (stats == null) tr("$name: ancora niente", "$name: nothing yet") else tr("$name: ${stats.right} giuste su ${stats.given.size}", "$name: ${stats.right} correct out of ${stats.given.size}")
    // Le sette colonne sono strette: i numeri non si ingrandiscono con i caratteri del telefono.
    val small = with(LocalDensity.current) { 13.dp.toSp() }
    val large = with(LocalDensity.current) { 16.dp.toSp() }
    Column(modifier.clearAndSetSemantics { contentDescription = description }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.height(122.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Bottom)) {
            if (stats != null) {
                // Finché le risposte sono meno di 20 si legge quante sono.
                val full = stats.given.size == DegreeStats.ANSWERS
                Text(if (full) "${stats.right}" else "${stats.right}/${stats.given.size}", style = display(if (full) large else small), maxLines = 1, softWrap = false)
                Box(Modifier.width(24.dp).height(maxOf(4f, 92f * stats.right / stats.given.size).dp).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(degree.color))
            }
        }
        DegreeTile(degree, known = stats != null)
    }
}

@Composable
private fun DegreeTile(degree: Degree, known: Boolean = true) {
    val shape = RoundedCornerShape(11.dp)
    val dashes = Palette.lineStrong
    Box(
        if (known) {
            Modifier.size(36.dp).clip(shape).background(degree.darkColor)
        } else {
            Modifier.size(36.dp).drawBehind {
                val line = 2.dp.toPx()
                drawRoundRect(
                    dashes, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), CornerRadius(10.dp.toPx()),
                    Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                )
            }
        },
    ) {
        Box(if (known) Modifier.fillMaxWidth().height(33.dp).clip(shape).background(degree.color) else Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Text(names.short(degree), style = display(18.sp, if (known) Palette.onTile else Palette.muted))
        }
    }
}

@Composable
private fun MixUpRow(mixUp: MixUp) = Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
    Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DegreeTile(mixUp.low)
        DegreeTile(mixUp.high)
    }
    Column {
        val low = names.withArticle(mixUp.low)
        val high = names.withArticle(mixUp.high)
        Text(listOf(low, high).joined().replaceFirstChar { it.uppercase() }, style = body(16.sp, weight = FontWeight.Bold))
        Text("$low ${mixUp.low.feel}, $high ${mixUp.high.feel}.".replaceFirstChar { it.uppercase() }, style = body(15.sp, Palette.muted))
    }
}

/** Che effetto fa un grado in maggiore, per distinguerlo da quello con cui lo si scambia. */
private val Degree.feel
    get() = when (this) {
        Degree.ONE -> tr("è a casa", "is home")
        Degree.TWO -> tr("resta sospeso", "hangs in the air")
        Degree.THREE -> tr("è tranquillo", "is calm")
        Degree.FOUR -> tr("vuole scendere", "wants to go down")
        Degree.FIVE -> tr("è fermo e aperto", "is steady and open")
        Degree.SIX -> tr("è dolce, un po’ malinconico", "is sweet and a little wistful")
        Degree.SEVEN -> tr("vuole salire a casa", "wants to go up home")
    }
