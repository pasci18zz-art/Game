package de.deepcontainer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MachinesScreen() {
    val g = gameTicking()
    val e = g.engine
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Glass(Modifier.width(280.dp).fillMaxHeight(), padding = 10.dp) {
            SectionTitle("Maschinen", trailing = "${e.unlockedMachineCount()} / ${Machines.all.size}")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Machines.all, key = { it.id }) { m -> gameTicking();
                    val unlocked = e.machineUnlocked(m.id)
                    val sel = g.focusMachine == m.id
                    val busy = machineBusy(e, m.id)
                    Row(
                        Modifier.fillMaxWidth().clip(R12).background(if (sel) c(m.color).copy(alpha = 0.15f) else Color(0x08FFFFFF))
                            .border(1.dp, if (sel) c(m.color) else Pal.stroke, R12).clickable { g.focusMachine = m.id; g.play(Sfx.CLICK) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (unlocked) m.icon else "🔒", fontSize = 26.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m.name, style = Type.h3.copy(fontSize = 13.sp), maxLines = 1)
                            Text(if (unlocked) (busy ?: m.tagline) else m.unlockHint, style = Type.tiny.copy(color = if (busy != null) Pal.good else Pal.faint), maxLines = 2)
                        }
                    }
                }
            }
        }
        val m = Machines.byId[g.focusMachine] ?: Machines.all.first()
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Glass(border = c(m.color).copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MachineVisual(m, machineBusy(e, m.id) != null, Modifier.size(130.dp).clickable(remember { MutableInteractionSource() }, null) {
                        g.play(Sfx.TAP)
                        e.tapMachine(m.id)?.let { g.toast(it, m.icon, m.color) }
                        g.changed(false)
                    })
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, style = Type.title.copy(color = c(m.color)))
                        Text(m.tagline, style = Type.small)
                        Text(m.description, style = Type.body, modifier = Modifier.padding(top = 6.dp))
                        Text("Seriennr. DC-${(m.id.hashCode() and 0xFFF).toString(16).uppercase()}-${listOf("04", "17", "0x", "41", "7Ω")[Machines.all.indexOf(m) % 5]} · Prozesse: ${e.state.m(m.id).uses}", style = Type.tiny.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            if (!e.machineUnlocked(m.id)) {
                Glass { Text("Noch gesperrt. Freischaltung: ${m.unlockHint}", style = Type.body); DButton("Zur Forschung", Modifier.padding(top = 8.dp)) { g.tab = Tab.RESEARCH } }
            } else {
                Glass {
                    when (m.id) {
                        "terminal" -> TerminalPanel()
                        "opener" -> OpenerPanel()
                        "scanner" -> ScannerPanel()
                        "mine" -> MinePanel()
                        "duplicator" -> DuplicatorPanel()
                        "lab" -> LabPanel()
                        "extractor" -> ExtractorPanel()
                        "indexer" -> IndexerPanel()
                    }
                }
                Glass { AutomationBox(m.id) }
                Glass { MachineUpgrades(m) }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

private fun machineBusy(e: GameEngine, id: String): String? = when (id) {
    "opener" -> if (e.state.opener.queued > 0) "Öffnet… noch ${e.state.opener.queued}" else null
    "terminal" -> if (e.state.researchActive.isNotEmpty()) "${e.state.researchActive.size} Forschung(en)" else null
    else -> e.state.jobs.filter { it.machine == id }.takeIf { it.isNotEmpty() }?.let { "${it.size} Auftrag/Aufträge" }
}

@Composable
fun MachineVisual(m: MachineDef, busy: Boolean, modifier: Modifier) {
    val t by rememberClock(true)
    val col = c(m.color)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2; val cy = size.height / 2; val r = size.minDimension / 2
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = if (busy) 0.4f else 0.18f), Color.Transparent)), r, Offset(cx, cy))
            val speed = if (busy) 120f else 18f
            rotate(t * speed, Offset(cx, cy)) {
                drawCircle(Color(0xFF263245), r * 0.62f, Offset(cx, cy))
                for (i in 0 until 10) { val a = i * PI.toFloat() / 5; drawRect(Color(0xFF263245), Offset(cx + cos(a) * r * 0.66f - r * 0.07f, cy + sin(a) * r * 0.66f - r * 0.07f), Size(r * 0.14f, r * 0.14f)) }
                drawCircle(col.copy(alpha = 0.7f), r * 0.62f, Offset(cx, cy), style = Stroke(3f))
            }
            rotate(-t * speed * 1.6f, Offset(cx + r * 0.55f, cy + r * 0.55f)) {
                drawCircle(Color(0xFF334155), r * 0.25f, Offset(cx + r * 0.55f, cy + r * 0.55f))
                for (i in 0 until 6) { val a = i * PI.toFloat() / 3; drawRect(Color(0xFF334155), Offset(cx + r * 0.55f + cos(a) * r * 0.27f - 5f, cy + r * 0.55f + sin(a) * r * 0.27f - 5f), Size(10f, 10f)) }
            }
            if (busy) for (i in 0 until 6) {
                val p = ((t * 0.8f + i / 6f) % 1f)
                drawCircle(col.copy(alpha = 1 - p), 3f, Offset(cx + cos(i * 1.7f) * r * p, cy - r * p))
            }
        }
        Text(m.icon, fontSize = 40.sp)
    }
}

@Composable
private fun MachineUpgrades(m: MachineDef) {
    val g = game()
    val e = g.engine
    SectionTitle("Upgrades")
    for (u in m.upgrades) {
        val lvl = e.mup(m.id, u.id)
        val (cost, frag) = e.machineUpgradeCost(m.id, u.id)
        val b = e.machineUpgradeBlocker(m.id, u.id)
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${u.name}  ·  $lvl/${u.maxLevel}", style = Type.h3)
                Text(u.description, style = Type.tiny)
            }
            if (lvl < u.maxLevel) DButton(
                if (b == null || b == "Nicht genug Credits") "${Fmt.num(cost)} Cr" + (if (u.fragment != null) " + $frag ${u.fragment.icon}" else "") else b,
                Modifier.width(220.dp), kind = BtnKind.SECONDARY, enabled = b == null, height = 44.dp,
            ) { g.act(Sfx.UNLOCK) { buyMachineUpgrade(m.id, u.id) } }
            else Pill("Maximal", Pal.good)
        }
    }
}

@Composable
private fun JobList(machine: String) {
    val g = gameTicking()
    val e = g.engine
    val jobs = e.state.jobs.filter { it.machine == machine }
    if (jobs.isEmpty()) return
    SectionTitle("Laufende Aufträge")
    for ((i, j) in jobs.withIndex()) {
        if (j.kind == "print") {
            val cd = Containers.byId[j.extra ?: ""] ?: continue
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🖨️", fontSize = 20.sp, modifier = Modifier.width(32.dp))
                Column(Modifier.weight(1f)) {
                    Text("Druck: ${e.printCount()}× ${cd.name}", style = Type.small.copy(color = Pal.text))
                    val active = i < e.duplicatorSlots()
                    if (active) Bar((1 - j.remaining / j.total).toFloat(), Modifier.fillMaxWidth(), color = c(cd.accent), height = 6.dp) else Text("Wartet…", style = Type.tiny)
                }
                Text(Fmt.duration(j.remaining.coerceAtLeast(0.0)), style = Type.tiny, modifier = Modifier.padding(start = 8.dp))
            }
            continue
        }
        val def = Items.byId[j.itemId] ?: continue
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(def.emoji, fontSize = 20.sp, modifier = Modifier.width(32.dp))
            Column(Modifier.weight(1f)) {
                Text(def.name + (j.extra?.takeIf { j.machine == "lab" }?.let { " · " + (Modifiers.byId[it]?.name ?: it) } ?: ""), style = Type.small.copy(color = Pal.text))
                val active = if (machine == "duplicator") i < e.duplicatorSlots() else i == 0
                if (active) Bar((1 - j.remaining / j.total).toFloat(), Modifier.fillMaxWidth(), color = Pal.cyan, height = 6.dp) else Text("Wartet…", style = Type.tiny)
            }
            Text(Fmt.duration(j.remaining.coerceAtLeast(0.0)), style = Type.tiny, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun ContainerPicker(selected: String, onPick: (String) -> Unit) {
    val e = game().engine
    Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (cd in Containers.all.filter { e.state.c(it.id).unlocked }) Chip(cd.name.removePrefix("THE "), selected == cd.id, color = c(cd.accent)) { onPick(cd.id) }
    }
}

@Composable
private fun TerminalPanel() {
    val g = gameTicking()
    val e = g.engine
    SectionTitle("Forschungsbetrieb")
    StatLine("Forschungsplätze", "${e.state.researchActive.size} / ${e.researchSlots()}")
    StatLine("Forschungstempo", "+${Fmt.pct(e.effects()[Stat.RESEARCH_SPEED])}")
    StatLine("Forschungsrabatt", "−${Fmt.pct(minOf(0.5, e.effects()[Stat.RESEARCH_COST_RED]))}")
    StatLine("Abgeschlossen", "${e.state.researchDone.size} / ${Research.all.size}")
    for (a in e.state.researchActive) {
        val d = Research.byId[a.id] ?: continue
        Text(d.name, style = Type.small.copy(color = Pal.text), modifier = Modifier.padding(top = 6.dp))
        Bar((1 - a.remaining / a.total).toFloat(), Modifier.fillMaxWidth(), color = c(d.area.color))
        Text(if (a.remaining <= 0) "Bereit zum Abholen" else "noch ${Fmt.duration(a.remaining)}", style = Type.tiny)
    }
    DButton("Zur Forschung", Modifier.padding(top = 10.dp)) { g.tab = Tab.RESEARCH }
    Text("Forschung läuft nur, während das Spiel geöffnet ist.", style = Type.tiny, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun OpenerPanel() {
    val g = gameTicking()
    val e = g.engine
    val op = e.state.opener
    var cid by remember { mutableStateOf(if (op.queued > 0) op.containerId else e.state.selected) }
    var n by remember { mutableIntStateOf(5) }
    val cap = e.openerCapacity()
    SectionTitle("Magazin", trailing = "${op.queued} / $cap")
    if (op.queued > 0) {
        val iv = e.openerInterval()
        Text("Öffnet ${Containers.byId[op.containerId]?.name} – noch ${op.queued}", style = Type.body)
        Bar((1 - op.timer / iv).toFloat(), Modifier.fillMaxWidth().padding(vertical = 6.dp), color = Pal.gold, height = 10.dp)
    } else Text("Leer. Lege bezahlte Öffnungen ein – der Arm öffnet sie nacheinander.", style = Type.small)
    Spacer(Modifier.height(8.dp))
    ContainerPicker(cid) { cid = it }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        DButton("−", kind = BtnKind.SECONDARY, height = 48.dp) { n = (n - 1).coerceAtLeast(1) }
        Text("$n", style = Type.title, modifier = Modifier.width(60.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        DButton("+", kind = BtnKind.SECONDARY, height = 48.dp) { n = (n + 1).coerceAtMost(cap) }
        Spacer(Modifier.width(8.dp))
        DButton("Max", kind = BtnKind.SECONDARY, height = 48.dp) { n = (cap - op.queued).coerceAtLeast(1) }
        Spacer(Modifier.width(12.dp))
        val b = e.loadOpenerBlocker(cid, n)
        DButton(b ?: "Einlegen · ${Fmt.num(e.openCost(cid) * n)} Cr", Modifier.weight(1f), kind = BtnKind.GOLD, enabled = b == null) { g.act(Sfx.LATCH) { loadOpener(cid, n) } }
    }
    StatLine("Zeit pro Öffnung", "%.2f s".format(e.openerInterval()))
    if (e.mup("opener", "comfort") > 0 && op.lastBatch > 0 && op.queued == 0) {
        val b = e.loadOpenerBlocker(op.containerId, op.lastBatch)
        DButton(if (b == null) "Nachladen: ${op.lastBatch}× ${Containers.byId[op.containerId]?.name}" else b, Modifier.fillMaxWidth().padding(top = 6.dp), kind = BtnKind.SECONDARY, enabled = b == null) { g.act(Sfx.LATCH) { loadOpener(op.containerId, op.lastBatch) } }
    }
    if (e.effects().has("opener_rules")) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
        Text("Funde bis Rare automatisch verkaufen (Neues & Modifikatoren bleiben)", style = Type.small, modifier = Modifier.weight(1f))
        Switch(g.settings.openerAutoSell, { g.settings.openerAutoSell = it; g.state.saveCounter++; g.changed() })
    }
    val trayItems = e.state.tray.filter { it.uid in op.tray }
    SectionTitle("Ablage des Openers", trailing = "${trayItems.size}")
    if (trayItems.isNotEmpty()) {
        if (e.mup("opener", "display") > 0) {
            StatLine("Gesamtwert", "${Fmt.num(trayItems.sumOf { e.value(it).total })} Cr", color = Pal.gold)
            StatLine("Verteilung", Rarity.entries.mapNotNull { r -> trayItems.count { it.def.rarity == r }.takeIf { it > 0 }?.let { "${r.symbol}$it" } }.joinToString("  "))
            trayItems.maxByOrNull { e.value(it).total }?.let { StatLine("Bester Fund", e.displayName(it)) }
        }
        Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (inst in trayItems.takeLast(30).reversed()) ItemTile(inst.def, inst.mods, size = 60.dp, sub = Fmt.num(e.value(inst).total))
        }
        if (e.mup("opener", "comfort") > 0) DButton("Ablage verkaufen", Modifier.fillMaxWidth().padding(top = 6.dp), kind = BtnKind.GOLD) { e.sellOpenerTray(); g.play(Sfx.COINS); g.changed() }
        else Text("Entscheide in der Werkstatt-Ablage über jeden Fund (oder Upgrade »Bessere Bedienung«).", style = Type.tiny)
    }
}

@Composable
private fun ScannerPanel() {
    val g = game()
    val e = g.engine
    var cid by remember { mutableStateOf(e.state.selected) }
    ContainerPicker(cid) { cid = it }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f).heightIn(max = 420.dp)) { OddsPanel(Modifier, cid, forceItems = e.mup("scanner", "precision") > 0) }
        Column(Modifier.weight(1f)) {
            if (e.mup("scanner", "categories") > 0) {
                SectionTitle("Kategorien")
                val odds = e.odds(cid)
                val byCat = HashMap<Category, Double>()
                for ((r, p) in odds.rarity) for ((it, q) in odds.itemsByRarity.getValue(r)) byCat[it.category] = (byCat[it.category] ?: 0.0) + p * q
                for ((cat, p) in byCat.entries.sortedByDescending { it.value }) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${cat.icon} ${cat.label}", style = Type.small, modifier = Modifier.weight(1f)); Text(Fmt.pct(p), style = Type.small.copy(color = Pal.text))
                }
            }
            if (e.mup("scanner", "radar") > 0) {
                SectionTitle("Seltenheitsradar")
                val missing = Items.byContainer[cid].orEmpty().filter { it.id !in e.state.discovered }.sortedByDescending { it.rarity }
                if (missing.isEmpty()) Text("Alles gefunden.", style = Type.small)
                for (it in missing.take(6)) Text("${it.rarity.symbol} ${it.rarity.label}-Signal · ${it.category.label}" + if (it.tier > e.effectiveTier(cid)) " (gesperrt)" else "", style = Type.small.copy(color = c(it.rarity.color)))
                val secretHint = when (cid) {
                    "basic" -> "Schwaches Signal: Etwas Kleines, Metallisches ganz unten. Erst ab Containerlevel 10 messbar."
                    "lost" -> "Ein Etikett, das nicht gelesen werden will. (Hidden Entries)"
                    "tech" -> "Die Anzeige oben zählt mit. Zehnmal schnell genug – und sie stürzt ab."
                    "quantum" -> "Ein Objekt ohne Definition. (Unknown Results)"
                    "void" -> "Hier ist… nichts. Wirklich nichts. (Hidden Potential)"
                    else -> "Keine Anomalien."
                }
                Text("Anomalie: $secretHint", style = Type.tiny.copy(color = Pal.gold), modifier = Modifier.padding(top = 6.dp))
            }
            if (e.mup("scanner", "calib") > 0) {
                SectionTitle("Kalibrierung")
                Text("+${e.mup("scanner", "calib") * 15} % Glück für 30 Öffnungen dieses Containers. Mehrfach kalibrieren stapelt (bis 300).", style = Type.small)
                val left = e.state.c(cid).calibrationLeft
                StatLine("Verbleibend", if (left > 0) "$left Öffnungen" else "nicht kalibriert", color = if (left > 0) Pal.good else Pal.faint)
                val b = e.calibrateBlocker(cid)
                DButton(b ?: "Kalibrieren · ${Fmt.num(e.calibrationCost(cid))} Cr", Modifier.fillMaxWidth().padding(top = 6.dp), kind = BtnKind.PRIMARY, enabled = b == null) { g.act(Sfx.MACHINE) { calibrate(cid) } }
            }
        }
    }
}

@Composable
private fun InventoryPicker(filter: (ItemInstance) -> Boolean, empty: String, row: @Composable RowScope.(ItemInstance) -> Unit) {
    val e = game().engine
    val list = e.state.inventory.filter(filter).sortedByDescending { e.value(it).total }
    if (list.isEmpty()) { EmptyNote(empty); return }
    Column {
        for (inst in list.take(40)) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(R12).background(Color(0x08FFFFFF)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemArt(inst.def, inst.mods, 48.dp, animated = false)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(inst.def.name, style = Type.small.copy(color = Pal.text), maxLines = 1)
                Text(inst.def.rarity.label + (if (inst.mods.isNotEmpty()) " · " + inst.mods.mapNotNull { Modifiers.byId[it]?.name }.joinToString(", ") else "") + " · ${Fmt.num(e.value(inst).total)} Cr", style = Type.tiny, maxLines = 1)
            }
            row(inst)
        }
    }
}

@Composable
private fun AnalyzerPanel() {
    val g = game()
    val e = g.engine
    var focus by remember { mutableStateOf<Long?>(null) }
    JobList("analyzer")
    SectionTitle("Gutachten erstellen")
    Text("Ein Gutachten erhöht den Wert dauerhaft um ${Fmt.pct(0.15 + 0.05 * e.mup("analyzer", "bonus") + e.effects()[Stat.APPRAISAL])}.", style = Type.small)
    focus?.let { uid ->
        e.state.inventory.firstOrNull { it.uid == uid }?.let { inst ->
            Glass(tint = Pal.panel2, padding = 10.dp, modifier = Modifier.padding(vertical = 6.dp)) {
                Text("Wertberechnung: ${inst.def.name}", style = Type.h3)
                for ((k, v) in e.value(inst).lines) StatLine(k, v)
            }
        }
    }
    InventoryPicker({ !it.appraised && !e.isBusy(it.uid) }, "Keine unbegutachteten Gegenstände im Inventar.") { inst ->
        DButton("ⓘ", kind = BtnKind.GHOST, height = 40.dp) { focus = inst.uid }
        Spacer(Modifier.width(6.dp))
        val b = e.appraiseBlocker(inst.uid)
        DButton(b ?: "Gutachten · ${Fmt.num(e.appraisalCost(inst))}", kind = BtnKind.SECONDARY, enabled = b == null, height = 40.dp) { g.act(Sfx.MACHINE) { startAppraisal(inst.uid) } }
    }
    if (e.mup("analyzer", "history") > 0 && e.state.bestFinds.isNotEmpty()) {
        SectionTitle("Wertvergleich – deine 30 besten Funde")
        BarChart(e.state.bestFinds.map { it.toFloat() }, Modifier.fillMaxWidth().height(120.dp), Pal.gold)
    }
}

@Composable
private fun DuplicatorPanel() {
    val g = game()
    val e = g.engine
    var query by remember { mutableIntStateOf(Rarity.RARE.ordinal) }
    JobList("duplicator")
    if (e.effects().has("dup_print")) {
        var pcid by remember { mutableStateOf(e.state.lastPrint ?: e.state.selected) }
        SectionTitle("🖨️ Container-Drucker", trailing = "${e.printCount()} pro Paket · +${Fmt.pct(e.printLuck())} Glück")
        Text("Druckt ein Paket Container und öffnet sie mit deutlich besseren Chancen. Funde landen in der Ablage (Schnellverkauf-Regeln gelten).", style = Type.small)
        Spacer(Modifier.height(6.dp))
        ContainerPicker(pcid) { pcid = it }
        val b = e.printBlocker(pcid)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            DButton(b ?: "Drucken · ${Fmt.num(e.printCost(pcid))} Cr", Modifier.weight(1f), kind = BtnKind.GOLD, enabled = b == null, sub = "Dauer ${Fmt.duration(e.printTime(pcid))}") { g.act(Sfx.MACHINE) { startPrint(pcid) } }
        }
        Spacer(Modifier.height(10.dp))
    }
    SectionTitle("Kopieren", trailing = "Plätze ${e.state.jobs.count { it.machine == "duplicator" }}/${e.duplicatorSlots()} · bis ${e.duplicatorMaxRarity().label}")
    Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (r in Rarity.entries.filter { it <= e.duplicatorMaxRarity() }) Chip(r.label, query == r.ordinal, color = c(r.color)) { query = r.ordinal }
    }
    val list = Items.regular.filter { it.id in e.state.discovered && it.rarity.ordinal == query }.sortedBy { it.baseValue }
    if (list.isEmpty()) EmptyNote("Noch keine entdeckten Gegenstände dieser Seltenheit.")
    for (def in list.take(40)) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(def.emoji, fontSize = 22.sp, modifier = Modifier.width(36.dp))
        Column(Modifier.weight(1f)) {
            Text(def.name, style = Type.small.copy(color = Pal.text))
            Text("Dauer ${Fmt.duration(e.duplicateTime(def, emptyList()))} · Wert ${Fmt.num(e.valueOf(def, emptyList(), def.containerId, false).total)}", style = Type.tiny)
        }
        val b = e.duplicateBlocker(def.id, null)
        DButton(b ?: "Kopieren · ${Fmt.num(e.duplicateCost(def, emptyList()))}", kind = BtnKind.SECONDARY, enabled = b == null, height = 40.dp) { g.act(Sfx.MACHINE) { startDuplicate(def.id) } }
    }
    if (e.mup("duplicator", "mods") > 0) {
        SectionTitle("Mit Modifikatoren kopieren (Inventar)")
        InventoryPicker({ it.mods.isNotEmpty() && !it.def.secret }, "Keine Gegenstände mit Modifikatoren im Inventar.") { inst ->
            val b = e.duplicateBlocker(inst.itemId, inst.uid)
            DButton(b ?: "Kopieren · ${Fmt.num(e.duplicateCost(inst.def, inst.mods))}", kind = BtnKind.SECONDARY, enabled = b == null, height = 40.dp) { g.act(Sfx.MACHINE) { startDuplicate(inst.itemId, inst.uid) } }
        }
    }
}

@Composable
private fun LabPanel() {
    val g = game()
    val e = g.engine
    JobList("lab")
    SectionTitle("Analysestufen", trailing = "max. ${e.labMaxMastery()}")
    val known = Modifiers.all.filter { it.id in e.state.modsSeen }
    if (known.isEmpty()) Text("Noch keine Modifikatoren entdeckt.", style = Type.small)
    Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (m in known) Pill("${m.name} ${e.state.modMastery[m.id] ?: 0} · ${Fmt.mult(e.modEffectiveMult(m.id))}", c(m.color))
    }
    SectionTitle("Modifikator analysieren (verbraucht den Gegenstand)")
    InventoryPicker({ it.mods.isNotEmpty() && !e.isBusy(it.uid) }, "Lege Gegenstände mit Modifikatoren ins Inventar, um sie zu analysieren.") { inst ->
        for (mod in inst.mods) {
            val b = e.labBlocker(inst.uid, mod)
            DButton(Modifiers.byId[mod]?.name ?: mod, kind = BtnKind.SECONDARY, enabled = b == null, height = 40.dp, sub = b?.take(18) ?: Fmt.duration(e.labTime(mod))) { g.act(Sfx.MACHINE) { startLabAnalysis(inst.uid, mod) } }
            Spacer(Modifier.width(4.dp))
        }
    }
    if (e.mup("lab", "synth") > 0) {
        SectionTitle("Synthese")
        var mod by remember { mutableStateOf<String?>(null) }
        Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (m in known.filter { (e.state.modMastery[it.id] ?: 0) >= 3 }) Chip(m.name, mod == m.id, color = c(m.color)) { mod = m.id }
        }
        val sm = mod
        if (sm == null) Text("Wähle einen Modifikator mit Analysestufe ≥ 3.", style = Type.tiny)
        else InventoryPicker({ it.mods.isEmpty() && !it.def.secret && !e.isBusy(it.uid) }, "Keine Gegenstände ohne Modifikator im Inventar.") { inst ->
            val b = e.synthBlocker(inst.uid, sm)
            DButton(b ?: "Auftragen · ${Fmt.num(e.synthCost(inst, sm))}", kind = BtnKind.SECONDARY, enabled = b == null, height = 40.dp) { g.act(Sfx.MACHINE) { startSynthesis(inst.uid, sm) } }
        }
    }
}

@Composable
private fun ExtractorPanel() {
    val g = game()
    val e = g.engine
    JobList("extractor")
    SectionTitle("Fragmente")
    Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (f in FragmentType.entries) Pill("${f.icon} ${f.label}: ${e.state.frag(f)}", c(f.color)) }
    SectionTitle("Zerlegen")
    InventoryPicker({ it.def.fragment != null && !e.isBusy(it.uid) }, "Keine zerlegbaren Gegenstände im Inventar. Behalte Funde, um sie hier zu zerlegen.") { inst ->
        val y = e.extractYield(inst).entries.joinToString(" ") { "+${it.value}${it.key.icon}" }
        val b = e.extractBlocker(inst.uid)
        DButton(b ?: "Zerlegen $y", kind = BtnKind.SECONDARY, enabled = b == null, height = 40.dp) { g.act(Sfx.MACHINE) { startExtract(inst.uid) } }
    }
}

@Composable
private fun IndexerPanel() {
    val g = game()
    val e = g.engine
    StatLine("Hinweisstufe", "${e.hintLevel()} / 3")
    if (e.mup("indexer", "analysis") > 0) {
        SectionTitle("Fortschrittsanalyse")
        for (cd in Containers.all) { val (d, t) = e.containerProgress(cd.id); StatLine(cd.name, "$d / $t") }
        for (r in Rarity.entries) { val l = Items.regular.filter { it.rarity == r }; StatLine(r.label, "${l.count { it.id in e.state.discovered }} / ${l.size}", color = c(r.color)) }
    }
    if (e.mup("indexer", "mods") > 0) {
        SectionTitle("Fehlende Modifikatoren")
        val miss = Modifiers.all.filter { it.id !in e.state.modsSeen }
        Text(if (miss.isEmpty()) "Alle entdeckt." else miss.joinToString(", ") { it.name + if (it.unlock != null && !e.effects().has(it.unlock)) " (gesperrt)" else "" }, style = Type.small)
    }
    SectionTitle("Suchstrahl")
    Text("Ein gewählter fehlender Gegenstand wird für 50 Öffnungen seines Containers deutlich wahrscheinlicher.", style = Type.small)
    for (cd in Containers.all.filter { e.state.c(it.id).unlocked }) {
        val cs = e.state.c(cd.id)
        if (cs.beamLeft > 0) StatLine(cd.name, "Strahl aktiv · ${cs.beamLeft} Öffnungen", color = Pal.violet)
    }
    val missing = Items.regular.filter { it.id !in e.state.discovered && e.state.c(it.containerId).unlocked && it.tier <= e.effectiveTier(it.containerId) }.take(40)
    if (missing.isEmpty()) EmptyNote("Keine erreichbaren fehlenden Gegenstände.")
    val hl = e.hintLevel()
    for (def in missing) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        UnknownArt(def, 40.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(when { hl >= 3 -> def.name; hl >= 1 -> def.name.take(1) + "…"; else -> "Unbekannt" } + " · ${def.rarity.label}", style = Type.small.copy(color = c(def.rarity.color)))
            Text("${Containers.byId[def.containerId]?.name} · ${def.category.label}" + if (hl >= 2) " · »${def.description.take(26)}…«" else "", style = Type.tiny, maxLines = 1)
        }
        val b = e.beamBlocker(def.id)
        DButton(b ?: "Anpeilen · ${Fmt.num(e.beamCost(def.id))}", kind = BtnKind.SECONDARY, enabled = b == null, height = 40.dp) { g.act(Sfx.MACHINE) { setBeam(def.id) } }
    }
}


/** Automatiken und Evolutionen einer Maschine (aus dem Skilltree). */
private val machineAutomation = mapOf(
    "terminal" to listOf("research_autoclaim" to "Fertige Forschung automatisch abholen"),
    "opener" to listOf("opener_autorefill" to "Automatisch nachladen (gleiche Menge)"),
    "scanner" to listOf("scanner_auto" to "Gewählten Container automatisch kalibrieren"),
    "duplicator" to listOf("dup_autoprint" to "Nach jedem Druck automatisch weiterdrucken"),
    "indexer" to listOf("indexer_auto" to "Fehlende Gegenstände automatisch anpeilen"),
)
private val machineEvolutions = mapOf(
    "terminal" to listOf("autoresearch", "parallel", "parallel2", "mefficiency2"),
    "opener" to listOf("automation", "autorefill", "openerluck", "openerplus", "overclock", "overclock2", "smart"),
    "scanner" to listOf("autocalib", "deepinspection"),
    "duplicator" to listOf("improvedprod", "printer", "printer2", "autoprint", "autoappraise", "printluck", "parallel", "parallel2"),
    "lab" to listOf("strange", "modvalue", "glitchluck"),
    "extractor" to listOf("improvedprod", "mexpansion"),
    "indexer" to listOf("mexpansion", "autobeam"),
)

@Composable
private fun AutomationBox(machine: String) {
    val g = game()
    val e = g.engine
    val autos = machineAutomation[machine].orEmpty()
    if (autos.isNotEmpty()) {
        SectionTitle("Automatik")
        for ((flag, label) in autos) {
            val has = e.effects().has(flag)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = Type.small.copy(color = if (has) Pal.text else Pal.faint))
                    if (!has) {
                        val src = Skills.all.firstOrNull { flag in it.flags }?.name ?: PrestigeTree.all.firstOrNull { flag in it.flags }?.name
                        Text("Freischalten: ${src ?: "–"}", style = Type.tiny)
                    }
                }
                if (has) Switch(flag !in e.state.automationOff, { on -> e.setAutomation(flag, on); g.play(Sfx.CLICK); g.changed() })
                else Text("🔒", fontSize = 16.sp)
            }
        }
    }
    val evo = machineEvolutions[machine].orEmpty().mapNotNull { Skills.byId[it] }
    if (evo.isNotEmpty()) {
        SectionTitle("Evolutionen (Skilltree)")
        for (s in evo) {
            val st = e.skillStatus(s.id)
            val buy = e.skillBlocker(s.id) == null
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(R12).background(if (buy) Pal.gold.copy(alpha = 0.08f) else Color.Transparent)
                    .clickable { g.focusSkill = s.id; g.tab = Tab.SKILLS; g.play(Sfx.TAP) }.padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(when { st == NodeStatus.UNLOCKED -> "✅"; buy -> "⭐"; else -> "🔒" }, fontSize = 16.sp, modifier = Modifier.width(28.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name, style = Type.small.copy(color = if (st == NodeStatus.UNLOCKED) Pal.text else Pal.dim))
                    Text(s.description, style = Type.tiny, maxLines = 2)
                }
                Text(when { st == NodeStatus.UNLOCKED -> ""; buy -> "${s.cost} SP"; s.minLevel > e.state.level -> "Lv ${s.minLevel}"; else -> "${s.cost} SP" }, style = Type.tiny.copy(color = if (buy) Pal.gold else Pal.faint))
            }
        }
    }
}


@Composable
private fun MinePanel() {
    val g = gameTicking()
    val e = g.engine
    val m = e.state.mine
    val t by rememberClock(true)
    val col = Color(0xFFD97706)
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // Schacht: Schichten werden nach unten dunkler, der Bohrer arbeitet sichtbar
        Canvas(Modifier.width(170.dp).height(300.dp).clip(R12)) {
            val layers = 9
            val lh = size.height / layers
            val first = (m.depth - 4).coerceAtLeast(0)
            for (i in 0 until layers) {
                val layer = first + i
                val dark = (layer / 30f).coerceAtMost(0.85f)
                val base = androidx.compose.ui.graphics.lerp(Color(0xFF8B5E34), Color(0xFF1C1917), dark)
                drawRect(if (layer < m.depth) base.copy(alpha = 0.35f) else base, Offset(0f, i * lh), Size(size.width, lh))
                drawLine(Color(0x33000000), Offset(0f, i * lh), Offset(size.width, i * lh), 2f)
                for (k in 0 until 6) {
                    val x = ((layer * 37 + k * 53) % 100) / 100f * size.width
                    val y = i * lh + ((layer * 17 + k * 29) % 100) / 100f * lh
                    drawCircle(if ((layer + k) % 7 == 0) Color(0xFFFBBF24).copy(alpha = 0.7f) else Color(0x33000000), 3f + (k % 3), Offset(x, y))
                }
            }
            // Schacht bis zur aktuellen Schicht
            val cur = (m.depth - first).coerceAtMost(layers - 1)
            val shaftBottom = cur * lh + if (m.running) lh * (1 - (m.remaining / m.total.coerceAtLeast(1e-6)).toFloat()) else 0f
            drawRect(Color(0xFF0B0F17), Offset(size.width / 2 - 18f, 0f), Size(36f, shaftBottom))
            val shake = if (m.running) sin(t * 40f) * 2f else 0f
            val tip = Offset(size.width / 2 + shake, shaftBottom)
            drawCircle(col, 16f, tip)
            if (m.running) for (k in 0 until 6) {
                val a = t * 7f + k
                drawCircle(Color(0xFFFDE68A).copy(alpha = 0.8f), 3f, tip + Offset(cos(a) * 26f, sin(a) * 10f + 8f))
            }
        }
        Column(Modifier.weight(1f)) {
            SectionTitle("Tiefenmine", trailing = "Tiefe ${m.depth}")
            Text("Jede durchbrochene Schicht = 1 Skillpunkt. Jede Schicht ist härter als die letzte.", style = Type.small)
            Spacer(Modifier.height(8.dp))
            if (m.running) {
                Text("Gräbt Schicht ${m.depth + 1}…", style = Type.h3.copy(color = col))
                Bar((1 - m.remaining / m.total.coerceAtLeast(1e-6)).toFloat(), Modifier.fillMaxWidth().padding(vertical = 6.dp), color = col, height = 10.dp)
                Text("noch ${Fmt.duration(m.remaining)}", style = Type.small)
            } else {
                StatLine("Nächste Schicht", "${m.depth + 1}")
                StatLine("Kosten", "${Fmt.num(e.mineLayerCost())} Cr")
                StatLine("Dauer", Fmt.duration(e.mineLayerTime()))
                val b = e.mineBlocker()
                DButton(b ?: "Schicht ${m.depth + 1} graben (+1 SP)", Modifier.fillMaxWidth().padding(top = 8.dp), kind = BtnKind.GOLD, enabled = b == null, sub = if (b == null) "${Fmt.num(e.mineLayerCost())} Cr · ${Fmt.duration(e.mineLayerTime())}" else null) {
                    g.act(Sfx.MACHINE) { startMine() }
                }
            }
            SectionTitle("Ausblick")
            for (k in 1..3) {
                val layer = m.depth + k + if (m.running) 1 else 0
                StatLine("Schicht ${layer}", "${Fmt.num(e.mineLayerCost(layer - 1))} Cr · ${Fmt.duration(e.mineLayerTime(layer - 1))}")
            }
            Text("Gräbt nur, solange das Spiel geöffnet ist. Ein Aufstieg füllt die Mine wieder auf.", style = Type.tiny, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
