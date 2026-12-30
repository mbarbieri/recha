package app.recha.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import app.recha.lesson.Appearance
import app.recha.music.Chromatic
import app.recha.music.Degree
import app.recha.music.Harmony
import app.recha.resources.Res
import app.recha.resources.figtree_400
import app.recha.resources.figtree_600
import app.recha.resources.figtree_700
import app.recha.resources.fredoka_600
import org.jetbrains.compose.resources.Font

/** I colori nei due temi. Quelli delle note sono gli stessi, perché si imparano. */
object Palette {
    /** Lo decide [RechaTheme]. Quando cambia, le schermate si ridisegnano da sole. */
    var dark by mutableStateOf(false)
        internal set

    private fun pick(light: Long, dark: Long) = Color(if (this.dark) dark else light)

    val ink get() = pick(0xFF17233F, 0xFFEDF1FB)
    val muted get() = pick(0xFF55607A, 0xFFA6B2CE)
    val background get() = pick(0xFFF2F5FC, 0xFF0F172B)
    val card get() = pick(0xFFFFFFFF, 0xFF1A2440)
    val selected get() = pick(0xFFE3EAFD, 0xFF2A3B70)
    /** La fascia del livello e il pulsante per ascoltare: il testo sopra è bianco. */
    val band get() = pick(0xFF17233F, 0xFF2A3966)
    val line get() = pick(0xFFD9E1F0, 0xFF2C3959)
    val lineStrong get() = pick(0xFFC3CEE4, 0xFF46557D)
    /** Il blu dei pulsanti, con il testo bianco sopra. Per scritte e icone c'è [link]. */
    val blue get() = pick(0xFF2F4FDB, 0xFF4A66EA)
    val blueDark get() = pick(0xFF2039A8, 0xFF2C42AE)
    val link get() = pick(0xFF2F4FDB, 0xFFA3B5FF)
    /** Dove la voce è intonata. */
    val target get() = pick(0xFFFFF0D2, 0xFF4A3E22)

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
    /** Testo e icone sopra i colori delle note e il giallo. */
    val onTile = Color(0xFF17233F)

    val goodBackground get() = pick(0xFFD5F2E8, 0xFF12403A)
    val good get() = pick(0xFF0A5748, 0xFF86E3C6)
    val badBackground get() = pick(0xFFFFE4D8, 0xFF4B2419)
    val badLine get() = pick(0xFFF0BBA5, 0xFF80452F)
    val bad get() = pick(0xFF7E2C0D, 0xFFFFB9A0)
    /** I bordi delle risposte sulle tessere colorate: vedi [tileBorder]. */
    val goodOnTile get() = pick(0xFF0A5748, 0xFF4FDDB0)
    val badOnTile get() = pick(0xFF7E2C0D, 0xFFFF7A59)
    /** I bollini sulla tastiera, con il segno bianco sopra. */
    val goodBadge = Color(0xFF0A5748)
    val badBadge = Color(0xFFB23A12)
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
    Palette.dark = Appearance.current.dark ?: isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (Palette.dark) darkColorScheme(
            primary = Palette.blue, onPrimary = Color.White, background = Palette.background, surface = Palette.card, surfaceContainerHighest = Palette.line,
            onSurface = Palette.ink, onBackground = Palette.ink,
        ) else lightColorScheme(
            primary = Palette.blue, background = Palette.background, surface = Palette.card,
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

/** Il colore di un accordo è quello della sua fondamentale, a metà se è fuori dalla scala. */
val Harmony.fill: Brush get() = chromaticRoot?.halves ?: SolidColor(root.color)
