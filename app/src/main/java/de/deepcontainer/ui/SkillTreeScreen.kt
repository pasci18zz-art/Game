package de.deepcontainer.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*
import kotlin.math.cos
import kotlin.math.sin

private const val WORLD = 1900f

private fun nodePos(s: SkillDef): Offset {
    val a = Math.toRadians(s.branch.angleDeg.toDouble()).toFloat()
    val r = 150f + s.depth * 135f
    val lane = s.lane * 105f
    return Offset(WORLD / 2 + cos(a) * r - sin(a) * lane, WORLD / 2 + sin(a) * r + cos(a) * lane)
}

@Composable
fun SkillTreeScreen() {
    val g = game()
    val e = g.engine
    var scale by remember { mutableFloatStateOf(0.62f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val t by rememberClock(true)
    val sel = g.focusSkill?.let { Skills.byId[it] }
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxHeight().clip(R20).background(Brush.radialGradient(listOf(Color(0xFF14203A), Color(0xFF0A0E18)))).border(1.dp, Pal.stroke, R20)
                .pointerInput(Unit) { detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(0.35f, 2.2f); offset += pan } },
        ) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val vw = with(density) { maxWidth.toPx() }; val vh = with(density) { maxHeight.toPx() }
            val worldPx = with(density) { WORLD.dp.toPx() }
            Box(
                Modifier.requiredSize(WORLD.dp).graphicsLayer {
                    scaleX = scale; scaleY = scale
                    translationX = offset.x + (vw - worldPx) / 2
                    translationY = offset.y + (vh - worldPx) / 2
                },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val k = size.width / WORLD
                    val center = Offset(size.width / 2, size.height / 2)
                    for (b in SkillBranch.entries) drawCircle(c(b.color).copy(alpha = 0.04f), 820f * k, center)
                    for (s in Skills.all) {
                        val p = nodePos(s) * k
                        val targets = if (s.requires.isEmpty()) listOf(center) else s.requires.mapNotNull { Skills.byId[it] }.map { nodePos(it) * k }
                        val st = e.skillStatus(s.id)
                        val col = c(s.branch.color)
                        for (q in targets) {
                            when (st) {
                                NodeStatus.UNLOCKED -> drawLine(col.copy(alpha = 0.85f), q, p, 6f * k)
                                NodeStatus.AVAILABLE -> drawLine(col.copy(alpha = 0.45f + 0.25f * sin(t * 3)), q, p, 4f * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f * k, 12f * k), -t * 40f))
                                NodeStatus.LOCKED -> drawLine(Color(0x22FFFFFF), q, p, 3f * k)
                            }
                        }
                    }
                    drawCircle(Brush.radialGradient(listOf(Pal.teal.copy(alpha = 0.5f), Color.Transparent), center, 120f * k), 120f * k, center)
                }
                // Kern
                Box(Modifier.offset((WORLD / 2 - 55).dp, (WORLD / 2 - 55).dp).size(110.dp).clip(CircleShape).background(Color(0xFF0F2A30)).border(2.dp, Pal.teal, CircleShape), contentAlignment = Alignment.Center) {
                    Text("KERN\n${e.state.skills.size}/${Skills.all.size}", color = Pal.teal, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                for (b in SkillBranch.entries) {
                    val a = Math.toRadians(b.angleDeg.toDouble()).toFloat()
                    val p = Offset(WORLD / 2 + cos(a) * 880f, WORLD / 2 + sin(a) * 880f)
                    Text("${b.icon} ${b.title}", color = c(b.color), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.offset((p.x - 120).dp, (p.y - 16).dp).width(240.dp), textAlign = TextAlign.Center)
                }
                for (s in Skills.all) {
                    val p = nodePos(s)
                    val st = e.skillStatus(s.id)
                    val col = c(s.branch.color)
                    val selected = g.focusSkill == s.id
                    val pulse by animateFloatAsState(if (selected) 1.12f else 1f, label = "node")
                    val affordable = e.skillBlocker(s.id) == null
                    Column(
                        Modifier.offset((p.x - 60).dp, (p.y - 38).dp).width(120.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }.clickable { g.focusSkill = s.id; g.play(Sfx.TAP) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(64.dp).clip(CircleShape)
                                .background(when (st) { NodeStatus.UNLOCKED -> col.copy(alpha = 0.85f); NodeStatus.AVAILABLE -> col.copy(alpha = 0.22f); NodeStatus.LOCKED -> Color(0xFF151B27) })
                                .border(if (selected) 4.dp else 2.dp, when { selected -> Color.White; affordable -> Pal.gold; st == NodeStatus.LOCKED -> Color(0x33FFFFFF); else -> col }, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (st == NodeStatus.LOCKED) "🔒" else s.branch.icon, fontSize = 24.sp)
                        }
                        Text(s.name, color = if (st == NodeStatus.LOCKED) Pal.faint else Pal.text, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text("Ziehen zum Verschieben · Zwei Finger zum Zoomen", style = Type.tiny)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    DButton("−", kind = BtnKind.SECONDARY, height = 44.dp) { scale = (scale / 1.25f).coerceAtLeast(0.35f) }
                    DButton("+", kind = BtnKind.SECONDARY, height = 44.dp) { scale = (scale * 1.25f).coerceAtMost(2.2f) }
                    DButton("Zentrieren", kind = BtnKind.SECONDARY, height = 44.dp) { scale = 0.62f; offset = Offset.Zero }
                }
            }
        }
        Glass(Modifier.width(340.dp).fillMaxHeight()) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SectionTitle("Skillpunkte")
                Text("${e.state.skillPoints}", style = Type.title.copy(fontSize = 40.sp, color = Pal.violet))
                Text("Verdient durch Spielerlevel, Erfolge und Sammlungsmeilensteine.", style = Type.tiny)
                Spacer(Modifier.height(12.dp))
                if (sel != null) {
                    val st = e.skillStatus(sel.id)
                    val b = e.skillBlocker(sel.id)
                    Glass(tint = Pal.panel2, border = c(sel.branch.color).copy(alpha = 0.6f)) {
                        Text("${sel.branch.icon} ${sel.branch.title}", style = Type.small.copy(color = c(sel.branch.color)))
                        Text(sel.name, style = Type.h2)
                        Text(sel.description, style = Type.body, modifier = Modifier.padding(vertical = 6.dp))
                        StatLine("Kosten", "${sel.cost} SP")
                        if (sel.minLevel > 1) StatLine("Spielerlevel", "${sel.minLevel}", color = if (e.state.level >= sel.minLevel) Pal.good else Pal.bad)
                        if (sel.requires.isNotEmpty()) StatLine("Voraussetzung", sel.requires.joinToString { Skills.byId[it]?.name ?: it })
                        StatLine("Status", when (st) { NodeStatus.UNLOCKED -> "Freigeschaltet"; NodeStatus.AVAILABLE -> "Erreichbar"; NodeStatus.LOCKED -> "Gesperrt" },
                            color = when (st) { NodeStatus.UNLOCKED -> Pal.good; NodeStatus.AVAILABLE -> Pal.gold; NodeStatus.LOCKED -> Pal.faint })
                        if (st != NodeStatus.UNLOCKED) DButton(b ?: "Freischalten", Modifier.fillMaxWidth().padding(top = 8.dp), kind = BtnKind.PRIMARY, enabled = b == null) {
                            if (g.act(Sfx.UNLOCK) { unlockSkill(sel.id) }) g.buzz(50, true)
                        }
                    }
                } else Text("Tippe auf eine Fähigkeit, um Details zu sehen. Gold umrandete Fähigkeiten kannst du jetzt freischalten.", style = Type.small)
                Spacer(Modifier.height(12.dp))
                SectionTitle("Bereiche")
                for (b in SkillBranch.entries) {
                    val list = Skills.all.filter { it.branch == b }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(b.icon, fontSize = 18.sp, modifier = Modifier.width(30.dp))
                        Column(Modifier.weight(1f)) {
                            Text(b.title, style = Type.small.copy(color = c(b.color), fontWeight = FontWeight.Bold))
                            Text(b.description, style = Type.tiny)
                        }
                        Text("${list.count { it.id in e.state.skills }}/${list.size}", style = Type.small)
                    }
                }
            }
        }
    }
}
