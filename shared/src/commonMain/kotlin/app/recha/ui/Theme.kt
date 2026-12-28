package app.recha.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import app.recha.music.Chromatic
import app.recha.music.Degree
import app.recha.music.Harmony
import app.recha.resources.Res
import app.recha.resources.figtree_400
import app.recha.resources.figtree_600
import app.recha.resources.figtree_700
import app.recha.resources.fredoka_600
import org.jetbrains.compose.resources.Font

object Palette {
    val ink = Color(0xFF17233F)
    val muted = Color(0xFF55607A)
    val background = Color(0xFFF2F5FC)
    val line = Color(0xFFD9E1F0)
    val lineStrong = Color(0xFFC3CEE4)
    val blue = Color(0xFF2F4FDB)
    val blueDark = Color(0xFF2039A8)
    val yellow = Color(0xFFFFB938)
    val yellowDark = Color(0xFFD98A00)
    val coral = Color(0xFFFF8E78)
    val coralDark = Color(0xFFD9604A)
    val mint = Color(0xFF8ADBA6)
    val mintDark = Color(0xFF47A86A)
    val lilac = Color(0xFFC6ABF7)
    val lilacDark = Color(0xFF8F6CD0)
    val sky = Color(0xFF86C9F7)
    val skyDark = Color(0xFF4E9BD0)
    val lime = Color(0xFFCADF6E)
    val limeDark = Color(0xFF8FA62E)
    val pink = Color(0xFFF79FCB)
    val pinkDark = Color(0xFFC75C93)
    val goodBackground = Color(0xFFD5F2E8)
    val good = Color(0xFF0A5748)
    val badBackground = Color(0xFFFFE4D8)
    val badLine = Color(0xFFF0BBA5)
    val bad = Color(0xFF7E2C0D)
}

val Degree.color
    get() = when (this) {
        Degree.ONE -> Palette.yellow
        Degree.TWO -> Palette.mint
        Degree.THREE -> Palette.coral
        Degree.FOUR -> Palette.lilac
        Degree.FIVE -> Palette.sky
        Degree.SIX -> Palette.lime
        Degree.SEVEN -> Palette.pink
    }
val Degree.darkColor
    get() = when (this) {
        Degree.ONE -> Palette.yellowDark
        Degree.TWO -> Palette.mintDark
        Degree.THREE -> Palette.coralDark
        Degree.FOUR -> Palette.lilacDark
        Degree.FIVE -> Palette.skyDark
        Degree.SIX -> Palette.limeDark
        Degree.SEVEN -> Palette.pinkDark
    }

class Fonts(val display: FontFamily, val body: FontFamily)

private val LocalFonts = staticCompositionLocalOf<Fonts> { error("Manca RechaTheme") }

@Composable
private fun fonts(): Fonts {
    val fredoka = Font(Res.font.fredoka_600, FontWeight.SemiBold)
    val normal = Font(Res.font.figtree_400, FontWeight.Normal)
    val semiBold = Font(Res.font.figtree_600, FontWeight.SemiBold)
    val bold = Font(Res.font.figtree_700, FontWeight.Bold)
    return remember(fredoka, normal, semiBold, bold) { Fonts(FontFamily(fredoka), FontFamily(normal, semiBold, bold)) }
}

/** Titoli e pulsanti. A fredoka_600.ttf è stata tolta la crenatura, che avvicinava troppo i numeri romani: «IV» sembrava una N. */
@Composable
fun display(size: TextUnit, color: Color = Palette.ink) =
    TextStyle(fontFamily = LocalFonts.current.display, fontWeight = FontWeight.SemiBold, fontSize = size, lineHeight = size * 1.18, color = color)

/** Testo corrente. */
@Composable
fun body(size: TextUnit = 16.sp, color: Color = Palette.ink, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = LocalFonts.current.body, fontWeight = weight, fontSize = size, lineHeight = size * 1.4, color = color)

@Composable
fun RechaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Palette.blue, background = Palette.background, surface = Color.White,
            onSurface = Palette.ink, onBackground = Palette.ink,
        ),
    ) {
        CompositionLocalProvider(LocalFonts provides fonts()) {
            CompositionLocalProvider(LocalTextStyle provides body(), content = content)
        }
    }
}

/** I colori dei due gradi vicini, metà e metà. */
val Chromatic.halves
    get() = Brush.horizontalGradient(0f to lower.color, 0.5f to lower.color, 0.5f to upper.color, 1f to upper.color)

/** Il colore di un accordo è quello della sua fondamentale. */
val Harmony.fill: Brush get() = chromaticRoot?.halves ?: SolidColor(root.color)
