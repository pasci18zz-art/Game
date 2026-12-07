package de.deepcontainer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*
import kotlin.math.cos
import kotlin.math.sin

/** Zustand einer Maschine für die Leiste: arbeitet sie, Fortschritt, kurze Statuszeile. */
class DockStatus(val busy: Boolean, val progress: Float?, val label: String, val attention: Boolean = false)

fun dockStatus(e: GameEngine, id: String): DockStatus {
    if (!e.machineUnlocked(id)) return DockStatus(false, null, "gesperrt")
    val s = e.state
    return when (id) {
        "terminal" -> {
            val ready = s.researchActive.count { it.remaining <= 0 }
            val run = s.researchActive.filter { it.remaining > 0 }
            when {
                ready > 0 -> DockStatus(false, 1f, "$ready fertig!", attention = true)
                run.isNotEmpty() -> { val a = run.minBy { it.remaining }; DockStatus(true, (1 - a.remaining / a.total).toFloat(), Fmt.duration(a.remaining)) }
                else -> DockStatus(false, null, "frei", attention = true)
            }
        }
        "opener" -> if (s.opener.queued > 0) DockStatus(true, 1f - s.opener.queued.toFloat() / s.opener.lastBatch.coerceAtLeast(s.opener.queued), "noch ${s.opener.queued}")
            else DockStatus(false, null, "leer", attention = true)
        "mine" -> {
            val m = s.mine
            if (m.running) DockStatus(true, (1 - m.remaining / m.total.coerceAtLeast(1e-6)).toFloat(), "Tiefe ${m.depth + 1} · ${Fmt.duration(m.remaining)}")
            else DockStatus(false, null, if (e.mineBlocker() == null) "bereit · +1 SP" else "Tiefe ${m.depth}", attention = e.mineBlocker() == null)
        }
        "scanner" -> {
            val left = s.c(s.selected).calibrationLeft
            if (left > 0) DockStatus(true, (left / 30f).coerceAtMost(1f), "$left Öffn.") else DockStatus(false, null, if (e.mup("scanner", "calib") > 0) "bereit" else "Scanner")
        }
        "indexer" -> {
            val cs = Containers.all.map { s.c(it.id) }.firstOrNull { it.beamLeft > 0 }
            if (cs != null) DockStatus(true, cs.beamLeft / 50f, "${cs.beamLeft} Öffn.") else DockStatus(false, null, "bereit")
        }
        else -> {
            val jobs = s.jobs.filter { it.machine == id }
            if (jobs.isEmpty()) DockStatus(false, null, "frei", attention = id == "duplicator" && e.effects().has("dup_print"))
            else { val j = jobs.first(); DockStatus(true, (1 - j.remaining / j.total).toFloat().coerceIn(0f, 1f), if (jobs.size > 1) "${jobs.size} Auftr." else Fmt.duration(j.remaining)) }
        }
    }
}

/** Maschinen in der Leiste (die übrigen findet man im Maschinen-Reiter). */
val DOCK_MACHINES = listOf("terminal", "opener", "duplicator", "mine")

/** Maschinenleiste unten in der Werkstatt: animiert, wenn die Maschine arbeitet; Tipp führt direkt hin. */
@Composable
fun MachineDock(modifier: Modifier = Modifier) {
    val g = gameTicking()
    val e = g.engine
    val t by rememberClock(true)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        for (m in DOCK_MACHINES.mapNotNull { Machines.byId[it] }) {
            val st = dockStatus(e, m.id)
            val unlocked = e.machineUnlocked(m.id)
            val col = c(m.color)
            Row(
                Modifier.weight(1f).height(58.dp).clip(R12)
                    .background(if (st.busy) col.copy(alpha = 0.13f) else Color(0x0DFFFFFF))
                    .border(1.dp, when { st.busy -> col.copy(alpha = 0.6f); st.attention && unlocked -> Pal.gold.copy(alpha = 0.35f + 0.25f * sin(t * 3)); else -> Pal.stroke }, R12)
                    .clickable { g.focusMachine = m.id; g.tab = Tab.MACHINES; g.play(Sfx.WHOOSH) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val cx = size.width / 2; val cy = size.height / 2; val r = size.minDimension / 2
                        if (st.busy) {
                            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.45f), Color.Transparent)), r, Offset(cx, cy))
                            rotate(t * 160f, Offset(cx, cy)) {
                                for (i in 0 until 8) {
                                    val a = i * Math.PI.toFloat() / 4
                                    drawLine(col.copy(alpha = 0.8f), Offset(cx + cos(a) * r * 0.62f, cy + sin(a) * r * 0.62f), Offset(cx + cos(a) * r * 0.92f, cy + sin(a) * r * 0.92f), 3f)
                                }
                            }
                        }
                        st.progress?.let { p -> drawArc(col, -90f, 360f * p, false, Offset(cx - r + 2, cy - r + 2), androidx.compose.ui.geometry.Size(r * 2 - 4, r * 2 - 4), style = Stroke(3f)) }
                    }
                    val bob = if (st.busy) sin(t * 8f) * 2.5f else 0f
                    Text(if (unlocked) m.icon else "🔒", fontSize = 20.sp, modifier = Modifier.graphicsLayer { translationY = bob; alpha = if (unlocked) 1f else 0.5f })
                }
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.name, style = Type.tiny.copy(color = if (unlocked) Pal.text else Pal.faint, fontWeight = FontWeight.SemiBold), maxLines = 1)
                    Text(st.label, style = Type.tiny.copy(color = when { st.busy -> col; st.attention && unlocked -> Pal.gold; else -> Pal.faint }), maxLines = 1)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------- Als Nächstes

class Goal(val icon: String, val title: String, val detail: String, val progress: Float?, val color: Color, val go: (GameController) -> Unit)

/** Nächste sinnvolle Ziele – was als Nächstes kommt und wie weit man ist. */
fun nextGoals(g: GameController): List<Goal> {
    val e = g.engine
    val s = e.state
    val out = mutableListOf<Goal>()
    // Sofort erledigbar
    e.claimableMilestones().firstOrNull()?.let { m -> out += Goal("🎁", "Sammlungsbelohnung abholen", "${m.percent} %: ${m.reward}", 1f, Pal.gold) { it.tab = Tab.COLLECTION } }
    val ready = s.researchActive.count { it.remaining <= 0 }
    if (ready > 0) out += Goal("🔬", "Forschung abholen", "$ready Projekt(e) fertig", 1f, Pal.gold) { it.tab = Tab.RESEARCH }
    val buyable = Skills.all.filter { e.skillBlocker(it.id) == null }
    if (buyable.isNotEmpty()) out += Goal("🌳", "${buyable.size} Fähigkeit(en) kaufbar", buyable.take(3).joinToString { it.name }, 1f, Pal.violet) { it.focusSkill = buyable.first().id; it.tab = Tab.SKILLS }
    if (e.machineUnlocked("mine") && !s.mine.running && e.mineBlocker() == null) out += Goal("⛏️", "Tiefenmine bereit", "Schicht ${s.mine.depth + 1} graben: +1 Skillpunkt (${Fmt.num(e.mineLayerCost())} Cr)", null, Color(0xFFD97706)) { it.focusMachine = "mine"; it.tab = Tab.MACHINES }
    if (e.machineUnlocked("opener") && s.opener.queued == 0) out += Goal("🤖", "Automatic Opener steht still", "Nachladen, damit er weiter öffnet", null, Pal.gold) { it.focusMachine = "opener"; it.tab = Tab.MACHINES }
    if (s.researchActive.size < e.researchSlots()) {
        val r = Research.all.filter { e.researchBlocker(it.id) == null }.minByOrNull { e.researchCost(it) }
        if (r != null) out += Goal("🧪", "Forschungsplatz frei", "z. B. ${r.name} (${Fmt.num(e.researchCost(r))} Cr)", null, c(r.area.color)) { it.tab = Tab.RESEARCH }
    }
    // Nächster Container
    Containers.all.firstOrNull { !s.c(it.id).unlocked }?.let { d ->
        val cost = e.unlockCost(d.id)
        val b = e.unlockBlocker(d.id)
        val p = when {
            s.level < d.unlockLevel -> s.level.toFloat() / d.unlockLevel
            else -> (s.credits / cost).toFloat().coerceIn(0f, 1f)
        }
        out += Goal("📦", "Nächster Container: ${d.name}", b ?: "Jetzt freischaltbar!", p, c(d.accent)) { it.tab = Tab.CONTAINERS }
    }
    // Spielerlevel
    val next = s.level + 1
    val unlocks = buildList {
        Containers.all.filter { it.unlockLevel == next && it.index > 0 }.forEach { add(it.name) }
        Skills.all.filter { it.minLevel == next }.take(2).forEach { add(it.name) }
        Research.all.filter { e.researchMinLevel(it) == next }.take(1).forEach { add(it.name) }
    }
    out += Goal("⭐", "Level $next", if (unlocks.isEmpty()) "+1 Skillpunkt" else "Schaltet frei: " + unlocks.joinToString(), (s.xp / e.xpForLevel(s.level)).toFloat(), Pal.violet) { it.tab = Tab.SKILLS }
    // Containerlevel
    val sel = s.selected
    val lvl = e.containerLevel(sel)
    Containers.levelTable.getOrNull(lvl)?.let { need ->
        val prev = Containers.levelTable[lvl - 1]
        val opens = s.c(sel).opens
        val perk = Containers.levelPerk(lvl + 1)
        out += Goal("📈", "${Containers.byId[sel]?.name} Level ${lvl + 1}", "${need - opens} Öffnungen" + (perk?.let { " · $it" } ?: ""), ((opens - prev).toFloat() / (need - prev)).coerceIn(0f, 1f), c(Containers.byId[sel]?.accent ?: 0xFF38BDF8)) { it.tab = Tab.WORKSHOP }
    }
    // Nächste Maschine
    Research.all.firstOrNull { r -> r.flags.any { it.startsWith("m_") } && r.id !in s.researchDone }?.let { r ->
        out += Goal("⚙️", "Neue Maschine: ${r.reward.removePrefix("Maschine: ")}", "Forschung »${r.name}« · " + (e.researchBlocker(r.id)?.takeIf { it != "Nicht genug Credits" } ?: "${Fmt.num(e.researchCost(r))} Cr"), null, Pal.dim) { it.tab = Tab.RESEARCH }
    }
    // Sammlung
    Milestones.all.firstOrNull { it.percent !in s.milestones && e.collectionProgress() * 100 < it.percent }?.let { m ->
        out += Goal("📖", "Sammlung ${m.percent} %", m.reward, (e.collectionProgress() * 100 / m.percent).toFloat(), Pal.teal) { it.tab = Tab.COLLECTION }
    }
    // Aufstieg
    val pb = e.prestigeBlocker()
    out += if (pb == null) Goal("💎", "Aufstieg möglich", "+${e.prestigeGain()} Tiefenkristalle", 1f, Color(0xFF7DD3FC)) { it.tab = Tab.PRESTIGE }
    else Goal("💎", "Aufstieg", pb, (s.level.toFloat() / PrestigeTree.MIN_LEVEL).coerceAtMost(1f), Color(0xFF7DD3FC)) { it.tab = Tab.PRESTIGE }
    return out
}

@Composable
fun GoalsPanel(modifier: Modifier) {
    val g = gameTicking()
    val goals = nextGoals(g)
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionTitle("Als Nächstes")
        for (goal in goals) GoalRow(goal) { goal.go(g); g.play(Sfx.TAP) }
    }
}

@Composable
fun GoalRow(goal: Goal, compact: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(R12).background(goal.color.copy(alpha = 0.07f)).border(1.dp, goal.color.copy(alpha = 0.3f), R12).clickable { onClick() }.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(goal.icon, fontSize = if (compact) 18.sp else 20.sp, modifier = Modifier.width(30.dp))
        Column(Modifier.weight(1f)) {
            Text(goal.title, style = Type.small.copy(color = Pal.text, fontWeight = FontWeight.SemiBold), maxLines = 1)
            Text(goal.detail, style = Type.tiny, maxLines = if (compact) 1 else 2)
            goal.progress?.let { Bar(it, Modifier.fillMaxWidth().padding(top = 4.dp), color = goal.color, height = 4.dp) }
        }
        Text("›", style = Type.h3.copy(color = goal.color), modifier = Modifier.padding(start = 6.dp))
    }
}
