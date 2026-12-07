package de.deepcontainer.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Animierte Umrandung für neue Funde: umlaufender Lichtstreifen in der Seltenheitsfarbe,
 * pulsierendes Leuchten und aufsteigende Funken. [power] 0..1 steuert die Stärke (höhere Seltenheit = krasser).
 */
@Composable
fun NewAura(color: Color, modifier: Modifier = Modifier, power: Float = 1f, corner: Dp = 16.dp, ring: Dp = 4.dp, content: @Composable BoxScope.() -> Unit) {
    val t by rememberClock(true)
    Box(
        modifier.padding(ring + 2.dp).drawWithContent {
            val rw = ring.toPx()
            val cr = corner.toPx()
            val w = size.width; val h = size.height
            val pulse = 0.5f + 0.5f * sin(t * 5f)
            // äußeres Leuchten (mehrere weiche Ringe)
            for (i in 1..4) {
                val g = rw * (1.5f + i * 2.2f) * (0.8f + 0.4f * power)
                drawRoundRect(
                    color.copy(alpha = (0.18f - i * 0.035f) * (0.6f + 0.4f * pulse) * (0.6f + 0.4f * power)),
                    topLeft = Offset(-g / 2 - rw, -g / 2 - rw), size = Size(w + g + 2 * rw, h + g + 2 * rw),
                    cornerRadius = CornerRadius(cr + g), style = Stroke(g),
                )
            }
            drawContent()
            // umlaufender Lichtstreifen, auf den Rahmen beschnitten
            val outer = RoundRect(-rw, -rw, w + rw, h + rw, CornerRadius(cr + rw))
            val inner = RoundRect(0f, 0f, w, h, CornerRadius(cr))
            val ringPath = Path().apply { fillType = PathFillType.EvenOdd; addRoundRect(outer); addRoundRect(inner) }
            val c = Offset(w / 2, h / 2)
            val rad = hypot(w, h)
            clipPath(ringPath) {
                drawRect(color.copy(alpha = 0.55f), Offset(-rw, -rw), Size(w + 2 * rw, h + 2 * rw))
                rotate(t * (140f + 120f * power), c) {
                    drawCircle(Brush.sweepGradient(listOf(Color.Transparent, color, Color.White, color, Color.Transparent, Color.Transparent, color.copy(alpha = 0.6f), Color.White, Color.Transparent), c), rad, c)
                }
            }
            // Funken
            val n = (8 + 14 * power).toInt()
            for (i in 0 until n) {
                val per = 1.6f + (i % 5) * 0.25f
                val life = ((t + i * 0.37f) % per) / per
                val a = i * 2.39996f
                val r0 = maxOf(w, h) * 0.5f
                val r = r0 + life * (30f + 40f * power)
                val p = c + Offset(cos(a) * r * (w / maxOf(w, h)), sin(a) * r * (h / maxOf(w, h)))
                drawCircle(if (i % 3 == 0) Color.White.copy(alpha = (1 - life) * 0.9f) else color.copy(alpha = (1 - life)), (2.5f + 2f * power) * (1 - life * 0.6f), p)
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}
