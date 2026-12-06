package de.deepcontainer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import de.deepcontainer.core.ContainerDef
import de.deepcontainer.core.ContainerStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zeichnet einen Container.
 * @param open 0 = geschlossen, 1 = vollständig geöffnet
 * @param shake Ausschlag des Wackelns (0..1)
 * @param burst Lichtblitz beim Öffnen (0..1) in Farbe [burstColor]
 * @param wink Lost-Box-Geheimnis: Auge sichtbar (0..1)
 */
@Composable
fun ContainerArt(def: ContainerDef, modifier: Modifier, time: Float, open: Float = 0f, shake: Float = 0f, burst: Float = 0f, burstColor: Color = Color.White, wink: Float = 0f, locked: Boolean = false) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = minOf(w, h)
        val cx = w / 2; val cy = h * 0.56f
        val accent = c(def.accent); val body = c(def.body); val glow = c(def.glow)
        // Bodenschatten und Aura
        drawOval(Color.Black.copy(alpha = 0.45f), Offset(cx - s * 0.32f, cy + s * 0.3f), Size(s * 0.64f, s * 0.1f))
        drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.22f + 0.08f * sin(time * 1.6f) + burst * 0.5f), Color.Transparent), Offset(cx, cy), s * 0.55f), s * 0.55f, Offset(cx, cy))
        val dx = sin(time * 55f) * shake * s * 0.02f
        val rot = sin(time * 43f) * shake * 4f
        translate(dx, 0f) {
            rotate(rot, Offset(cx, cy + s * 0.25f)) {
                when (def.style) {
                    ContainerStyle.CAN -> drawCan(cx, cy, s, body, accent, open, time)
                    ContainerStyle.BOX -> drawBox(cx, cy, s, body, accent, open, time, wink)
                    ContainerStyle.VAULT -> drawVault(cx, cy, s, body, accent, open, time)
                    ContainerStyle.RELIC -> drawRelic(cx, cy, s, body, accent, open, time)
                    ContainerStyle.ORGANIC -> drawOrganic(cx, cy, s, body, accent, open, time)
                    ContainerStyle.QUANTUM -> drawQuantum(cx, cy, s, body, accent, open, time)
                    ContainerStyle.VOID -> drawVoid(cx, cy, s, body, accent, open, time)
                    ContainerStyle.ARCHIVE -> drawArchive(cx, cy, s, body, accent, open, time)
                }
            }
        }
        if (burst > 0f) {
            drawCircle(Brush.radialGradient(listOf(burstColor.copy(alpha = burst), burstColor.copy(alpha = burst * 0.3f), Color.Transparent), Offset(cx, cy - s * 0.1f), s * (0.3f + burst * 0.5f)), s * (0.3f + burst * 0.5f), Offset(cx, cy - s * 0.1f))
            rotate(time * 30f, Offset(cx, cy - s * 0.1f)) {
                for (i in 0 until 12) {
                    val a = i * PI.toFloat() / 6
                    drawLine(burstColor.copy(alpha = burst * 0.5f), Offset(cx, cy - s * 0.1f), Offset(cx + cos(a) * s * burst, cy - s * 0.1f + sin(a) * s * burst), s * 0.02f)
                }
            }
        }
        if (locked) {
            drawRoundRect(Color(0xAA0B0F17), Offset(0f, 0f), size, CornerRadius(s * 0.08f))
            val lx = cx; val ly = cy - s * 0.05f
            drawRoundRect(Color(0xFF94A3B8), Offset(lx - s * 0.08f, ly - s * 0.02f), Size(s * 0.16f, s * 0.13f), CornerRadius(s * 0.02f))
            drawArc(Color(0xFF94A3B8), 180f, 180f, false, Offset(lx - s * 0.055f, ly - s * 0.1f), Size(s * 0.11f, s * 0.16f), style = Stroke(s * 0.018f))
        }
    }
}

private fun DrawScope.drawCan(cx: Float, cy: Float, s: Float, body: Color, accent: Color, open: Float, t: Float) {
    val bw = s * 0.42f; val bh = s * 0.5f
    val top = cy - bh / 2
    drawRoundRect(Brush.horizontalGradient(listOf(body.darken(0.45f), body.lighten(0.25f), body, body.darken(0.5f)), startX = cx - bw / 2, endX = cx + bw / 2), Offset(cx - bw / 2, top), Size(bw, bh), CornerRadius(s * 0.03f))
    for (i in 1..3) { val y = top + bh * i / 4f; drawLine(body.darken(0.35f), Offset(cx - bw / 2, y), Offset(cx + bw / 2, y), s * 0.008f) }
    // Rost und Kratzer
    drawCircle(accent.copy(alpha = 0.55f), s * 0.025f, Offset(cx - bw * 0.3f, top + bh * 0.7f))
    drawCircle(accent.copy(alpha = 0.4f), s * 0.015f, Offset(cx + bw * 0.25f, top + bh * 0.35f))
    drawLine(Color.White.copy(alpha = 0.25f), Offset(cx + bw * 0.1f, top + bh * 0.5f), Offset(cx + bw * 0.3f, top + bh * 0.58f), s * 0.004f)
    // Licht aus dem Inneren
    if (open > 0) drawOval(Brush.radialGradient(listOf(Color(0xFFFFF3C4).copy(alpha = open), Color.Transparent), Offset(cx, top), bw * 0.6f), Offset(cx - bw / 2, top - s * 0.04f), Size(bw, s * 0.08f))
    drawOval(body.darken(0.6f), Offset(cx - bw / 2, top - s * 0.035f), Size(bw, s * 0.07f))
    // Deckel hebt sich und kippt
    val ly = top - s * 0.035f - open * s * 0.22f
    rotate(-open * 35f, Offset(cx + bw / 2, ly + s * 0.035f)) {
        drawOval(Brush.verticalGradient(listOf(body.lighten(0.35f), body.darken(0.2f)), startY = ly, endY = ly + s * 0.07f), Offset(cx - bw / 2, ly), Size(bw, s * 0.07f))
        drawRoundRect(body.lighten(0.5f), Offset(cx - s * 0.04f, ly + s * 0.012f), Size(s * 0.08f, s * 0.03f), CornerRadius(s * 0.015f), style = Stroke(s * 0.008f))
    }
}

private fun DrawScope.drawBox(cx: Float, cy: Float, s: Float, body: Color, accent: Color, open: Float, t: Float, wink: Float) {
    val bw = s * 0.55f; val bh = s * 0.42f
    val top = cy - bh / 2
    if (open > 0) drawRect(Brush.radialGradient(listOf(Color(0xFFFFE6A8).copy(alpha = open * 0.9f), Color.Transparent), Offset(cx, top), bw * 0.6f), Offset(cx - bw / 2, top - s * 0.2f), Size(bw, s * 0.25f))
    // Klappen
    val flap = s * 0.16f
    rotate(-open * 110f, Offset(cx - bw / 2, top)) { drawRect(body.lighten(0.1f), Offset(cx - bw / 2, top - flap * 0.15f), Size(bw / 2, flap * 0.3f)) }
    rotate(open * 110f, Offset(cx + bw / 2, top)) { drawRect(body.darken(0.05f), Offset(cx, top - flap * 0.15f), Size(bw / 2, flap * 0.3f)) }
    drawRect(Brush.verticalGradient(listOf(body.lighten(0.12f), body.darken(0.2f)), startY = top, endY = top + bh), Offset(cx - bw / 2, top), Size(bw, bh))
    // beschädigte Ecke
    val p = Path().apply { moveTo(cx + bw / 2, top + bh); lineTo(cx + bw / 2 - s * 0.06f, top + bh); lineTo(cx + bw / 2, top + bh - s * 0.05f); close() }
    drawPath(p, body.darken(0.45f))
    // Klebeband
    if (open < 0.3f) drawRect(accent.copy(alpha = 0.85f * (1 - open * 3)), Offset(cx - s * 0.04f, top - s * 0.01f), Size(s * 0.08f, bh * 0.45f))
    // Beschriftung (Kritzelei)
    val ly = top + bh * 0.62f
    for (i in 0 until 3) drawLine(Color(0xFF3B2A17).copy(alpha = 0.7f), Offset(cx - bw * 0.35f, ly + i * s * 0.025f), Offset(cx - bw * 0.35f + bw * (0.5f - i * 0.12f), ly + i * s * 0.025f + sin(i + t * 0.2f) * 2f), s * 0.006f)
    drawCircle(Color(0xFF3B2A17).copy(alpha = 0.6f), s * 0.025f, Offset(cx + bw * 0.28f, ly + s * 0.02f), style = Stroke(s * 0.005f))
    if (wink > 0f) {
        val ex = cx + bw * 0.15f; val ey = top + bh * 0.33f
        drawOval(Color.White.copy(alpha = wink), Offset(ex - s * 0.05f, ey - s * 0.025f * wink), Size(s * 0.1f, s * 0.05f * wink))
        drawCircle(Color(0xFF111111).copy(alpha = wink), s * 0.017f, Offset(ex + sin(t * 2) * s * 0.015f, ey))
    }
}

private fun DrawScope.drawVault(cx: Float, cy: Float, s: Float, body: Color, accent: Color, open: Float, t: Float) {
    val bw = s * 0.5f; val bh = s * 0.5f
    val left = cx - bw / 2; val top = cy - bh / 2
    if (open > 0) drawRect(Brush.radialGradient(listOf(accent.copy(alpha = open), Color.Transparent), Offset(cx, cy), bw * 0.5f), Offset(left, top), Size(bw, bh))
    val gap = open * bw * 0.32f
    for (side in listOf(-1, 1)) {
        val x = if (side < 0) left - gap else cx + gap
        drawRoundRect(Brush.verticalGradient(listOf(body.lighten(0.15f), body.darken(0.3f))), Offset(x, top), Size(bw / 2, bh), CornerRadius(s * 0.02f))
        drawRoundRect(accent.copy(alpha = 0.35f), Offset(x + s * 0.02f, top + s * 0.02f), Size(bw / 2 - s * 0.04f, bh - s * 0.04f), CornerRadius(s * 0.015f), style = Stroke(s * 0.004f))
        for (i in 0 until 4) {
            val on = sin(t * 3 + i * 1.3f + side) > 0
            drawCircle(if (on) accent else accent.copy(alpha = 0.2f), s * 0.008f, Offset(x + s * 0.04f, top + s * 0.06f + i * s * 0.03f))
        }
    }
    val dialR = s * 0.07f
    rotate(t * 20f + open * 360f, Offset(cx, cy)) {
        drawCircle(body.lighten(0.3f), dialR, Offset(cx - gap, cy))
        for (i in 0 until 6) { val a = i * PI.toFloat() / 3; drawLine(accent, Offset(cx - gap, cy), Offset(cx - gap + cos(a) * dialR, cy + sin(a) * dialR), s * 0.006f) }
    }
    drawLine(accent.copy(alpha = 0.6f + 0.4f * sin(t * 2)), Offset(left + s * 0.03f, top + bh - s * 0.03f), Offset(left + bw - s * 0.03f, top + bh - s * 0.03f), s * 0.008f)
}

private fun DrawScope.drawRelic(cx: Float, cy: Float, s: Float, body: Color, accent: Color, open: Float, t: Float) {
    val bw = s * 0.5f; val bh = s * 0.4f
    val top = cy - bh / 2
    for (i in 0 until 10) {
        val a = t * 0.5f + i
        val r = s * (0.3f + 0.05f * sin(a * 1.3f))
        drawCircle(accent.copy(alpha = 0.5f + 0.4f * sin(t * 2 + i)), s * 0.006f, Offset(cx + cos(a) * r, cy - s * 0.05f + sin(a * 0.7f) * r * 0.5f))
    }
    if (open > 0) drawRect(Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = open * 0.8f)), startY = top - s * 0.3f, endY = top), Offset(cx - bw * 0.4f, top - s * 0.3f), Size(bw * 0.8f, s * 0.3f))
    drawRoundRect(Brush.verticalGradient(listOf(body.lighten(0.15f), body.darken(0.35f))), Offset(cx - bw / 2, top), Size(bw, bh), CornerRadius(s * 0.015f))
    drawRect(accent.copy(alpha = 0.8f), Offset(cx - bw / 2, top + bh * 0.15f), Size(bw, s * 0.012f))
    drawRect(accent.copy(alpha = 0.8f), Offset(cx - bw / 2, top + bh * 0.85f), Size(bw, s * 0.012f))
    // Symbole
    val sy = top + bh * 0.5f
    for (i in -1..1) {
        val x = cx + i * bw * 0.28f
        val glowA = 0.5f + 0.5f * sin(t * 1.5f + i)
        drawCircle(accent.copy(alpha = 0.3f * glowA), s * 0.04f, Offset(x, sy))
        val p = Path().apply { moveTo(x, sy - s * 0.035f); lineTo(x + s * 0.03f, sy + s * 0.025f); lineTo(x - s * 0.03f, sy + s * 0.025f); close() }
        drawPath(p, accent.copy(alpha = 0.6f + 0.4f * glowA), style = Stroke(s * 0.005f))
    }
    // Deckel steigt auf
    val ly = top - s * 0.06f - open * s * 0.25f
    drawRoundRect(Brush.verticalGradient(listOf(body.lighten(0.3f), body.darken(0.1f)), startY = ly, endY = ly + s * 0.07f), Offset(cx - bw * 0.55f, ly), Size(bw * 1.1f, s * 0.07f), CornerRadius(s * 0.012f))
    drawRect(accent, Offset(cx - s * 0.03f, ly - s * 0.025f), Size(s * 0.06f, s * 0.025f))
}

private fun DrawScope.drawOrganic(cx: Float, cy: Float, s: Float, body: Color, accent: Color, open: Float, t: Float) {
    val r = s * 0.26f
    fun blob(offX: Float, phase: Float, half: Int): Path {
        val p = Path()
        val n = 48
        for (i in 0..n) {
            val a = if (half == 0) i.toFloat() / n * 2 * PI.toFloat() else (if (half < 0) PI.toFloat() / 2 + i.toFloat() / n * PI.toFloat() else -PI.toFloat() / 2 + i.toFloat() / n * PI.toFloat())
            val rr = r * (1 + 0.06f * sin(a * 5 + t * 1.8f + phase) + 0.04f * sin(a * 3 - t * 1.1f))
            val x = cx + offX + cos(a) * rr; val y = cy + sin(a) * rr * 1.05f
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close(); return p
    }
    if (open > 0) drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = open), Color.Transparent), Offset(cx, cy), r * 1.3f), r * 1.3f, Offset(cx, cy))
    val br = Brush.radialGradient(listOf(body.lighten(0.35f), body, body.darken(0.4f)), Offset(cx - r * 0.3f, cy - r * 0.3f), r * 1.4f)
    if (open <= 0.01f) drawPath(blob(0f, 0f, 0), br) else {
        drawPath(blob(-open * s * 0.12f, 0f, -1), br)
        drawPath(blob(open * s * 0.12f, 1f, 1), br)
    }
    for (i in 0 until 5) {
        val a = i * 1.25f + 0.3f
        val pulse = 0.4f + 0.4f * sin(t * 2 + i)
        val sx = cx + cos(a) * r * 0.2f; val sy = cy + sin(a) * r * 0.2f
        drawLine(accent.copy(alpha = pulse), Offset(sx, sy), Offset(cx + cos(a) * r * 0.85f, cy + sin(a) * r * 0.85f), s * 0.006f, cap = StrokeCap.Round)
    }
    drawCircle(accent.copy(alpha = 0.7f + 0.3f * sin(t * 2.5f)), s * 0.025f, Offset(cx, cy))
}

private fun DrawScope.drawQuantum(cx: Float, cy: Float, s: Float, body: Color, accent: Color, open: Float, t: Float) {
    val core = s * (0.12f + open * 0.08f)
    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.8f), body.copy(alpha = 0.6f), Color.Transparent), Offset(cx, cy), core * 2.4f), core * 2.4f, Offset(cx, cy))
    rotate(t * 25f, Offset(cx, cy)) {
        val p = Path()
        for (i in 0..6) { val a = i * PI.toFloat() / 3; val x = cx + cos(a) * core; val y = cy + sin(a) * core; if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
        drawPath(p, body.lighten(0.2f)); drawPath(p, accent, style = Stroke(s * 0.006f))
    }
    for (i in 0 until 6) {
        val a = t * (0.6f + i * 0.1f) + i * PI.toFloat() / 3
        val rr = s * (0.25f + open * 0.15f)
        val x = cx + cos(a) * rr; val y = cy + sin(a) * rr * 0.45f + sin(t + i) * s * 0.02f
        rotate(t * 60f + i * 30, Offset(x, y)) {
            drawRect(accent.copy(alpha = 0.75f), Offset(x - s * 0.025f, y - s * 0.025f), Size(s * 0.05f, s * 0.05f), style = Stroke(s * 0.005f))
        }
    }
    val gridA = 0.15f + 0.1f * sin(t)
    for (i in -3..3) drawLine(accent.copy(alpha = gridA), Offset(cx + i * s * 0.06f + sin(t + i) * 3f, cy + s * 0.28f), Offset(cx + i * s * 0.09f, cy + s * 0.36f), s * 0.003f)
}

private fun DrawScope.drawVoid(cx: Float, cy: Float, s: Float, body: Color, accent: Color, open: Float, t: Float) {
    val bw = s * 0.46f; val bh = s * 0.52f
    val left = cx - bw / 2; val top = cy - bh / 2
    drawRoundRect(Color(0xFF020306), Offset(left, top), Size(bw, bh), CornerRadius(s * 0.05f))
    drawRoundRect(accent.copy(alpha = 0.15f), Offset(left, top), Size(bw, bh), CornerRadius(s * 0.05f), style = Stroke(s * 0.004f))
    // wandernde Lichtlinien
    for (i in 0 until 5) {
        val y = top + ((t * 0.08f + i / 5f) % 1f) * bh
        val a = 0.15f + 0.35f * abs(sin(t + i))
        drawLine(accent.copy(alpha = a), Offset(left + s * 0.02f, y), Offset(left + bw - s * 0.02f, y), s * 0.003f)
    }
    val holeR = open * s * 0.2f + s * 0.02f
    drawCircle(Brush.radialGradient(listOf(Color.Black, Color(0xFF1E293B).copy(alpha = 0.6f), Color.Transparent), Offset(cx, cy), holeR * 2f), holeR * 2f, Offset(cx, cy))
    drawCircle(accent.copy(alpha = 0.5f + 0.5f * open), holeR, Offset(cx, cy), style = Stroke(s * 0.004f))
    // Auge (selten)
    val blink = sin(t * 0.37f)
    if (blink > 0.985f) drawOval(Color(0xFFE2E8F0).copy(alpha = (blink - 0.985f) * 60f), Offset(cx - s * 0.03f, cy - s * 0.008f), Size(s * 0.06f, s * 0.016f))
}

private fun DrawScope.drawArchive(cx: Float, cy: Float, s: Float, body: Color, accent: Color, open: Float, t: Float) {
    drawCircle(Brush.radialGradient(listOf(body.lighten(0.2f), body, Color.Transparent), Offset(cx, cy), s * 0.32f), s * 0.32f, Offset(cx, cy))
    for (k in 0 until 4) {
        val r = s * (0.12f + k * 0.055f) * (1 + open * 0.6f)
        rotate(t * (12f + k * 8f) * if (k % 2 == 0) 1 else -1, Offset(cx, cy)) {
            drawArc(accent.copy(alpha = 0.7f - k * 0.12f), k * 40f, 220f, false, Offset(cx - r, cy - r), Size(r * 2, r * 2), style = Stroke(s * 0.006f))
            drawRect(accent.copy(alpha = 0.6f), Offset(cx + r - s * 0.01f, cy - s * 0.01f), Size(s * 0.02f, s * 0.02f))
        }
    }
    for (i in 0 until 7) {
        val a = i * 0.9f + t * 0.2f
        val x = cx + cos(a) * s * 0.36f; val y = cy + sin(a) * s * 0.2f + sin(t * 1.5f + i) * s * 0.02f
        drawRoundRect(Color.White.copy(alpha = 0.12f), Offset(x - s * 0.02f, y - s * 0.03f), Size(s * 0.04f, s * 0.06f), CornerRadius(s * 0.005f))
        drawRoundRect(accent.copy(alpha = 0.4f), Offset(x - s * 0.02f, y - s * 0.03f), Size(s * 0.04f, s * 0.06f), CornerRadius(s * 0.005f), style = Stroke(s * 0.002f))
    }
    val core = s * 0.05f * (1 + open)
    drawCircle(Color.White.copy(alpha = 0.85f), core, Offset(cx, cy))
    drawCircle(accent.copy(alpha = 0.6f), core * 1.6f, Offset(cx, cy), style = Stroke(s * 0.003f))
}

fun Color.lighten(f: Float) = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)
fun Color.darken(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)
