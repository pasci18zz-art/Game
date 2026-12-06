package de.deepcontainer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SceneEvent { NONE, FLICKER, CRITTER, CLOCK, GLOW, MESSAGE, WINK, GEAR }

/** Werkstatt-Hintergrund: Wand, Regale, Lampe, Werkbank, Maschinen-Silhouetten und seltene Ereignisse. */
@Composable
fun WorkshopScene(modifier: Modifier, time: Float, event: SceneEvent, eventT: Float, accent: Color) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1522), Color(0xFF0B1120), Color(0xFF090D16))))
        // Wandpaneele
        var x = 0f
        while (x < w) { drawLine(Color(0x0DFFFFFF), Offset(x, 0f), Offset(x, h * 0.72f), 1f); x += w / 9 }
        // Regale links/rechts
        for (side in 0..1) {
            val sx = if (side == 0) w * 0.04f else w * 0.76f
            for (row in 0..2) {
                val y = h * (0.18f + row * 0.17f)
                drawRect(Color(0xFF2A2F3A), Offset(sx, y), Size(w * 0.2f, h * 0.012f))
                for (k in 0 until 5) {
                    val bx = sx + w * 0.012f + k * w * 0.037f
                    val seed = (row * 7 + k * 3 + side * 11)
                    val bh = h * (0.03f + (seed % 4) * 0.012f)
                    val col = listOf(Color(0xFF334155), Color(0xFF3F3A36), Color(0xFF1E3A3A), Color(0xFF3B2F4A), Color(0xFF4A3A28))[seed % 5]
                    if (seed % 3 == 0) drawCircle(col, bh * 0.45f, Offset(bx + w * 0.012f, y - bh * 0.45f))
                    else drawRoundRect(col, Offset(bx, y - bh), Size(w * 0.024f, bh), CornerRadius(3f))
                    if (seed % 5 == 2) drawCircle(accent.copy(alpha = 0.25f + 0.2f * sin(time * 1.3f + seed)), 2.5f, Offset(bx + w * 0.012f, y - bh * 0.6f))
                }
            }
        }
        // Hängelampe mit warmem Lichtkegel (flackert bei Ereignis)
        val flick = if (event == SceneEvent.FLICKER) (if (sin(eventT * 40f) > 0f) 0.15f else 1f) else 1f
        val lx = w * 0.5f
        drawLine(Color(0xFF1F2937), Offset(lx, 0f), Offset(lx, h * 0.08f), 2f)
        val cone = Path().apply { moveTo(lx - w * 0.03f, h * 0.1f); lineTo(lx + w * 0.03f, h * 0.1f); lineTo(lx + w * 0.26f, h * 0.78f); lineTo(lx - w * 0.26f, h * 0.78f); close() }
        drawPath(cone, Brush.verticalGradient(listOf(Color(0x33FFD08A).copy(alpha = 0.2f * flick), Color.Transparent), startY = h * 0.1f, endY = h * 0.78f))
        drawArc(Color(0xFF374151), 180f, 180f, true, Offset(lx - w * 0.035f, h * 0.06f), Size(w * 0.07f, h * 0.08f))
        drawCircle(Color(0xFFFFD08A).copy(alpha = 0.9f * flick), h * 0.012f, Offset(lx, h * 0.1f))
        // Werkbank
        val by = h * 0.78f
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3A2A1E), Color(0xFF22180F)), startY = by, endY = h), Offset(0f, by), Size(w, h - by))
        drawRect(Color(0xFF4B3626), Offset(0f, by), Size(w, h * 0.012f))
        // Kaffeetasse und Werkzeuge
        drawRoundRect(Color(0xFFE5E7EB).copy(alpha = 0.8f), Offset(w * 0.12f, by - h * 0.05f), Size(w * 0.025f, h * 0.05f), CornerRadius(4f))
        drawArc(Color(0xFFE5E7EB).copy(alpha = 0.8f), -90f, 180f, false, Offset(w * 0.137f, by - h * 0.042f), Size(w * 0.015f, h * 0.025f), style = Stroke(3f))
        for (i in 0..2) drawLine(Color(0x55FFFFFF), Offset(w * 0.13f + i * 4f, by - h * 0.06f - sin(time * 2 + i) * 3f), Offset(w * 0.13f + i * 4f + sin(time + i) * 3f, by - h * 0.09f), 1.5f)
        drawRect(Color(0xFF64748B), Offset(w * 0.82f, by - h * 0.012f), Size(w * 0.08f, h * 0.012f))
        // Maschinen-Silhouetten mit Zahnrad
        val gx = w * 0.92f; val gy = h * 0.66f
        rotate(time * (if (event == SceneEvent.GEAR) -240f else 25f), Offset(gx, gy)) {
            drawCircle(Color(0xFF334155), h * 0.05f, Offset(gx, gy))
            for (i in 0 until 8) { val a = i * PI.toFloat() / 4; drawRect(Color(0xFF334155), Offset(gx + cos(a) * h * 0.05f - 5f, gy + sin(a) * h * 0.05f - 5f), Size(10f, 10f)) }
            drawCircle(Color(0xFF0F172A), h * 0.018f, Offset(gx, gy))
        }
        // Wanduhr (zeigt bei Ereignis 04:17)
        val ux = w * 0.08f; val uy = h * 0.08f
        drawRoundRect(Color(0xFF111827), Offset(ux - w * 0.04f, uy - h * 0.025f), Size(w * 0.08f, h * 0.05f), CornerRadius(6f))
        if (event == SceneEvent.CLOCK) {
            drawRoundRect(Color(0xFFF43F5E).copy(alpha = 0.6f + 0.4f * sin(eventT * 8)), Offset(ux - w * 0.04f, uy - h * 0.025f), Size(w * 0.08f, h * 0.05f), CornerRadius(6f), style = Stroke(2f))
        }
        // Ereignisse
        when (event) {
            SceneEvent.CRITTER -> {
                val px = w * (0.05f + eventT / 6f * 0.25f); val py = h * 0.35f - h * 0.012f
                drawOval(Color(0xFF9CA3AF), Offset(px, py - h * 0.018f), Size(w * 0.02f, h * 0.018f))
                drawCircle(Color(0xFF9CA3AF), h * 0.008f, Offset(px + w * 0.021f, py - h * 0.012f))
                drawLine(Color(0xFF9CA3AF), Offset(px, py - h * 0.008f), Offset(px - w * 0.012f, py - h * 0.014f + sin(eventT * 12) * 3f), 1.5f)
            }
            SceneEvent.GLOW -> drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.35f * sin(eventT / 3f * PI.toFloat()).coerceAtLeast(0f)), Color.Transparent), Offset(w / 2, h * 0.5f), w * 0.4f), w * 0.4f, Offset(w / 2, h * 0.5f))
            else -> Unit
        }
        // Staubpartikel im Licht
        for (i in 0 until 18) {
            val px = lx + sin(i * 12.3f + time * 0.15f) * w * 0.18f
            val py = h * 0.15f + ((i * 0.137f + time * 0.012f * (1 + i % 3)) % 1f) * h * 0.6f
            drawCircle(Color(0xFFFFE5B4).copy(alpha = 0.18f * flick), 1.2f + (i % 3), Offset(px, py))
        }
    }
}
