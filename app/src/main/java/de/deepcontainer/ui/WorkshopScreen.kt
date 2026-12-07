package de.deepcontainer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*
import kotlinx.coroutines.delay
import kotlin.random.Random

private class Opening(val out: OpenOutcome, val best: Rarity, val start: Float, val k: Float, val containerId: String) {
    val shakeDur = (0.45f + 0.15f * best.ordinal + if (best >= Rarity.MYTHICAL) 0.5f else 0f) * k
    val openDur = 0.4f * k
    val revealDur = (0.35f + 0.12f * best.ordinal) * k
    val total = shakeDur + openDur + revealDur
}

@Composable
fun WorkshopScreen() {
    val g = game()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 1100.dp
        var sideTab by remember { mutableIntStateOf(0) }
        val sideW = if (wide) 370.dp else 310.dp
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ContainerList(Modifier.width(if (wide) 270.dp else 220.dp).fillMaxHeight())
                Stage(Modifier.weight(1f).fillMaxHeight())
                SidePanel(Modifier.width(sideW).fillMaxHeight(), sideTab) { sideTab = it }
            }
            // Maschinenleiste + »Als Nächstes« unten rechts
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                MachineDock(Modifier.weight(1f))
                val goal = nextGoals(game()).firstOrNull()
                Box(Modifier.width(sideW)) {
                    if (goal != null) GoalRow(goal, compact = true) { if (sideTab == 3) goal.go(g) else sideTab = 3; g.play(Sfx.TAP) }
                }
            }
        }
    }
}

@Composable
private fun ContainerList(modifier: Modifier) {
    val g = game()
    val e = g.engine
    val time by rememberClock(false)
    Glass(modifier, padding = 10.dp) {
        SectionTitle("Container")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Containers.all, key = { it.id }) { def -> game();
                val cs = e.state.c(def.id)
                val sel = e.state.selected == def.id
                val border = if (sel) c(def.accent) else Pal.stroke
                Row(
                    Modifier.fillMaxWidth().clip(R12)
                        .background(if (sel) c(def.accent).copy(alpha = 0.14f) else Color(0x08FFFFFF))
                        .border(1.dp, border, R12)
                        .clickable {
                            if (cs.unlocked) { e.state.selected = def.id; g.play(Sfx.CLICK); g.changed(false) } else { g.tab = Tab.CONTAINERS; g.play(Sfx.CLICK) }
                        }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContainerArt(def, Modifier.size(52.dp), time, locked = !cs.unlocked)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(def.name, style = Type.h3.copy(fontSize = 13.sp), maxLines = 1)
                        if (cs.unlocked) {
                            Text("Lvl ${e.containerLevel(def.id)} · ${Fmt.num(e.openCost(def.id))} Cr", style = Type.small)
                            val (d, t) = e.containerProgress(def.id)
                            Bar(d / t.toFloat(), Modifier.fillMaxWidth().padding(top = 4.dp), color = c(def.accent), height = 4.dp)
                        } else {
                            Text("🔒 " + (e.unlockBlocker(def.id)?.takeIf { !it.startsWith("Benötigt ${Fmt.num(e.unlockCost(def.id))}") } ?: "Freischalten: ${Fmt.num(e.unlockCost(def.id))} Cr"), style = Type.tiny, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stage(modifier: Modifier) {
    val g = game()
    val e = g.engine
    val def = Containers.byId.getValue(e.state.selected)
    val cs = e.state.c(def.id)
    val time by rememberClock(true)
    var opening by remember { mutableStateOf<Opening?>(null) }
    var result by remember { mutableStateOf<OpenOutcome?>(null) }
    var event by remember { mutableStateOf(SceneEvent.NONE) }
    var eventStart by remember { mutableFloatStateOf(0f) }
    var bounce by remember { mutableFloatStateOf(0f) }
    var fx by remember { mutableStateOf<Opening?>(null) }
    val k = when (g.settings.animSpeed) { 1 -> 0.5f; 2 -> 0.22f; else -> 1f }

    // Seltene Werkstatt-Ereignisse
    LaunchedEffect(Unit) {
        while (true) {
            val clueClock = g.engine.clockMatters()
            delay(if (clueClock) Random.nextLong(25_000, 60_000) else Random.nextLong(45_000, 120_000))
            val pool = mutableListOf(SceneEvent.FLICKER, SceneEvent.CRITTER, SceneEvent.GLOW, SceneEvent.GEAR, SceneEvent.MESSAGE, SceneEvent.CLOCK)
            if (g.engine.clockMatters()) pool += listOf(SceneEvent.CLOCK, SceneEvent.CLOCK, SceneEvent.CLOCK, SceneEvent.CLOCK)
            if (g.state.selected == "lost") pool += listOf(SceneEvent.WINK, SceneEvent.WINK)
            event = pool.random()
            eventStart = time
            delay(if (event == SceneEvent.CLOCK || event == SceneEvent.MESSAGE) 6000 else 4000)
            event = SceneEvent.NONE
        }
    }

    // Sounds der Öffnungssequenz
    LaunchedEffect(opening) {
        val o = opening ?: return@LaunchedEffect
        if (g.settings.animSpeed != 2) g.play(Sfx.SHAKE)
        delay((o.shakeDur * 1000).toLong())
        g.play(Sfx.LATCH)
        delay((o.openDur * 1000).toLong())
        g.play(Sfx.entries[Sfx.REVEAL0.ordinal + o.best.ordinal])
        if (o.best >= Rarity.EPIC) g.buzz(40L + 30L * o.best.ordinal, o.best >= Rarity.LEGENDARY)
        if (o.out.items.any { it.mods.isNotEmpty() }) { delay(150); g.play(Sfx.MODIFIER) }
        if (o.out.newIds.isNotEmpty()) { delay(120); g.play(Sfx.DISCOVERY) }
    }
    val op = opening
    if (op != null && time - op.start >= op.total) { opening = null; result = op.out }

    fun doOpen(count: Int, risky: Boolean) {
        if (opening != null) return
        result = null
        val out = e.open(def.id, count, risky)
        if (out == null) { g.play(Sfx.ERROR); g.toast(e.openBlocker(def.id, count, risky) ?: "Nicht möglich", "⛔", 0xFFF87171); return }
        g.changed()
        g.play(Sfx.OPEN)
        val best = out.items.maxOf { it.def.rarity }
        if (g.settings.autoResult) { result = out; g.play(Sfx.entries[Sfx.REVEAL0.ordinal + best.ordinal]); return }
        opening = Opening(out, best, time, k, def.id)
        fx = opening
    }

    // Gratis-Öffnungen aus Vorfällen (Lieferung, goldener Container) laufen wie normale Öffnungen ab
    val pending = g.pendingResult
    LaunchedEffect(pending) {
        val out = pending ?: return@LaunchedEffect
        g.pendingResult = null
        if (out.items.isEmpty()) return@LaunchedEffect
        if (opening != null) { result = out; return@LaunchedEffect }
        result = null
        g.play(Sfx.OPEN)
        val best = out.items.maxOf { it.def.rarity }
        opening = Opening(out, best, time, k, def.id)
        fx = opening
    }

    // Bühnenbeben ab Mythical
    val fxo = fx
    val quake = if (fxo != null && fxo.best >= Rarity.MYTHICAL && g.settings.animSpeed != 2) {
        val since = time - fxo.start - fxo.shakeDur - fxo.openDur * 0.6f
        if (since in 0f..0.7f) (1f - since / 0.7f) * (6f + 4f * (fxo.best.ordinal - Rarity.MYTHICAL.ordinal)) else 0f
    } else 0f
    Box(modifier.graphicsLayer { translationX = kotlin.math.sin(time * 90f) * quake; translationY = kotlin.math.cos(time * 77f) * quake * 0.6f }.clip(R20).border(1.dp, Pal.stroke, R20)) {
        WorkshopScene(Modifier.matchParentSize(), time, event, time - eventStart, c(def.accent))
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            // Kopfzeile
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(def.name, style = Type.title.copy(color = c(def.accent).lighten(0.4f)))
                    Text(def.tagline, style = Type.small.copy(fontStyle = FontStyle.Italic))
                }
                val lvl = e.containerLevel(def.id)
                Column(horizontalAlignment = Alignment.End) {
                    Pill("Container-Level $lvl", c(def.accent).lighten(0.3f))
                    val next = Containers.levelTable.getOrNull(lvl)
                    if (next != null) {
                        val prev = Containers.levelTable[lvl - 1]
                        Bar(((cs.opens - prev).toFloat() / (next - prev)), Modifier.width(180.dp).padding(top = 6.dp), color = c(def.accent))
                        Text("${cs.opens - prev} / ${next - prev} Öffnungen", style = Type.tiny)
                    } else Text("Maximal", style = Type.tiny)
                }
            }
            // Bühne
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val o = opening
                val t = if (o != null) time - o.start else 0f
                val shake = if (o != null && t < o.shakeDur && g.settings.animSpeed != 2) (t / o.shakeDur).coerceIn(0.2f, 1f) else 0f
                val open = if (o != null) ((t - o.shakeDur) / o.openDur).coerceIn(0f, 1f) else 0f
                val burst = if (o != null && t > o.shakeDur + o.openDur * 0.6f) (1f - (t - o.shakeDur - o.openDur) / o.revealDur).coerceIn(0f, 1f) * if (t < o.shakeDur + o.openDur) (t - o.shakeDur - o.openDur * 0.6f) / (o.openDur * 0.4f) else 1f else 0f
                val wink = if (event == SceneEvent.WINK && def.id == "lost") (kotlin.math.sin((time - eventStart) / 4f * Math.PI.toFloat())).coerceAtLeast(0f) else 0f
                val bounceS = 1f + bounce
                ContainerArt(
                    def,
                    Modifier.fillMaxSize(0.92f).aspectRatio(1f)
                        .graphicsScale(bounceS)
                        .clickable(remember { MutableInteractionSource() }, null) {
                            if (opening != null) { val oo = opening!!; opening = null; result = oo.out; fx = null }
                            else if (wink > 0.2f) { e.winkCaught(); g.changed() }
                            else { g.play(Sfx.TAP); bounce = 0.04f }
                        },
                    time, open = if (result != null) 1f else open, shake = shake, burst = burst, burstColor = c((o?.best ?: Rarity.COMMON).color), wink = wink,
                )
                LaunchedEffect(bounce) { if (bounce > 0f) { delay(120); bounce = 0f } }
                if (o != null && o.best >= Rarity.EPIC && e.effects().has("foresight") && t < o.shakeDur)
                    Text("Etwas Besonderes regt sich…", style = Type.h3.copy(color = c(o.best.color)), modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
                if (o != null) Text("Tippen zum Überspringen", style = Type.tiny, modifier = Modifier.align(Alignment.BottomCenter))
                if (event == SceneEvent.MESSAGE) Glass(Modifier.align(Alignment.TopStart), tint = Color(0xFF07140F), border = Color(0x5534D399), padding = 8.dp) {
                    Text("> SIGNAL VON UNTEN ERKANNT\n> QUELLE: 0x417", color = Color(0xFF34D399), fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                }
                if (event == SceneEvent.CLOCK) Text("04:17", color = Color(0xFFF43F5E), fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.align(Alignment.TopStart).clip(R12).clickable {
                        val clue = e.clockMatters()
                        e.noteHint(); g.changed()
                        if (!clue) g.toast("Die Wanduhr bleibt um 04:17 stehen. Schon wieder.", "🕰️", 0xFFF43F5E)
                        event = SceneEvent.NONE
                    }.padding(8.dp))
            }
            // Bedienung
            Controls(def, opening != null, ::doOpen)
        }
        // Ergebnis
        val res = result
        AnimatedVisibility(res != null, enter = fadeIn() + scaleIn(initialScale = 0.85f), exit = fadeOut(), modifier = Modifier.matchParentSize()) {
            if (res != null) ResultView(res, onClose = { result = null })
        }
        // Effekte (über allem, auch noch kurz über dem Ergebnis: Konfetti)
        if (fxo != null) {
            val ft = time - fxo.start
            if (ft < fxo.total + 2.6f) OpeningFx(Modifier.matchParentSize(), ft, fxo.shakeDur, fxo.openDur, fxo.revealDur, fxo.best, g.settings.animSpeed == 2)
            else fx = null
        }
    }
}

/** Großer, pulsierender »NEU ENTDECKT«-Schriftzug in der Seltenheitsfarbe. */
@Composable
private fun NewBanner(color: Color, r: Rarity) {
    val t by rememberClock(true)
    val pop by androidx.compose.animation.core.animateFloatAsState(1f, androidx.compose.animation.core.spring(dampingRatio = 0.35f, stiffness = 260f), label = "pop")
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val s = (if (started) pop else 0.3f) * (1f + 0.04f * kotlin.math.sin(t * 6f))
    Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
        Text(
            "✦ NEU ENTDECKT ✦",
            style = Type.title.copy(fontSize = 26.sp, letterSpacing = 4.sp, color = color.lighten(0.25f), shadow = androidx.compose.ui.graphics.Shadow(color, blurRadius = 18f + 10f * kotlin.math.sin(t * 5f))),
            modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s },
        )
        if (r >= Rarity.EPIC) Text("${r.label.uppercase()}!", style = Type.tiny.copy(color = color), modifier = Modifier.align(Alignment.BottomCenter).offset(y = 14.dp))
    }
}

private fun Modifier.graphicsScale(s: Float): Modifier = this.graphicsLayer { scaleX = s; scaleY = s }

@Composable
private fun Controls(def: ContainerDef, busy: Boolean, open: (Int, Boolean) -> Unit) {
    val g = game()
    val e = g.engine
    val eff = e.effects()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Kosten pro Öffnung", style = Type.tiny)
            Text("${Fmt.num(e.openCost(def.id))} Credits", style = Type.h2)
            if (eff.has("market")) {
                val ev = e.expectedValue(def.id)
                Text("Ø Wert: ${Fmt.num(ev)} (${if (ev >= e.openCost(def.id)) "+" else ""}${Fmt.num(ev - e.openCost(def.id))})", style = Type.tiny.copy(color = if (ev >= e.openCost(def.id)) Pal.good else Pal.bad))
            }
        }
        if (eff.has("risky_open")) DButton("Experimentell", kind = BtnKind.GOLD, sub = "${Fmt.num(e.openCost(def.id, true))} · +${Fmt.pct(0.6 + eff[Stat.RISKY_LUCK]).removeSuffix(" %")} % Glück", enabled = !busy && e.openBlocker(def.id, 1, true) == null, height = 64.dp) { open(1, true) }
        if (e.state.level >= GameEngine.MULTI_LEVEL || eff.has("multi10"))
            DButton("×5", kind = BtnKind.SECONDARY, sub = Fmt.num(e.openCost(def.id) * 5), enabled = !busy && e.openBlocker(def.id, 5) == null, height = 64.dp, modifier = Modifier.width(110.dp)) { open(5, false) }
        else DButton("×5 🔒", kind = BtnKind.SECONDARY, sub = "ab Level ${GameEngine.MULTI_LEVEL}", enabled = false, height = 64.dp, modifier = Modifier.width(110.dp)) {}
        if (eff.has("multi10")) DButton("×10", kind = BtnKind.SECONDARY, sub = Fmt.num(e.openCost(def.id) * 10), enabled = !busy && e.openBlocker(def.id, 10) == null, height = 64.dp, modifier = Modifier.width(110.dp)) { open(10, false) }
        DButton("OPEN", kind = BtnKind.PRIMARY, sub = if (e.canAfford(e.openCost(def.id))) "Container öffnen" else "Zu wenig Credits", enabled = !busy && e.openBlocker(def.id) == null, height = 64.dp, modifier = Modifier.width(200.dp)) { open(1, false) }
    }
}

@Composable
private fun ResultView(out: OpenOutcome, onClose: () -> Unit) {
    val g = game()
    val e = g.engine
    val soldIds = out.autoSold.map { it.first.uid }.toSet()
    Box(Modifier.fillMaxSize().background(Color(0xCC05080F)).clickable(remember { MutableInteractionSource() }, null) {}, contentAlignment = Alignment.Center) {
        if (out.items.size == 1) {
            val inst = out.items.first()
            val def = inst.def
            val v = e.value(inst)
            val inTray = e.state.tray.any { it.uid == inst.uid }
            Glass(Modifier.widthIn(max = 560.dp).padding(16.dp), tint = Color(0xFF111A29), border = c(def.rarity.color).copy(alpha = 0.6f), padding = 20.dp) {
                val isNew = inst.uid in out.newIds
                if (isNew) NewBanner(c(def.rarity.color), def.rarity)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isNew) NewAura(c(def.rarity.color), power = rarityPower(def.rarity), ring = 5.dp, corner = 20.dp) { ItemArt(def, inst.mods, 160.dp, animated = true) }
                    else ItemArt(def, inst.mods, 170.dp)
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RarityTag(def.rarity)
                            if (inst.uid in out.newIds) Pill("NEU im Album!", Pal.gold)
                            if (inst.uid in out.bonusUids) Pill("Bonusfund", Pal.teal)
                        }
                        if (inst.mods.isNotEmpty()) Text(inst.mods.mapNotNull { Modifiers.byId[it]?.name }.joinToString(" · "), style = Type.small.copy(color = c(Modifiers.byId[inst.mods.first()]?.color ?: 0xFFFFFFFF)), modifier = Modifier.padding(top = 6.dp))
                        Text(def.name, style = Type.title.copy(fontSize = 21.sp), modifier = Modifier.padding(top = 4.dp))
                        Text(if (def.id == "secret_undefined") Secrets.undefinedDescription(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY), e.collectionProgress()) else def.description, style = Type.small.copy(fontStyle = FontStyle.Italic))
                        Text("${def.category.icon} ${def.category.label}", style = Type.tiny, modifier = Modifier.padding(top = 4.dp))
                        for (cb in v.combos) Pill("✦ ${cb.name}: ${cb.description}", c(cb.color), Modifier.padding(top = 4.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Verkaufswert", style = Type.tiny)
                        Text("${Fmt.num(v.total)} Cr", style = Type.num.copy(color = Pal.gold))
                        if (v.cappedMult != 1.0 || v.sellMult != 1.0) Text("Basis ${Fmt.num(v.base)} · Mod ${Fmt.mult(v.cappedMult)} · Boni ${Fmt.mult(v.sellMult)}", style = Type.tiny)
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (inst.uid in soldIds) {
                    Text("Schnellverkauf aktiv: automatisch verkauft.", style = Type.small)
                    DButton("Weiter", Modifier.fillMaxWidth().padding(top = 8.dp)) { onClose() }
                } else if (inTray) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DButton("Verkaufen", Modifier.weight(1f), kind = BtnKind.GOLD, sub = "+${Fmt.num(v.total)}") { e.sellTray(inst.uid); g.play(Sfx.COINS); g.changed(); onClose() }
                        if (!def.secret || true) DButton("Behalten", Modifier.weight(1f), kind = BtnKind.SECONDARY, sub = "Inventar ${e.state.inventory.size}/${e.inventoryCapacity()}") { if (e.keep(inst.uid)) { g.play(Sfx.CLICK); onClose() }; g.changed() }
                        DButton("Ablage", Modifier.weight(1f), kind = BtnKind.GHOST, sub = "später") { onClose() }
                    }
                } else DButton("Weiter", Modifier.fillMaxWidth()) { onClose() }
            }
        } else {
            val remaining = out.items.filter { it.uid !in soldIds && e.state.tray.any { t -> t.uid == it.uid } }
            val sum = remaining.sumOf { e.value(it).total }
            Glass(Modifier.widthIn(max = 760.dp).padding(16.dp), tint = Color(0xFF111A29), padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${out.items.size} Funde", style = Type.title, modifier = Modifier.weight(1f))
                    if (out.newIds.isNotEmpty()) Pill("${out.newIds.size} neu im Album", Pal.gold)
                    if (out.autoSold.isNotEmpty()) Pill("${out.autoSold.size} schnellverkauft (+${Fmt.num(out.autoSold.sumOf { it.second })})", Pal.teal, Modifier.padding(start = 6.dp))
                }
                LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.heightIn(max = 360.dp).padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(out.items, key = { it.uid }) { inst -> game();
                        ItemTile(inst.def, inst.mods, size = 72.dp, label = inst.def.name, sub = Fmt.num(e.value(inst).total), badge = if (inst.uid in out.newIds) "NEU" else null, animated = inst.def.rarity >= Rarity.EPIC || inst.mods.isNotEmpty(), isNew = inst.uid in out.newIds)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DButton("Alle verkaufen", Modifier.weight(1f), kind = BtnKind.GOLD, sub = "+${Fmt.num(sum)}", enabled = remaining.isNotEmpty()) {
                        remaining.forEach { e.sellTray(it.uid) }; g.play(Sfx.COINS); g.changed(); onClose()
                    }
                    DButton("In die Ablage", Modifier.weight(1f), kind = BtnKind.SECONDARY) { onClose() }
                }
            }
        }
    }
}

@Composable
private fun SidePanel(modifier: Modifier, tab: Int, setTab: (Int) -> Unit) {
    val g = game()
    val e = g.engine
    Glass(modifier, padding = 10.dp) {
        // Fortschritt in diesem Container
        val sel = e.state.selected
        val (d, t) = e.containerProgress(sel)
        val def = Containers.byId.getValue(sel)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📖", fontSize = 18.sp)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("Gefunden: $d / $t", style = Type.h3.copy(color = c(def.accent).lighten(0.3f)))
                Text("in ${def.name} · gesamt ${e.discoveredRegularCount()} / ${Items.regular.size}", style = Type.tiny, maxLines = 1)
            }
            Text(Fmt.pct(d / t.coerceAtLeast(1).toDouble()), style = Type.small.copy(color = Pal.text))
        }
        Bar(d / t.coerceAtLeast(1).toFloat(), Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), color = c(def.accent), height = 5.dp)
        Row(Modifier.horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Chancen", tab == 0) { setTab(0) }
            Chip("Upgrades", tab == 1) { setTab(1) }
            Chip("Ablage ${g.state.tray.size}", tab == 2, color = if (g.state.tray.isNotEmpty()) Pal.gold else Pal.cyan) { setTab(2) }
            Chip("Ziele", tab == 3, color = Pal.violet) { setTab(3) }
        }
        Spacer(Modifier.height(8.dp))
        when (tab) {
            0 -> OddsPanel(Modifier.weight(1f))
            1 -> UpgradePanel(Modifier.weight(1f))
            2 -> TrayPanel(Modifier.weight(1f))
            else -> GoalsPanel(Modifier.weight(1f))
        }
    }
}

@Composable
fun OddsPanel(modifier: Modifier, containerId: String? = null, forceItems: Boolean = false) {
    val g = game()
    val e = g.engine
    val id = containerId ?: e.state.selected
    val odds = e.odds(id)
    val cs = e.state.c(id)
    Column(modifier.verticalScroll(rememberScrollState())) {
        SectionTitle("Seltenheiten", trailing = "Σ ${Fmt.pct(odds.rarity.sumOf { it.second })}")
        for ((r, p) in odds.rarity) {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(r.symbol, color = c(r.color), modifier = Modifier.width(18.dp))
                Text(r.label, style = Type.small.copy(color = c(r.color)), modifier = Modifier.width(92.dp))
                Bar(p.toFloat().coerceAtLeast(0.004f), Modifier.weight(1f), color = c(r.color), height = 6.dp)
                Text(Fmt.pct(p), style = Type.small.copy(color = Pal.text), modifier = Modifier.width(76.dp), textAlign = TextAlign.End)
            }
        }
        if (odds.pityActive) Pill("Resonanz aktiv: nächste Öffnung garantiert Epic+", Pal.violet, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(8.dp))
        SectionTitle("Werte")
        StatLine("Glück", "+${Fmt.pct(e.luck(id))}")
        StatLine("Modifikatorchance", Fmt.pct(e.modChance(id)))
        StatLine("Bonusfund-Chance", Fmt.pct(e.bonusFindChance(id)))
        StatLine("Kostenreduktion", "−${Fmt.pct(e.costReduction(id))}")
        e.pityThreshold(id)?.let { StatLine("Resonanz", "${cs.sinceEpic} / $it ohne Epic+") }
        val avail = e.availableItems(id).size
        StatLine("Gegenstände im Pool", "$avail / ${Items.byContainer[id]?.size ?: 0} (Stufe ${e.effectiveTier(id)})")
        if (cs.calibrationLeft > 0) StatLine("Kalibrierung", "+${cs.calibrationLevel * 15} % Glück · ${cs.calibrationLeft} Öffnungen", color = Pal.good)
        if (cs.beamLeft > 0) StatLine("Suchstrahl", "${Items.byId[cs.beamItem]?.let { if (it.id in e.state.discovered) it.name else "Ziel" }} · ${cs.beamLeft} Öffnungen", color = Pal.violet)
        cs.focus?.let { f -> StatLine("Spezialisierung", Category.valueOf(f).label, color = Pal.teal) }
        val showItems = forceItems || e.effects().has("item_odds") || e.mup("scanner", "precision") > 0
        if (showItems) {
            Spacer(Modifier.height(8.dp))
            SectionTitle("Einzelne Gegenstände")
            for ((r, _) in odds.rarity) for ((item, _) in odds.itemsByRarity.getValue(r)) {
                val known = item.id in e.state.discovered
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (known) item.emoji else "❔", modifier = Modifier.width(26.dp))
                    Text(if (known) item.name else "Unbekannt (${r.label})", style = Type.small.copy(color = if (known) Pal.text else Pal.faint), modifier = Modifier.weight(1f), maxLines = 1)
                    Text(Fmt.pct(odds.itemChance(item.id)), style = Type.tiny.copy(color = c(r.color)))
                }
            }
        } else Text("Tipp: Mit »Deep Inspection« (Skill) oder dem Rarity Scanner siehst du die Chance jedes einzelnen Gegenstands.", style = Type.tiny, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun UpgradePanel(modifier: Modifier) {
    val g = game()
    val e = g.engine
    val id = e.state.selected
    val cs = e.state.c(id)
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (e.effects().has("specialize")) item { game();
            Glass(tint = Pal.panel2, padding = 10.dp) {
                Text("🎯 Container Specialization", style = Type.h3)
                Text("Gewicht ×2 für Gegenstände der gewählten Kategorie.", style = Type.tiny)
                val cats = Items.byContainer[id].orEmpty().map { it.category }.distinct()
                Row(Modifier.padding(top = 6.dp).horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("Keine", cs.focus == null) { e.setFocus(id, null); g.changed() }
                    for (cat in cats) Chip("${cat.icon} ${cat.label}", cs.focus == cat.name) { e.setFocus(id, cat); g.changed() }
                }
            }
        }
        items(UpgradeType.entries.filter { e.upgradeVisible(it) }) { t -> game();
            val lvl = cs.up(t)
            val blocker = e.upgradeBlocker(id, t)
            Glass(tint = Pal.panel2, padding = 10.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.icon, fontSize = 22.sp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = Type.h3)
                        Text("Stufe $lvl / ${t.maxLevel}", style = Type.tiny)
                    }
                }
                Text("Aktuell: " + (if (lvl == 0) "–" else t.describe(lvl)), style = Type.small, modifier = Modifier.padding(top = 4.dp))
                if (lvl < t.maxLevel) {
                    Text("Nächste Stufe: " + t.describe(lvl + 1), style = Type.small.copy(color = Pal.teal))
                    Text("Voraussetzung: Containerlevel ${t.levelReq(lvl + 1)}", style = Type.tiny)
                    DButton(if (blocker == null || blocker == "Nicht genug Credits") "Kaufen · ${Fmt.num(e.upgradeCost(id, t))} Cr" else blocker,
                        Modifier.fillMaxWidth().padding(top = 6.dp), kind = BtnKind.SECONDARY, enabled = blocker == null, height = 44.dp) {
                        g.act(Sfx.UNLOCK) { buyUpgrade(id, t) }
                    }
                }
            }
        }
        if (!e.effects().has("adv_mech")) item { Text("Weitere Upgrades (Tiefenkammer, Resonanzspule) schaltet die Fähigkeit »Advanced Mechanisms« frei.", style = Type.tiny) }
    }
}

@Composable
fun Modifier.horizontalScrollRow(): Modifier = this.then(Modifier.horizontalScroll(rememberScrollState()))

@Composable
private fun TrayPanel(modifier: Modifier) {
    val g = game()
    val e = g.engine
    val tray = e.state.tray
    Column(modifier) {
        if (tray.isEmpty()) { EmptyNote("Die Ablage ist leer.\nFunde, über die du noch nicht entschieden hast, landen hier."); return@Column }
        val sum = tray.sumOf { e.value(it).total }
        DButton("Alle verkaufen", Modifier.fillMaxWidth(), kind = BtnKind.GOLD, sub = "+${Fmt.num(sum)} Credits") { e.sellAllTray(); g.play(Sfx.COINS); g.changed() }
        Text("Inventar: ${e.state.inventory.size} / ${e.inventoryCapacity()}", style = Type.tiny, modifier = Modifier.padding(vertical = 6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tray.reversed(), key = { it.uid }) { inst -> game();
                val v = e.value(inst).total
                Row(Modifier.fillMaxWidth().clip(R12).background(Color(0x0AFFFFFF)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ItemArt(inst.def, inst.mods, 52.dp, animated = false)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(inst.def.name, style = Type.small.copy(color = Pal.text), maxLines = 1)
                        Text(inst.def.rarity.label + if (inst.mods.isNotEmpty()) " · " + inst.mods.mapNotNull { Modifiers.byId[it]?.name }.joinToString(", ") else "", style = Type.tiny.copy(color = c(inst.def.rarity.color)), maxLines = 1)
                        Text("${Fmt.num(v)} Cr", style = Type.tiny.copy(color = Pal.gold))
                    }
                    DButton("💰", kind = BtnKind.GOLD, height = 44.dp, modifier = Modifier.width(52.dp)) { e.sellTray(inst.uid); g.play(Sfx.COINS); g.changed() }
                    Spacer(Modifier.width(4.dp))
                    DButton("🎒", kind = BtnKind.SECONDARY, height = 44.dp, modifier = Modifier.width(52.dp)) { e.keep(inst.uid); g.changed() }
                }
            }
        }
    }
}
