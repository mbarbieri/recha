package app.recha.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.resources.Res
import app.recha.resources.fennec
import app.recha.resources.fennec_felice
import app.recha.lesson.AppViewModel
import app.recha.lesson.EndScreen
import app.recha.lesson.Files
import app.recha.lesson.HomeScreen
import app.recha.lesson.LessonScreen
import app.recha.lesson.RatingScreen
import app.recha.lesson.Reading
import app.recha.lesson.SettingsScreen
import app.recha.lesson.Tab
import app.recha.lesson.TheoryScreen
import app.recha.lesson.WelcomeScreen
import app.recha.text.tr
import org.jetbrains.compose.resources.painterResource

@Composable
fun RechaApp(model: AppViewModel, files: Files = Files.none) {
    when (val screen = model.screen) {
        WelcomeScreen -> Welcome(model, files)
        is HomeScreen -> Home(screen, model)
        is SettingsScreen -> Settings(screen, model, files)
        is RatingScreen -> RatingDetail(screen, model)
        is LessonScreen -> (screen.content as? Reading).let { if (it != null) TheoryLesson(it, screen, model) else Lesson(screen, model) }
        is TheoryScreen -> TheoryAgain(screen.reading, model)
        is EndScreen -> End(screen, model)
    }
    ImportDialogs(model)
}

@Composable
private fun Welcome(model: AppViewModel, files: Files) {
    val hint = installHint()
    ScreenLayout(
        bottom = {
            Column(
                Modifier.bottomInsetPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrimaryButton(tr("Parto da zero", "Start from scratch"), model::startFromZero)
                SecondaryButton(tr("So già qualcosa: faccio il test", "I know some already: take the test"), model::startTest, Modifier.fillMaxWidth())
                Text(
                    tr("Il test ha 12 domande per livello e ti fa saltare ciò che sai già.", "The test has 12 questions per level and lets you skip what you already know."),
                    style = body(14.sp, Palette.muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                TextButton(files::import, Modifier.fillMaxWidth()) {
                    Text(tr("Importa i miei progressi", "Import my progress"), style = body(15.sp, Palette.link, FontWeight.SemiBold), textAlign = TextAlign.Center)
                }
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(Res.drawable.fennec), tr("Il fennec, la mascotte", "The fennec, our mascot"), Modifier.size(if (hint == null) 250.dp else 110.dp))
            hint?.let { InfoCard(Icons.home, tr("Usala come un’app", "Use it as an app"), it) }
            Text(
                tr("Impara a riconoscere le note a orecchio", "Learn to recognize notes by ear"), style = display(32.sp), textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                tr("Cinque minuti al giorno, dai primi suoni alla musica vera. Gratis, per sempre.", "Five minutes a day, from your first sounds to real music. Free, forever."),
                style = body(18.sp, Palette.muted), textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Home(screen: HomeScreen, model: AppViewModel) {
    BackHandler(enabled = screen.tab != Tab.PATH) { model.show(Tab.PATH) }
    ScreenLayout(
        bottom = {
            Column {
                Box(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp, top = 8.dp)) {
                    when (screen.tab) {
                        Tab.PATH -> PrimaryButton(if (screen.daily == null) tr("Lezione di oggi, 5 minuti", "Today’s lesson, 5 minutes") else tr("Sessione di oggi, 5 minuti", "Today’s session, 5 minutes"), model::startLesson)
                        Tab.CHALLENGE -> ChallengeButton(screen, model)
                        Tab.PROGRESS -> {}
                    }
                }
                Tabs(screen.tab, model::show)
            }
        },
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // Fuori dallo scorrimento: il Percorso si apre sull'esercizio di oggi, non dall'inizio.
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Recha", style = display(20.sp, Palette.muted), modifier = Modifier.weight(1f))
                IconButton(model::openSettings) { Icon(Icons.gear, tr("Impostazioni", "Settings"), tint = Palette.ink) }
            }
            key(screen.tab) {
                val scroll = rememberScrollState()
                Column(
                    Modifier.weight(1f).verticalScroll(scroll).padding(start = 24.dp, end = 24.dp, top = PATH_TOP, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (screen.tab) {
                        Tab.PATH -> PathTab(screen, model, scroll)
                        Tab.CHALLENGE -> ChallengeTab(screen)
                        Tab.PROGRESS -> ProgressTab(screen, model)
                    }
                }
            }
        }
    }
}

@Composable
private fun Tabs(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Palette.card)
            .drawBehind { drawLine(Palette.line, Offset.Zero, Offset(size.width, 0f), 2.dp.toPx()) }
            .bottomInsetPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            Triple(Tab.PATH, tr("Percorso", "Path"), Icons.path),
            Triple(Tab.CHALLENGE, tr("Sfida", "Challenge"), Icons.target),
            Triple(Tab.PROGRESS, tr("Progressi", "Progress"), Icons.bars),
        ).forEach { (tab, name, icon) ->
            val on = tab == selected
            val color = if (on) Palette.link else Palette.muted
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) Palette.selected else Palette.card)
                    .selectable(on, role = Role.Tab) { onSelect(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, null, Modifier.size(24.dp), tint = color)
                Text(name, style = body(13.sp, color, FontWeight.SemiBold), maxLines = 1)
            }
        }
    }
}

fun days(count: Int) = if (count == 1) tr("1 giorno", "1 day") else tr("$count giorni", "$count days")

@Composable
fun InfoCard(icon: ImageVector, title: String, subtitle: String?, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.card)
            .border(2.dp, Palette.line, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(16.dp, 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onClick != null) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Palette.blue), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(26.dp), tint = Color.White)
            }
        } else {
            Icon(icon, null, Modifier.size(28.dp), tint = Palette.link)
        }
        Column {
            Text(title, style = body(17.sp, weight = FontWeight.Bold))
            if (subtitle != null) Text(subtitle, style = body(15.sp, Palette.muted))
        }
    }
}

@Composable
private fun End(screen: EndScreen, model: AppViewModel) {
    BackHandler(onBack = model::goHome)
    ScreenLayout(
        bottom = {
            Column(Modifier.bottomInsetPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp)) {
                PrimaryButton(tr("Fine", "Done"), model::goHome)
            }
        },
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val milestone = screen.milestone
            val reached = screen.rating?.milestone
            Image(
                painterResource(reached?.fennec ?: Res.drawable.fennec_felice), tr("Il fennec, la mascotte", "The fennec, our mascot"),
                Modifier.size(if (milestone != null) 280.dp else 210.dp),
            )
            if (milestone != null) Text("${milestone.points}", style = display(72.sp, Palette.link))
            Text(
                milestone?.title ?: screen.title, style = display(30.sp), textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = if (milestone != null) 0.dp else 16.dp).semantics { heading() },
            )
            if (milestone != null) {
                Text(milestone.description, style = body(17.sp, Palette.muted), textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 16.dp))
                // Dopo un test o una lezione il titolo dice com'è andata: il traguardo non deve nasconderlo.
                InfoCard(Icons.target, screen.title, null)
            }
            InfoCard(
                Icons.check, tr("${screen.right} risposte giuste su ${screen.total}", "${screen.right} of ${screen.total} answers correct"),
                screen.comparison,
            )
            if (milestone == null) screen.rating?.let { InfoCard(Icons.ear, points(it), sinceLastTime(it)) }
            screen.extra?.let { InfoCard(Icons.path, points(it), sinceStart(it)) }
            screen.notes.forEach { InfoCard(Icons.target, it, null) }
            if (screen.streak != null) {
                InfoCard(Icons.flame, if (screen.streak == 1) tr("Primo giorno di esercizio", "First day of practice") else tr("${screen.streak} giorni di fila", "${screen.streak} days in a row"), tr("Per oggi sei a posto", "You’re all set for today"))
            }
        }
    }
}
