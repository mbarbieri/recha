package app.recha

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.window.ComposeViewport
import app.recha.audio.WebMicrophone
import app.recha.audio.WebPlayer
import app.recha.lesson.AppViewModel
import app.recha.lesson.Progress
import app.recha.lesson.WebFiles
import app.recha.lesson.WebStatistics
import app.recha.lesson.WebStore
import app.recha.resources.Res
import app.recha.resources.figtree_400
import app.recha.resources.figtree_600
import app.recha.resources.figtree_700
import app.recha.resources.fredoka_600
import app.recha.resources.noto_music
import app.recha.text.Language
import app.recha.ui.DialogHost
import app.recha.ui.Palette
import app.recha.ui.RechaApp
import app.recha.ui.RechaTheme
import app.recha.ui.listenForBack
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.preloadFont

@OptIn(ExperimentalComposeUiApi::class, ExperimentalResourceApi::class)
fun main() {
    val model = AppViewModel(Progress(WebStore()), microphone = WebMicrophone(), statistics = WebStatistics()) { scope -> WebPlayer(scope) }
    val files = WebFiles(model)
    Bridge.arrived()?.let { model.onArrived(it, Bridge::settled) }
    Bridge.onVisible(model::onVisible)
    listenForBack()
    ComposeViewport("app") {
        LaunchedEffect(Language.current) { Bridge.setLanguage(Language.current.code) }
        // Sul web i caratteri arrivano dalla rete: senza aspettarli il testo comparirebbe a pezzi.
        val fonts = listOf(Res.font.fredoka_600, Res.font.figtree_400, Res.font.figtree_600, Res.font.figtree_700).map { preloadFont(it).value }
        // Sul web non ci sono i caratteri del sistema: ♭ e ♯, che i nostri non hanno, vengono da questo.
        val symbols = preloadFont(Res.font.noto_music).value
        val resolver = LocalFontFamilyResolver.current
        val ready by produceState(false, symbols) {
            if (symbols != null) {
                resolver.preload(FontFamily(symbols))
                value = true
            }
        }
        if (ready && null !in fonts) {
            RechaTheme { DialogHost { RechaApp(model, files) } }
            LaunchedEffect(Palette.dark) { Bridge.setDark(Palette.dark) }
            LaunchedEffect(Unit) { Bridge.ready() }
        }
    }
}
