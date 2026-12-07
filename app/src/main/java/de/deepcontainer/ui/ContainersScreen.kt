package de.deepcontainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import de.deepcontainer.core.*

@Composable
fun ContainersScreen() {
    val g = game()
    val e = g.engine
    val time by rememberClock(true)
    LazyVerticalGrid(GridCells.Adaptive(330.dp), Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(Containers.all, key = { it.id }) { def -> game();
            val cs = e.state.c(def.id)
            val unlocked = cs.unlocked
            Glass(tint = Pal.panel, border = if (e.state.selected == def.id) c(def.accent) else Pal.stroke) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ContainerArt(def, Modifier.size(120.dp), time, locked = !unlocked)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(def.name, style = Type.h2.copy(color = c(def.accent).lighten(0.35f)))
                        Text(def.tagline, style = Type.small.copy(fontStyle = FontStyle.Italic))
                        Text(def.design.joinToString(" · "), style = Type.tiny, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                Text(def.description, style = Type.small, modifier = Modifier.padding(vertical = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (cat in def.categories) Pill("${cat.icon} ${cat.label}", c(cat.color))
                }
                Spacer(Modifier.height(8.dp))
                if (unlocked) {
                    val (d, t) = e.containerProgress(def.id)
                    StatLine("Level", "${e.containerLevel(def.id)} · ${Fmt.num(cs.opens.toDouble())} Öffnungen")
                    StatLine("Öffnungskosten", "${Fmt.num(e.openCost(def.id))} Cr (Basis ${Fmt.num(def.baseCost)})")
                    StatLine("Sammlung", "$d / $t")
                    Bar(d / t.toFloat(), Modifier.fillMaxWidth().padding(vertical = 4.dp), color = c(def.accent))
                    StatLine("Bester Fund", cs.bestName?.let { "$it (${Fmt.num(cs.bestValue)})" } ?: "–")
                    Text("Spezialmechaniken: Resonanz (Lvl 10), Doppelfund (Lvl 15), Tiefenecho (Lvl 20), Meisterschaft (Lvl 25)", style = Type.tiny, modifier = Modifier.padding(top = 4.dp))
                    DButton(if (e.state.selected == def.id) "Ausgewählt – zur Werkstatt" else "Auswählen", Modifier.fillMaxWidth().padding(top = 8.dp), kind = if (e.state.selected == def.id) BtnKind.SECONDARY else BtnKind.PRIMARY) {
                        e.state.selected = def.id; g.tab = Tab.WORKSHOP; g.play(Sfx.CLICK); g.changed(false)
                    }
                } else {
                    StatLine("Freischaltung", "${Fmt.num(e.unlockCost(def.id))} Credits")
                    StatLine("Spielerlevel", "${def.unlockLevel}", color = if (e.state.level >= def.unlockLevel) Pal.good else Pal.bad)
                    def.unlockFlag?.let { f -> StatLine("Fähigkeit", Skills.all.first { f in it.flags }.name, color = if (e.effects().has(f)) Pal.good else Pal.bad) }
                    StatLine("Öffnungskosten", "${Fmt.num(def.baseCost)} Cr")
                    val blocker = e.unlockBlocker(def.id)
                    DButton(blocker ?: "Freischalten", Modifier.fillMaxWidth().padding(top = 8.dp), kind = BtnKind.GOLD, enabled = blocker == null) {
                        if (e.unlockContainer(def.id)) { g.play(Sfx.UNLOCK); g.buzz(80, true) } else g.play(Sfx.ERROR)
                        g.changed()
                    }
                }
            }
        }
    }
}
