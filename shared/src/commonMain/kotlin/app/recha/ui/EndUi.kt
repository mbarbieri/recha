package app.recha.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.lesson.AppViewModel
import app.recha.lesson.Curiosity
import app.recha.lesson.EndScreen
import app.recha.lesson.FirstToday
import app.recha.lesson.RhythmOfferScreen
import app.recha.resources.Res
import app.recha.resources.fennec
import app.recha.resources.fennec_felice
import app.recha.resources.fennec_festa_100
import app.recha.resources.fennec_festa_30
import app.recha.resources.fennec_festa_7
import app.recha.text.tr
import org.jetbrains.compose.resources.painterResource

/** La fine di una lezione. In alto c'è una cosa sola: il traguardo di bravura, i giorni di fila da festeggiare o il titolo. */
@Composable
internal fun End(screen: EndScreen, model: AppViewModel) {
    BackHandler(onBack = model::closeEnd)
    ScreenLayout(
        bottom = {
            Column(Modifier.bottomInsetPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp)) {
                PrimaryButton(tr("Fine", "Done"), model::closeEnd)
            }
        },
    ) {
        BoxWithConstraints {
            val height = maxHeight
            Column(
                Modifier.verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val first = screen.firstToday
                val party = first?.takeIf { it.party && screen.milestone == null }
                when {
                    screen.milestone != null -> MilestoneHead(screen)
                    party != null -> PartyHead(party, (height * 0.3f).coerceIn(150.dp, 230.dp))
                    else -> PlainHead(screen, (height * 0.24f).coerceIn(110.dp, 180.dp))
                }
                if (first != null && party == null && !first.back) WeekCard(first)
                Results(screen, withTitle = screen.milestone != null || party != null && !screen.plainTitle)
                first?.let { CuriosityCard(it.curiosity) }
            }
        }
    }
}

/** Dopo il livello 3 il ritmo continua solo nel percorso facoltativo, che altrimenti si trova soltanto nelle Impostazioni. */
@Composable
internal fun RhythmOffer(screen: RhythmOfferScreen, model: AppViewModel) {
    BackHandler { model.answerRhythmOffer(false) }
    ScreenLayout(
        bottom = {
            Column(
                Modifier.bottomInsetPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrimaryButton(tr("Sì, aggiungilo", "Yes, add it"), { model.answerRhythmOffer(true) })
                SecondaryButton(tr("No, grazie", "No, thanks"), { model.answerRhythmOffer(false) }, Modifier.fillMaxWidth())
                Text(
                    tr("Puoi cambiare idea quando vuoi, nelle Impostazioni.", "You can change your mind anytime, in Settings."),
                    style = body(14.sp, Palette.muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(Res.drawable.fennec), mascot(), Modifier.size(170.dp))
            Heading(tr("Vuoi allenare anche il ritmo?", "Want to train rhythm too?"))
            Subtitle(tr("Le lezioni continuano con note e accordi. Per il ritmo c’è un percorso facoltativo.", "The lessons go on with notes and chords. For rhythm there’s an optional path."))
            EndCard {
                ResultRow(
                    Icons.notes, tr("Oltre semiminime e crome", "Beyond quarter and eighth notes"),
                    tr("Pause, note puntate, terzine, sincopi, 3/4 e 6/8.", "Rests, dotted notes, triplets, syncopation, 3/4 and 6/8."),
                )
                when {
                    screen.daily -> ResultRow(Icons.flame, tr("Sempre 5 minuti al giorno", "Still 5 minutes a day"), if (screen.others) tr("Quattro domande della sessione, a turno con gli altri percorsi.", "Four questions of the session, taking turns with the other paths.") else tr("Quattro domande della sessione sono sul ritmo.", "Four questions of the session are about rhythm."))
                    else -> ResultRow(Icons.flame, tr("Sempre una lezione al giorno", "Still one lesson a day"), if (screen.others) tr("A turno con gli altri percorsi.", "Taking turns with the other paths.") else tr("Una volta il percorso normale, una volta il ritmo.", "One from the normal path, then one about rhythm."))
                }
            }
        }
    }
}

@Composable
private fun PlainHead(screen: EndScreen, size: Dp) {
    Image(painterResource(screen.rating?.milestone?.fennec ?: Res.drawable.fennec_felice), mascot(), Modifier.size(size))
    if (screen.firstToday?.back == true) {
        Heading(tr("Bentornato", "Welcome back"))
        Subtitle(screen.title)
    } else {
        Heading(screen.title)
    }
}

@Composable
private fun MilestoneHead(screen: EndScreen) {
    val milestone = screen.milestone!!
    Image(painterResource(milestone.fennec), mascot(), Modifier.size(280.dp))
    Text("${milestone.points}", style = display(72.sp, Palette.link))
    Heading(milestone.title)
    Subtitle(milestone.description)
}

@Composable
private fun PartyHead(first: FirstToday, height: Dp) {
    val hundred = first.streak >= 100
    val image = if (hundred) Res.drawable.fennec_festa_100 else if (first.streak == 30) Res.drawable.fennec_festa_30 else Res.drawable.fennec_festa_7
    val light = Palette.target
    Image(
        painterResource(image), tr("Il fennec in festa", "The fennec celebrating"),
        // Il disegno è largo 360 e alto 270; il cerchio di luce sta dietro al fennec.
        Modifier.size(height * 4 / 3, height).drawBehind { if (hundred) drawCircle(light, size.height * 109 / 270, Offset(size.width / 2, size.height * 160 / 270)) },
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics(mergeDescendants = true) { heading() }) {
        Text("${first.streak}", style = display(72.sp, Palette.link).copy(lineHeight = 66.sp))
        Text(tr("giorni di fila", "days in a row"), style = display(30.sp))
    }
    Subtitle(
        when {
            hundred -> tr("Il fennec si è vestito a festa.", "The fennec dressed up for the occasion.")
            first.streak == 30 -> tr("Il tuo orecchio se n’è accorto.", "Your ear can tell.")
            else -> tr("La prima settimana è fatta.", "Your first week is done.")
        },
    )
}

private fun mascot() = tr("Il fennec, la mascotte", "The fennec, our mascot")

@Composable
private fun Heading(text: String) = Text(text, style = display(30.sp), textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })

@Composable
private fun Subtitle(text: String) = Text(text, style = body(17.sp, Palette.muted), textAlign = TextAlign.Center)

@Composable
private fun EndCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Palette.card).border(2.dp, Palette.line, shape).padding(16.dp, 13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
private fun WeekCard(first: FirstToday) = EndCard {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.flame, null, Modifier.size(26.dp), tint = Palette.yellowDark)
        Text(
            if (first.streak == 1) tr("Primo giorno di esercizio", "First day of practice") else tr("${first.streak} giorni di fila", "${first.streak} days in a row"),
            style = display(21.sp),
        )
    }
    Row(Modifier.fillMaxWidth()) {
        first.week.forEachIndexed { i, (day, state) -> WeekDay(day, state, i == first.week.lastIndex, Modifier.weight(1f)) }
    }
}

/** Risposte, punti e che cosa è cambiato, in un riquadro solo. [withTitle] quando in alto c'è altro. */
@Composable
private fun Results(screen: EndScreen, withTitle: Boolean) = EndCard {
    if (withTitle) ResultRow(Icons.target, screen.title, null)
    ResultRow(Icons.check, tr("${screen.right} ${if (screen.right == 1) "risposta giusta" else "risposte giuste"} su ${screen.total}", "${screen.right} of ${screen.total} answers correct"), screen.comparison)
    if (screen.milestone == null) screen.rating?.let { ResultRow(Icons.ear, points(it), sinceLastTime(it)) }
    screen.extra?.let { ResultRow(Icons.path, points(it), sinceStart(it)) }
    screen.notes.forEach { ResultRow(Icons.target, it, null) }
}

@Composable
private fun ResultRow(icon: ImageVector, title: String, subtitle: String?) =
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(26.dp), tint = Palette.link)
        Column {
            Text(title, style = body(17.sp, weight = FontWeight.Bold))
            if (subtitle != null) Text(subtitle, style = body(15.sp, Palette.muted))
        }
    }

@Composable
private fun CuriosityCard(curiosity: Curiosity) =
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.target).padding(18.dp, 14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.notes, null, Modifier.size(22.dp), tint = Palette.ink)
            Text(tr("Lo sapevi?", "Did you know?"), style = display(17.sp))
        }
        Text(curiosity.text, style = body(16.sp))
    }
