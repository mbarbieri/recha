package app.recha.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

private val LocalDialog = staticCompositionLocalOf<MutableState<(@Composable () -> Unit)?>> { error("Manca DialogHost") }

/**
 * Le finestre di dialogo stanno nella pagina e non in uno strato a parte: con Compose 1.11 sul web, chiuso uno strato,
 * i lettori di schermo non trovano più la schermata sotto.
 */
@Composable
fun DialogHost(content: @Composable () -> Unit) {
    val dialog = remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    CompositionLocalProvider(LocalDialog provides dialog) {
        Box(Modifier.fillMaxSize()) {
            // Finché la finestra è aperta si può leggere e toccare solo quella.
            Box(if (dialog.value == null) Modifier else Modifier.clearAndSetSemantics {}) { content() }
            dialog.value?.invoke()
        }
    }
}

@Composable
actual fun ModalDialog(
    onDismiss: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)?,
) {
    BackHandler(onBack = onDismiss)
    val window = rememberUpdatedState<@Composable () -> Unit> { Window(onDismiss, title, text, confirmButton, dismissButton) }
    val dialog = LocalDialog.current
    DisposableEffect(dialog) {
        dialog.value = { window.value() }
        onDispose { dialog.value = null }
    }
}

@Composable
private fun Window(
    onDismiss: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)?,
) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss).padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            // I tocchi dentro la finestra non la chiudono.
            Modifier.widthIn(280.dp, 560.dp).background(Palette.background, RoundedCornerShape(28.dp)).pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
            }.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            title()
            Box(Modifier.weight(1f, fill = false)) { text() }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End)) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}
