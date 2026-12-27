package app.recia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.recia.music.Degree
import app.recia.music.DegreeNames
import app.recia.music.Figure
import app.recia.music.Rhythm
import app.recia.text.tr

object Icons {
    private fun outline(vararg paths: String, width: Float = 2.2f): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            paths.forEach {
                addPath(
                    addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val close = outline("M6 6l12 12M18 6L6 18")
    val back = outline("M19 12H5", "M11 6l-6 6l6 6")
    val gear = outline(
        "M19 10.9L21.4 10.6L21.4 13.4L19 13.1L17.7 16.1L19.6 17.6L17.6 19.6L16.1 17.7L13.1 19L13.4 21.4L10.6 21.4L10.9 19L7.9 17.7L6.4 19.6L4.4 17.6L6.3 16.1L5 13.1L2.6 13.4L2.6 10.6L5 10.9L6.3 7.9L4.4 6.4L6.4 4.4L7.9 6.3L10.9 5L10.6 2.6L13.4 2.6L13.1 5L16.1 6.3L17.6 4.4L19.6 6.4L17.7 7.9z",
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0", width = 2f,
    )
    val sound = outline("M4 9.5v5h3.5L12 18.5v-13L7.5 9.5z", "M15.5 9a4.2 4.2 0 0 1 0 6", "M18 6.5a8 8 0 0 1 0 11")
    val home = outline("M4 11.5L12 4.5l8 7", "M6.5 10v9.5h11V10")
    val flame = outline("M12 3c1 4 5.5 5.5 5.5 10.5A5.5 5.5 0 0 1 12 20a5.5 5.5 0 0 1-5.5-5.8C6.5 11.5 9 10.5 9 7.5c1.5.6 2 1.6 2.2 2.7C12.3 8.5 12.6 6 12 3z")
    val check = outline("M5 12.5L10 17.5L19.5 7")
    val target = outline("M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0-17 0", "M8.5 12a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0-7 0")
    val shape = outline("M4 18L12 6L20 13", width = 2.8f)
    val path = outline("M5 19L10 12L14 13L19 5", "M4 19a1 1 0 1 0 2 0a1 1 0 1 0-2 0", "M18 5a1 1 0 1 0 2 0a1 1 0 1 0-2 0")
    val bars = outline("M6 18v-4", "M12 18V10", "M18 18V6", width = 2.6f)
    val moon = outline("M19 14.5A7.5 7.5 0 0 1 9.5 5A7.5 7.5 0 1 0 19 14.5z")
    val up = outline("M12 19V5", "M6 11l6-6l6 6", width = 2.8f)
    val down = outline("M12 5v14", "M6 13l6 6l6-6", width = 2.8f)
    val still = outline("M5 12h14", width = 2.8f)
    val equal = outline("M6 9.5h12", "M6 14.5h12", width = 2.8f)
    val notEqual = outline("M6 9.5h12", "M6 14.5h12", "M15.5 5L8.5 19", width = 2.8f)
    val away = outline("M5 12h.1", "M12 12h.1", "M19 12h.1", width = 4f)
    val note = outline("M6 17.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0", "M11 17.5V5l6 2.5")
    val notes = outline("M4 17.5a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0-4.6 0", "M14 15.5a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0-4.6 0", "M8.6 17.5V7l10-2v10.5")
    val metronome = outline("M9 4h6l3.5 16h-13z", "M12 15L17.5 7")
    val tap = outline("M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0", "M12 3v2", "M12 19v2", "M3 12h2", "M19 12h2")
    val step = outline("M4 17h7v-5h9", width = 2.8f)
    val leap = outline("M4 19h6", "M14 6h6", "M7 15C7 9 10 6.5 13 9", width = 2.6f)
    val stairs = outline("M4 19.5h4v-5h4v-4.5h4V5h4", width = 2.6f)
    val scale = outline("M4 20v-3", "M8 20v-6", "M12 20v-9", "M16 20V8", "M20 20V5", width = 2.6f)
    val gap = outline("M4 20v-3", "M8 20v-6", "M16 20V8", "M20 20V5", "M12 20h.1", width = 2.6f)
    val upDown = outline("M8 19V5", "M4 9l4-4l4 4", "M16 5v14", "M12 15l4 4l4-4", width = 2.4f)
    val eighths = outline("M4.5 17.5a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0-4.6 0", "M14 17.5a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0-4.6 0", "M9.1 17.5V6h9.5v11.5")
    val interval = outline("M4 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0", "M15 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0", "M9.5 14.5l5-5")
    val width = outline("M4 5v14", "M20 5v14", "M7.5 12h9", "M10 9.5L7.5 12l2.5 2.5", "M14 9.5l2.5 2.5l-2.5 2.5")
    val together = outline("M6 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0", "M6 10.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0", "M11 18V4l6 2.5")
    val chord = outline("M5 19a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0-4.8 0", "M5 13.5a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0-4.8 0", "M5 8a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0-4.8 0", "M9.8 19V3.5", "M15 8h5", "M15 13.5h5", "M15 19h5")
    val sun = outline("M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0", "M12 3v2", "M12 19v2", "M3 12h2", "M19 12h2", "M5.6 5.6L7 7", "M17 17l1.4 1.4", "M18.4 5.6L17 7", "M7 17l-1.4 1.4")
    val topVoice = outline("M4 8L12 4.5L20 8", "M4 14h.1", "M12 14h.1", "M20 14h.1", "M4 19.5h.1", "M12 19.5h.1", "M20 19.5h.1", width = 2.8f)
    val bassVoice = outline("M4 16L12 19.5L20 16", "M4 10h.1", "M12 10h.1", "M20 10h.1", "M4 4.5h.1", "M12 4.5h.1", "M20 4.5h.1", width = 2.8f)
    val bassRoot = outline("M4 19.5h16", "M8 13.5h8", "M8 8.5h8", "M8 3.5h8", width = 2.6f)
    val bassThird = outline("M4 19.5h16", "M8 13.5h8", "M8 8.5h.1", "M12 8.5h.1", "M16 8.5h.1", "M8 3.5h8", width = 2.6f)
    val bassFifth = outline("M4 19.5h16", "M8 13.5h8", "M8 8.5h8", "M8 3.5h.1", "M12 3.5h.1", "M16 3.5h.1", width = 2.6f)
    val outside = outline("M4 19h5", "M15 19h5", "M10.5 7a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0-4.6 0", "M4 14h5", "M15 14h5", width = 2.4f)
    val sharp = outline("M9.5 4v16", "M14.5 4v16", "M6 10l12-2", "M6 16l12-2", width = 2.4f)
    val move = outline("M3 20v-6l4-3.5l4 3.5v6z", "M13 11l3-3h4.5", "M17.5 5L20.5 8l-3 3")
    val write = outline("M5 19l1-4L16.5 4.5l3 3L9 18z", "M13 20h7")
    val search = outline("M4.5 10.5a6 6 0 1 0 12 0a6 6 0 1 0-12 0", "M15 15l4.5 4.5")
    val question = outline("M8.5 9a3.5 3.5 0 1 1 5 3.2c-1 .5-1.5 1.1-1.5 2.3", "M12 18.5v.1", width = 2.6f)
    val numbers = outline("M5 19v-4h4.5v-4H14V7h5v12z")
    val microphone = outline("M9 7a3 3 0 0 1 6 0v4a3 3 0 0 1-6 0z", "M5.5 11.5a6.5 6.5 0 0 0 13 0", "M12 18v3")
    val guitar = outline("M20 4l-7.5 7.5", "M18 3l3 3", "M12.8 9.2a3 3 0 0 0-4.3-.2c-.9.9-.6 1.9-1.6 2.6c-1 .6-2 .4-2.8 1.3a4.3 4.3 0 0 0 6 6c.9-.8.7-1.8 1.3-2.8c.7-1 1.7-.7 2.6-1.6a3 3 0 0 0-.2-4.3", "M9 15h.1", width = 2f)
    val play = outline("M9 6.5v11l8-5.5z", width = 3f)
    val seventh = outline("M7 5h10l-6 14", width = 2.8f)
    val bars12 = outline("M3.5 5h17v14h-17z", "M3.5 9.7h17", "M3.5 14.4h17", "M7.7 5v14", "M12 5v14", "M16.3 5v14", width = 1.8f)
    val fretboard = outline("M4 6h16", "M4 12h16", "M4 18h16", "M9 4v16", "M15 4v16", width = 1.8f)
    val blue = outline("M4 14h.1", "M12 9.5a2.5 2.5 0 1 0 .1 0", "M20 14h.1", width = 3f)
    val bend = outline("M4 18h5c5 0 6-4 6-12", "M11 9.5L15 5l4 4.5", width = 2.6f)
    val halfBend = outline("M5 16h5c4 0 5-2 5-6", "M11.5 12.5L15 9l3.5 3.5", width = 2.6f)
    val tiles = outline("M4 9h4.5v6H4z", "M10 9h4.5v6H10z", "M16 9h4.5v6H16z")
}

/** Sfondo arrotondato con il bordo inferiore più scuro, come nei mock-up. */
fun Modifier.raised(color: Color, edge: Color, radius: Dp, depth: Dp = 4.dp) = drawBehind {
    val corner = CornerRadius(radius.toPx())
    drawRoundRect(edge, cornerRadius = corner)
    drawRoundRect(color, size = Size(size.width, size.height - depth.toPx()), cornerRadius = corner)
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .raised(if (enabled) Palette.blue else Palette.line, if (enabled) Palette.blueDark else Palette.line, 18.dp)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = display(18.sp, if (enabled) Color.White else Palette.muted), textAlign = TextAlign.Center) }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    edge: Color = Palette.line,
) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(2.dp, edge, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = Palette.ink)
        Text(text, style = display(16.sp), textAlign = TextAlign.Center)
    }
}

@Composable
fun ListenButton(text: String, playing: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Palette.ink)
            .border(4.dp, if (playing) Palette.yellow else Palette.ink, RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.sound, null, Modifier.size(34.dp), tint = Palette.yellow)
        Text(text, style = display(20.sp, Color.White))
    }
}

/** Numero del grado; accanto all'1 c'è una casa. */
@Composable
fun RowScope.DegreeLabel(degree: Degree, size: Int) {
    Text(DegreeNames.current.short(degree), style = display(size.sp))
    if (degree == Degree.ONE) Icon(Icons.home, null, Modifier.size((size * 0.7f).dp), tint = Palette.ink)
}

/**
 * I gradini della scala, alti quanto la nota. Si accende quello che sta suonando.
 * Sono cinque, oppure otto con la casa in cima quando serve il 6 o il 7.
 * Con [onTap] i gradini colorati si possono ascoltare.
 */
@Composable
fun Stairs(degrees: List<Degree>, active: Int?, height: Dp, modifier: Modifier = Modifier, onTap: ((Int) -> Unit)? = null) {
    val whole = degrees.any { it.homeStep == 7 }
    val last = if (whole) 7 else 4
    Row(
        modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.spacedBy(if (whole) 4.dp else 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (step in 0..last) {
            val degree = degrees.firstOrNull { it == Degree.at(step) }
            val shape = if (whole) RoundedCornerShape(10.dp, 10.dp, 5.dp, 5.dp) else RoundedCornerShape(14.dp, 14.dp, 6.dp, 6.dp)
            val label = degree?.let { tr("Ascolta ${DegreeNames.current.withArticle(it)}", "Listen to ${DegreeNames.current.withArticle(it)}") + if (step == 7) tr(" in alto", " up high") else "" }
            Row(
                Modifier
                    .weight(1f)
                    .height(height * (0.32f + 0.68f * step / last))
                    .clip(shape)
                    .background(degree?.color ?: if (active == step) Palette.lineStrong else Palette.line)
                    .border(4.dp, if (active == step) Palette.ink else Color.Transparent, shape)
                    .then(
                        if (degree != null && onTap != null) {
                            Modifier
                                .clickable(role = Role.Button) { onTap(step) }
                                .semantics { contentDescription = label!! }
                        } else {
                            Modifier
                        },
                    )
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                if (degree != null && whole) {
                    // I gradini sono stretti: la casa sta sotto il numero.
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(DegreeNames.current.short(degree), style = display(22.sp), maxLines = 1)
                        if (degree == Degree.ONE) Icon(Icons.home, null, Modifier.size(18.dp), tint = Palette.ink)
                    }
                } else if (degree != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        DegreeLabel(degree, 24)
                    }
                }
            }
        }
    }
}

/**
 * Note come punti alla loro altezza. [heights] va da 0 (in basso) a 1; [active] è la nota che suona.
 * Con [connected] una linea le unisce.
 */
@Composable
fun MelodyLine(
    heights: List<Float>,
    active: Int?,
    modifier: Modifier = Modifier,
    drawnUpTo: Int = heights.lastIndex,
    connected: Boolean = true,
) {
    Box(
        modifier.drawBehind {
            val radius = 8.dp.toPx()
            val margin = 13.dp.toPx()
            val points = heights.mapIndexed { i, h ->
                Offset(
                    margin + (size.width - 2 * margin) * i / heights.lastIndex,
                    size.height - margin - (size.height - 2 * margin) * h,
                )
            }
            val visible = points.take(drawnUpTo + 1)
            if (connected) visible.zipWithNext { a, b -> drawLine(Palette.blue, a, b, 5.dp.toPx(), StrokeCap.Round) }
            visible.forEachIndexed { i, point ->
                if (i == active) {
                    drawCircle(Palette.yellow, radius * 1.4f, point)
                    drawCircle(Palette.ink, radius * 1.4f, point, style = Stroke(3.dp.toPx()))
                } else {
                    drawCircle(Palette.ink, radius, point)
                }
            }
        },
    )
}

/** Una semiminima o due crome unite, disegnate nello spazio disponibile. */
@Composable
fun FigureDrawing(figure: Figure, modifier: Modifier = Modifier, color: Color = Palette.ink) {
    Box(
        modifier.drawBehind {
            val height = minOf(size.height, size.width * 1.1f)
            val top = (size.height - height) / 2
            val headWidth = height * 0.32f
            val headHeight = height * 0.24f
            val stem = height * 0.07f
            val gap = height * 0.5f
            val bottom = top + height - headHeight / 2
            val firstHead = size.width / 2 - gap / 2 * (figure.notes - 1)
            val stems = List(figure.notes) { i ->
                val x = firstHead + gap * i
                rotate(-20f, Offset(x, bottom)) {
                    drawOval(color, Offset(x - headWidth / 2, bottom - headHeight / 2), Size(headWidth, headHeight))
                }
                (x + headWidth / 2 - stem / 2).also { drawLine(color, Offset(it, bottom), Offset(it, top), stem) }
            }
            // La barra unisce le crome.
            if (stems.size > 1) {
                drawRect(color, Offset(stems.first() - stem / 2, top), Size(stems.last() - stems.first() + stem, height * 0.13f))
            }
        },
    )
}

/** Una battuta: un riquadro per battito, con quello che suona acceso. */
@Composable
fun RhythmDrawing(rhythm: Rhythm, active: Int?, modifier: Modifier = Modifier, height: Dp = 60.dp) {
    val label = rhythm.joinToString(", ") { if (it == Figure.QUARTER) tr("una nota", "one note") else tr("due note", "two notes") }
    Row(modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        rhythm.forEachIndexed { i, figure ->
            Box(
                Modifier.weight(1f).height(height).clip(RoundedCornerShape(14.dp))
                    .background(if (i == active) Palette.yellow else Color.Transparent).padding(vertical = 9.dp),
            ) { FigureDrawing(figure, Modifier.fillMaxSize()) }
        }
    }
}

/** I gradi tra cui scegliere, su due righe quando sono più di cinque. */
@Composable
fun DegreeRows(degrees: List<Degree>, spacing: Dp, modifier: Modifier = Modifier, item: @Composable RowScope.(Degree) -> Unit) {
    val perRow = if (degrees.size > 5) (degrees.size + 1) / 2 else degrees.size
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing)) {
        degrees.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
                row.forEach { item(it) }
                // Una riga più corta mantiene la larghezza dei tasti.
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Schermata con contenuto che scorre, se serve, e una parte fissa in basso. */
@Composable
fun ScreenLayout(bottom: @Composable () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Palette.background)) {
        Box(Modifier.weight(1f)) { content() }
        bottom()
    }
}
