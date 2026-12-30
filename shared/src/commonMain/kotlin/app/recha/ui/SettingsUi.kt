package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.lesson.AppViewModel
import app.recha.lesson.Appearance
import app.recha.lesson.Files
import app.recha.lesson.SettingsScreen
import app.recha.text.LanguageChoice
import app.recha.text.tr

/** Con più percorsi facoltativi accesi insieme. */
private fun sharedSession(tracks: List<String>) = tr("Quattro domande nella sessione di ogni giorno, a turno: ${tracks.joinToString(", ")}.", "Four questions in each daily session, taking turns: ${tracks.joinToString(", ")}.")
private fun sharedLessons(tracks: List<String>) = tr("Resta una lezione al giorno, a turno: percorso normale, ${tracks.joinToString(", ")}. Se lo spegni, i progressi restano.", "It’s still one lesson a day, taking turns: normal path, ${tracks.joinToString(", ")}. If you turn it off, your progress stays.")

/** Ogni interruttore vale appena lo si tocca: non c'è niente da salvare. */
@Composable
fun Settings(screen: SettingsScreen, model: AppViewModel, files: Files) {
    BackHandler(onBack = model::goHome)
    ScreenLayout(bottom = {}) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(model::goHome) { Icon(Icons.back, tr("Indietro", "Back"), tint = Palette.ink) }
                PageTitle(tr("Impostazioni", "Settings"))
            }
            // Tornando qui dopo un'esportazione si apre in fondo, dove c'è scritto com'è andata.
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState(if (model.exported == null) 0 else Int.MAX_VALUE)).bottomInsetPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val guitar = screen.guitar
                val rhythm = screen.rhythm
                val loops = screen.loops
                val innerEar = screen.innerEar
                // Nell'ordine in cui si danno il turno.
                val tracks = listOfNotNull(
                    tr("chitarra", "guitar").takeIf { guitar.on }, tr("ritmo", "rhythm").takeIf { rhythm.on }, tr("giri di accordi", "chord loops").takeIf { loops.on },
                    tr("orecchio interiore", "inner ear").takeIf { innerEar.on },
                )
                fun shared(on: Boolean) = on && tracks.size > 1
                installHint()?.let { InfoCard(Icons.home, tr("Usala come un’app", "Use it as an app"), it) }
                Section(tr("Lingua", "Language"))
                ChoiceCard(LanguageChoice.entries, screen.language, { it.label }, model::setLanguage)
                Section(tr("Aspetto", "Appearance"))
                ChoiceCard(Appearance.entries, Appearance.current, { it.label }, model::setAppearance)
                Section(tr("Chitarra", "Guitar"))
                SwitchCard(
                    tr("Chitarra nelle lezioni", "Guitar in lessons"),
                    when {
                        !guitar.available -> tr("Si può accendere quando il livello 6 è completo. Intanto puoi provare gli esercizi in fondo al Percorso.", "You can turn it on when level 6 is complete. Meanwhile you can try the exercises at the bottom of the Path.")
                        screen.daily && shared(guitar.on) -> sharedSession(tracks)
                        screen.daily -> tr("Quattro domande sulla chitarra nella sessione di ogni giorno.", "Four guitar questions in each daily session.")
                        shared(guitar.on) -> sharedLessons(tracks)
                        else -> tr("Resta una lezione al giorno: una volta il percorso normale, una volta quello per chitarra. Se lo spegni, i progressi restano.", "It’s still one lesson a day: one from the normal path, then one from the guitar path. If you turn it off, your progress stays.")
                    },
                    guitar.on, guitar.available, model::setGuitar,
                )
                SwitchCard(tr("Tastiera per mancini", "Left-handed fretboard"), tr("Specchia i tasti da destra a sinistra.", "Mirrors the frets from right to left."), guitar.leftHanded, true, model::setLeftHanded)
                Section(tr("Ritmo", "Rhythm"))
                SwitchCard(
                    tr("Percorso ritmo nelle lezioni", "Rhythm path in lessons"),
                    when {
                        !rhythm.available -> tr("Si può accendere quando il livello 3 è completo. Intanto puoi provare gli esercizi in fondo al Percorso.", "You can turn it on when level 3 is complete. Meanwhile you can try the exercises at the bottom of the Path.")
                        screen.daily && shared(rhythm.on) -> sharedSession(tracks)
                        screen.daily -> tr("Quattro domande sul ritmo nella sessione di ogni giorno.", "Four rhythm questions in each daily session.")
                        shared(rhythm.on) -> sharedLessons(tracks)
                        else -> tr("Resta una lezione al giorno: una volta il percorso normale, una volta quello di ritmo. Se lo spegni, i progressi restano.", "It’s still one lesson a day: one from the normal path, then one from the rhythm path. If you turn it off, your progress stays.")
                    },
                    rhythm.on, rhythm.available, model::setRhythm,
                )
                SwitchCard(
                    tr("Battere il tempo", "Tapping the beat"), tr("Se lo spegni, nelle lezioni gli esercizi da battere sullo schermo diventano domande a cui rispondere.", "If you turn it off, exercises you tap on the screen become questions to answer in your lessons."),
                    screen.tapping, true, model::setTapping,
                )
                Section(tr("Giri di accordi", "Chord loops"))
                SwitchCard(
                    tr("Giri di accordi nelle lezioni", "Chord loops in lessons"),
                    when {
                        !loops.available -> tr("Si può accendere quando il livello 7 è completo. Intanto puoi provare gli esercizi in fondo al Percorso.", "You can turn it on when level 7 is complete. Meanwhile you can try the exercises at the bottom of the Path.")
                        screen.daily && shared(loops.on) -> sharedSession(tracks)
                        screen.daily -> tr("Quattro domande sui giri delle canzoni nella sessione di ogni giorno.", "Four questions about song loops in each daily session.")
                        shared(loops.on) -> sharedLessons(tracks)
                        else -> tr("Resta una lezione al giorno: una volta il percorso normale, una volta i giri delle canzoni. Se lo spegni, i progressi restano.", "It’s still one lesson a day: one from the normal path, then one about song loops. If you turn it off, your progress stays.")
                    },
                    loops.on, loops.available, model::setLoops,
                )
                Section(tr("Orecchio interiore", "Inner ear"))
                SwitchCard(
                    tr("Orecchio interiore nelle lezioni", "Inner ear in lessons"),
                    when {
                        !innerEar.available -> tr("Si può accendere quando il livello 3 è completo. Intanto puoi provare gli esercizi in fondo al Percorso.", "You can turn it on when level 3 is complete. Meanwhile you can try the exercises at the bottom of the Path.")
                        screen.daily && shared(innerEar.on) -> sharedSession(tracks)
                        screen.daily -> tr("Quattro domande sull’orecchio interiore nella sessione di ogni giorno.", "Four inner ear questions in each daily session.")
                        shared(innerEar.on) -> sharedLessons(tracks)
                        else -> tr("Resta una lezione al giorno: una volta il percorso normale, una volta questo. Se lo spegni, i progressi restano.", "It’s still one lesson a day: one from the normal path, then one from this one. If you turn it off, your progress stays.")
                    },
                    innerEar.on, innerEar.available, model::setInnerEar,
                )
                SwitchCard(
                    tr("Cantare", "Singing"),
                    tr("Serve il microfono: la voce non viene registrata. Se lo spegni, nelle lezioni «Canta il grado» lascia il posto agli altri esercizi.", "This needs the microphone: your voice isn’t recorded. If you turn it off, “Sing the degree” makes way for the other exercises in your lessons."),
                    screen.singing, true, model::setSinging,
                )
                screen.statistics?.let { on ->
                    Section(tr("Privacy", "Privacy"))
                    SwitchCard(
                        tr("Statistiche anonime", "Anonymous statistics"),
                        tr(
                            "Aiutano a capire quante persone usano Recha e quali lezioni fanno. Non contengono risposte, punteggi o progressi e non usano cookie. Le raccoglie Umami.",
                            "They help show how many people use Recha and which lessons they take. They contain no answers, scores or progress and use no cookies. They’re collected by Umami.",
                        ),
                        on, true, model::setStatistics,
                    )
                }
                Section(tr("I tuoi progressi", "Your progress"))
                ProgressFiles(model, files)
            }
        }
    }
}

@Composable
private fun Section(name: String) =
    Text(name, style = display(20.sp), modifier = Modifier.padding(top = 8.dp).semantics { heading() })

/** I nomi delle lingue restano nella loro lingua, così si ritrova sempre la propria. */
private val LanguageChoice.label get() = when (this) {
    LanguageChoice.PHONE -> tr("Come il telefono", "Same as phone")
    LanguageChoice.ITALIAN -> "Italiano"
    LanguageChoice.ENGLISH -> "English"
}

private val Appearance.label get() = when (this) {
    Appearance.PHONE -> tr("Come il telefono", "Same as phone")
    Appearance.LIGHT -> tr("Chiaro", "Light")
    Appearance.DARK -> tr("Scuro", "Dark")
}

@Composable
private fun <T> ChoiceCard(choices: List<T>, selected: T, label: (T) -> String, onChoose: (T) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Palette.card).border(2.dp, Palette.line, shape).selectableGroup()) {
        choices.forEach { choice ->
            Row(
                Modifier.fillMaxWidth().selectable(choice == selected, role = Role.RadioButton) { onChoose(choice) }.padding(16.dp, 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label(choice), style = body(17.sp, weight = FontWeight.Bold), modifier = Modifier.weight(1f))
                RadioButton(choice == selected, null, colors = RadioButtonDefaults.colors(selectedColor = Palette.link, unselectedColor = Palette.muted))
            }
        }
    }
}

@Composable
private fun SwitchCard(title: String, text: String, on: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Palette.card).border(2.dp, Palette.line, shape)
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
