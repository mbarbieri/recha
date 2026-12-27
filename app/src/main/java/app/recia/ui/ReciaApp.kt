package app.recia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recia.R
import app.recia.exercise.Exercise
import app.recia.lesson.AppViewModel
import app.recia.lesson.EndScreen
import app.recia.lesson.HomeScreen
import app.recia.lesson.LessonScreen

@Composable
fun ReciaApp(model: AppViewModel) {
    when (val screen = model.screen) {
        is HomeScreen -> Home(screen, model)
        is LessonScreen -> Lesson(screen, model)
        is EndScreen -> End(screen, model)
    }
}

private val Exercise.icon
    get() = when (this) {
        Exercise.SHAPE -> Icons.shape
        Exercise.NUMBER -> Icons.home
        Exercise.REBUILD -> Icons.tiles
    }

@Composable
private fun Home(screen: HomeScreen, model: AppViewModel) {
    var chosen by rememberSaveable { mutableStateOf<Exercise?>(null) }
    var credits by rememberSaveable { mutableStateOf(false) }
    ScreenLayout(
        bottom = {
            Column(Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp)) {
                PrimaryButton("Comincia la lezione", model::startLesson)
            }
        },
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.ink).padding(16.dp, 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Palette.yellow),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.home, null, Modifier.size(30.dp), tint = Palette.ink) }
                Column(Modifier.weight(1f)) {
                    Text("Prototipo dei livelli 1 e 2", style = body(14.sp, Color(0xFFC9D3EA)))
                    Text("Suoni e casa", style = display(24.sp, Color.White), modifier = Modifier.semantics { heading() })
                }
                if (screen.streak > 0) {
                    Icon(Icons.flame, null, Modifier.size(24.dp), tint = Palette.yellow)
                    Text(days(screen.streak), style = body(16.sp, Palette.yellow, FontWeight.Bold))
                }
            }
            Image(
                painterResource(R.drawable.fennec), "Il fennec, la mascotte",
                Modifier.size(170.dp).align(Alignment.CenterHorizontally),
            )
            Text(
                "La lezione ha 12 domande e dura circa 5 minuti. Oppure prova un esercizio alla volta.",
                style = body(16.sp, Palette.muted),
            )
            Exercise.entries.forEach { exercise ->
                val level = screen.levels.getValue(exercise)
                InfoCard(
                    exercise.icon, exercise.title, "Gradino $level di ${exercise.levels.size}: ${exercise.levels[level - 1].lowercase()}",
                    onClick = { chosen = exercise },
                )
            }
            TextButton({ credits = true }, Modifier.align(Alignment.CenterHorizontally)) {
                Text("Crediti", style = body(14.sp, Palette.muted, FontWeight.SemiBold))
            }
        }
    }
    chosen?.let { exercise ->
        AlertDialog(
            onDismissRequest = { chosen = null },
            containerColor = Palette.background,
            title = { Text(exercise.title, style = display(24.sp)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dieci domande. Da quale gradino parti?", style = body(16.sp, Palette.muted))
                    exercise.levels.forEachIndexed { i, name ->
                        val current = screen.levels[exercise] == i + 1
                        SecondaryButton(
                            "${i + 1}. $name", { chosen = null; model.startPractice(exercise, i + 1) },
                            Modifier.fillMaxWidth(), edge = if (current) Palette.blue else Palette.line,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton({ chosen = null }) { Text("Annulla", style = display(16.sp, Palette.blue)) }
            },
        )
    }
    if (credits) {
        AlertDialog(
            onDismissRequest = { credits = false },
            containerColor = Palette.background,
            title = { Text("Crediti", style = display(24.sp)) },
            text = {
                Text(
                    "Suoni di pianoforte: Salamander Grand Piano V3 di Alexander Holm, licenza CC BY 3.0 " +
                        "(creativecommons.org/licenses/by/3.0). Le registrazioni sono state accorciate, accordate e portate allo stesso volume.\n\n" +
                        "Caratteri: Fredoka e Figtree, SIL Open Font License 1.1.",
                    style = body(16.sp),
                )
            },
            confirmButton = {
                TextButton({ credits = false }) { Text("Chiudi", style = display(16.sp, Palette.blue)) }
            },
        )
    }
}

private fun days(count: Int) = if (count == 1) "1 giorno" else "$count giorni"

@Composable
private fun InfoCard(icon: ImageVector, title: String, subtitle: String?, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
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
            Icon(icon, null, Modifier.size(28.dp), tint = Palette.blue)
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
            Column(Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 20.dp, top = 8.dp)) {
                PrimaryButton("Fine", model::goHome)
            }
        },
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(R.drawable.fennec_felice), "Il fennec, la mascotte", Modifier.size(200.dp))
            Text(
                screen.title, style = display(30.sp), textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 16.dp).semantics { heading() },
            )
            InfoCard(
                Icons.check, "${screen.right} risposte giuste su ${screen.total}",
                screen.previous?.let { "La volta scorsa erano $it" },
            )
            screen.notes.forEach { InfoCard(Icons.target, it, null) }
            InfoCard(Icons.flame, if (screen.streak == 1) "Primo giorno di esercizio" else "${screen.streak} giorni di fila", null)
        }
    }
}
