package de.deepcontainer.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.NodeStatus
import de.deepcontainer.core.TreeLayout
import kotlin.math.cos
import kotlin.math.sin

/** Ein Knoten für [RadialTree]; Position relativ zum Mittelpunkt (in dp). */
class TreeNodeUi(
    val id: String,
    val pos: Offset,
    val color: Color,
    val icon: String,
    val label: String,
    val status: NodeStatus,
    /** Jetzt kaufbar (alle Bedingungen erfüllt). */
    val buyable: Boolean,
    val parents: List<String>,
    /** Kleine Zusatzangabe unter dem Namen, z. B. Rang. */
    val badge: String? = null,
    /** 2 = voll sichtbar, 1 = Knospe (nächste Ebene, angedeutet), 0 = noch verborgen. Der Baum wächst so mit. */
    val stage: Int = 2,
)

class BranchLabel(val text: String, val color: Color, val angleDeg: Float)

/** Steuerung von außen: auf einen Knoten zentrieren. */
class TreeCamera(initialScale: Float) {
    var scale by mutableFloatStateOf(initialScale)
    var offset by mutableStateOf(Offset.Zero)
    val home = initialScale
    /** Zentriert auf eine Position (dp relativ zum Mittelpunkt). */
    var pending by mutableStateOf<Offset?>(null)
    fun center(p: Offset) { pending = p }
}

/**
 * Radialer Baum (Skilltree und Aufstiegsbaum): Ziehen zum Verschieben, Zwei-Finger-Zoom, Ringe, Verbindungen.
 * Kaufbare Knoten pulsieren golden.
 */
@Composable
fun RadialTree(
    nodes: List<TreeNodeUi>,
    world: Float,
    rings: Int,
    coreTitle: String,
    coreText: String,
    coreColor: Color,
    branches: List<BranchLabel>,
    selected: String?,
    camera: TreeCamera,
    background: Brush,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
) {
    val t by rememberClock(true)
    val byId = remember(nodes) { nodes.associateBy { it.id } }
    // Wachstum: Verbindungen wachsen beim Freischalten vom Elternknoten zum neuen Knoten, Knoten sprießen auf.
    val grow = nodes.map { animateFloatAsState(if (it.status == NodeStatus.UNLOCKED) 1f else 0f, tween(1600, easing = FastOutSlowInEasing), label = "grow") }
    val appear = nodes.map { animateFloatAsState(when (it.stage) { 2 -> 1f; 1 -> 0.55f; else -> 0f }, tween(900, easing = FastOutSlowInEasing), label = "appear") }
    val pulses = nodes.map { animateFloatAsState(if (selected == it.id) 1.12f else 1f, label = "node") }
    val idx = remember(nodes) { nodes.withIndex().associate { it.value.id to it.index } }
    val visibleDepth = nodes.filter { it.stage > 0 }.maxOfOrNull { kotlin.math.round((kotlin.math.hypot(it.pos.x, it.pos.y) - TreeLayout.RING0) / TreeLayout.RING).toInt() } ?: 1
    val density = LocalDensity.current
    LaunchedEffect(camera.pending) {
        val p = camera.pending ?: return@LaunchedEffect
        camera.scale = camera.scale.coerceAtLeast(0.7f)
        camera.offset = Offset(-p.x * camera.scale * density.density, -p.y * camera.scale * density.density)
        camera.pending = null
    }
    BoxWithConstraints(
        modifier.clip(R20).background(background).border(1.dp, Pal.stroke, R20)
            .pointerInput(Unit) { detectTransformGestures { _, pan, zoom, _ -> camera.scale = (camera.scale * zoom).coerceIn(0.3f, 2.2f); camera.offset += pan } },
    ) {
        Box(
            Modifier.requiredSize(world.dp).graphicsLayer {
                scaleX = camera.scale; scaleY = camera.scale
                translationX = camera.offset.x
                translationY = camera.offset.y
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val k = size.width / world
                val center = Offset(size.width / 2, size.height / 2)
                for (ring in 1..minOf(rings, visibleDepth)) drawCircle(Color(0x0FFFFFFF), TreeLayout.radius(ring) * k, center, style = androidx.compose.ui.graphics.drawscope.Stroke(2f * k))
                for ((i, n) in nodes.withIndex()) {
                    val ap = appear[i].value
                    if (ap <= 0.01f) continue
                    val p = center + n.pos * k
                    val targets = if (n.parents.isEmpty()) listOf(center) else n.parents.mapNotNull { byId[it] }.map { center + it.pos * k }
                    for (q in targets) {
                        val tip = q + (p - q) * ap
                        when (n.status) {
                            NodeStatus.UNLOCKED -> {
                                val gr = grow[i].value
                                drawLine(n.color.copy(alpha = 0.25f), q, p, 5f * k)
                                val end = q + (p - q) * gr
                                // »Ast« mit Leuchten, wächst beim Freischalten
                                drawLine(n.color.copy(alpha = 0.25f), q, end, 16f * k)
                                drawLine(n.color.copy(alpha = 0.9f), q, end, 6f * k)
                                if (gr < 0.999f) {
                                    drawCircle(Color.White, 9f * k, end)
                                    drawCircle(n.color.copy(alpha = 0.6f), 22f * k, end)
                                }
                            }
                            NodeStatus.AVAILABLE -> drawLine(
                                (if (n.buyable) Pal.gold else n.color).copy(alpha = (0.45f + 0.25f * sin(t * 3)) * ap), q, tip, 4f * k,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f * k, 12f * k), -t * 40f),
                            )
                            NodeStatus.LOCKED -> drawLine(n.color.copy(alpha = 0.12f * ap), q, tip, 3f * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * k, 10f * k)))
                        }
                    }
                    // Aufblühen: Ring breitet sich aus, sobald ein Knoten freigeschaltet wurde
                    val gr = grow[i].value
                    if (n.status == NodeStatus.UNLOCKED && gr in 0.55f..0.999f) {
                        val f = (gr - 0.55f) / 0.45f
                        drawCircle(n.color.copy(alpha = 1f - f), (40f + 140f * f) * k, p, style = androidx.compose.ui.graphics.drawscope.Stroke((10f * (1 - f) + 2f) * k))
                    }
                }
                // Leuchtende Ringe um kaufbare Knoten
                for (n in nodes) if (n.buyable && n.stage == 2) {
                    val p = center + (n.pos + Offset(0f, -6f)) * k
                    val pulse = 0.5f + 0.5f * sin(t * 4 + n.pos.x * 0.01f)
                    drawCircle(Brush.radialGradient(listOf(Pal.gold.copy(alpha = 0.35f + 0.25f * pulse), Color.Transparent), p, 70f * k), 70f * k, p)
                }
                drawCircle(Brush.radialGradient(listOf(coreColor.copy(alpha = 0.5f), Color.Transparent), center, 120f * k), 120f * k, center)
            }
            val mid = world / 2
            Box(Modifier.offset((mid - 58).dp, (mid - 58).dp).size(116.dp).clip(CircleShape).background(Color(0xFF0F1A24)).border(2.dp, coreColor, CircleShape), contentAlignment = Alignment.Center) {
                Text("$coreTitle\n$coreText", color = coreColor, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            // Bereichsnamen nah am Kern – überlappen so nie mit Knoten am Rand
            for (b in branches) {
                val a = Math.toRadians(b.angleDeg.toDouble()).toFloat()
                val r = TreeLayout.RING0 + 8f
                val p = Offset(mid + cos(a) * r, mid + sin(a) * r)
                Box(Modifier.offset((p.x - 110).dp, (p.y - 13).dp).width(220.dp), contentAlignment = Alignment.Center) {
                    Text(
                        b.text, color = b.color, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center,
                        modifier = Modifier.clip(R50).background(Color(0xE60B1220)).border(1.dp, b.color.copy(alpha = 0.5f), R50).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            for (n in nodes) {
                val i = idx.getValue(n.id)
                val ap = appear[i].value
                if (ap > 0.01f) key(n.id) {
                    val p = Offset(mid, mid) + n.pos
                    val sel = selected == n.id
                    if (n.stage == 1) {
                        // Knospe: kündigt die nächste Ebene an
                        Box(
                            Modifier.offset((p.x - 22).dp, (p.y - 22).dp).size(44.dp).graphicsLayer { scaleX = ap * (1f + 0.06f * sin(t * 2 + p.x)); scaleY = scaleX; alpha = 0.9f }
                                .clip(CircleShape).background(n.color.copy(alpha = 0.10f)).border(if (sel) 3.dp else 1.5.dp, if (sel) Color.White else n.color.copy(alpha = 0.35f), CircleShape)
                                .clickable { onSelect(n.id) },
                            contentAlignment = Alignment.Center,
                        ) { Text("?", color = n.color.copy(alpha = 0.6f), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    } else {
                        val pulse = pulses[i].value
                        val bloom = grow[i].value.let { if (n.status == NodeStatus.UNLOCKED && it < 1f) 1f + 0.25f * sin(it * Math.PI.toFloat()) else 1f }
                        Column(
                            Modifier.offset((p.x - 60).dp, (p.y - 38).dp).width(120.dp).graphicsLayer { scaleX = pulse * ap * bloom; scaleY = pulse * ap * bloom; alpha = ap }.clickable { onSelect(n.id) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(64.dp).clip(CircleShape)
                                    .background(when (n.status) { NodeStatus.UNLOCKED -> n.color.copy(alpha = 0.85f); NodeStatus.AVAILABLE -> n.color.copy(alpha = 0.22f); NodeStatus.LOCKED -> Color(0xFF151B27) })
                                    .border(if (sel || n.buyable) 4.dp else 2.dp, when { sel -> Color.White; n.buyable -> Pal.gold; n.status == NodeStatus.LOCKED -> Color(0x33FFFFFF); else -> n.color }, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(if (n.status == NodeStatus.LOCKED) "🔒" else n.icon, fontSize = 24.sp)
                            }
                            Text(n.label, color = if (n.status == NodeStatus.LOCKED) Pal.faint else Pal.text, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 15.sp)
                            if (n.badge != null) Text(n.badge, color = if (n.buyable) Pal.gold else Pal.dim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text("Ziehen zum Verschieben · Zwei Finger zum Zoomen · Gold = jetzt kaufbar", style = Type.tiny)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                DButton("−", kind = BtnKind.SECONDARY, height = 44.dp) { camera.scale = (camera.scale / 1.25f).coerceAtLeast(0.3f) }
                DButton("+", kind = BtnKind.SECONDARY, height = 44.dp) { camera.scale = (camera.scale * 1.25f).coerceAtMost(2.2f) }
                DButton("Zentrieren", kind = BtnKind.SECONDARY, height = 44.dp) { camera.scale = camera.home; camera.offset = Offset.Zero }
            }
        }
    }
}

/** Liste kaufbarer Knoten für die Seitenleiste. */
@Composable
fun BuyableList(items: List<Triple<String, String, String>>, color: Color, onPick: (String) -> Unit) {
    SectionTitle("Jetzt kaufbar (${items.size})")
    if (items.isEmpty()) Text("Gerade nichts – sammle weiter Punkte oder steige im Level auf.", style = Type.tiny)
    for ((id, name, cost) in items) Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(R12).background(Pal.gold.copy(alpha = 0.08f)).border(1.dp, Pal.gold.copy(alpha = 0.4f), R12)
            .clickable { onPick(id) }.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = Type.small.copy(color = Pal.text, fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f), maxLines = 1)
        Text(cost, style = Type.small.copy(color = color, fontWeight = FontWeight.Bold))
    }
}
