package de.deepcontainer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.deepcontainer.core.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Laufende Zeit in Sekunden für Animationen (nur wenn [enabled]). */
@Composable
fun rememberClock(enabled: Boolean = true): State<Float> {
    val t = remember { mutableFloatStateOf(0f) }
    if (enabled) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t.floatValue = (it - start) / 1e9f }
    }
    return t
}

private fun Modifier.tinted(color: Color, alpha: Float, blend: BlendMode = BlendMode.SrcAtop): Modifier =
    this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent { drawContent(); drawRect(color.copy(alpha = alpha), blendMode = blend) }

private fun Modifier.brushTint(brush: Brush, alpha: Float): Modifier =
    this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent { drawContent(); drawRect(brush, alpha = alpha, blendMode = BlendMode.SrcAtop) }

/**
 * Darstellung eines Gegenstands inkl. Seltenheitsrahmen und Modifikator-Effekten,
 * die sich auf das eigentliche Bild auswirken (Tönung, Aura, Partikel, Verzerrung).
 */
@Composable
fun ItemArt(
    def: ItemDef,
    mods: List<String>,
    size: Dp,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    frame: Boolean = true,
    silhouette: Boolean = false,
) {
    val time by rememberClock(animated)
    val fx = mods.mapNotNull { Modifiers.byId[it]?.fx }.toSet()
    val rc = c(def.rarity.color)
    val density = LocalDensity.current
    val emojiSize = with(density) { (size * 0.52f).toSp() }
    Box(
        modifier
            .size(size)
            .clip(R16)
            .then(if (frame) Modifier.background(Brush.radialGradient(listOf(rc.copy(alpha = 0.28f), Color(0xFF0D1320)))).border(2.dp, Brush.linearGradient(listOf(rc, rc.copy(alpha = 0.3f), rc)), R16) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // Hintergrund-Effekte (Aura, Glow, Partikel)
        Canvas(Modifier.matchParentSize()) { drawBackFx(fx, time, def.rarity) }
        var m: Modifier = Modifier
        val scale = when { ModFx.MINI in fx && ModFx.GIANT in fx -> 1f; ModFx.MINI in fx -> 0.62f; ModFx.GIANT in fx -> 1.28f; else -> 1f }
        val floatY = if (ModFx.ETHER in fx) sin(time * 2f) * size.value * 0.04f else 0f
        val jitter = if (ModFx.UNSTABLE in fx || ModFx.OVERLOAD in fx) (sin(time * 37f) * 1.5f) else 0f
        m = m.graphicsLayer {
            scaleX = scale; scaleY = scale
            translationY = floatY * density.density
            translationX = jitter * density.density
            alpha = when { ModFx.FADED in fx -> 0.55f + 0.1f * sin(time); ModFx.HOLO in fx -> 0.8f; ModFx.ETHER in fx -> 0.88f; else -> 1f }
        }
        // Tönungen direkt auf dem Bild
        for (f in fx) m = when (f) {
            ModFx.GOLD -> m.brushTint(Brush.linearGradient(listOf(Color(0xFFFFE27A), Color(0xFFC98B12), Color(0xFFFFF1B8))), 0.72f)
            ModFx.PLATINUM -> m.brushTint(Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFF9CA3AF), Color(0xFFE5E7EB))), 0.65f)
            ModFx.STONE -> m.tinted(Color(0xFF8A8580), 0.78f)
            ModFx.FROZEN -> m.tinted(Color(0xFF9BE7FF), 0.45f)
            ModFx.CRYSTAL -> m.brushTint(Brush.linearGradient(listOf(Color(0xFF7DD3FC), Color(0xFFE0F2FE), Color(0xFF38BDF8))), 0.5f)
            ModFx.RUST -> m.tinted(Color(0xFF9A4A12), 0.42f)
            ModFx.ANTIQUE -> m.tinted(Color(0xFFB08850), 0.45f)
            ModFx.SHADOW -> m.tinted(Color(0xFF0B1020), 0.62f)
            ModFx.CURSE -> m.tinted(Color(0xFF4C1D95), 0.4f)
            ModFx.RADIO -> m.tinted(Color(0xFFA3E635), 0.35f)
            ModFx.MOLTEN -> m.brushTint(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFF97316), Color(0xFFDC2626))), 0.65f)
            ModFx.LIQUID -> m.brushTint(Brush.verticalGradient(listOf(Color(0x0038BDF8), Color(0xFF0EA5E9)), startY = 0f), 0.45f)
            ModFx.HOLO -> m.brushTint(Brush.linearGradient(listOf(Color(0xFF67E8F9), Color(0xFFF0ABFC), Color(0xFF99F6E4)), start = Offset(time * 80f % 300f, 0f), end = Offset(time * 80f % 300f + 150f, 150f), tileMode = TileMode.Mirror), 0.55f)
            ModFx.PRISM -> m.brushTint(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)), 0.45f)
            ModFx.DIVINE -> m.tinted(Color(0xFFFFF7D6), 0.35f)
            ModFx.ABSOLUTE -> m.tinted(Color.White, 0.25f + 0.1f * sin(time * 3f))
            ModFx.OVERLOAD -> m.tinted(Color(0xFFFACC15), if (sin(time * 13f) > 0.6f) 0.5f else 0.15f)
            ModFx.ELECTRIC -> m.tinted(Color(0xFF67E8F9), if (sin(time * 9f) > 0.85f) 0.45f else 0.1f)
            ModFx.TIMEWARP -> m.tinted(Color(0xFF5EEAD4), 0.2f + 0.15f * sin(time * 1.3f))
            else -> m
        }
        if (silhouette) m = Modifier.tinted(Color(0xFF2B3A52), 1f).alpha(0.9f)
        // Echo / Glitch: versetzte Kopien
        if (!silhouette && (ModFx.ECHO in fx || ModFx.GLITCH in fx)) {
            val off = if (ModFx.GLITCH in fx) (if (sin(time * 11f) > 0.3f) 6f else 2f) else 10f
            Text(def.emoji, fontSize = emojiSize, modifier = Modifier.offset(x = (-off).dp).tinted(Color(0xFFF43F5E), 0.8f).alpha(0.5f))
            Text(def.emoji, fontSize = emojiSize, modifier = Modifier.offset(x = off.dp).tinted(Color(0xFF22D3EE), 0.8f).alpha(0.5f))
        }
        Text(def.emoji, fontSize = emojiSize, modifier = m)
        // Vordergrund-Effekte
        if (!silhouette) Canvas(Modifier.matchParentSize()) { drawFrontFx(fx, time) }
    }
}

private fun DrawScope.drawBackFx(fx: Set<ModFx>, t: Float, rarity: Rarity) {
    val cx = size.width / 2; val cy = size.height / 2; val r = size.minDimension / 2
    if (rarity >= Rarity.EPIC) {
        val rc = Color(rarity.glow)
        rotate(t * 20f) {
            for (i in 0 until 8) {
                val a = i * PI.toFloat() / 4
                drawLine(rc.copy(alpha = 0.10f), Offset(cx, cy), Offset(cx + cos(a) * r * 1.4f, cy + sin(a) * r * 1.4f), strokeWidth = r * 0.18f)
            }
        }
    }
    if (ModFx.GLOW in fx) drawCircle(Brush.radialGradient(listOf(Color(0xAAFDE68A), Color.Transparent), Offset(cx, cy), r * (0.9f + 0.08f * sin(t * 2f))), r, Offset(cx, cy))
    if (ModFx.CURSE in fx || ModFx.SHADOW in fx) drawCircle(Brush.radialGradient(listOf(Color(0x997E22CE), Color.Transparent), Offset(cx, cy), r * (0.95f + 0.1f * sin(t * 1.5f))), r, Offset(cx, cy))
    if (ModFx.RADIO in fx) drawCircle(Brush.radialGradient(listOf(Color(0x88A3E635), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
    if (ModFx.DIVINE in fx || ModFx.ABSOLUTE in fx) {
        drawCircle(Brush.radialGradient(listOf(Color(0xCCFFFFFF), Color(0x33FDE68A), Color.Transparent), Offset(cx, cy), r * 1.1f), r * 1.1f, Offset(cx, cy))
        rotate(-t * 30f) { for (i in 0 until 12) { val a = i * PI.toFloat() / 6; drawLine(Color(0x55FFFFFF), Offset(cx, cy), Offset(cx + cos(a) * r * 1.5f, cy + sin(a) * r * 1.5f), strokeWidth = 2f) } }
    }
    if (ModFx.COSMIC in fx) {
        drawCircle(Brush.radialGradient(listOf(Color(0x664338CA), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
    }
    if (ModFx.ETHER in fx) drawCircle(Brush.radialGradient(listOf(Color(0x55C7D2FE), Color.Transparent), Offset(cx, cy * 1.1f), r * 0.9f), r, Offset(cx, cy))
    if (ModFx.MOLTEN in fx) drawCircle(Brush.radialGradient(listOf(Color(0x66F97316), Color.Transparent), Offset(cx, cy * 1.4f), r * 0.8f), r, Offset(cx, cy * 1.4f))
}

private fun DrawScope.drawFrontFx(fx: Set<ModFx>, t: Float) {
    val w = size.width; val h = size.height; val cx = w / 2; val cy = h / 2; val r = size.minDimension / 2
    fun rnd(i: Int, k: Int) = ((i * 73856093 xor k * 19349663) and 0xFFFF) / 65535f
    if (ModFx.COSMIC in fx || ModFx.INFINITE in fx) for (i in 0 until 14) {
        val x = rnd(i, 1) * w; val y = rnd(i, 2) * h
        val tw = 0.5f + 0.5f * sin(t * (1.5f + rnd(i, 3) * 3) + i)
        drawCircle(Color.White.copy(alpha = tw * 0.9f), 1.2f + rnd(i, 4) * 2.2f, Offset(x, y))
    }
    if (ModFx.GOLD in fx) for (i in 0 until 8) {
        val y = (rnd(i, 5) * h + t * 25f * (0.5f + rnd(i, 6))) % h
        drawCircle(Color(0xFFFDE047).copy(alpha = 0.8f), 1.8f, Offset(rnd(i, 7) * w, h - y))
    }
    if (ModFx.FROZEN in fx || ModFx.CRYSTAL in fx) for (i in 0 until 6) {
        val x = rnd(i, 8) * w; val y = rnd(i, 9) * h; val s = 4f + rnd(i, 10) * 6f
        val col = Color(0xFFE0F7FF).copy(alpha = 0.75f)
        for (k in 0 until 3) { val a = k * PI.toFloat() / 3; drawLine(col, Offset(x - cos(a) * s, y - sin(a) * s), Offset(x + cos(a) * s, y + sin(a) * s), 1.4f) }
    }
    if (ModFx.ELECTRIC in fx || ModFx.OVERLOAD in fx) {
        val phase = (t * 6).toInt()
        if (phase % 3 != 0) {
            val p = Path()
            var x = rnd(phase, 11) * w; var y = 0f
            p.moveTo(x, y)
            while (y < h) { y += h / 7; x += (rnd(phase, y.toInt()) - 0.5f) * w * 0.25f; p.lineTo(x, y) }
            drawPath(p, Color(0xFFA5F3FC).copy(alpha = 0.85f), style = Stroke(2f))
        }
    }
    if (ModFx.DIAMOND in fx || ModFx.PERFECT in fx) for (i in 0 until 5) {
        val tw = sin(t * 3 + i * 1.7f).coerceAtLeast(0f)
        val x = rnd(i, 12) * w; val y = rnd(i, 13) * h; val s = 7f * tw
        drawLine(Color.White.copy(alpha = tw), Offset(x - s, y), Offset(x + s, y), 1.5f)
        drawLine(Color.White.copy(alpha = tw), Offset(x, y - s), Offset(x, y + s), 1.5f)
    }
    if (ModFx.HOLO in fx) { var y = (t * 30f) % 8f; while (y < h) { drawLine(Color(0x3367E8F9), Offset(0f, y), Offset(w, y), 1f); y += 8f } }
    if (ModFx.GLITCH in fx && sin(t * 7f) > 0.5f) for (i in 0 until 3) {
        val y = rnd(i + (t * 4).toInt(), 14) * h
        drawRect(Color(0x66F43F5E), Offset(0f, y), Size(w, 3f + rnd(i, 15) * 6f))
    }
    if (ModFx.TIMEWARP in fx) rotate(t * 40f) { drawArc(Color(0x885EEAD4), 0f, 120f, false, Offset(cx - r * 0.85f, cy - r * 0.85f), Size(r * 1.7f, r * 1.7f), style = Stroke(2.5f)); drawArc(Color(0x555EEAD4), 180f, 90f, false, Offset(cx - r * 0.7f, cy - r * 0.7f), Size(r * 1.4f, r * 1.4f), style = Stroke(2f)) }
    if (ModFx.INFINITE in fx) rotate(-t * 25f) { for (k in 1..3) drawCircle(Color(0x4422D3EE), r * (0.35f + 0.2f * k), Offset(cx, cy), style = Stroke(1.5f)) }
    if (ModFx.MYSTIC in fx) for (i in 0 until 4) {
        val a = t * 0.8f + i * PI.toFloat() / 2
        drawCircle(Color(0xAAA78BFA), 3f, Offset(cx + cos(a) * r * 0.8f, cy + sin(a) * r * 0.8f))
    }
    if (ModFx.DIVINE in fx) drawOval(Color(0xCCFDE68A), Offset(cx - r * 0.4f, h * 0.06f), Size(r * 0.8f, r * 0.18f), style = Stroke(3f))
    if (ModFx.RUST in fx) for (i in 0 until 6) drawCircle(Color(0x669A4A12), 2f + rnd(i, 16) * 4f, Offset(cx + (rnd(i, 17) - 0.5f) * r, cy + (rnd(i, 18) - 0.5f) * r))
    if (ModFx.LIQUID in fx) { val p = Path(); p.moveTo(0f, h * 0.8f); var x = 0f; while (x <= w) { p.lineTo(x, h * 0.8f + sin(x / 12f + t * 3) * 3f); x += 4f }; drawPath(p, Color(0x8838BDF8), style = Stroke(2f)) }
    if (ModFx.RADIO in fx) drawCircle(Color(0xFFA3E635).copy(alpha = 0.3f + 0.3f * sin(t * 4)), r * 0.12f, Offset(w * 0.82f, h * 0.18f))
}

/** Kleine Kachel für Listen (Ablage, Inventar, Album). */
@Composable
fun ItemTile(
    def: ItemDef,
    mods: List<String>,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    label: String? = null,
    sub: String? = null,
    hidden: Boolean = false,
    animated: Boolean = false,
    badge: String? = null,
    isNew: Boolean = false,
) {
    Column(modifier.width(size + 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            if (hidden) UnknownArt(def, size, showEmojiShadow = true)
            else if (isNew) NewAura(c(def.rarity.color), power = rarityPower(def.rarity), ring = 3.dp) { ItemArt(def, mods, size - 10.dp, animated = true) }
            else ItemArt(def, mods, size, animated = animated)
            if (badge != null) Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp).clip(R50).background(Pal.gold).padding(horizontal = 6.dp, vertical = 1.dp)) {
                Text(badge, color = Color(0xFF231700), fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp), fontWeight = FontWeight.Bold)
            }
        }
        if (label != null) Text(label, style = Type.tiny.copy(color = Pal.text), maxLines = 2, modifier = Modifier.padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (sub != null) Text(sub, style = Type.tiny, maxLines = 1)
    }
}

/** Stärke der Neu-Animation je Seltenheit (0,35 … 1). */
fun rarityPower(r: de.deepcontainer.core.Rarity): Float = 0.35f + 0.65f * r.ordinal / (de.deepcontainer.core.Rarity.entries.size - 1).toFloat()

/** Unentdeckter Gegenstand: Silhouette mit Seltenheitsrahmen (bei Geheimnissen ohne Hinweise). */
@Composable
fun UnknownArt(def: ItemDef, size: Dp, showEmojiShadow: Boolean = false) {
    val rc = if (def.secret) Pal.faint else c(def.rarity.color)
    Box(
        Modifier.size(size).clip(R16).background(Color(0xFF0D1320)).border(1.5.dp, rc.copy(alpha = 0.45f), R16),
        contentAlignment = Alignment.Center,
    ) {
        if (showEmojiShadow && !def.secret) ItemArt(def, emptyList(), size, animated = false, frame = false, silhouette = true)
        else Text(if (def.secret) "✶" else "?", color = rc.copy(alpha = 0.6f), fontSize = androidx.compose.ui.unit.TextUnit(size.value * 0.4f, androidx.compose.ui.unit.TextUnitType.Sp), fontWeight = FontWeight.Bold)
    }
}
