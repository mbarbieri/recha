package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recha.audio.Clip
import app.recha.audio.Playing
import app.recha.exercise.EndingQuestion
import app.recha.exercise.Option
import app.recha.exercise.lastChords
import app.recha.lesson.AppViewModel
import app.recha.lesson.Asking
import app.recha.text.tr

/** Che effetto fa ogni finale: i nomi da soli non bastano. */
private val Option.effect
    get() = when (this) {
        Option.PERFECT -> tr("si chiude", "it closes")
        Option.PLAGAL -> tr("si chiude, più morbida", "it closes, more softly")
        Option.HALF -> tr("aspetta il seguito", "it waits for more")
        else -> tr("va altrove", "it goes elsewhere")
    }

/** Quattro caselle che si accendono con gli accordi, poi i finali: ognuno con il nome, l'effetto e gli ultimi accordi. */
@Composable
internal fun EndingContent(asking: Asking, question: EndingQuestion, playing: Playing?, model: AppViewModel) {
    val answered = asking.feedback != null
    Title(tr("Come finisce?", "How does it end?"))
    Listen(tr("Tonalità e quattro accordi", "Key and four chords"), playing, model)
    val cue = playing?.takeIf { it.clip == Clip.QUESTION }?.cue
    if (answered) ChordChips(question.chords, cue, Modifier.padding(top = 14.dp).fillMaxWidth(), 48.dp, 20.sp)
    else Row(Modifier.padding(top = 14.dp).clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(question.chords.size) { i ->
            val corner = RoundedCornerShape(12.dp)
            Box(
                Modifier.weight(1f).height(48.dp).clip(corner).background(Palette.card).border(3.dp, if (i == cue) Palette.ink else Palette.lineStrong, corner),
                contentAlignment = Alignment.Center,
            ) { if (i == question.chords.lastIndex) Text("?", style = display(20.sp, Palette.muted)) }
        }
    }
    Column(Modifier.padding(top = 14.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        question.options.forEach { option ->
            val corner = RoundedCornerShape(20.dp)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 62.dp).clip(corner)
                    .background(if (option == asking.selection) Palette.selected else Palette.card)
                    .border(3.dp, optionBorder(option, asking, Palette.line), corner)
                    .selectable(option == asking.selection, enabled = !answered, role = Role.RadioButton) { model.select(option) }
                    .padding(start = 18.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(option.label, style = display(19.sp))
                    Text(option.effect, style = body(15.sp, Palette.muted))
                }
                ChordChips(option.lastChords, null, Modifier.width(if (option.lastChords.size == 1) 46.dp else 97.dp), 36.dp, 18.sp)
            }
        }
    }
    if (!answered) AidText(
        if (asking.aidVisible) tr("Dopo gli accordi senti l’1 da solo, la nota di casa: la musica ci era già arrivata?", "After the chords you’ll hear the 1 on its own, the home note: had the music already got there?")
        else tr("Ascolta soprattutto l’ultimo passo.", "Listen above all to the last move."),
    )
}
