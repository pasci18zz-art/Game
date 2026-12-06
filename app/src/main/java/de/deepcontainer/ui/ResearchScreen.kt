package de.deepcontainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*

@Composable
fun ResearchScreen() {
    val g = gameTicking()
    val e = g.engine
    var area by remember { mutableStateOf<ResearchArea?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Glass(padding = 10.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Forschungsterminal", style = Type.title)
                    Text("Plätze ${e.state.researchActive.size}/${e.researchSlots()} · abgeschlossen ${e.state.researchDone.size}/${Research.all.size} · läuft nur bei geöffnetem Spiel", style = Type.small)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (f in FragmentType.entries) Pill("${f.icon} ${e.state.frag(f)}", c(f.color))
                }
            }
            Row(Modifier.horizontalScrollRow().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Alle", area == null) { area = null }
                for (a in ResearchArea.entries) {
                    val done = Research.all.count { it.area == a && it.id in e.state.researchDone }
                    val tot = Research.all.count { it.area == a }
                    Chip("${a.icon} ${a.title}  $done/$tot", area == a, color = c(a.color)) { area = a }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val list = Research.all.filter { area == null || it.area == area }.sortedWith(compareBy({ order(e, it.id) }, { it.tier }, { it.cost }))
        LazyVerticalGrid(GridCells.Adaptive(300.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            items(list, key = { it.id }) { ResearchCard(it) }
        }
    }
}

private fun order(e: GameEngine, id: String): Int = when {
    e.state.researchActive.any { it.id == id && it.remaining <= 0 } -> 0
    e.state.researchActive.any { it.id == id } -> 1
    e.researchBlocker(id) == null -> 2
    e.researchStatus(id) == NodeStatus.AVAILABLE -> 3
    id in e.state.researchDone -> 5
    else -> 4
}

@Composable
private fun ResearchCard(d: ResearchDef) {
    val g = gameTicking()
    val e = g.engine
    val col = c(d.area.color)
    val done = d.id in e.state.researchDone
    val active = e.state.researchActive.firstOrNull { it.id == d.id }
    val status = e.researchStatus(d.id)
    val locked = status == NodeStatus.LOCKED && active == null
    Column(
        Modifier.fillMaxWidth().clip(R16).background(if (done) col.copy(alpha = 0.08f) else Pal.panel)
            .border(1.dp, when { active != null && active.remaining <= 0 -> Pal.gold; active != null -> col; done -> col.copy(alpha = 0.4f); else -> Pal.stroke }, R16)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (locked) "🔒" else d.area.icon, fontSize = 22.sp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(d.name, style = Type.h3.copy(color = if (locked) Pal.dim else Pal.text), maxLines = 2)
                Text("Stufe ${d.tier} · ${d.area.title}", style = Type.tiny)
            }
            if (done) Pill("✓", Pal.good)
        }
        Text(d.description, style = Type.small, modifier = Modifier.padding(top = 6.dp))
        Text("Ergebnis: ${d.reward}", style = Type.small.copy(color = col), modifier = Modifier.padding(top = 4.dp))
        if (!done && active == null) {
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill("${Fmt.num(e.researchCost(d))} Cr", Pal.gold)
                Pill("⏱ ${Fmt.duration(e.researchTime(d))}", Pal.cyan)
                for ((f, n) in d.fragments) Pill("${f.icon} $n", c(f.color))
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            active != null && active.remaining <= 0 -> DButton("Ergebnis abholen", Modifier.fillMaxWidth(), kind = BtnKind.GOLD) { g.act(Sfx.RESEARCH) { claimResearch(d.id) } }
            active != null -> {
                Bar((1 - active.remaining / active.total).toFloat(), Modifier.fillMaxWidth(), color = col, height = 10.dp)
                Text("noch ${Fmt.duration(active.remaining)}", style = Type.tiny, modifier = Modifier.padding(top = 4.dp))
            }
            done -> Text("Abgeschlossen", style = Type.small.copy(color = Pal.good))
            else -> {
                val b = e.researchBlocker(d.id)
                DButton(b ?: "Forschung starten", Modifier.fillMaxWidth(), kind = if (b == null) BtnKind.PRIMARY else BtnKind.SECONDARY, enabled = b == null, height = 44.dp) {
                    g.act(Sfx.MACHINE) { startResearch(d.id) }
                }
            }
        }
    }
}
