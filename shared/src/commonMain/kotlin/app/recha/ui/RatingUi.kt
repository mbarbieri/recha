package app.recha.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.exercise.Exercise
import app.recha.exercise.Track
import app.recha.lesson.AppViewModel
import app.recha.lesson.Milestone
import app.recha.lesson.Rating
import app.recha.lesson.RatingScreen
import app.recha.lesson.TrackRating
import app.recha.resources.Res
import app.recha.resources.fennec
import app.recha.resources.fennec_100
import app.recha.resources.fennec_1000
import app.recha.resources.fennec_200
import app.recha.resources.fennec_400
import app.recha.resources.fennec_600
import app.recha.resources.fennec_800
import app.recha.text.minusDays
import app.recha.text.tr
import org.jetbrains.compose.resources.painterResource

/** A ogni traguardo il fennec cambia vestiti e chitarra. */
internal val Milestone.fennec
    get() = when (this) {
        Milestone.CURIOUS -> Res.drawable.fennec_100
        Milestone.AWAKE -> Res.drawable.fennec_200
        Milestone.ATTENTIVE -> Res.drawable.fennec_400
        Milestone.GOOD -> Res.drawable.fennec_600
        Milestone.FINE -> Res.drawable.fennec_800
        Milestone.GOLDEN -> Res.drawable.fennec_1000
    }

internal val Milestone.description
    get() = if (this == Milestone.GOLDEN) {
        tr("Hai finito gli 8 livelli e in ogni esercizio le ultime 20 risposte sono giuste.", "You’ve finished all 8 levels, and your last 20 answers in every exercise are correct.")
    } else {
        tr("Hai superato i $points punti di bravura negli 8 livelli. Il fennec ha una chitarra nuova.", "You’ve passed $points skill points in the 8 levels. The fennec has a new guitar.")
    }

/** «850 +100 punti di bravura»: gli extra stanno di fianco, non si sommano. */
internal fun points(rating: Rating): String {
    val points = "${rating.points}" + if (rating.extra > 0) " +${rating.extra}" else ""
    return if (points == "1") tr("1 punto di bravura", "1 skill point") else tr("$points punti di bravura", "$points skill points")
}

/** Il confronto con l'ultimo giorno di esercizio prima di oggi, se c'è. */
internal fun sinceLastTime(rating: Rating): String? {
    val previous = rating.previous ?: return null
    val yesterday = previous.day == rating.today.minusDays(1)
    val change = rating.points - previous.points
    return when {
        change == 0 -> if (yesterday) tr("Come ieri", "Same as yesterday") else tr("Come l’ultima volta", "Same as last time")
        change > 0 -> if (yesterday) tr("$change in più di ieri", "$change more than yesterday") else tr("$change in più dell’ultima volta", "$change more than last time")
        else -> {
            val less = if (yesterday) tr("${-change} in meno di ieri", "${-change} fewer than yesterday") else tr("${-change} in meno dell’ultima volta", "${-change} fewer than last time")
            less + if (change == -1) tr(": lo recuperi con i ripassi", ": reviews will bring it back") else tr(": li recuperi con i ripassi", ": reviews will bring them back")
        }
    }
}

internal fun points(extra: TrackRating) =
    tr("${extra.track.label}: ${extra.points} punti extra su ${Rating.EXTRA_MAX}", "${extra.track.label}: ${extra.points} of ${Rating.EXTRA_MAX} extra points")

internal fun sinceStart(extra: TrackRating): String {
    val change = extra.points - extra.before
    return when {
        change == 0 -> tr("Come prima", "Same as before")
        change > 0 -> tr("$change in più di prima", "$change more than before")
        change == -1 -> tr("1 in meno di prima: lo recuperi con i ripassi", "1 fewer than before: reviews will bring it back")
        else -> tr("${-change} in meno di prima: li recuperi con i ripassi", "${-change} fewer than before: reviews will bring them back")
    }
}

private fun note(rating: Rating): String {
    val next = Milestone.entries.firstOrNull { it.points > rating.points }
    val growth = rating.monthAgo?.let { rating.points - it.points } ?: 0
    return when {
        next == null -> tr("È il punteggio massimo.", "That’s the highest score.")
        growth > 0 -> if (growth == 1) tr("1 punto in più di un mese fa.", "1 point more than a month ago.") else tr("$growth punti in più di un mese fa.", "$growth points more than a month ago.")
        rating.milestone == null -> tr("Il primo traguardo è a ${next.points} punti.", "The first milestone is at ${next.points} points.")
        else -> tr("Il prossimo traguardo è a ${next.points} punti.", "The next milestone is at ${next.points} points.")
    }
}

/** In cima ai Progressi; toccandola si vede da dove vengono i punti. */
@Composable
internal fun RatingCard(rating: Rating, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Palette.card).border(2.dp, Palette.line, shape).clickable(role = Role.Button, onClick = onOpen).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(rating.milestone?.fennec ?: Res.drawable.fennec), null, Modifier.size(104.dp))
            Column(Modifier.weight(1f)) {
                Text(rating.milestone?.title ?: tr("La tua bravura", "Your skill"), style = body(16.sp, weight = FontWeight.Bold))
                Total(rating)
            }
            Icon(Icons.forward, null, Modifier.size(22.dp), tint = Palette.muted)
        }
        MilestoneBar(rating.points, labels = true)
        Text(note(rating), style = body(15.sp, Palette.muted))
    }
}

/** I punti degli 8 livelli e di fianco gli extra. Su uno schermo stretto «su 1000» va a capo intero. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Total(rating: Rating) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("${rating.points}", style = display(46.sp), modifier = Modifier.alignByBaseline())
    if (rating.extra > 0) {
        val description = tr("più ${rating.extra} extra", "plus ${rating.extra} extra")
        Text("+${rating.extra}", style = display(30.sp, Palette.link), modifier = Modifier.alignByBaseline().clearAndSetSemantics { text = AnnotatedString(description) })
    } else {
        Text(tr("su ${Rating.MAX}", "out of ${Rating.MAX}"), style = body(16.sp, Palette.muted), maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline())
    }
}

/** Un tratto per ogni traguardo, lungo quanto i punti che servono. */
@Composable
private fun MilestoneBar(points: Int, labels: Boolean) = Column(Modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val spans = Milestone.entries.mapIndexed { i, milestone -> (if (i == 0) 0 else Milestone.entries[i - 1].points) to milestone.points }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        spans.forEach { (from, to) -> Bar((points - from).toFloat() / (to - from), Modifier.weight((to - from).toFloat())) }
    }
    if (labels) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            spans.forEach { (from, to) ->
                Text("$to", style = body(13.sp, Palette.muted, FontWeight.SemiBold), textAlign = TextAlign.End, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible, modifier = Modifier.weight((to - from).toFloat()))
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, modifier: Modifier) = Box(modifier.height(12.dp).clip(RoundedCornerShape(6.dp)).background(Palette.line)) {
    if (fraction > 0) Box(Modifier.fillMaxWidth(fraction.coerceAtMost(1f)).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(Palette.yellow))
}

@Composable
internal fun RatingDetail(screen: RatingScreen, model: AppViewModel) {
    val rating = screen.rating
    BackHandler(onBack = model::goHome)
    ScreenLayout(bottom = {}) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(model::goHome) { Icon(Icons.back, tr("Indietro", "Back"), tint = Palette.ink) }
                PageTitle(tr("La tua bravura", "Your skill"))
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).bottomInsetPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Card {
                    Column {
                        rating.milestone?.let { Text(it.title, style = body(16.sp, weight = FontWeight.Bold)) }
                        Total(rating)
                    }
                    MilestoneBar(rating.points, labels = false)
                    Milestone.entries.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEach { MilestoneFennec(it, rating.milestone, Modifier.weight(1f)) } }
                    }
                }
                Card {
                    Text(tr("Da dove vengono i punti", "Where the points come from"), style = display(21.sp))
                    rating.stages.forEach { (stage, points, max) -> PointsRow(Exercise.stages[stage - 1], points, max) }
                }
                if (rating.extras.isNotEmpty()) {
                    Card {
                        Text(tr("Punti extra", "Extra points"), style = display(21.sp))
                        rating.extras.forEach { (track, points) -> PointsRow(track.label, points, Rating.EXTRA_MAX) }
                        Text(
                            tr(
                                "Si aggiungono di fianco ai punti degli 8 livelli. Se spegni un percorso, i suoi punti restano.",
                                "They sit next to the points from the 8 levels. If you turn a path off, you keep its points.",
                            ),
                            style = body(15.sp, Palette.muted),
                        )
                    }
                }
                Card {
                    Text(tr("Come si calcola", "How it works"), style = display(21.sp))
                    Text(
                        tr(
                            "Contano la difficoltà che hai raggiunto e le ultime 20 risposte di ogni esercizio. Un errore toglie qualche punto, che poi recuperi. I giorni di pausa non ne tolgono.",
                            "What counts is the stage you’ve reached and your last 20 answers in each exercise. A mistake costs a few points, which you can win back. Days off cost nothing.",
                        ),
                        style = body(15.sp, Palette.muted),
                    )
                }
            }
        }
    }
}

@Composable
private fun PointsRow(name: String, points: Int, max: Int) {
    val color = if (points > 0) Palette.ink else Palette.muted
    Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = body(15.sp, color, FontWeight.SemiBold), modifier = Modifier.weight(1.3f))
        Bar(points.toFloat() / max, Modifier.weight(0.7f))
        Text(tr("$points su $max", "$points of $max"), style = body(14.sp, color, FontWeight.SemiBold), textAlign = TextAlign.End, modifier = Modifier.weight(1.15f))
    }
}

private val Track.label
    get() = when (this) {
        Track.MAIN -> ""
        Track.GUITAR -> tr("Chitarra", "Guitar")
        Track.RHYTHM -> tr("Ritmo", "Rhythm")
        Track.LOOPS -> tr("Giri di accordi", "Chord loops")
        Track.INNER_EAR -> tr("Orecchio interiore", "Inner ear")
    }

@Composable
private fun MilestoneFennec(milestone: Milestone, best: Milestone?, modifier: Modifier) {
    val reached = best != null && milestone <= best
    val description = "${milestone.points}, ${milestone.title}: " + if (reached) tr("raggiunto", "reached") else tr("da raggiungere", "not reached yet")
    Column(modifier.clearAndSetSemantics { contentDescription = description }, horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painterResource(milestone.fennec), null, Modifier.size(94.dp), alpha = if (reached) 1f else 0.38f,
            colorFilter = if (reached) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
        )
        Text("${milestone.points}", style = body(14.sp, if (reached) Palette.ink else Palette.muted, FontWeight.SemiBold))
    }
}
