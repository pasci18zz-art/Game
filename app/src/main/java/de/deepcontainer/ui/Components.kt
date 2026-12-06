package de.deepcontainer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.Rarity

val R12 = RoundedCornerShape(12.dp)
val R16 = RoundedCornerShape(16.dp)
val R20 = RoundedCornerShape(20.dp)
val R50 = RoundedCornerShape(50)

/** Glas-Karte: halbtransparent, weicher Rand, abgerundet. */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    shape: Shape = R16,
    tint: Color = Pal.panel,
    border: Color = Pal.stroke,
    onClick: (() -> Unit)? = null,
    padding: Dp = 14.dp,
    opaque: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.98f else 1f, spring(stiffness = 800f), label = "press")
    Column(
        modifier
            .scale(sc)
            .clip(shape)
            .background(Brush.verticalGradient(if (opaque) listOf(tint, tint.copy(alpha = 0.98f)) else listOf(tint.copy(alpha = 0.92f), tint.copy(alpha = 0.78f))))
            .border(1.dp, border, shape)
            .then(if (onClick != null) Modifier.clickable(src, null) { onClick() } else Modifier)
            .padding(padding),
        content = content,
    )
}

enum class BtnKind { PRIMARY, SECONDARY, GOLD, DANGER, GHOST }

@Composable
fun DButton(
    text: String,
    modifier: Modifier = Modifier,
    kind: BtnKind = BtnKind.PRIMARY,
    enabled: Boolean = true,
    sub: String? = null,
    height: Dp = 52.dp,
    icon: String? = null,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed && enabled) 0.95f else 1f, spring(stiffness = 900f), label = "btn")
    val (a, b, fg) = when (kind) {
        BtnKind.PRIMARY -> Triple(Color(0xFF0EA5B7), Color(0xFF0E7490), Color.White)
        BtnKind.SECONDARY -> Triple(Color(0xFF253247), Color(0xFF1B2638), Pal.text)
        BtnKind.GOLD -> Triple(Color(0xFFF2B33D), Color(0xFFC57F12), Color(0xFF2A1A02))
        BtnKind.DANGER -> Triple(Color(0xFFB91C1C), Color(0xFF7F1D1D), Color.White)
        BtnKind.GHOST -> Triple(Color(0x14FFFFFF), Color(0x0AFFFFFF), Pal.text)
    }
    val alpha = if (enabled) 1f else 0.38f
    Box(
        modifier
            .scale(sc)
            .heightIn(min = height)
            .clip(R12)
            .background(Brush.verticalGradient(listOf(a.copy(alpha = a.alpha * alpha), b.copy(alpha = b.alpha * alpha))))
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.12f else 0.05f), R12)
            .clickable(src, null, enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) Text(icon + " ", fontSize = 16.sp)
                val long = text.length > 24
                Text(text, color = fg.copy(alpha = if (enabled) 1f else 0.6f), fontWeight = FontWeight.Bold, fontSize = if (long) 12.5.sp else 15.sp, lineHeight = if (long) 15.sp else 18.sp, maxLines = if (long) 2 else 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
            if (sub != null) Text(sub, color = fg.copy(alpha = if (enabled) 0.8f else 0.5f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, modifier: Modifier = Modifier, color: Color = Pal.cyan, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) color.copy(alpha = 0.22f) else Color(0x10FFFFFF), label = "chip")
    Box(
        modifier
            .heightIn(min = 40.dp)
            .clip(R50)
            .background(bg)
            .border(1.dp, if (selected) color.copy(alpha = 0.7f) else Pal.stroke, R50)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (selected) Color.White else Pal.dim, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1) }
}

@Composable
fun Bar(progress: Float, modifier: Modifier = Modifier, color: Color = Pal.cyan, height: Dp = 8.dp, track: Color = Color(0x22FFFFFF)) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), label = "bar")
    Box(modifier.height(height).clip(R50).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(p).clip(R50).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))))
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = TextStyle(fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, color = Pal.dim), modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = Type.small)
    }
}

@Composable
fun StatLine(label: String, value: String, modifier: Modifier = Modifier, color: Color = Pal.text) {
    Row(modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Type.small, maxLines = 1, softWrap = false)
        Spacer(Modifier.width(12.dp))
        Text(value, style = Type.body.copy(color = color, fontWeight = FontWeight.SemiBold), textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}

@Composable
fun RarityTag(r: Rarity, modifier: Modifier = Modifier) {
    val col = c(r.color)
    Box(modifier.clip(R50).background(col.copy(alpha = 0.18f)).border(1.dp, col.copy(alpha = 0.6f), R50).padding(horizontal = 10.dp, vertical = 3.dp)) {
        Text("${r.symbol} ${r.label}", color = col, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(R50).background(color.copy(alpha = 0.16f)).padding(horizontal = 9.dp, vertical = 3.dp)) {
        Text(text, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier) { Box(modifier.fillMaxWidth().height(1.dp).background(Pal.stroke)) }

@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Text(text, style = Type.small, textAlign = TextAlign.Center) }
}
