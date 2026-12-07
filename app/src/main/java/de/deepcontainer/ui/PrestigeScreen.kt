package de.deepcontainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*

private const val PWORLD = 1600f
private val Crystal = Color(0xFF7DD3FC)

/** Aufstieg: alles zurücksetzen, Tiefenkristalle erhalten und dauerhaft investieren. */
@Composable
fun PrestigeScreen() {
    val g = game()
    val e = g.engine
    val p = e.state.prestige
    val look = LocalLook.current
    val camera = remember { TreeCamera(0.75f) }
    var focus by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableIntStateOf(0) }
    val nodes = PrestigeTree.all.map { d ->
        val (x, y) = TreeLayout.pos(d)
        val r = e.prestigeRank(d.id)
        TreeNodeUi(d.id, Offset(x, y), c(d.branch.color), d.icon, d.name, if (r > 0) NodeStatus.UNLOCKED else e.prestigeNodeStatus(d.id),
            e.prestigeBuyBlocker(d.id) == null, d.requires, badge = if (r >= d.maxRank) "MAX" else "$r/${d.maxRank} · ${d.cost(r)} 💎")
    }
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadialTree(
            nodes, PWORLD, 3, "💎", "${p.crystals}", Crystal,
            PrestigeBranch.entries.map { BranchLabel("${it.icon} ${it.title}", c(it.color), it.angleDeg) },
            focus, camera, Brush.radialGradient(listOf(lerpColor(Color(0xFF0E2233), look.bg, 0.5f), Color(0xFF060A12))),
            Modifier.weight(1f).fillMaxHeight(),
        ) { focus = it; g.play(Sfx.TAP) }
        Glass(Modifier.width(370.dp).fillMaxHeight()) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SectionTitle("Tiefenkristalle")
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${p.crystals}", style = Type.title.copy(fontSize = 40.sp, color = Crystal))
                    Text("  💎 verfügbar · ${p.totalCrystals} insgesamt", style = Type.small, modifier = Modifier.padding(bottom = 8.dp))
                }
                StatLine("Aufstiegsstufe", "${p.level} · ${look.name}", color = look.accent)
                if (p.level > 0) StatLine("Dauerbonus", "+${p.level * 5} % Verkauf · +${p.level * 2} % Glück", color = Pal.good)
                Spacer(Modifier.height(10.dp))

                // Ausgewählter Knoten
                val sel = focus?.let { PrestigeTree.byId[it] }
                if (sel != null) {
                    val r = e.prestigeRank(sel.id)
                    val b = e.prestigeBuyBlocker(sel.id)
                    Glass(tint = Pal.panel2, border = c(sel.branch.color).copy(alpha = 0.6f)) {
                        Text("${sel.branch.icon} ${sel.branch.title}", style = Type.small.copy(color = c(sel.branch.color)))
                        Text("${sel.icon} ${sel.name}", style = Type.h2)
                        Text(sel.description, style = Type.body, modifier = Modifier.padding(vertical = 6.dp))
                        StatLine("Rang", "$r / ${sel.maxRank}")
                        if (r < sel.maxRank) StatLine("Nächster Rang", "${sel.cost(r)} 💎", color = Crystal)
                        if (sel.requires.isNotEmpty()) StatLine("Voraussetzung", sel.requires.joinToString { PrestigeTree.byId[it]?.name ?: it })
                        if (r < sel.maxRank) DButton(b ?: "Kaufen (${sel.cost(r)} 💎)", Modifier.fillMaxWidth().padding(top = 8.dp), kind = BtnKind.PRIMARY, enabled = b == null) {
                            if (g.act(Sfx.UNLOCK) { buyPrestige(sel.id) }) g.buzz(50, true)
                        }
                    }
                } else Text("Tippe auf einen Knoten. Kristalle bleiben über alle Aufstiege erhalten – die Boni gelten in jedem neuen Durchlauf.", style = Type.small)
                Spacer(Modifier.height(8.dp))
                BuyableList(PrestigeTree.all.filter { e.prestigeBuyBlocker(it.id) == null }.map { Triple(it.id, "${it.icon} ${it.name}", "${it.cost(e.prestigeRank(it.id))} 💎") }, Crystal) { id ->
                    focus = id
                    val (x, y) = TreeLayout.pos(PrestigeTree.byId.getValue(id))
                    camera.center(Offset(x, y))
                }

                // Aufsteigen
                SectionTitle("Aufsteigen")
                val gain = e.prestigeGain()
                val block = e.prestigeBlocker()
                Text("Setzt ALLES zurück: Credits, Container, Album, Skilltree, Forschung, Maschinen, Erfolge. Du behältst Tiefenkristalle, gekaufte Aufstiegs-Boni und Einstellungen. Danach bekommt die Werkstatt ein neues Design.", style = Type.small)
                Spacer(Modifier.height(6.dp))
                for ((label, v) in e.prestigeBreakdown()) StatLine(label, "+" + "%.1f".format(v))
                val gainMult = e.effects()[Stat.CRYSTAL_GAIN]
                if (gainMult > 0) StatLine("Kristallresonanz", "×" + "%.2f".format(1 + gainMult))
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(R12).background(Crystal.copy(alpha = 0.1f)).border(1.dp, Crystal.copy(alpha = 0.5f), R12).padding(10.dp)) {
                    Column {
                        Text("Beim Aufstieg jetzt: +$gain 💎", style = Type.h2.copy(color = Crystal))
                        val next = lookFor(p.level + 1)
                        Text("Neues Design: ${next.name}", style = Type.small.copy(color = next.accent))
                    }
                }
                when (confirm) {
                    0 -> DButton(block ?: "Aufsteigen (+$gain 💎)", Modifier.fillMaxWidth(), kind = BtnKind.GOLD, enabled = block == null) { confirm = 1; g.play(Sfx.CLICK) }
                    1 -> {
                        Text("Wirklich? Dein aktueller Durchlauf wird komplett zurückgesetzt (vorher wird automatisch eine Sicherung angelegt).", style = Type.small.copy(color = Pal.bad))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            DButton("Abbrechen", Modifier.weight(1f), kind = BtnKind.SECONDARY) { confirm = 0 }
                            DButton("Ja, aufsteigen", Modifier.weight(1f), kind = BtnKind.GOLD) { confirm = 0; g.prestige() }
                        }
                    }
                }
                Text("Voraussetzung: Spielerlevel ${PrestigeTree.MIN_LEVEL}. Kristalle gibt es für alles, was du im Durchlauf erreicht hast – nicht nur für Geld.", style = Type.tiny, modifier = Modifier.padding(top = 6.dp))

                SectionTitle("Designs")
                for ((i, th) in PrestigeTree.themes.withIndex()) {
                    val got = i <= p.level
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                        Box(Modifier.size(18.dp).clip(R50).background(Color(th.third).copy(alpha = if (got) 1f else 0.25f)))
                        Text("  Stufe $i · ${th.first}", style = Type.small.copy(color = if (got) Pal.text else Pal.faint, fontWeight = if (i == p.level % PrestigeTree.themes.size) FontWeight.Bold else FontWeight.Normal))
                    }
                }
            }
        }
    }
}
