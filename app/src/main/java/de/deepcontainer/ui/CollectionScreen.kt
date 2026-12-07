package de.deepcontainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AlbumView(val label: String) { ALL("Alle"), MISSING("Fehlend"), CONTAINER("Nach Container"), CATEGORY("Nach Kategorie"), RARITY("Nach Seltenheit"), INVENTORY("Inventar"), MODS("Modifikator-Archiv"), SECRETS("Geheim") }

@Composable
fun CollectionScreen() {
    val g = game()
    val e = g.engine
    var view by remember { mutableStateOf(AlbumView.ALL) }
    var filterContainer by remember { mutableStateOf<String?>(null) }
    var filterCat by remember { mutableStateOf<Category?>(null) }
    var filterRarity by remember { mutableStateOf<Rarity?>(null) }
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Fortschritt & Meilensteine
        Glass(Modifier.width(300.dp).fillMaxHeight()) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SectionTitle("Sammlungsfortschritt")
                Text("${e.discoveredRegularCount()} von ${Items.regular.size}", style = Type.title)
                Text("Gegenständen entdeckt", style = Type.small)
                Bar(e.collectionProgress().toFloat(), Modifier.fillMaxWidth().padding(vertical = 8.dp), color = Pal.teal, height = 10.dp)
                StatLine("Gesamtfortschritt", Fmt.pct(e.collectionProgress()))
                StatLine("Kategorien abgeschlossen", "${e.completedCategories()} / ${e.categoryCount()}")
                StatLine("Container-Sammlungen", "${e.completedContainers()} / ${Containers.all.size}")
                StatLine("Modifikatoren entdeckt", "${e.state.modsSeen.size} / ${Modifiers.all.size}")
                if (e.state.stats.secretsFound > 0 || e.effects().has("hidden_entries")) StatLine("Geheimsammlung", "${Items.secrets.count { it.id in e.state.discovered }} / ${Items.secrets.size}", color = Pal.gold)
                Spacer(Modifier.height(10.dp))
                SectionTitle("Meilensteine")
                val claimable = e.claimableMilestones().map { it.percent }.toSet()
                for (m in Milestones.all) {
                    val done = m.percent in e.state.milestones
                    Glass(Modifier.fillMaxWidth().padding(vertical = 3.dp), tint = if (m.percent in claimable) Color(0xFF2A2310) else Pal.panel2, border = if (m.percent in claimable) Pal.gold else Pal.stroke, padding = 10.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${m.percent} %", style = Type.h3.copy(color = if (done) Pal.good else Pal.text), modifier = Modifier.width(54.dp))
                            Column(Modifier.weight(1f)) {
                                Text(m.title, style = Type.small.copy(color = Pal.text))
                                Text(m.reward, style = Type.tiny)
                            }
                            if (done) Text("✓", color = Pal.good, fontSize = 18.sp)
                        }
                        if (m.percent in claimable) DButton("Belohnung abholen", Modifier.fillMaxWidth().padding(top = 6.dp), kind = BtnKind.GOLD, height = 44.dp) { g.act(Sfx.ACHIEVEMENT) { claimMilestone(m.percent) } }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (v in AlbumView.entries) {
                    if (v == AlbumView.MODS && !e.effects().has("mod_archive")) continue
                    if (v == AlbumView.SECRETS && !(e.effects().has("hidden_entries") || e.state.stats.secretsFound > 0)) continue
                    val label = if (v == AlbumView.INVENTORY) "Inventar ${e.state.inventory.size}/${e.inventoryCapacity()}" else v.label
                    Chip(label, view == v) { view = v }
                }
            }
            Spacer(Modifier.height(6.dp))
            when (view) {
                AlbumView.CONTAINER -> Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (cd in Containers.all) Chip(cd.name, filterContainer == cd.id, color = c(cd.accent)) { filterContainer = if (filterContainer == cd.id) null else cd.id }
                }
                AlbumView.CATEGORY -> Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (cat in Category.entries.filter { k -> Items.regular.any { it.category == k } }) {
                        val list = Items.regular.filter { it.category == cat }
                        val done = list.all { it.id in e.state.discovered }
                        Chip("${cat.icon} ${cat.label}${if (done) " ✓" else ""}", filterCat == cat, color = c(cat.color)) { filterCat = if (filterCat == cat) null else cat }
                    }
                }
                AlbumView.RARITY -> Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in Rarity.entries) Chip("${r.symbol} ${r.label}", filterRarity == r, color = c(r.color)) { filterRarity = if (filterRarity == r) null else r }
                }
                else -> Unit
            }
            Spacer(Modifier.height(6.dp))
            when (view) {
                AlbumView.INVENTORY -> InventoryGrid()
                AlbumView.MODS -> ModArchive()
                else -> {
                    val list = when (view) {
                        AlbumView.ALL -> Items.regular
                        AlbumView.MISSING -> Items.regular.filter { it.id !in e.state.discovered }
                        AlbumView.CONTAINER -> Items.regular.filter { filterContainer == null || it.containerId == filterContainer }
                        AlbumView.CATEGORY -> Items.regular.filter { filterCat == null || it.category == filterCat }.sortedBy { it.category.ordinal }
                        AlbumView.RARITY -> Items.regular.filter { filterRarity == null || it.rarity == filterRarity }.sortedBy { it.rarity.ordinal }
                        AlbumView.SECRETS -> Items.secrets
                        else -> Items.regular
                    }
                    Text("${list.count { it.id in e.state.discovered }} / ${list.size} entdeckt", style = Type.tiny, modifier = Modifier.padding(bottom = 4.dp))
                    LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(list, key = { it.id }) { def -> game();
                            val known = def.id in e.state.discovered
                            val hl = e.hintLevel()
                            val label = when {
                                known -> def.name
                                def.secret -> "???"
                                hl >= 3 -> def.name
                                hl >= 1 -> def.name.take(1) + "…"
                                else -> "???"
                            }
                            Box(Modifier.clip(R16).clickable { g.detailItem = def.id; g.play(Sfx.TAP) }) {
                                ItemTile(def, emptyList(), size = 80.dp, label = label,
                                    sub = if (known) "×${e.state.discovered.getValue(def.id).count}" else if (def.secret) "" else Containers.byId[def.containerId]?.name?.removePrefix("THE ")?.split(" ")?.joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } },
                                    hidden = !known)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryGrid() {
    val g = game()
    val e = g.engine
    val inv = e.state.inventory
    if (inv.isEmpty()) { EmptyNote("Dein Inventar ist leer.\nBehalte Funde, um sie später zu verkaufen oder in Maschinen zu nutzen."); return }
    Text("Gesamtwert: ${Fmt.num(e.inventoryValue())} Credits", style = Type.small.copy(color = Pal.gold), modifier = Modifier.padding(bottom = 6.dp))
    LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(inv.sortedByDescending { e.value(it).total }, key = { it.uid }) { inst -> game();
            val busy = e.isBusy(inst.uid)
            Glass(tint = Pal.panel2, padding = 8.dp) {
                Box(Modifier.align(Alignment.CenterHorizontally).clickable { g.detailItem = inst.itemId }) { ItemArt(inst.def, inst.mods, 84.dp, animated = inst.mods.isNotEmpty()) }
                Text(inst.def.name, style = Type.small.copy(color = Pal.text), maxLines = 1)
                if (inst.mods.isNotEmpty()) Text(inst.mods.mapNotNull { Modifiers.byId[it]?.name }.joinToString(", "), style = Type.tiny.copy(color = Pal.violet), maxLines = 1)
                Text("${Fmt.num(e.value(inst).total)} Cr" + if (inst.appraised) " · begutachtet" else "", style = Type.tiny.copy(color = Pal.gold))
                DButton(if (busy) "In Bearbeitung" else "Verkaufen", Modifier.fillMaxWidth().padding(top = 4.dp), kind = BtnKind.GOLD, height = 40.dp, enabled = !busy) {
                    e.sellInventory(inst.uid); g.play(Sfx.COINS); g.changed()
                }
            }
        }
    }
}

@Composable
private fun ModArchive() {
    val g = game()
    val e = g.engine
    val sensor = e.mup("lab", "sensor") > 0 || e.effects().has("combo_hints")
    LazyVerticalGrid(GridCells.Adaptive(260.dp), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Modifikatoren", trailing = "${e.state.modsSeen.size} / ${Modifiers.all.size}") }
        items(Modifiers.all, key = { it.id }) { m -> game();
            val seen = m.id in e.state.modsSeen
            val unlocked = m.unlock == null || e.effects().has(m.unlock)
            Glass(tint = Pal.panel2, padding = 10.dp, border = if (seen) c(m.color).copy(alpha = 0.5f) else Pal.stroke) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (seen) m.name else "???", style = Type.h3.copy(color = if (seen) c(m.color) else Pal.faint), modifier = Modifier.weight(1f))
                    Text(if (seen) Fmt.mult(e.modEffectiveMult(m.id)) else "×?", style = Type.h3)
                }
                Text(if (seen) m.description else if (unlocked) "Noch nicht gefunden." else "Noch nicht freigeschaltet (Forschung/Skills).", style = Type.tiny)
                val lvl = e.state.modMastery[m.id] ?: 0
                if (lvl > 0) Text("Analysestufe $lvl", style = Type.tiny.copy(color = Pal.teal))
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Kombinationen", trailing = "${e.state.combosSeen.size} / ${Modifiers.combos.size}") }
        items(Modifiers.combos, key = { it.id }) { cb -> game();
            val seen = cb.id in e.state.combosSeen
            Glass(tint = Pal.panel2, padding = 10.dp, border = if (seen) c(cb.color).copy(alpha = 0.5f) else Pal.stroke) {
                Text(if (seen) cb.name else "Unbekannte Kombination", style = Type.h3.copy(color = if (seen) c(cb.color) else Pal.faint))
                Text(if (seen || sensor) cb.mods.joinToString(" + ") { Modifiers.byId[it]?.name ?: it } + " · Bonus ${Fmt.mult(cb.bonus)}" else "Hinweis: Modifier Lab · Kombinationssensor", style = Type.tiny)
                if (seen) Text(cb.description, style = Type.tiny.copy(fontStyle = FontStyle.Italic))
            }
        }
    }
}

@Composable
fun ItemDetailHost() {
    val g = game()
    val id = g.detailItem ?: return
    val def = Items.byId[id] ?: return
    val e = g.engine
    val d = e.state.discovered[id]
    val known = d != null
    val hl = e.hintLevel()
    val df = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY)
    Box(Modifier.fillMaxSize().background(Color(0xCC05080F)).clickable(remember { MutableInteractionSource() }, null) { g.detailItem = null }, contentAlignment = Alignment.Center) {
        Glass(Modifier.widthIn(max = 640.dp).padding(16.dp).clickable(remember { MutableInteractionSource() }, null) {}, tint = Color(0xFF111A29), border = c(def.rarity.color).copy(alpha = 0.6f), padding = 20.dp, opaque = true) {
            Row {
                if (known) ItemArt(def, emptyList(), 180.dp) else UnknownArt(def, 180.dp, showEmojiShadow = true)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    if (!def.secret || known) RarityTag(def.rarity)
                    Text(
                        when { known -> def.name; def.secret -> "Verborgener Eintrag"; hl >= 3 -> def.name; hl >= 1 -> def.name.take(1) + "…"; else -> "Unbekannter Gegenstand" },
                        style = Type.title.copy(fontSize = 22.sp), modifier = Modifier.padding(top = 6.dp),
                    )
                    val desc = when {
                        known && def.id == "secret_undefined" -> Secrets.undefinedDescription(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY), e.collectionProgress())
                        known -> def.description
                        def.secret -> "Keine Hinweise. Vielleicht findest du ihn, wenn du nicht suchst."
                        hl >= 2 -> def.description.take(22) + "…"
                        else -> "Noch nicht entdeckt."
                    }
                    Text(desc, style = Type.body.copy(fontStyle = FontStyle.Italic, color = Pal.dim), modifier = Modifier.padding(vertical = 6.dp))
                    if (!def.secret || known) {
                        StatLine("Container", Containers.byId[def.containerId]?.name ?: "–")
                        StatLine("Kategorie", "${def.category.icon} ${def.category.label}")
                    }
                    if (known) {
                        StatLine("Basiswert", "${Fmt.num(def.baseValue)} Cr")
                        StatLine("Erstmals entdeckt", df.format(Date(d!!.firstAt)))
                        StatLine("Insgesamt gefunden", "${d.count}×")
                        StatLine("Höchster Wert", "${Fmt.num(d.bestValue)} Cr")
                        if (d.mods.isNotEmpty()) StatLine("Gefundene Modifikatoren", d.mods.mapNotNull { Modifiers.byId[it]?.name }.joinToString(", "))
                        if (e.effects().has("catalog")) {
                            StatLine("Fundchance (aktuell)", Fmt.pct(e.odds(def.containerId).itemChance(def.id)))
                            StatLine("Fragmente beim Zerlegen", def.fragment?.label ?: "nicht zerlegbar")
                            StatLine("Wertspanne", "${Fmt.num(def.baseValue)} – ${Fmt.num(e.valueOf(def, listOf("absolute", "divine", "infinite"), def.containerId, true).total)}")
                        }
                    } else if (!def.secret) {
                        StatLine("Mögliche Seltenheit", def.rarity.label, color = c(def.rarity.color))
                        StatLine("Gegenstandsstufe", "${def.tier} " + if (def.tier > e.effectiveTier(def.containerId)) "(noch gesperrt)" else "(verfügbar)")
                    }
                    if (!def.secret || known) StatLine("Mögliche Modifikatoren", "${e.availableModifiers().size} von ${Modifiers.all.size}")
                }
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!known && !def.secret && e.machineUnlocked("indexer")) {
                    val b = e.beamBlocker(def.id)
                    DButton(b ?: "Suchstrahl · ${Fmt.num(e.beamCost(def.id))}", Modifier.weight(1f), kind = BtnKind.SECONDARY, enabled = b == null) { g.act(Sfx.MACHINE) { setBeam(def.id) } }
                }
                if (known && e.machineUnlocked("duplicator")) {
                    val b = e.duplicateBlocker(def.id, null)
                    DButton(b ?: "Kopieren · ${Fmt.num(e.duplicateCost(def, emptyList()))}", Modifier.weight(1f), kind = BtnKind.SECONDARY, enabled = b == null) { g.act(Sfx.MACHINE) { startDuplicate(def.id) } }
                }
                DButton("Schließen", Modifier.weight(1f), kind = BtnKind.GHOST) { g.detailItem = null }
            }
        }
    }
}
