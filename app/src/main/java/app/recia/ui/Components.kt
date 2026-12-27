package app.recia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
    val sound = outline("M4 9.5v5h3.5L12 18.5v-13L7.5 9.5z", "M15.5 9a4.2 4.2 0 0 1 0 6", "M18 6.5a8 8 0 0 1 0 11")
    val home = outline("M4 11.5L12 4.5l8 7", "M6.5 10v9.5h11V10")
    val flame = outline("M12 3c1 4 5.5 5.5 5.5 10.5A5.5 5.5 0 0 1 12 20a5.5 5.5 0 0 1-5.5-5.8C6.5 11.5 9 10.5 9 7.5c1.5.6 2 1.6 2.2 2.7C12.3 8.5 12.6 6 12 3z")
    val check = outline("M5 12.5L10 17.5L19.5 7")
    val target = outline("M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0-17 0", "M8.5 12a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0-7 0")
    val shape = outline("M4 18L12 6L20 13", width = 2.8f)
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
 * I primi cinque gradini della scala, alti quanto la nota. Si accende quello che sta suonando.
 * Con [onTap] i gradini colorati si possono ascoltare.
 */
@Composable
fun Stairs(degrees: List<Degree>, active: Int?, height: Dp, modifier: Modifier = Modifier, onTap: ((Degree) -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (step in 0..4) {
            val degree = degrees.firstOrNull { it.step == step }
            val shape = RoundedCornerShape(14.dp, 14.dp, 6.dp, 6.dp)
            val label = degree?.let { "Ascolta ${DegreeNames.current.withArticle(it)}" }
            Row(
                Modifier
                    .weight(1f)
                    .height(height * (0.32f + 0.17f * step))
                    .clip(shape)
                    .background(degree?.color ?: if (active == step) Palette.lineStrong else Palette.line)
                    .border(4.dp, if (active == step) Palette.ink else Color.Transparent, shape)
                    .then(
                        if (degree != null && onTap != null) {
                            Modifier
                                .clickable(role = Role.Button) { onTap(degree) }
                                .semantics { contentDescription = label!! }
                        } else {
                            Modifier
                        },
                    )
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                if (degree != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        DegreeLabel(degree, 24)
                    }
                }
            }
        }
    }
}

/** Una melodia di tre note come linea spezzata. [heights] va da 0 (in basso) a 1; [active] è la nota che suona. */
@Composable
fun MelodyLine(heights: List<Float>, active: Int?, modifier: Modifier = Modifier, drawnUpTo: Int = heights.lastIndex) {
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
            visible.zipWithNext { a, b -> drawLine(Palette.blue, a, b, 5.dp.toPx(), StrokeCap.Round) }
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

/** Schermata con contenuto che scorre, se serve, e una parte fissa in basso. */
@Composable
fun ScreenLayout(bottom: @Composable () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Palette.background)) {
        Box(Modifier.weight(1f)) { content() }
        bottom()
    }
}
