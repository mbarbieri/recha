package app.recia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recia.lesson.AppViewModel
import app.recia.lesson.SettingsScreen

/** Ogni interruttore vale appena lo si tocca: non c'è niente da salvare. */
@Composable
fun Settings(screen: SettingsScreen, model: AppViewModel) {
    BackHandler(onBack = model::goHome)
    ScreenLayout(bottom = {}) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(model::goHome) { Icon(Icons.back, "Indietro", tint = Palette.ink) }
                PageTitle("Impostazioni")
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val guitar = screen.guitar
                Section("Chitarra")
                SwitchCard(
                    "Chitarra nelle lezioni",
                    when {
                        !guitar.available -> "Si può accendere quando il livello 6 è completo. Intanto puoi provare gli esercizi in fondo al Percorso."
                        screen.daily -> "Quattro domande sulla chitarra nella sessione di ogni giorno."
                        else -> "Resta una lezione al giorno: una volta il percorso normale, una volta quello per chitarra. Se lo spegni, i progressi restano."
                    },
                    guitar.on, guitar.available, model::setGuitar,
                )
                SwitchCard("Tastiera per mancini", "Specchia i tasti da destra a sinistra.", guitar.leftHanded, true, model::setLeftHanded)
                Section("Ritmo")
                SwitchCard(
                    "Battere il tempo", "Se lo spegni, nelle lezioni gli esercizi da battere sullo schermo diventano domande a cui rispondere.",
                    screen.tapping, true, model::setTapping,
                )
            }
        }
    }
}

@Composable
private fun Section(name: String) =
    Text(name, style = display(20.sp), modifier = Modifier.padding(top = 8.dp).semantics { heading() })

@Composable
private fun SwitchCard(title: String, text: String, on: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Color.White).border(2.dp, Palette.line, shape)
            .toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange).padding(16.dp, 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = body(17.sp, weight = FontWeight.Bold))
            Text(text, style = body(15.sp, Palette.muted))
        }
        Switch(on, null, enabled = enabled, colors = SwitchDefaults.colors(checkedTrackColor = Palette.blue, uncheckedBorderColor = Palette.muted, uncheckedThumbColor = Palette.muted))
    }
}
