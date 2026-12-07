package de.deepcontainer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.Rarity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Effekte der Öffnung über der Bühne: Aufladen (Funken strömen in den Container), Schockwelle,
 * Lichtstrahlen, Blitz, Konfetti und – ab Legendary – der Seltenheitsname als Knall.
 * [t] = Sekunden seit Start der Öffnung.
 */
@Composable
fun OpeningFx(modifier: Modifier, t: Float, shakeDur: Float, openDur: Float, revealDur: Float, best: Rarity, reduced: Boolean) {
    val col = c(best.color)
    val ord = best.ordinal
    val openAt = shakeDur + openDur * 0.6f
    val since = t - openAt
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val cx = w / 2; val cy = h * 0.5f
            val s = min(w, h)
            if (t < openAt) {
                // Aufladen: Funken strömen nach innen, Kern glüht
                val p = (t / openAt).coerceIn(0f, 1f)
                val charge = lerpColor(Color.White, col, 0.25f + 0.35f * p)
                val n = if (reduced) 10 else 16 + ord * 6
                for (i in 0 until n) {
                    val a = i * 2.399f
                    val phase = (p * 1.7f + i * 0.137f) % 1f
                    val r = s * 0.6f * (1 - phase)
                    drawCircle(charge.copy(alpha = (0.15f + 0.7f * phase) * p), 1.5f + 3.5f * phase, Offset(cx + cos(a) * r, cy + sin(a) * r))
                    if (ord >= 3 && !reduced) drawLine(charge.copy(alpha = 0.25f * phase * p), Offset(cx + cos(a) * r, cy + sin(a) * r), Offset(cx + cos(a) * (r + 18f), cy + sin(a) * (r + 18f)), 2f)
                }
                drawCircle(Brush.radialGradient(listOf(charge.copy(alpha = 0.35f * p), Color.Transparent), Offset(cx, cy), s * 0.4f), s * 0.4f, Offset(cx, cy))
            } else {
                // Blitz über die ganze Bühne (Epic+)
                if (ord >= Rarity.EPIC.ordinal) {
                    val f = (1f - since / 0.35f).coerceIn(0f, 1f)
                    drawRect(col.copy(alpha = (if (ord >= Rarity.MYTHICAL.ordinal) 0.75f else 0.45f) * f))
                    drawRect(Color.White.copy(alpha = 0.35f * f * f))
                }
                // Schockwellen
                for (k in 0 until 1 + ord / 2) {
                    val ps = (since - k * 0.12f) / 0.75f
                    if (ps in 0f..1f) drawCircle(col.copy(alpha = (1 - ps) * 0.85f), s * 0.08f + ps * s * (0.55f + 0.07f * ord), Offset(cx, cy), style = Stroke(12f * (1 - ps) + 2f))
                }
                // Lichtstrahlen (Rare+)
                if (ord >= Rarity.RARE.ordinal && !reduced) {
                    val ra = (since / 0.3f).coerceIn(0f, 1f) * (1 - ((since - revealDur - 0.4f) / 0.8f).coerceIn(0f, 1f))
                    if (ra > 0f) rotate(since * 22f, Offset(cx, cy)) {
                        val n = 8 + 2 * ord
                        for (k in 0 until n) {
                            val a = k * 2 * PI.toFloat() / n
                            val wdt = 0.07f
                            val p = Path().apply {
                                moveTo(cx, cy)
                                lineTo(cx + cos(a - wdt) * s, cy + sin(a - wdt) * s)
                                lineTo(cx + cos(a + wdt) * s, cy + sin(a + wdt) * s)
                                close()
                            }
                            drawPath(p, Brush.radialGradient(listOf(col.copy(alpha = 0.35f * ra), Color.Transparent), Offset(cx, cy), s))
                        }
                    }
                }
                // Konfetti (Epic+)
                if (ord >= Rarity.EPIC.ordinal && !reduced) {
                    val n = 30 + ord * 12
                    val fade = (1f - (since - 2.2f) / 0.8f).coerceIn(0f, 1f)
                    val palette = listOf(col, col.copy(alpha = 0.8f), Color.White, Pal.gold, lerpColor(col, Color.White, 0.5f))
                    for (i in 0 until n) {
                        val a = -PI.toFloat() / 2 + (((i * 0.618f) % 1f) - 0.5f) * 2.6f
                        val v = s * (0.7f + ((i * 37) % 100) / 100f * 0.9f)
                        val x = cx + cos(a) * v * since
                        val y = cy + sin(a) * v * since + 0.5f * s * 1.6f * since * since
                        if (y > h + 20f) continue
                        val c2 = palette[i % palette.size]
                        rotate(since * (200f + i * 13f), Offset(x, y)) {
                            drawRect(c2.copy(alpha = fade), Offset(x - 5f, y - 2.5f), Size(10f, 5f))
                        }
                    }
                }
            }
        }
        // Seltenheitsname als Knall (Legendary+)
        if (ord >= Rarity.LEGENDARY.ordinal && since in 0f..1.8f) {
            val p = (since / 0.25f).coerceIn(0f, 1f)
            val sc = 2.6f - 1.6f * p
            val a = p * (1f - ((since - 1.3f) / 0.5f).coerceIn(0f, 1f))
            Text(
                best.label.uppercase() + "!",
                fontSize = 46.sp,
                color = Color.White,
                style = Type.title.copy(letterSpacing = 6.sp, shadow = Shadow(col, blurRadius = 30f)),
                modifier = Modifier.align(Alignment.Center).graphicsLayer { scaleX = sc; scaleY = sc; alpha = a; translationY = -40f },
            )
        }
    }
}

/** Mini-Szene einer Maschine für die Leiste: arbeitet sichtbar, wenn sie beschäftigt ist. */
@Composable
fun DockArt(id: String, busy: Boolean, attention: Boolean, unlocked: Boolean, t: Float, col: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val dim = if (unlocked) 1f else 0.35f
        val metal = Color(0xFF475569).copy(alpha = dim)
        val dark = Color(0xFF1E293B).copy(alpha = dim)
        val c1 = col.copy(alpha = dim)
        if (busy) drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.3f), Color.Transparent), Offset(w / 2, h / 2), w * 0.6f), w * 0.6f, Offset(w / 2, h / 2))
        when (id) {
            "terminal" -> {
                // Monitor mit laufendem Code
                drawRoundRect(metal, Offset(w * 0.12f, h * 0.08f), Size(w * 0.76f, h * 0.66f), CornerRadius(5f))
                drawRoundRect(Color(0xFF04110B).copy(alpha = dim), Offset(w * 0.17f, h * 0.15f), Size(w * 0.66f, h * 0.52f), CornerRadius(3f))
                drawRect(metal, Offset(w * 0.42f, h * 0.74f), Size(w * 0.16f, h * 0.1f))
                drawRect(metal, Offset(w * 0.3f, h * 0.84f), Size(w * 0.4f, h * 0.06f))
                val speed = if (busy) 3f else 0.4f
                for (k in 0 until 5) {
                    val y = h * 0.2f + ((k * 0.1f + t * speed * 0.1f) % 0.5f) * h * 0.9f
                    if (y > h * 0.62f) continue
                    val len = (0.2f + ((k * 7 + (t * speed).toInt()) % 5) * 0.08f) * w
                    drawRect(Color(0xFF34D399).copy(alpha = 0.8f * dim), Offset(w * 0.21f, y), Size(len.coerceAtMost(w * 0.56f), 2.5f))
                }
                if (attention && unlocked && sin(t * 6f) > 0) drawCircle(Pal.gold, 4f, Offset(w * 0.78f, h * 0.2f))
                else if (sin(t * 8f) > 0) drawRect(Color(0xFF34D399).copy(alpha = dim), Offset(w * 0.21f, h * 0.58f), Size(5f, 6f))
            }
            "opener" -> {
                // Förderband mit Kisten, darüber ein Greifarm
                val belt = h * 0.78f
                drawRect(dark, Offset(0f, belt), Size(w, h * 0.1f))
                val shift = if (busy) (t * 22f) % (w * 0.33f) else 0f
                for (k in -1 until 4) {
                    val x = k * w * 0.33f + shift
                    drawRoundRect(Color(0xFFB45309).copy(alpha = dim), Offset(x, belt - h * 0.17f), Size(w * 0.17f, h * 0.17f), CornerRadius(2f))
                }
                val base = Offset(w * 0.18f, h * 0.12f)
                drawCircle(metal, 5f, base)
                val a1 = (if (busy) 0.6f + 0.5f * sin(t * 4f) else 0.9f)
                val j = Offset(base.x + cos(a1) * w * 0.38f, base.y + sin(a1) * h * 0.35f)
                val a2 = (if (busy) 1.2f + 0.6f * sin(t * 4f + 1f) else 1.6f)
                val tip = Offset(j.x + cos(a2) * w * 0.25f, j.y + sin(a2) * h * 0.28f)
                drawLine(c1, base, j, 5f)
                drawLine(c1, j, tip, 4f)
                drawCircle(metal, 3.5f, j)
                drawLine(c1, tip, Offset(tip.x - 4f, tip.y + 6f), 2.5f)
                drawLine(c1, tip, Offset(tip.x + 4f, tip.y + 6f), 2.5f)
                if (busy && sin(t * 8f) > 0.6f) drawCircle(Color.White.copy(alpha = 0.8f), 2.5f, Offset(tip.x, tip.y + 8f))
            }
            "duplicator" -> {
                // Drucker: Blätter/Pakete gleiten heraus
                drawRoundRect(metal, Offset(w * 0.1f, h * 0.22f), Size(w * 0.8f, h * 0.42f), CornerRadius(5f))
                drawRect(dark, Offset(w * 0.2f, h * 0.52f), Size(w * 0.6f, h * 0.05f))
                val led = if (busy) (if (sin(t * 10f) > 0) col else col.copy(alpha = 0.3f)) else Color(0xFF64748B)
                drawCircle(led.copy(alpha = led.alpha * dim), 3f, Offset(w * 0.8f, h * 0.3f))
                if (busy) for (k in 0 until 2) {
                    val p = ((t * 0.7f + k * 0.5f) % 1f)
                    val y = h * 0.55f + p * h * 0.38f
                    drawRect(Color.White.copy(alpha = 0.9f * (1 - p * 0.6f)), Offset(w * 0.28f, y), Size(w * 0.44f, h * 0.06f))
                    drawRect(col.copy(alpha = 0.6f * (1 - p)), Offset(w * 0.33f, y + 1.5f), Size(w * 0.2f, 1.5f))
                } else drawRect(Color.White.copy(alpha = 0.35f * dim), Offset(w * 0.3f, h * 0.12f), Size(w * 0.4f, h * 0.12f))
            }
            "mine" -> {
                // Schacht mit schwingender Spitzhacke, Gesteinsbrocken und Funken
                drawRect(Color(0xFF3F2A1A).copy(alpha = dim), Offset(0f, h * 0.62f), Size(w, h * 0.38f))
                for (k in 0 until 4) drawLine(Color(0xFF5B3A22).copy(alpha = dim), Offset(0f, h * (0.7f + k * 0.08f)), Offset(w, h * (0.68f + k * 0.08f)), 1.5f)
                drawLine(metal, Offset(w * 0.15f, h * 0.1f), Offset(w * 0.15f, h * 0.62f), 3f)
                drawLine(metal, Offset(w * 0.85f, h * 0.1f), Offset(w * 0.85f, h * 0.62f), 3f)
                drawLine(metal, Offset(w * 0.1f, h * 0.12f), Offset(w * 0.9f, h * 0.12f), 3f)
                val swing = if (busy) sin(t * 6f) else -0.3f
                val pivot = Offset(w * 0.5f, h * 0.3f)
                rotate(-30f + 55f * swing, pivot) {
                    drawLine(Color(0xFF92400E).copy(alpha = dim), pivot, Offset(pivot.x, pivot.y + h * 0.32f), 3.5f)
                    drawArc(Color(0xFFCBD5E1).copy(alpha = dim), 200f, 140f, false, Offset(pivot.x - w * 0.16f, pivot.y + h * 0.24f), Size(w * 0.32f, h * 0.2f), style = Stroke(3.5f))
                }
                if (busy) {
                    val hit = (t * 6f / (2 * PI.toFloat())) % 1f
                    if (hit < 0.3f) for (k in 0 until 5) {
                        val a = -PI.toFloat() / 2 + (k - 2) * 0.5f
                        val r = hit * 60f
                        drawCircle(Pal.gold.copy(alpha = 1f - hit / 0.3f), 2f, Offset(w * 0.56f + cos(a) * r, h * 0.64f + sin(a) * r))
                    }
                    for (k in 0 until 3) {
                        val p = (t * 0.9f + k * 0.33f) % 1f
                        drawCircle(Color(0xFF78716C), 2.5f, Offset(w * (0.3f + k * 0.2f), h * 0.62f + p * h * 0.36f))
                    }
                }
            }
            else -> drawCircle(c1, w * 0.2f, Offset(w / 2, h / 2))
        }
        if (!unlocked) drawRect(Color(0x66000000))
    }
}
