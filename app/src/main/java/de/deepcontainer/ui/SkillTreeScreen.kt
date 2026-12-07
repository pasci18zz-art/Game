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

private const val WORLD = 2800f

@Composable
fun SkillTreeScreen() {
    val g = game()
    val e = g.engine
    val camera = remember { TreeCamera(0.5f) }
    val sel = g.focusSkill?.let { Skills.byId[it] }
    val nodes = Skills.all.map { s ->
        val (x, y) = TreeLayout.pos(s)
        val st = e.skillStatus(s.id)
        // Der Baum wächst: sichtbar ist, was freigeschaltet oder direkt erreichbar ist; die Ebene dahinter nur als Knospe.
        val stage = when {
            st != NodeStatus.LOCKED -> 2
            s.requires.any { e.skillStatus(it) == NodeStatus.AVAILABLE || e.skillStatus(it) == NodeStatus.UNLOCKED } -> 1
            else -> 0
        }
        TreeNodeUi(s.id, Offset(x, y), c(s.branch.color), s.branch.icon, s.name, st, e.skillBlocker(s.id) == null, s.requires,
            badge = when { st == NodeStatus.UNLOCKED -> null; s.minLevel > e.state.level -> "Lv ${s.minLevel}"; else -> "${s.cost} SP" }, stage = stage)
    }
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadialTree(
            nodes, WORLD, 7, "KERN", "${e.state.skills.size}/${Skills.all.size}", Pal.teal,
            SkillBranch.entries.map { BranchLabel("${it.icon} ${it.title}", c(it.color), it.angleDeg) },
            g.focusSkill, camera, Brush.radialGradient(listOf(lerpColor(Color(0xFF14203A), LocalLook.current.bg, 0.4f), Color(0xFF0A0E18))),
            Modifier.weight(1f).fillMaxHeight(),
        ) { g.focusSkill = it; g.play(Sfx.TAP) }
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
                Spacer(Modifier.height(8.dp))
                val buyable = Skills.all.filter { e.skillBlocker(it.id) == null }
                BuyableList(buyable.map { Triple(it.id, "${it.branch.icon} ${it.name}", "${it.cost} SP") }, Pal.violet) { id ->
                    g.focusSkill = id
                    val (x, y) = TreeLayout.pos(Skills.byId.getValue(id))
                    camera.center(Offset(x, y))
                    g.play(Sfx.TAP)
                }
                val soon = Skills.all.filter { e.skillStatus(it.id) == NodeStatus.AVAILABLE && e.skillBlocker(it.id) != null }.sortedBy { it.minLevel }.take(6)
                if (soon.isNotEmpty()) {
                    SectionTitle("Bald erreichbar")
                    for (s in soon) StatLine("${s.branch.icon} ${s.name}", e.skillBlocker(s.id)?.removePrefix("Benötigt ") ?: "")
                }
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
