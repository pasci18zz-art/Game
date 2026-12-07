package de.deepcontainer.ui

import androidx.compose.animation.core.animateFloatAsState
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
                for (ring in 1..rings) drawCircle(Color(0x0FFFFFFF), TreeLayout.radius(ring) * k, center, style = androidx.compose.ui.graphics.drawscope.Stroke(2f * k))
                for (n in nodes) {
                    val p = center + n.pos * k
                    val targets = if (n.parents.isEmpty()) listOf(center) else n.parents.mapNotNull { byId[it] }.map { center + it.pos * k }
                    for (q in targets) {
                        when (n.status) {
                            NodeStatus.UNLOCKED -> drawLine(n.color.copy(alpha = 0.85f), q, p, 6f * k)
                            NodeStatus.AVAILABLE -> drawLine(
                                (if (n.buyable) Pal.gold else n.color).copy(alpha = 0.45f + 0.25f * sin(t * 3)), q, p, 4f * k,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f * k, 12f * k), -t * 40f),
                            )
                            NodeStatus.LOCKED -> drawLine(Color(0x22FFFFFF), q, p, 3f * k)
                        }
                    }
                }
                // Leuchtende Ringe um kaufbare Knoten
                for (n in nodes) if (n.buyable) {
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
                val r = TreeLayout.RING0 + TreeLayout.RING * 0.42f
                val p = Offset(mid + cos(a) * r, mid + sin(a) * r)
                Box(Modifier.offset((p.x - 78).dp, (p.y - 14).dp).width(156.dp), contentAlignment = Alignment.Center) {
                    Text(
                        b.text, color = b.color, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center,
                        modifier = Modifier.clip(R50).background(Color(0xE60B1220)).border(1.dp, b.color.copy(alpha = 0.5f), R50).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            for (n in nodes) {
                val p = Offset(mid, mid) + n.pos
                val sel = selected == n.id
                val pulse by animateFloatAsState(if (sel) 1.12f else 1f, label = "node")
                Column(
                    Modifier.offset((p.x - 60).dp, (p.y - 38).dp).width(120.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }.clickable { onSelect(n.id) },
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
