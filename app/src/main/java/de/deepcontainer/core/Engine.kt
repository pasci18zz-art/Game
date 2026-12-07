package de.deepcontainer.core

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

sealed class GameEvent {
    data class Toast(val text: String, val icon: String = "ℹ️", val color: Long = 0xFF38BDF8) : GameEvent()
    data class LevelUp(val level: Int, val rewards: List<String>) : GameEvent()
    data class ContainerLevelUp(val containerId: String, val level: Int, val perk: String?) : GameEvent()
    data class AchievementUnlocked(val def: AchievementDef, val credits: Double = 0.0) : GameEvent()
    data class ResearchReady(val def: ResearchDef) : GameEvent()
    data class Discovered(val item: ItemDef, val viaMachine: Boolean = false) : GameEvent()
    data class SecretFound(val item: ItemDef) : GameEvent()
    data class MilestoneReached(val m: Milestone) : GameEvent()
    data class MachineDone(val machine: String, val text: String) : GameEvent()
    data object CollectionComplete : GameEvent()
    /** Automatische Verkäufe – die Oberfläche fasst sie zu einer Meldung zusammen. */
    data class Sold(val amount: Double, val count: Int) : GameEvent()
    /** Hinweis der Geschichte (Zwischensequenz + Notizbuch). */
    data class Clue(val clue: ClueDef) : GameEvent()
    data class IncidentStarted(val incident: Incident) : GameEvent()
    data object TrueEnding : GameEvent()
}

/** Vollständige, nachvollziehbare Wertberechnung eines Exemplars. */
data class ValueBreakdown(
    val base: Double,
    val modMult: Double,
    val comboMult: Double,
    val rawMult: Double,
    val cappedMult: Double,
    val sellMult: Double,
    val total: Double,
    val combos: List<ComboDef>,
    val lines: List<Pair<String, String>>,
)

/** Wahrscheinlichkeiten eines Containers: Seltenheit und Gegenstände getrennt berechnet. */
class Odds(
    val rarity: List<Pair<Rarity, Double>>,
    val itemsByRarity: Map<Rarity, List<Pair<ItemDef, Double>>>,
    val pityActive: Boolean,
) {
    /** Absolute Wahrscheinlichkeit eines Gegenstands = P(Seltenheit) × P(Gegenstand | Seltenheit). */
    fun itemChance(id: String): Double {
        for ((r, p) in rarity) {
            val list = itemsByRarity[r] ?: continue
            val hit = list.firstOrNull { it.first.id == id } ?: continue
            return p * hit.second
        }
        return 0.0
    }
    fun rarityChance(r: Rarity) = rarity.firstOrNull { it.first == r }?.second ?: 0.0
}

class OpenOutcome(val items: List<ItemInstance>, val autoSold: List<Pair<ItemInstance, Double>>, val cost: Double, val newIds: Set<Long>, val bonusUids: Set<Long>, val risky: Boolean)

enum class NodeStatus { UNLOCKED, AVAILABLE, LOCKED }

class GameEngine(
    var state: GameState,
    private val rng: Random = Random.Default,
    private val now: () -> Long = { System.currentTimeMillis() },
    private val hour: () -> Int = { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) },
) {
    val events = ArrayDeque<GameEvent>()
    private var effCache: Effects? = null
    /** Zusätzliches Glück für die laufende Maschinenöffnung (Opener/Drucker). */
    private var luckBoost = 0.0
    private var printing = false
    private var machineOpen = false
    /** Qualitätskontrolle des Druckers: der nächste Wurf ist mindestens Epic. */
    private var guaranteeNext = false
    private var appraiseTimer = 0.0
    /** Laufender Vorfall (Lieferung, Glückssträhne …). Wird nicht gespeichert. */
    var incident: Incident? = null
        private set
    private var incidentTimer = 150.0 + Random.nextDouble(0.0, 150.0)

    init { normalize() }

    companion object {
        /** Ab diesem Spielerlevel gibt es ×5-Öffnen. */
        const val MULTI_LEVEL = 8
    }

    /** Repariert/ergänzt geladene Stände (fehlende Container, ungültige Werte). */
    fun normalize() {
        for (c in Containers.all) state.c(c.id)
        state.c("basic").unlocked = true
        if (state.credits.isNaN() || state.credits < 0) state.credits = 0.0
        if (state.createdAt == 0L) state.createdAt = now()
        if (Containers.byId[state.selected] == null || !state.c(state.selected).unlocked) state.selected = "basic"
        state.tray.removeAll { Items.byId[it.itemId] == null }
        state.inventory.removeAll { Items.byId[it.itemId] == null }
        state.discovered.keys.retainAll(Items.byId.keys)
        val maxUid = (state.tray + state.inventory).maxOfOrNull { it.uid } ?: 0
        if (state.nextUid <= maxUid) state.nextUid = maxUid + 1
        Fmt.compact = state.settings.compactNumbers
        invalidate()
    }

    fun invalidate() { effCache = null }
    fun effects(): Effects = effCache ?: Effects.compute(state).also { effCache = it }

    // ------------------------------------------------------------------ Hilfen
    private fun emit(e: GameEvent) { events.addLast(e) }
    private fun newUid() = state.nextUid++
    private fun pay(amount: Double): Boolean {
        if (amount < 0 || amount.isNaN() || state.credits + 1e-6 < amount) return false
        state.credits = max(0.0, state.credits - amount)
        state.stats.creditsSpent += amount
        return true
    }
    private fun earn(amount: Double) {
        if (amount <= 0 || amount.isNaN()) return
        state.credits += amount
        state.stats.creditsEarned += amount
    }
    fun canAfford(amount: Double) = state.credits + 1e-6 >= amount

    // ------------------------------------------------------------------ Spielerlevel
    /** EP-Kurve: am Anfang zügig, ab Level 10 deutlich zäher (spätes Leveln soll nicht den Freischaltungen davonlaufen). */
    fun xpForLevel(level: Int): Double = floor((85.0 * level.toDouble().pow(2.05) + 80.0) * (1 + 0.09 * max(0, level - 10)))

    fun gainXp(raw: Double) {
        if (raw <= 0) return
        state.xp += raw * (1 + effects()[Stat.XP])
        while (state.xp >= xpForLevel(state.level)) {
            state.xp -= xpForLevel(state.level)
            state.level++
            val sp = 1 + if (state.level % 5 == 0) 1 else 0
            state.skillPoints += sp
            val rewards = mutableListOf("+$sp Skillpunkt" + if (sp > 1) "e" else "")
            Containers.all.filter { it.unlockLevel == state.level && it.index > 0 }.forEach { rewards += "${it.name} kann freigeschaltet werden" }
            Research.all.filter { it.minLevel == state.level }.forEach { rewards += "Forschung: ${it.name}" }
            Skills.all.filter { it.minLevel == state.level }.forEach { rewards += "Fähigkeit erreichbar: ${it.name}" }
            if (state.level == MULTI_LEVEL) rewards += "×5-Öffnen freigeschaltet!"
            emit(GameEvent.LevelUp(state.level, rewards))
        }
    }

    // ------------------------------------------------------------------ Container
    fun containerLevel(id: String): Int = Containers.levelFor(state.c(id).opens)
    fun mastery(): Double = 1 + effects()[Stat.LEVEL_MASTERY]

    fun unlockedContainerCount() = Containers.all.count { state.c(it.id).unlocked }

    /** null = freischaltbar, sonst Grund. */
    fun unlockBlocker(id: String): String? {
        val def = Containers.byId[id] ?: return "Unbekannt"
        if (state.c(id).unlocked) return "Bereits freigeschaltet"
        val prev = Containers.all.getOrNull(def.index - 1)
        if (prev != null && !state.c(prev.id).unlocked) return "Erst ${prev.name} freischalten"
        if (state.level < def.unlockLevel) return "Benötigt Spielerlevel ${def.unlockLevel}"
        if (def.unlockFlag != null && !effects().has(def.unlockFlag)) return "Benötigt Fähigkeit »${Skills.all.first { def.unlockFlag in it.flags }.name}«"
        if (!canAfford(unlockCost(id))) return "Benötigt ${Fmt.num(unlockCost(id))} Credits"
        return null
    }

    fun unlockContainer(id: String): Boolean {
        if (unlockBlocker(id) != null) return false
        val def = Containers.byId.getValue(id)
        if (!pay(unlockCost(id))) return false
        state.c(id).unlocked = true
        state.selected = id
        emit(GameEvent.Toast("${def.name} freigeschaltet!", "🔓", def.accent))
        gainXp(150.0 * (def.index + 1))
        afterAction()
        return true
    }

    fun unlockCost(id: String): Double {
        val def = Containers.byId[id] ?: return 0.0
        return floor(def.unlockCost * (1 - min(0.6, effects()[Stat.UNLOCK_RED])))
    }

    fun luck(id: String, risky: Boolean = false): Double {
        val cs = state.c(id)
        val lvl = containerLevel(id)
        val eff = effects()
        var l = eff[Stat.LUCK] + 0.02 * (lvl - 1) * mastery() + 0.06 * cs.up(UpgradeType.LUCKY)
        if (cs.calibrationLeft > 0) l += 0.15 * cs.calibrationLevel
        if (eff.has("category_luck")) l += 0.02 * completedCategories()
        if (risky) l += 0.6 + eff[Stat.RISKY_LUCK]
        if (incident?.kind == IncidentKind.LUCKY) l += Incidents.LUCK_BONUS
        return l + luckBoost
    }

    fun costReduction(id: String): Double {
        val lvl = containerLevel(id)
        val levelRed = min(0.15, 0.008 * (lvl - 1) * mastery())
        return min(0.4, effects()[Stat.COST_RED] + 0.04 * state.c(id).up(UpgradeType.EFFICIENT) + levelRed)
    }

    fun openCost(id: String, risky: Boolean = false): Double {
        val def = Containers.byId.getValue(id)
        val c = def.baseCost * (1 - costReduction(id))
        return floor(c * if (risky) (if (effects().has("risky_cheap")) 1.6 else 2.0) else 1.0).coerceAtLeast(1.0)
    }

    fun modChance(id: String, risky: Boolean = false): Double {
        val lvl = containerLevel(id)
        var p = 0.04 + effects()[Stat.MOD_CHANCE] + 0.015 * state.c(id).up(UpgradeType.MODSCAN) + 0.002 * (lvl - 1) * mastery()
        if (lvl >= 20) p += 0.03
        if (risky) p = 1.0
        return min(if (risky) 1.0 else 0.6, p)
    }

    fun bonusFindChance(id: String): Double {
        val lvl = containerLevel(id)
        return min(0.5, effects()[Stat.BONUS_FIND] + 0.02 * state.c(id).up(UpgradeType.DEPTH) + if (lvl >= 15) 0.03 else 0.0)
    }

    fun pityThreshold(id: String): Int? {
        val cs = state.c(id)
        val active = containerLevel(id) >= 10 || cs.up(UpgradeType.RESONATOR) > 0
        if (!active) return null
        return (Containers.pityBase - 5 * cs.up(UpgradeType.RESONATOR) - effects()[Stat.PITY_RED].toInt()).coerceAtLeast(10)
    }

    fun effectiveTier(id: String): Int = min(3, Containers.levelTier(containerLevel(id)) + state.c(id).up(UpgradeType.CORE) + effects()[Stat.TIER_BONUS].toInt())

    fun availableItems(id: String): List<ItemDef> {
        val tier = effectiveTier(id)
        return Items.byContainer[id].orEmpty().filter { it.tier <= tier }
    }

    fun odds(id: String, risky: Boolean = false): Odds {
        val def = Containers.byId.getValue(id)
        val cs = state.c(id)
        val eff = effects()
        val l = luck(id, risky)
        val high = eff[Stat.HIGH_LUCK]
        val det = cs.up(UpgradeType.DETECTOR)
        val detFactor = listOf(1.0, 1.2, 1.45, 1.8)[det]
        val items = availableItems(id)
        val byR = items.groupBy { it.rarity }
        val pity = guaranteeNext || (pityThreshold(id)?.let { cs.sinceEpic >= it - 1 } ?: false)
        fun weights(usePity: Boolean): MutableList<Pair<Rarity, Double>> {
            val raw = mutableListOf<Pair<Rarity, Double>>()
            for ((r, w) in def.weights) {
                if (byR[r].isNullOrEmpty()) continue
                if (usePity && r < Rarity.EPIC) continue
                var weight = w * (1 + l * r.luckScale)
                if (r >= Rarity.EPIC) weight *= (1 + high * r.luckScale) * detFactor
                raw += r to weight
            }
            return raw
        }
        // Falls (noch) keine Epic+-Gegenstände im Pool sind, greift die Garantie nicht.
        val raw = weights(pity).ifEmpty { weights(false) }
        val sum = raw.sumOf { it.second }
        val rarity = raw.map { it.first to it.second / sum }
        val undiscoveredBonus = 1 + eff[Stat.UNDISCOVERED] + 0.25 * det
        val focus = cs.focus?.takeIf { eff.has("specialize") }
        val beam = if (cs.beamLeft > 0) cs.beamItem else null
        val beamMult = listOf(5.0, 8.0, 12.0, 18.0)[state.m("indexer").upgrades["beam"] ?: 0]
        val itemMap = HashMap<Rarity, List<Pair<ItemDef, Double>>>()
        for ((r, _) in rarity) {
            val list = byR.getValue(r)
            val ws = list.map { item ->
                var w = 1.0
                if (item.id !in state.discovered) w *= undiscoveredBonus
                if (focus != null && item.category.name == focus) w *= 2.0
                if (beam == item.id) w *= beamMult
                item to w
            }
            val s = ws.sumOf { it.second }
            itemMap[r] = ws.map { it.first to it.second / s }
        }
        return Odds(rarity, itemMap, pity)
    }

    /** Erwarteter Verkaufswert einer Öffnung (ohne Modifikatoren) – für Market Knowledge. */
    fun expectedValue(id: String): Double {
        val o = odds(id)
        var ev = 0.0
        for ((r, p) in o.rarity) for ((item, q) in o.itemsByRarity.getValue(r)) {
            ev += p * q * item.baseValue
        }
        val modAvg = 1 + modChance(id) * 1.8
        return ev * modAvg * sellMultiplierFor(id, Rarity.COMMON, false)
    }

    fun openBlocker(id: String, count: Int = 1, risky: Boolean = false): String? {
        val cs = state.c(id)
        if (!cs.unlocked) return "Container gesperrt"
        if (risky && !effects().has("risky_open")) return "Experimental Opening nicht freigeschaltet"
        if (count > 1 && state.level < MULTI_LEVEL && !effects().has("multi10")) return "Mehrfach-Öffnen ab Spielerlevel $MULTI_LEVEL"
        if (count > 5 && !effects().has("multi10")) return "×10 benötigt die Fähigkeit »Bulk Opening«"
        if (count > 10) return "Maximal 10 auf einmal"
        if (!canAfford(openCost(id, risky) * count)) return "Nicht genug Credits"
        return null
    }

    fun open(id: String, count: Int = 1, risky: Boolean = false, viaOpener: Boolean = false, free: Boolean = false): OpenOutcome? {
        val noPay = viaOpener || free
        if (!noPay && openBlocker(id, count, risky) != null) return null
        if (free && !state.c(id).unlocked) return null
        val cost = if (noPay) 0.0 else openCost(id, risky) * count
        if (!noPay && !pay(cost)) return null
        val cs = state.c(id)
        cs.spent += cost
        if (!noPay) {
            val free = effects()[Stat.FREE_OPEN]
            if (free > 0) {
                var refunds = 0
                repeat(count) { if (rng.nextDouble() < free) refunds++ }
                if (refunds > 0) {
                    val back = openCost(id, risky) * refunds
                    state.credits += back; state.stats.creditsSpent -= back; cs.spent -= back
                    emit(GameEvent.Toast(if (refunds == 1) "Gratis-Öffnung! +${Fmt.num(back)} Credits zurück" else "$refunds Gratis-Öffnungen! +${Fmt.num(back)} Credits zurück", "🎟️", 0xFF4ADE80))
                }
            }
        }
        val items = mutableListOf<ItemInstance>()
        val newIds = mutableSetOf<Long>()
        val bonus = mutableSetOf<Long>()
        machineOpen = viaOpener
        repeat(count) {
            val lvlBefore = containerLevel(id)
            cs.opens++
            state.stats.totalOpens++
            if (risky) state.stats.risky++
            if (cs.calibrationLeft > 0) cs.calibrationLeft--
            if (id == "lost") storyLostOpen()
            val inst = rollOne(id, risky)
            if (cs.beamLeft > 0) { cs.beamLeft--; if (inst.itemId == cs.beamItem) { cs.beamLeft = 0; cs.beamItem = null } }
            items += inst
            if (register(inst)) newIds += inst.uid
            if (rng.nextDouble() < bonusFindChance(id)) {
                val b = rollOne(id, false)
                items += b; bonus += b.uid
                if (register(b)) newIds += b.uid
            }
            val lvlAfter = containerLevel(id)
            if (lvlAfter > lvlBefore) {
                emit(GameEvent.ContainerLevelUp(id, lvlAfter, Containers.levelPerk(lvlAfter)))
                gainXp(40.0 * lvlAfter)
            }
        }
        machineOpen = false
        // Schnellverkauf / Ablage
        val sold = mutableListOf<Pair<ItemInstance, Double>>()
        for (inst in items) {
            if (shouldAutoSell(inst, viaOpener)) {
                val v = value(inst).total
                earn(v); state.stats.itemsSold++; sold += inst to v
                state.stats.maxSale = max(state.stats.maxSale, v)
            } else {
                state.tray += inst
                if (viaOpener && !printing) state.opener.tray += inst.uid
            }
        }
        if (viaOpener && sold.isNotEmpty()) emit(GameEvent.Sold(sold.sumOf { it.second }, sold.size))
        trimTray()
        afterAction()
        return OpenOutcome(items, sold, cost, newIds, bonus, risky)
    }

    private fun shouldAutoSell(inst: ItemInstance, viaOpener: Boolean): Boolean {
        val s = state.settings
        val def = inst.def
        if (def.secret) return false
        if (s.quickSellKeepNew && inst.firstDiscovery) return false
        if (s.quickSellKeepMods && inst.mods.isNotEmpty()) return false
        if (viaOpener && s.openerAutoSell && effects().has("opener_rules") && s.quickSellUpTo < 0) return def.rarity <= Rarity.RARE
        if (s.quickSellUpTo >= 0 && def.rarity.ordinal <= s.quickSellUpTo) return true
        if (effects().has("smart_rules") && def.category.name in s.quickSellCategories) return true
        return false
    }

    private fun trimTray() {
        while (state.tray.size > 60) {
            val old = state.tray.removeAt(0)
            val v = value(old).total
            earn(v); state.stats.itemsSold++
            emit(GameEvent.Sold(v, 1))
        }
    }

    private fun rollOne(id: String, risky: Boolean): ItemInstance {
        val cs = state.c(id)
        secretRoll(id)?.let { return it }
        val o = odds(id, risky)
        var x = rng.nextDouble()
        var rarity = o.rarity.last().first
        for ((r, p) in o.rarity) { if (x < p) { rarity = r; break }; x -= p }
        val list = o.itemsByRarity.getValue(rarity)
        var y = rng.nextDouble()
        var item = list.last().first
        for ((it, p) in list) { if (y < p) { item = it; break }; y -= p }
        if (rarity >= Rarity.EPIC) cs.sinceEpic = 0 else cs.sinceEpic++
        guaranteeNext = false
        // Geheimnis: der unendliche Socken
        if (item.id == "basic_einzelner_socken" && "secret_label" in state.discovered && "secret_sock" !in state.discovered &&
            rng.nextDouble() < 0.05 * secretMult()) {
            return secretInstance("secret_sock", id)
        }
        val mods = rollMods(id, risky)
        return ItemInstance(newUid(), item.id, mods, id, now(), firstDiscovery = item.id !in state.discovered)
    }

    fun availableModifiers(): List<ModifierDef> {
        val eff = effects()
        return Modifiers.all.filter { it.unlock == null || eff.has(it.unlock) }
    }

    private fun rollMods(id: String, risky: Boolean): List<String> {
        val p = modChance(id, risky)
        val eff = effects()
        val result = mutableListOf<String>()
        if (rng.nextDouble() >= p) return result
        val pool = availableModifiers().toMutableList()
        fun pick() {
            val s = pool.sumOf { it.weight }
            var x = rng.nextDouble() * s
            for (m in pool) { if (x < m.weight) { result += m.id; pool.remove(m); return }; x -= m.weight }
        }
        pick()
        if (eff.has("mod2") && rng.nextDouble() < p * 0.35 + (if (risky) 0.1 else 0.0)) {
            pick()
            if (eff.has("mod3") && rng.nextDouble() < p * 0.15) pick()
        }
        return result
    }

    private fun secretMult() = 1 + effects()[Stat.SECRET_CHANCE]

    private fun secretRoll(id: String): ItemInstance? {
        val eff = effects()
        val m = secretMult()
        fun chance(sid: String, p: Double): Boolean = sid !in state.discovered && rng.nextDouble() < p * m
        when (id) {
            "tech" -> if ("glitch_armed" in state.flags && "secret_error" !in state.discovered) { state.flags -= "glitch_armed"; return secretInstance("secret_error", id) }
            "basic" -> {
                if (hour() in 3..4 && chance("secret_coffee", 1.0 / 60)) return secretInstance("secret_coffee", id)
                if (containerLevel(id) >= 10 && chance("secret_screw", 1.0 / 1500)) return secretInstance("secret_screw", id)
            }
            "void" -> if (eff.has("hidden_potential") && chance("secret_nothing", 1.0 / 2500)) return secretInstance("secret_nothing", id)
            "quantum" -> if (eff.has("unknown_results") && chance("secret_undefined", 1.0 / 700)) return secretInstance("secret_undefined", id)
            "lost" -> if (eff.has("hidden_entries") && chance("secret_label", 1.0 / 400)) return secretInstance("secret_label", id)
        }
        return null
    }

    private fun secretInstance(sid: String, cid: String) = ItemInstance(newUid(), sid, emptyList(), cid, now(), firstDiscovery = sid !in state.discovered)

    /** Gibt einen geheimen Gegenstand direkt (Rätsel, Interaktionen). */
    fun grantSecret(sid: String): Boolean {
        if (sid in state.discovered || Items.byId[sid] == null) return false
        val inst = secretInstance(sid, Items.byId.getValue(sid).containerId)
        register(inst)
        state.tray += inst
        afterAction()
        return true
    }

    /** Registriert einen Fund: Album, Statistiken, EP. Gibt true bei Erstentdeckung zurück. */
    private fun register(inst: ItemInstance): Boolean {
        val def = inst.def
        val v = value(inst)
        val isNew = def.id !in state.discovered
        val d = state.discovered.getOrPut(def.id) { Discovery(firstAt = now()) }
        d.count++
        d.bestValue = max(d.bestValue, v.total)
        d.mods += inst.mods
        val st = state.stats
        st.rarityCounts[def.rarity.name] = (st.rarityCounts[def.rarity.name] ?: 0) + 1
        if (v.total > st.bestValue) { st.bestValue = v.total; st.bestName = displayName(inst) }
        if (def.rarity.ordinal > st.rarestOrdinal) { st.rarestOrdinal = def.rarity.ordinal; st.rarestName = def.name }
        if (inst.mods.isNotEmpty()) {
            st.modsFound++
            if (inst.mods.size >= 3) st.tripleMods++
            if (v.rawMult > st.highestMult) st.highestMult = v.rawMult
            for (m in inst.mods) if (state.modsSeen.add(m)) emit(GameEvent.Toast("Neuer Modifikator: ${Modifiers.byId[m]?.name}", "✨", Modifiers.byId[m]?.color ?: 0xFFFFFFFF))
            for (c in v.combos) {
                if (state.combosSeen.add(c.id)) emit(GameEvent.Toast("Kombination entdeckt: ${c.name}!", "🌟", c.color))
                st.bestCombo = c.name
            }
        }
        val cs = state.c(inst.containerId)
        cs.valueFound += v.total
        if (v.total > cs.bestValue) { cs.bestValue = v.total; cs.bestName = displayName(inst) }
        recordBest(v.total)
        val cIdx = Containers.byId[inst.containerId]?.index ?: 0
        var xp = def.rarity.xp * 1.2 * (1 + 0.12 * cIdx)
        if (isNew) {
            xp += 15.0 * (def.rarity.ordinal + 1) * (1 + 0.18 * cIdx) * (1 + effects()[Stat.DISCOVERY_XP])
            val finder = effects()[Stat.DISCOVERY_BONUS]
            if (finder > 0) earn(def.baseValue * finder)
            if (def.secret) {
                st.secretsFound++
                emit(GameEvent.SecretFound(def))
            } else emit(GameEvent.Discovered(def, machineOpen))
        }
        gainXp(xp)
        return isNew
    }

    private fun recordBest(v: Double) {
        val b = state.bestFinds
        if (b.size < 30 || v > b.last()) {
            b += v; b.sortDescending()
            while (b.size > 30) b.removeAt(b.lastIndex)
        }
    }

    fun displayName(inst: ItemInstance): String {
        val def = inst.def
        if (inst.mods.isEmpty()) return def.name
        val adj = inst.mods.mapNotNull { Modifiers.byId[it]?.name }.joinToString(", ")
        return "${def.name} ($adj)"
    }

    // ------------------------------------------------------------------ Wert (zentral!)
    fun sellMultiplierFor(containerId: String, rarity: Rarity, appraised: Boolean): Double {
        val eff = effects()
        var m = 1 + eff[Stat.SELL] + 0.10 * state.c(containerId).up(UpgradeType.INTERIOR)
        if (rarity >= Rarity.LEGENDARY) m += eff[Stat.HIGH_VALUE]
        if (eff.has("completion_bonus")) m += 0.03 * completedCategories()
        if (containerLevel(containerId) >= 25) m += 0.10
        if (appraised) m += 0.15 + 0.05 * (state.m("analyzer").upgrades["bonus"] ?: 0) + eff[Stat.APPRAISAL]
        if (incident?.kind == IncidentKind.MARKET) m *= Incidents.SELL_MULT
        return m
    }

    fun modEffectiveMult(id: String): Double {
        val def = Modifiers.byId[id] ?: return 1.0
        val lvl = state.modMastery[id] ?: 0
        return def.mult * (1 + 0.05 * lvl) * (1 + effects()[Stat.MOD_VALUE])
    }

    fun value(inst: ItemInstance): ValueBreakdown = valueOf(inst.def, inst.mods, inst.containerId, inst.appraised)

    fun valueOf(def: ItemDef, mods: List<String>, containerId: String, appraised: Boolean): ValueBreakdown {
        val eff = effects()
        var modMult = 1.0
        val lines = mutableListOf<Pair<String, String>>()
        lines += "Basiswert" to Fmt.num(def.baseValue)
        for (m in mods) {
            val mm = modEffectiveMult(m)
            modMult *= mm
            lines += (Modifiers.byId[m]?.name ?: m) to Fmt.mult(mm)
        }
        val combos = Modifiers.combosFor(mods)
        var comboMult = 1.0
        for (c in combos) {
            val cm = 1 + (c.bonus - 1) * (1 + eff[Stat.COMBO_POWER])
            comboMult *= cm
            lines += "Kombination ${c.name}" to Fmt.mult(cm)
        }
        val raw = modMult * comboMult
        val cap = Modifiers.SOFT_CAP + eff[Stat.SOFTCAP]
        val capped = if (raw <= cap) raw else cap * Math.sqrt(raw / cap)
        if (capped < raw) lines += "Multiplikatorgrenze (ab ${Fmt.mult(cap)})" to Fmt.mult(capped)
        val sell = sellMultiplierFor(containerId, def.rarity, appraised)
        if (sell != 1.0) lines += "Verkaufsboni" to Fmt.mult(sell)
        val total = floor(def.baseValue * capped * sell).coerceAtLeast(1.0)
        lines += "Gesamtwert" to Fmt.num(total)
        return ValueBreakdown(def.baseValue, modMult, comboMult, raw, capped, sell, total, combos, lines)
    }

    // ------------------------------------------------------------------ Ablage & Inventar
    fun inventoryCapacity(): Int = 40 + effects()[Stat.INVENTORY].toInt()

    fun sellTray(uid: Long): Double {
        val idx = state.tray.indexOfFirst { it.uid == uid }
        if (idx < 0) return 0.0
        val inst = state.tray.removeAt(idx)
        state.opener.tray.remove(uid)
        return doSell(inst)
    }

    fun sellAllTray(): Double {
        var sum = 0.0
        val list = state.tray.toList()
        state.tray.clear(); state.opener.tray.clear()
        for (inst in list) sum += doSell(inst, silent = true)
        afterAction()
        return sum
    }

    fun sellOpenerTray(): Double {
        var sum = 0.0
        val uids = state.opener.tray.toSet()
        val list = state.tray.filter { it.uid in uids }
        state.tray.removeAll { it.uid in uids }
        state.opener.tray.clear()
        for (inst in list) sum += doSell(inst, silent = true)
        afterAction()
        return sum
    }

    private fun doSell(inst: ItemInstance, silent: Boolean = false): Double {
        val v = value(inst).total
        earn(v)
        state.stats.itemsSold++
        state.stats.maxSale = max(state.stats.maxSale, v)
        if (!silent) afterAction()
        return v
    }

    fun keep(uid: Long): Boolean {
        if (state.inventory.size >= inventoryCapacity()) { emit(GameEvent.Toast("Inventar voll (${inventoryCapacity()} Plätze)", "🎒", 0xFFF87171)); return false }
        val idx = state.tray.indexOfFirst { it.uid == uid }
        if (idx < 0) return false
        val inst = state.tray.removeAt(idx)
        state.opener.tray.remove(uid)
        state.inventory += inst
        afterAction()
        return true
    }

    fun sellInventory(uid: Long): Double {
        if (isBusy(uid)) return 0.0
        val idx = state.inventory.indexOfFirst { it.uid == uid }
        if (idx < 0) return 0.0
        return doSell(state.inventory.removeAt(idx))
    }

    fun isBusy(uid: Long) = state.jobs.any { it.itemUid == uid }
    fun inventoryValue(): Double = state.inventory.sumOf { value(it).total }

    // ------------------------------------------------------------------ Container-Upgrades
    fun upgradeCost(cid: String, t: UpgradeType): Double {
        val lvl = state.c(cid).up(t)
        val base = Containers.byId.getValue(cid).baseCost
        return floor(base * t.costBase * t.growth.pow(lvl) * (1 - min(0.5, effects()[Stat.UPGRADE_RED])))
    }

    fun upgradeVisible(t: UpgradeType) = t.requiresFlag == null || effects().has(t.requiresFlag)

    fun upgradeBlocker(cid: String, t: UpgradeType): String? {
        val cs = state.c(cid)
        if (!cs.unlocked) return "Container gesperrt"
        if (!upgradeVisible(t)) return "Benötigt Fähigkeit Advanced Mechanisms"
        val lvl = cs.up(t)
        if (lvl >= t.maxLevel) return "Maximal"
        val req = t.levelReq(lvl + 1)
        if (containerLevel(cid) < req) return "Benötigt Containerlevel $req"
        if (!canAfford(upgradeCost(cid, t))) return "Nicht genug Credits"
        return null
    }

    fun buyUpgrade(cid: String, t: UpgradeType): Boolean {
        if (upgradeBlocker(cid, t) != null) return false
        if (!pay(upgradeCost(cid, t))) return false
        val cs = state.c(cid)
        cs.upgrades[t.name] = cs.up(t) + 1
        state.stats.upgradesBought++
        gainXp(13.0 * cs.up(t) * (1 + 0.5 * (Containers.byId[cid]?.index ?: 0)))
        afterAction()
        return true
    }

    fun setFocus(cid: String, category: Category?) {
        if (!effects().has("specialize")) return
        state.c(cid).focus = category?.name
        afterAction()
    }

    // ------------------------------------------------------------------ Skills
    fun skillStatus(id: String): NodeStatus {
        if (id in state.skills) return NodeStatus.UNLOCKED
        val s = Skills.byId[id] ?: return NodeStatus.LOCKED
        return if (s.requires.all { it in state.skills }) NodeStatus.AVAILABLE else NodeStatus.LOCKED
    }

    fun skillBlocker(id: String): String? {
        val s = Skills.byId[id] ?: return "Unbekannt"
        if (id in state.skills) return "Bereits freigeschaltet"
        if (!s.requires.all { it in state.skills }) return "Benötigt: " + s.requires.filter { it !in state.skills }.joinToString { Skills.byId[it]?.name ?: it }
        if (state.level < s.minLevel) return "Benötigt Spielerlevel ${s.minLevel}"
        if (state.skillPoints < s.cost) return "Benötigt ${s.cost} Skillpunkt" + if (s.cost > 1) "e" else ""
        return null
    }

    fun unlockSkill(id: String): Boolean {
        if (skillBlocker(id) != null) return false
        val s = Skills.byId.getValue(id)
        state.skillPoints -= s.cost
        state.skills += id
        invalidate()
        gainXp(30.0 * s.cost)
        afterAction()
        return true
    }

    // ------------------------------------------------------------------ Forschung
    fun researchSlots(): Int = 1 + effects()[Stat.RESEARCH_SLOTS].toInt()
    fun researchCost(def: ResearchDef): Double = floor(def.cost * (1 - min(0.5, effects()[Stat.RESEARCH_COST_RED])))
    fun researchTime(def: ResearchDef): Double = def.seconds / (1 + effects()[Stat.RESEARCH_SPEED])
    fun researchMinLevel(def: ResearchDef): Int =
        if (effects().has("machine_expansion") && def.id in setOf("mar_extractor", "mar_indexer", "mar_dup", "mar_lab")) max(1, def.minLevel - 5) else def.minLevel

    fun researchStatus(id: String): NodeStatus {
        if (id in state.researchDone) return NodeStatus.UNLOCKED
        val d = Research.byId[id] ?: return NodeStatus.LOCKED
        val ok = d.requires.all { it in state.researchDone } && (d.requiresFlag == null || effects().has(d.requiresFlag))
        return if (ok) NodeStatus.AVAILABLE else NodeStatus.LOCKED
    }

    fun researchBlocker(id: String): String? {
        val d = Research.byId[id] ?: return "Unbekannt"
        if (id in state.researchDone) return "Abgeschlossen"
        if (state.researchActive.any { it.id == id }) return "Läuft bereits"
        if (d.requiresFlag != null && !effects().has(d.requiresFlag)) return "Benötigt Fähigkeit »${Skills.all.firstOrNull { d.requiresFlag in it.flags }?.name}«"
        val missing = d.requires.filter { it !in state.researchDone }
        if (missing.isNotEmpty()) return "Benötigt: " + missing.joinToString { Research.byId[it]?.name ?: it }
        if (state.level < researchMinLevel(d)) return "Benötigt Spielerlevel ${researchMinLevel(d)}"
        if (state.researchActive.size >= researchSlots()) return "Alle Forschungsplätze belegt"
        if (!canAfford(researchCost(d))) return "Nicht genug Credits"
        return null
    }

    fun startResearch(id: String): Boolean {
        if (researchBlocker(id) != null) return false
        val d = Research.byId.getValue(id)
        if (!pay(researchCost(d))) return false
        val t = researchTime(d)
        state.researchActive += ActiveResearch(id, t, t)
        afterAction()
        return true
    }

    fun claimResearch(id: String): Boolean {
        val a = state.researchActive.firstOrNull { it.id == id && it.remaining <= 0 } ?: return false
        state.researchActive.remove(a)
        val d = Research.byId.getValue(id)
        state.researchDone += id
        state.stats.researchDone++
        invalidate()
        gainXp(75.0 * d.tier * d.tier)
        emit(GameEvent.Toast("Forschung abgeschlossen: ${d.name} – ${d.reward}", "🔬", d.area.color))
        afterAction()
        return true
    }

    // ------------------------------------------------------------------ Maschinen
    fun machineUnlocked(id: String): Boolean {
        val d = Machines.byId[id] ?: return false
        return d.unlockFlag == null || effects().has(d.unlockFlag)
    }
    fun unlockedMachineCount() = Machines.all.count { machineUnlocked(it.id) }
    fun mup(machine: String, up: String): Int = state.m(machine).upgrades[up] ?: 0

    fun machineUpgradeCost(machine: String, up: String): Double {
        val d = Machines.byId.getValue(machine).upgrades.first { it.id == up }
        val lvl = mup(machine, up)
        return floor(d.costBase * d.growth.pow(lvl) * (1 - min(0.5, effects()[Stat.UPGRADE_RED])))
    }

    fun machineUpgradeBlocker(machine: String, up: String): String? {
        if (!machineUnlocked(machine)) return "Maschine gesperrt"
        val d = Machines.byId.getValue(machine).upgrades.first { it.id == up }
        if (mup(machine, up) >= d.maxLevel) return "Maximal"
        val c = machineUpgradeCost(machine, up)
        if (!canAfford(c)) return "Nicht genug Credits"
        return null
    }

    fun buyMachineUpgrade(machine: String, up: String): Boolean {
        if (machineUpgradeBlocker(machine, up) != null) return false
        val d = Machines.byId.getValue(machine).upgrades.first { it.id == up }
        val c = machineUpgradeCost(machine, up)
        if (!pay(c)) return false
        state.m(machine).upgrades[up] = mup(machine, up) + 1
        state.stats.upgradesBought++
        invalidate()
        gainXp(50.0 * mup(machine, up))
        afterAction()
        return true
    }

    fun machineFullyUpgraded(id: String): Boolean = machineUnlocked(id) && Machines.byId.getValue(id).upgrades.all { mup(id, it.id) >= it.maxLevel }

    private fun machineSpeed(machine: String): Double = (1 + effects()[Stat.MACHINE_SPEED]) / (0.85.pow(mup(machine, "speed")))

    // --- Automatic Opener
    fun openerCapacity(): Int = 5 + 3 * mup("opener", "mag") + effects()[Stat.OPENER_SLOTS].toInt()
    fun openerInterval(): Double = 2.5 / machineSpeed("opener") / (1 + effects()[Stat.OPENER_SPEED])

    fun loadOpenerBlocker(cid: String, n: Int): String? {
        if (!machineUnlocked("opener")) return "Maschine gesperrt"
        if (!state.c(cid).unlocked) return "Container gesperrt"
        if (n <= 0) return "Keine Öffnungen gewählt"
        if (state.opener.queued > 0 && state.opener.containerId != cid) return "Magazin enthält noch andere Öffnungen"
        if (state.opener.queued + n > openerCapacity()) return "Magazin fasst nur ${openerCapacity()}"
        if (!canAfford(openCost(cid) * n)) return "Nicht genug Credits"
        return null
    }

    fun loadOpener(cid: String, n: Int): Boolean {
        if (loadOpenerBlocker(cid, n) != null) return false
        val cost = openCost(cid) * n
        if (!pay(cost)) return false
        state.c(cid).spent += cost
        state.opener.containerId = cid
        if (state.opener.queued == 0) state.opener.timer = openerInterval()
        state.opener.queued += n
        state.opener.lastBatch = n
        afterAction()
        return true
    }

    // --- Duplicator
    fun duplicatorMaxRarity(): Rarity = Rarity.entries[min(Rarity.ANCIENT.ordinal, Rarity.RARE.ordinal + mup("duplicator", "quality"))]
    fun duplicatorSlots(): Int = 1 + effects()[Stat.DUP_SLOTS].toInt()
    fun duplicateCost(def: ItemDef, mods: List<String>): Double {
        val red = 1 - 0.10 * mup("duplicator", "cost")
        return if (mods.isEmpty()) floor(def.baseValue * 1.5 * red) else floor(valueOf(def, mods, def.containerId, false).total * 0.6 * red)
    }
    fun duplicateTime(def: ItemDef, mods: List<String>): Double = 20.0 * 1.8.pow(def.rarity.ordinal) * (1 + 0.5 * mods.size) / machineSpeed("duplicator")

    fun duplicateBlocker(itemId: String, fromUid: Long?): String? {
        if (!machineUnlocked("duplicator")) return "Maschine gesperrt"
        val def = Items.byId[itemId] ?: return "Unbekannt"
        if (def.secret) return "Geheimnisse lassen sich nicht kopieren"
        if (def.id !in state.discovered) return "Noch nicht entdeckt"
        if (def.rarity > duplicatorMaxRarity()) return "Qualitätsstufe reicht nur bis ${duplicatorMaxRarity().label}"
        val mods = if (fromUid != null) {
            if (mup("duplicator", "mods") == 0) return "Benötigt Upgrade Modifikator-Kopie"
            state.inventory.firstOrNull { it.uid == fromUid }?.mods ?: return "Gegenstand nicht im Inventar"
        } else emptyList()
        if (state.jobs.count { it.machine == "duplicator" } >= duplicatorSlots()) return "Duplicator ist belegt"
        if (!canAfford(duplicateCost(def, mods))) return "Nicht genug Credits"
        return null
    }

    fun startDuplicate(itemId: String, fromUid: Long? = null): Boolean {
        if (duplicateBlocker(itemId, fromUid) != null) return false
        val def = Items.byId.getValue(itemId)
        val mods = fromUid?.let { u -> state.inventory.first { it.uid == u }.mods } ?: emptyList()
        if (!pay(duplicateCost(def, mods))) return false
        val t = duplicateTime(def, mods)
        state.jobs += Job(newUid(), "duplicator", "copy", itemId, mods, remaining = t, total = t)
        afterAction()
        return true
    }

    // --- Value Analyzer
    fun appraisalTime(inst: ItemInstance) = 8.0 * 1.5.pow(inst.def.rarity.ordinal) / machineSpeed("analyzer")
    fun appraisalCost(inst: ItemInstance) = floor(value(inst).total * 0.05).coerceAtLeast(1.0)
    fun appraiseBlocker(uid: Long): String? {
        if (!machineUnlocked("analyzer")) return "Maschine gesperrt"
        val inst = state.inventory.firstOrNull { it.uid == uid } ?: return "Nur Gegenstände aus dem Inventar"
        if (inst.appraised) return "Bereits begutachtet"
        if (isBusy(uid)) return "Gegenstand ist in Bearbeitung"
        val max = if (mup("analyzer", "queue") > 0) 5 else 1
        if (state.jobs.count { it.machine == "analyzer" } >= max) return "Warteschlange voll"
        if (!canAfford(appraisalCost(inst))) return "Nicht genug Credits"
        return null
    }
    fun startAppraisal(uid: Long): Boolean {
        if (appraiseBlocker(uid) != null) return false
        val inst = state.inventory.first { it.uid == uid }
        if (!pay(appraisalCost(inst))) return false
        val t = appraisalTime(inst)
        state.jobs += Job(newUid(), "analyzer", "appraise", inst.itemId, inst.mods, uid, remaining = t, total = t)
        afterAction()
        return true
    }

    fun labMaxMastery(): Int = 5 + 5 * mup("lab", "depth")
    fun labTime(mod: String) = 30.0 * 1.4.pow(state.modMastery[mod] ?: 0) / machineSpeed("lab")
    fun labBlocker(uid: Long, mod: String): String? {
        if (!machineUnlocked("lab")) return "Maschine gesperrt"
        val inst = state.inventory.firstOrNull { it.uid == uid } ?: return "Nur Gegenstände aus dem Inventar"
        if (mod !in inst.mods) return "Gegenstand hat diesen Modifikator nicht"
        if (isBusy(uid)) return "Gegenstand ist in Bearbeitung"
        if ((state.modMastery[mod] ?: 0) + state.jobs.count { it.machine == "lab" && it.extra == mod && it.kind == "analyze" } >= labMaxMastery()) return "Maximale Analysestufe erreicht"
        if (state.jobs.any { it.machine == "lab" }) return "Labor ist belegt"
        return null
    }
    fun startLabAnalysis(uid: Long, mod: String): Boolean {
        if (labBlocker(uid, mod) != null) return false
        val inst = state.inventory.first { it.uid == uid }
        state.inventory.remove(inst)
        val t = labTime(mod)
        state.jobs += Job(newUid(), "lab", "analyze", inst.itemId, inst.mods, 0, remaining = t, total = t, extra = mod)
        afterAction()
        return true
    }
    fun synthCost(inst: ItemInstance, mod: String) = floor(inst.def.baseValue * (Modifiers.byId[mod]?.mult ?: 1.0) * 2)
    fun synthBlocker(uid: Long, mod: String): String? {
        if (!machineUnlocked("lab")) return "Maschine gesperrt"
        if (mup("lab", "synth") == 0) return "Benötigt Upgrade Synthese"
        val inst = state.inventory.firstOrNull { it.uid == uid } ?: return "Nur Gegenstände aus dem Inventar"
        if (inst.mods.isNotEmpty()) return "Nur Gegenstände ohne Modifikator"
        if (inst.def.secret) return "Geheimnisse sind unantastbar"
        if ((state.modMastery[mod] ?: 0) < 3) return "Modifikator benötigt Analysestufe 3"
        if (state.jobs.any { it.machine == "lab" }) return "Labor ist belegt"
        if (!canAfford(synthCost(inst, mod))) return "Nicht genug Credits"
        return null
    }
    fun startSynthesis(uid: Long, mod: String): Boolean {
        if (synthBlocker(uid, mod) != null) return false
        val inst = state.inventory.first { it.uid == uid }
        if (!pay(synthCost(inst, mod))) return false
        state.inventory.remove(inst)
        val t = 300.0 / machineSpeed("lab")
        state.jobs += Job(newUid(), "lab", "synth", inst.itemId, emptyList(), inst.uid, remaining = t, total = t, extra = mod)
        afterAction()
        return true
    }

    // --- Rarity Scanner
    fun calibrationCost(cid: String) = openCost(cid) * 12
    fun calibrateBlocker(cid: String): String? {
        if (!machineUnlocked("scanner")) return "Maschine gesperrt"
        if (mup("scanner", "calib") == 0) return "Benötigt Upgrade Kalibrierung"
        if (!state.c(cid).unlocked) return "Container gesperrt"
        if (!canAfford(calibrationCost(cid))) return "Nicht genug Credits"
        return null
    }
    fun calibrate(cid: String): Boolean {
        if (calibrateBlocker(cid) != null) return false
        if (!pay(calibrationCost(cid))) return false
        val cs = state.c(cid)
        cs.calibrationLeft = min(300, cs.calibrationLeft + 30)
        cs.calibrationLevel = mup("scanner", "calib")
        state.stats.machineProcesses++
        state.m("scanner").uses++
        afterAction()
        return true
    }

    // --- Collection Indexer
    fun beamCost(itemId: String): Double = Items.byId[itemId]?.let { openCost(it.containerId) * 25 } ?: 0.0
    fun beamBlocker(itemId: String): String? {
        if (!machineUnlocked("indexer")) return "Maschine gesperrt"
        val def = Items.byId[itemId] ?: return "Unbekannt"
        if (def.secret) return "Geheimnisse lassen sich nicht anpeilen"
        if (def.id in state.discovered) return "Bereits entdeckt"
        if (!state.c(def.containerId).unlocked) return "Container gesperrt"
        if (def.tier > effectiveTier(def.containerId)) return "Gegenstandsstufe im Container noch nicht verfügbar"
        if (!canAfford(beamCost(itemId))) return "Nicht genug Credits"
        return null
    }
    fun setBeam(itemId: String): Boolean {
        if (beamBlocker(itemId) != null) return false
        if (!pay(beamCost(itemId))) return false
        val def = Items.byId.getValue(itemId)
        val cs = state.c(def.containerId)
        cs.beamItem = itemId; cs.beamLeft = 50
        state.stats.machineProcesses++
        state.m("indexer").uses++
        afterAction()
        return true
    }
    fun hintLevel(): Int = mup("indexer", "hints").coerceAtLeast(if (effects().has("cat_hints")) 1 else 0)

    // ------------------------------------------------------------------ Takt
    /** Wird nur aufgerufen, während die App im Vordergrund ist – geschlossen steht alles still. */
    fun tick(dt: Double): Boolean {
        if (dt <= 0 || dt > 5) return false
        var changed = false
        state.stats.playtime += dt
        state.stats.historyTimer += dt
        if (state.stats.historyTimer >= 60) {
            state.stats.historyTimer = 0.0
            state.stats.creditHistory += state.credits
            state.stats.discoveryHistory += discoveredRegularCount()
            if (state.stats.creditHistory.size > 240) state.stats.creditHistory.removeAt(0)
            if (state.stats.discoveryHistory.size > 240) state.stats.discoveryHistory.removeAt(0)
        }
        val rSpeed = 1.0
        for (a in state.researchActive) if (a.remaining > 0) {
            a.remaining -= dt * rSpeed
            if (a.remaining <= 0) { a.remaining = 0.0; if (!autoOn("research_autoclaim")) Research.byId[a.id]?.let { emit(GameEvent.ResearchReady(it)) } }
            changed = true
        }
        // Opener
        val op = state.opener
        if (op.queued > 0 && machineUnlocked("opener")) {
            op.timer -= dt
            if (op.timer <= 0) {
                op.queued--
                op.processed++
                state.stats.machineProcesses++
                state.m("opener").uses++
                luckBoost = effects()[Stat.OPENER_LUCK]
                try { open(op.containerId, 1, false, viaOpener = true) } finally { luckBoost = 0.0 }
                op.timer = if (op.queued > 0) openerInterval() else 0.0
                if (op.queued == 0) {
                    val n = min(op.lastBatch.coerceAtLeast(1), openerCapacity())
                    if (autoOn("opener_autorefill")) {
                        if (loadOpenerBlocker(op.containerId, n) == null) { loadOpener(op.containerId, n); op.refills++ }
                        else emit(GameEvent.MachineDone("opener", "Automatic Opener gestoppt – nicht genug Credits zum Nachladen"))
                    } else emit(GameEvent.MachineDone("opener", "Automatic Opener fertig – tippen zum Nachladen"))
                }
            }
            changed = true
        }
        // Tiefenmine
        val mn = state.mine
        if (mn.running && machineUnlocked("mine")) {
            mn.remaining -= dt
            if (mn.remaining <= 0) finishMineLayer()
            changed = true
        }
        // Jobs: je Maschine läuft nur der erste Auftrag (Warteschlange), Duplicator parallel gemäß Slots.
        val active = mutableListOf<Job>()
        for (machine in listOf("duplicator", "analyzer", "extractor", "lab")) {
            val js = state.jobs.filter { it.machine == machine }
            val n = if (machine == "duplicator") duplicatorSlots() else 1
            active += js.take(n)
        }
        val finished = mutableListOf<Job>()
        for (j in active) {
            j.remaining -= dt
            changed = true
            if (j.remaining <= 0) finished += j
        }
        for (j in finished) finishJob(j)
        if (automation(dt)) changed = true
        if (incidents(dt)) changed = true
        if (changed) checkProgress()
        return changed
    }

    // ------------------------------------------------------------------ Automatisierung
    /** Automatik freigeschaltet und nicht vom Spieler abgeschaltet. */
    fun autoOn(flag: String) = effects().has(flag) && flag !in state.automationOff
    fun setAutomation(flag: String, on: Boolean) {
        if (on) state.automationOff -= flag else state.automationOff += flag
        afterAction()
    }

    private fun automation(dt: Double): Boolean {
        var changed = false
        if (autoOn("research_autoclaim")) {
            for (a in state.researchActive.filter { it.remaining <= 0 }) if (claimResearch(a.id)) changed = true
        }
        if (autoOn("scanner_auto") && machineUnlocked("scanner")) {
            val cid = state.selected
            if (state.c(cid).calibrationLeft == 0 && calibrateBlocker(cid) == null && state.credits >= calibrationCost(cid) * 4) {
                calibrate(cid); changed = true
            }
        }
        if (autoOn("indexer_auto") && machineUnlocked("indexer")) {
            val cid = state.selected
            val cs = state.c(cid)
            if (cs.beamLeft == 0) {
                val target = availableItems(cid).filter { !it.secret && it.id !in state.discovered }.minByOrNull { it.rarity.ordinal }
                if (target != null && beamBlocker(target.id) == null && state.credits >= beamCost(target.id) * 4) {
                    setBeam(target.id)
                    emit(GameEvent.MachineDone("indexer", "Indexer peilt automatisch an: ${target.name}"))
                    changed = true
                }
            }
        }
        if (autoOn("analyzer_auto") && machineUnlocked("analyzer")) {
            appraiseTimer += dt
            if (appraiseTimer >= 2) {
                appraiseTimer = 0.0
                val cand = state.inventory.filter { !it.appraised && !isBusy(it.uid) }.maxByOrNull { value(it).total }
                if (cand != null && appraiseBlocker(cand.uid) == null && state.credits >= appraisalCost(cand) * 5) { startAppraisal(cand.uid); changed = true }
            }
        }
        return changed
    }

    // --- Tiefenmine: Skillpunkte, Schicht für Schicht (jede härter als die letzte)
    fun mineLayerCost(layer: Int = state.mine.depth): Double =
        floor(2_500.0 * 1.9.pow(layer) * (1 - 0.10 * mup("mine", "conveyor")))
    fun mineLayerTime(layer: Int = state.mine.depth): Double =
        240.0 * 1.32.pow(layer) * 0.88.pow(mup("mine", "drill")) / (1 + effects()[Stat.MACHINE_SPEED])
    fun mineBlocker(): String? {
        if (!machineUnlocked("mine")) return "Maschine gesperrt"
        if (state.mine.running) return "Gräbt bereits"
        if (!canAfford(mineLayerCost())) return "Nicht genug Credits"
        return null
    }
    fun startMine(): Boolean {
        if (mineBlocker() != null) return false
        if (!pay(mineLayerCost())) return false
        val t = mineLayerTime()
        state.mine.running = true
        state.mine.remaining = t
        state.mine.total = t
        afterAction()
        return true
    }
    private fun finishMineLayer() {
        val m = state.mine
        m.running = false
        m.remaining = 0.0
        m.depth++
        state.skillPoints += 1
        state.stats.machineProcesses++
        state.m("mine").uses++
        val extra = mutableListOf<String>()
        val lamp = mup("mine", "lamp")
        if (lamp > 0) {
            val best = Containers.all.lastOrNull { state.c(it.id).unlocked } ?: Containers.all.first()
            val cr = floor(best.baseCost * 3.0 * lamp * (1 + m.depth / 5))
            earn(cr)
            extra += "+${Fmt.num(cr)} Cr"
        }
        gainXp(25.0 + 5.0 * m.depth)
        if (hasNote("c_sign2") && m.depth >= 4) findClue("c_sign3")
        emit(GameEvent.MachineDone("mine", "Schicht ${m.depth} durchbrochen: +1 Skillpunkt" + if (extra.isEmpty()) "" else " · " + extra.joinToString(" ")))
    }

    // --- Duplicator: Container-Druck (Evolution)
    fun printCount(): Int = (if (effects().has("dup_print2")) 10 else 5) + 2 * mup("duplicator", "press")
    fun printCost(cid: String): Double = floor(openCost(cid) * printCount() * 1.25)
    fun printLuck(): Double = 0.4 + (if (effects().has("dup_print2")) 0.3 else 0.0) + effects()[Stat.PRINT_LUCK] + 0.2 * mup("duplicator", "ink")
    fun printTime(cid: String): Double = 30.0 * (1 + 0.5 * (Containers.byId[cid]?.index ?: 0)) / machineSpeed("duplicator")
    fun printBlocker(cid: String): String? {
        if (!machineUnlocked("duplicator")) return "Maschine gesperrt"
        if (!effects().has("dup_print")) return "Benötigt Fähigkeit »Container-Drucker«"
        if (!state.c(cid).unlocked) return "Container gesperrt"
        if (state.jobs.count { it.machine == "duplicator" } >= duplicatorSlots()) return "Duplicator ist belegt"
        if (!canAfford(printCost(cid))) return "Nicht genug Credits"
        return null
    }
    fun startPrint(cid: String): Boolean {
        if (printBlocker(cid) != null) return false
        if (!pay(printCost(cid))) return false
        state.c(cid).spent += printCost(cid)
        val t = printTime(cid)
        state.jobs += Job(newUid(), "duplicator", "print", "", remaining = t, total = t, extra = cid)
        state.lastPrint = cid
        afterAction()
        return true
    }

    private fun finishJob(j: Job) {
        state.jobs.remove(j)
        state.stats.machineProcesses++
        state.m(j.machine).uses++
        gainXp(5.0)
        if (j.kind == "print") {
            val cid = j.extra ?: return
            if (Containers.byId[cid] == null) return
            luckBoost = printLuck(); printing = true
            guaranteeNext = mup("duplicator", "guarantee") > 0
            val out = try { open(cid, printCount(), false, viaOpener = true) } finally { luckBoost = 0.0; printing = false; guaranteeNext = false }
            state.stats.copies++
            val name = Containers.byId[cid]?.name ?: ""
            val kept = out?.items?.size?.minus(out.autoSold.size) ?: 0
            val best = out?.items?.maxByOrNull { it.def.rarity.ordinal }
            if (autoOn("dup_autoprint") && printBlocker(cid) == null) startPrint(cid)
            emit(GameEvent.MachineDone("duplicator", "Druck fertig: ${printCount()}× $name · $kept in der Ablage" + (best?.let { " · bester Fund: ${it.def.name}" } ?: "")))
            return
        }
        val def = Items.byId[j.itemId] ?: return
        when (j.kind) {
            "copy" -> {
                var mods = j.mods
                if (mods.isEmpty() && effects().has("dup_quality") && rng.nextDouble() < 0.25) mods = rollMods(def.containerId, true).take(1)
                val inst = ItemInstance(newUid(), def.id, mods, def.containerId, now())
                register(inst)
                if (state.inventory.size < inventoryCapacity()) state.inventory += inst else state.tray += inst
                state.stats.copies++
                emit(GameEvent.MachineDone("duplicator", "Kopie fertig: ${displayName(inst)}"))
            }
            "appraise" -> {
                state.inventory.firstOrNull { it.uid == j.itemUid }?.let {
                    it.appraised = true
                    state.stats.appraisals++
                    emit(GameEvent.MachineDone("analyzer", "Gutachten fertig: ${def.name} ist jetzt ${Fmt.num(value(it).total)} wert"))
                }
            }
            "extract" -> {
                // Alte Zerlege-Aufträge (Extractor wurde entfernt): Wert wird gutgeschrieben.
                val v = def.baseValue
                earn(v)
                emit(GameEvent.MachineDone("duplicator", "Altauftrag abgeschlossen: ${def.name} · +${Fmt.num(v)} Credits"))
            }
            "analyze" -> {
                val mod = j.extra ?: return
                state.modMastery[mod] = (state.modMastery[mod] ?: 0) + 1
                emit(GameEvent.MachineDone("lab", "${Modifiers.byId[mod]?.name}: Analysestufe ${state.modMastery[mod]} (${Fmt.mult(modEffectiveMult(mod))})"))
            }
            "synth" -> {
                val mod = j.extra ?: return
                val inst = ItemInstance(j.itemUid, def.id, listOf(mod), def.containerId, now())
                register(inst)
                if (state.inventory.size < inventoryCapacity()) state.inventory += inst else state.tray += inst
                emit(GameEvent.MachineDone("lab", "Synthese fertig: ${displayName(inst)}"))
            }
        }
    }

    // ------------------------------------------------------------------ Sammlung
    fun discoveredRegularCount(): Int = state.discovered.keys.count { Items.byId[it]?.secret == false }
    fun collectionProgress(): Double = discoveredRegularCount().toDouble() / Items.regular.size
    private var compCatKey = -1
    private var compCatVal = 0
    fun completedCategories(): Int {
        if (compCatKey == state.discovered.size) return compCatVal
        compCatVal = Category.entries.count { cat ->
            val list = Items.regular.filter { it.category == cat }
            list.isNotEmpty() && list.all { it.id in state.discovered }
        }
        compCatKey = state.discovered.size
        return compCatVal
    }
    fun categoryCount(): Int = Category.entries.count { cat -> Items.regular.any { it.category == cat } }
    fun completedContainers(): Int = Containers.all.count { c -> Items.byContainer[c.id].orEmpty().all { it.id in state.discovered } }
    fun containerProgress(id: String): Pair<Int, Int> {
        val list = Items.byContainer[id].orEmpty()
        return list.count { it.id in state.discovered } to list.size
    }

    fun claimableMilestones(): List<Milestone> {
        val pct = collectionProgress() * 100
        return Milestones.all.filter { it.percent !in state.milestones && pct + 1e-9 >= it.percent }
    }

    fun claimMilestone(percent: Int): Boolean {
        val m = claimableMilestones().firstOrNull { it.percent == percent } ?: return false
        state.milestones += percent
        val mult = if (effects().has("archivist")) 2 else 1
        earn(m.credits * mult)
        state.skillPoints += m.sp * mult
        invalidate()
        if (percent == 50) state.m("indexer").upgrades["hints"] = max(1, mup("indexer", "hints"))
        emit(GameEvent.MilestoneReached(m))
        afterAction()
        return true
    }

    // ------------------------------------------------------------------ Geheimnisse & Interaktionen
    private var creditTaps = 0
    private var lastCreditTap = 0L
    fun tapCredits(): Boolean {
        val t = now()
        creditTaps = if (t - lastCreditTap < 600) creditTaps + 1 else 1
        lastCreditTap = t
        if (creditTaps >= 10) {
            creditTaps = 0
            state.flags += "glitch_seen"
            if ("secret_error" !in state.discovered) state.flags += "glitch_armed"
            emit(GameEvent.Toast("ERR0R: CREDIT_DISPLAY_OVERFLOW · neustarte Tech-Modul…", "⚠️", 0xFFF43F5E))
            afterAction()
            return true
        }
        return false
    }

    /** Antippen einer Maschine. Liefert eine Reaktion, die die UI anzeigt. */
    fun tapMachine(id: String): String? {
        val m = state.m(id)
        m.taps++
        val n = m.taps
        if (id == "terminal" && hasNote("c_sign3") && !hasNote("c_sign4")) {
            state.story.terminalTaps++
            if (state.story.terminalTaps >= 17) { findClue("c_sign4"); afterAction(); return null }
            if (state.story.terminalTaps >= 10) return "> ${state.story.terminalTaps}…"
        }
        val reply = when {
            id == "duplicator" && n == 13 && machineUnlocked("duplicator") -> {
                state.flags += "machine_annoyed"
                if (grantSecret("secret_copy")) "Der Duplicator hat versehentlich… DICH kopiert?!" else "Der Duplicator weigert sich, dich ein zweites Mal zu kopieren."
            }
            n == 7 -> { state.flags += "machine_annoyed"; listOf("Bitte nicht so fest tippen.", "Ich arbeite ja schon!", "*brummt beleidigt*", "Kitzelt!").random(rng) }
            n == 21 -> { state.flags += "hint_seen"; "Seriennummer: 04-17-…  (der Rest ist abgekratzt)" }
            n % 50 == 0 -> "Diese Maschine wurde ${n}× angetippt. Sie führt Buch."
            else -> null
        }
        if (reply != null) afterAction()
        return reply
    }

    fun enterCode(code: String): Boolean {
        if (code.trim() == Secrets.MAINTENANCE_CODE) {
            state.flags += "code_solved"
            if (!grantSecret("secret_key")) emit(GameEvent.Toast("Die Klappe ist bereits offen.", "🔧"))
            afterAction()
            return true
        }
        return false
    }

    fun winkCaught() {
        state.flags += "hint_seen"
        grantSecret("secret_wink")
    }

    fun noteHint() {
        state.flags.add("hint_seen")
        if (hasNote("c_sign1")) findClue("c_sign2")
        afterAction()
    }

    // ------------------------------------------------------------------ Geschichte
    fun hasNote(id: String) = id in state.story.notes
    fun unreadNotes(): Int = state.story.notes.keys.count { it !in state.story.seen }
    fun markNotesSeen() { state.story.seen += state.story.notes.keys; afterAction() }
    /** Die Uhr ist gerade die heiße Spur (UI zeigt das Uhr-Ereignis dann häufiger). */
    fun clockMatters() = hasNote("c_sign1") && !hasNote("c_sign2")
    fun secondHatchOpen() = hasNote("c_hatch")

    private fun findClue(id: String) {
        if (hasNote(id)) return
        val c = Story.byId[id] ?: return
        state.story.notes[id] = now()
        invalidate()
        emit(GameEvent.Clue(c))
        when (id) {
            "c_lantern" -> grantSecret("secret_lantern")
            "c_ground" -> { grantSecret("secret_note"); emit(GameEvent.TrueEnding) }
        }
    }

    private fun storyLostOpen() {
        if (!hasNote("c_hatch") || hasNote("c_sign1")) return
        val st = state.story
        st.lostOpens++
        if (st.lostOpens >= 8 && (rng.nextDouble() < 0.05 || st.lostOpens >= 60)) findClue("c_sign1")
    }

    /** Hinweise, die sich aus dem Spielstand ergeben. */
    private fun storyCheck() {
        val st = state.stats
        if (!hasNote("c_welcome") && (state.level >= 3 || st.totalOpens >= 60)) findClue("c_welcome")
        if (!hasNote("c_hatch") && hasNote("c_welcome") && ("code_solved" in state.flags)) findClue("c_hatch")
        if (!hasNote("c_ground") && hasNote("c_lantern") && collectionProgress() >= 1.0) findClue("c_ground")
        // Randnotizen
        if (st.totalOpens >= 1000) findClue("s_opens")
        if (state.level >= 12) findClue("s_level")
        if (state.mine.depth >= 10) findClue("s_mine")
        if (state.prestige.level >= 1) findClue("s_prestige")
        if ("secret_sock" in state.discovered) findClue("s_sock")
        if ("secret_coffee" in state.discovered) findClue("s_coffee")
        if (st.totalOpens >= 30 && state.credits < openCost("basic") && state.tray.isEmpty() && state.inventory.isEmpty() && state.opener.queued == 0) findClue("s_broke")
    }

    /** Zweite Klappe: vier Zeichen. Liefert eine Antwort für die UI; true bei Erfolg. */
    fun enterSigns(signs: List<String>): Pair<Boolean, String> {
        if (!hasNote("c_hatch")) return false to "Da ist keine zweite Klappe. Oder doch?"
        if (hasNote("c_lantern")) return false to "Die zweite Klappe steht bereits offen. Die Leiter wartet."
        state.story.hatchTries++
        val found = listOf("c_sign1", "c_sign2", "c_sign3", "c_sign4").count { hasNote(it) }
        if (signs == Story.SIGNS && found == 4) {
            findClue("c_lantern")
            afterAction()
            return true to "Die zweite Klappe öffnet sich…"
        }
        afterAction()
        if (signs == Story.SIGNS) return false to "Die Klappe zögert. Du hast die Zeichen erraten, aber noch nicht gefunden ($found/4). Sie will, dass du sie findest."
        return false to Story.wrongReplies[state.story.hatchTries % Story.wrongReplies.size]
    }

    // ------------------------------------------------------------------ Vorfälle
    private fun incidents(dt: Double): Boolean {
        val inc = incident
        if (inc != null) {
            inc.left -= dt
            if (inc.left <= 0) {
                incident = null
                if (inc.kind.tap) emit(GameEvent.Toast(when (inc.kind) {
                    IncidentKind.DELIVERY -> "Die Lieferung wurde wieder abgeholt. Schade."
                    IncidentKind.GOLDEN -> "Der goldene Container ist weitergerollt…"
                    IncidentKind.SIGNAL -> "Signal verloren."
                    else -> "Der Händler ist weitergezogen."
                }, inc.kind.icon, 0xFF94A3B8))
                else emit(GameEvent.Toast("${inc.kind.title} ist vorbei.", inc.kind.icon, 0xFF94A3B8))
            }
            return true
        }
        if (state.stats.totalOpens < 25 || state.stats.playtime < 120) return false
        incidentTimer -= dt
        if (incidentTimer > 0) return false
        incidentTimer = 210.0 + rng.nextDouble(0.0, 270.0)
        startIncident(null)
        return true
    }

    /** Startet einen Vorfall (zufällig, wenn [kind] null ist). */
    fun startIncident(kind: IncidentKind?): Incident? {
        if (incident != null) return null
        val pool = mutableListOf(IncidentKind.DELIVERY, IncidentKind.DELIVERY, IncidentKind.LUCKY, IncidentKind.MARKET, IncidentKind.SIGNAL, IncidentKind.SIGNAL, IncidentKind.GOLDEN)
        if (state.tray.isNotEmpty()) pool += listOf(IncidentKind.DEALER, IncidentKind.DEALER)
        val k = kind ?: if (rng.nextDouble() < 0.2) null else pool[rng.nextInt(pool.size)]
        if (k == null) { emit(GameEvent.Toast(Incidents.radio[rng.nextInt(Incidents.radio.size)], "📻", 0xFF94A3B8)); return null }
        val best = Containers.all.lastOrNull { state.c(it.id).unlocked } ?: Containers.all.first()
        val cname = Containers.byId[state.selected]?.name ?: ""
        val inc = when (k) {
            IncidentKind.DELIVERY -> Incident(k, k.seconds, "3 Gratis-Öffnungen: $cname – tippen zum Auspacken")
            IncidentKind.GOLDEN -> Incident(k, k.seconds, "Gratis, +150 % Glück und garantiert Epic oder besser – schnell antippen!")
            IncidentKind.LUCKY -> Incident(k, k.seconds, "+50 % Glück für 60 Sekunden")
            IncidentKind.MARKET -> Incident(k, k.seconds, "Verkaufswerte ×1,5 für 60 Sekunden")
            IncidentKind.SIGNAL -> Incident(k, k.seconds, "Schnell antippen, bevor es verschwindet!", amount = floor(best.baseCost * 8))
            IncidentKind.DEALER -> {
                val top = state.tray.maxByOrNull { x -> value(x).total } ?: return null
                val v = value(top).total
                Incident(k, k.seconds, "Bietet das Dreifache für »${top.def.name}«: ${Fmt.num(v * 3)} Credits", itemUid = top.uid, amount = v * 3)
            }
        }
        incident = inc
        emit(GameEvent.IncidentStarted(inc))
        return inc
    }

    /** Antippen des Vorfalls. Liefert bei Lieferungen das Öffnungsergebnis. */
    fun claimIncident(): Pair<Boolean, OpenOutcome?> {
        val inc = incident ?: return false to null
        if (!inc.kind.tap) return false to null
        incident = null
        var out: OpenOutcome? = null
        when (inc.kind) {
            IncidentKind.DELIVERY -> out = open(state.selected, 3, free = true)
            IncidentKind.GOLDEN -> {
                luckBoost = 1.5; guaranteeNext = true
                out = try { open(state.selected, 1, free = true) } finally { luckBoost = 0.0; guaranteeNext = false }
            }
            IncidentKind.SIGNAL -> { earn(inc.amount); emit(GameEvent.Toast("Signal entschlüsselt: +${Fmt.num(inc.amount)} Credits", "📡", 0xFF4ADE80)) }
            IncidentKind.DEALER -> {
                val idx = state.tray.indexOfFirst { it.uid == inc.itemUid }
                if (idx < 0) { emit(GameEvent.Toast("Der Fund ist nicht mehr da – der Händler zieht weiter.", "🧔")); return false to null }
                val item = state.tray.removeAt(idx)
                state.opener.tray.remove(item.uid)
                earn(inc.amount); state.stats.itemsSold++
                state.stats.maxSale = max(state.stats.maxSale, inc.amount)
                emit(GameEvent.Toast("Handel! »${item.def.name}« für ${Fmt.num(inc.amount)} Credits verkauft", "🤝", 0xFFFBBF24))
            }
            else -> {}
        }
        afterAction()
        return true to out
    }

    // ------------------------------------------------------------------ Fortschrittsprüfung
    fun afterAction() {
        state.saveCounter++
        checkProgress()
    }

    fun checkProgress() {
        for (a in Achievements.all) {
            if (a.id in state.achievements) continue
            if (a.check(this)) {
                state.achievements[a.id] = now()
                val cr = achievementReward(a)
                earn(cr)
                state.skillPoints += a.sp
                gainXp(50.0 + 10 * a.sp)
                emit(GameEvent.AchievementUnlocked(a, cr))
            }
        }
        val groundBefore = hasNote("c_ground")
        storyCheck()
        if (state.completedAt == 0L && collectionProgress() >= 1.0) {
            state.completedAt = now()
            grantSecret("secret_bottom")
            // Kommt das wahre Ende gleichzeitig, ersetzt es die normale Abschlusssequenz.
            if (groundBefore || !hasNote("c_ground")) emit(GameEvent.CollectionComplete)
        }
    }

    /**
     * Erfolgsbelohnung skaliert mit dem Fortschritt: eine feste Anzahl Öffnungen des besten freigeschalteten Containers
     * statt fester Riesensummen (früher sprangen sie von 50 Mio. auf 100 Mio.).
     */
    fun achievementReward(a: AchievementDef): Double {
        if (a.credits <= 0) return 0.0
        val opens = when {
            a.credits < 1e3 -> 3
            a.credits < 1e5 -> 6
            a.credits < 1e7 -> 12
            a.credits < 1e9 -> 25
            else -> 40
        }
        val best = Containers.all.lastOrNull { state.c(it.id).unlocked } ?: Containers.all.first()
        return floor(opens * best.baseCost)
    }

    // ------------------------------------------------------------------ Aufstieg (Prestige)
    fun prestigeRank(id: String) = state.prestige.upgrades[id] ?: 0

    /** Herleitung der Tiefenkristalle für diesen Durchlauf. */
    fun prestigeBreakdown(): List<Pair<String, Double>> {
        val st = state.stats
        val lines = mutableListOf<Pair<String, Double>>()
        lines += "Verdiente Credits (${Fmt.num(st.creditsEarned)})" to Math.cbrt(st.creditsEarned / 1e5)
        lines += "Entdeckungen (${discoveredRegularCount()})" to discoveredRegularCount() / 15.0
        lines += "Spielerlevel ${state.level}" to state.level / 2.0
        lines += "Freigeschaltete Container (${unlockedContainerCount()})" to 3.0 * (unlockedContainerCount() - 1)
        lines += "Erfolge (${state.achievements.size})" to state.achievements.size / 3.0
        lines += "Forschung (${state.researchDone.size})" to state.researchDone.size / 4.0
        lines += "Meilensteine (${state.milestones.size})" to state.milestones.size * 1.0
        val secrets = state.discovered.keys.count { Items.byId[it]?.secret == true }
        if (secrets > 0) lines += "Geheimnisse ($secrets)" to secrets * 2.0
        return lines
    }

    fun prestigeGain(): Long {
        val base = prestigeBreakdown().sumOf { it.second }
        return floor(base * (1 + effects()[Stat.CRYSTAL_GAIN])).toLong().coerceAtLeast(0)
    }

    fun prestigeBlocker(): String? {
        if (state.level < PrestigeTree.MIN_LEVEL) return "Benötigt Spielerlevel ${PrestigeTree.MIN_LEVEL}"
        if (prestigeGain() < 5) return "Mindestens 5 Tiefenkristalle nötig"
        return null
    }

    fun doPrestige(): Boolean {
        if (prestigeBlocker() != null) return false
        val gain = prestigeGain()
        val p = state.prestige
        p.level++
        p.crystals += gain
        p.totalCrystals += gain
        p.bestRunEarned = max(p.bestRunEarned, state.stats.creditsEarned)
        p.lifetimeOpens += state.stats.totalOpens
        val old = state
        state = GameState(settings = old.settings, prestige = p, automationOff = old.automationOff, slotName = old.slotName, story = old.story)
        invalidate()
        applyPrestigeStart()
        normalize()
        emit(GameEvent.Toast("Aufgestiegen! Stufe ${p.level} · +$gain 💎 · Design: ${PrestigeTree.theme(p.level).first}", "💎", PrestigeTree.theme(p.level).third))
        afterAction()
        return true
    }

    /** Startboni eines neuen Durchlaufs. */
    private fun applyPrestigeStart() {
        state.credits += PrestigeTree.startCredits[prestigeRank("p_start").coerceIn(0, PrestigeTree.startCredits.lastIndex)]
        state.skillPoints += prestigeRank("p_sp")
        PrestigeTree.memory.take(prestigeRank("p_memory")).forEach { state.researchDone += it }
        invalidate()
    }

    fun prestigeNodeStatus(id: String): NodeStatus {
        val d = PrestigeTree.byId[id] ?: return NodeStatus.LOCKED
        if (prestigeRank(id) >= d.maxRank) return NodeStatus.UNLOCKED
        return if (d.requires.all { prestigeRank(it) > 0 }) NodeStatus.AVAILABLE else NodeStatus.LOCKED
    }

    fun prestigeBuyBlocker(id: String): String? {
        val d = PrestigeTree.byId[id] ?: return "Unbekannt"
        val r = prestigeRank(id)
        if (r >= d.maxRank) return "Maximaler Rang"
        val miss = d.requires.filter { prestigeRank(it) == 0 }
        if (miss.isNotEmpty()) return "Benötigt: " + miss.joinToString { PrestigeTree.byId[it]?.name ?: it }
        if (state.prestige.crystals < d.cost(r)) return "Benötigt ${d.cost(r)} 💎"
        return null
    }

    fun buyPrestige(id: String): Boolean {
        if (prestigeBuyBlocker(id) != null) return false
        val d = PrestigeTree.byId.getValue(id)
        val r = prestigeRank(id)
        state.prestige.crystals -= d.cost(r)
        state.prestige.upgrades[id] = r + 1
        // Sofortwirkung im laufenden Durchlauf
        when (id) {
            "p_start" -> state.credits += PrestigeTree.startCredits[r + 1] - PrestigeTree.startCredits[r]
            "p_sp" -> state.skillPoints += 1
            "p_memory" -> PrestigeTree.memory.getOrNull(r)?.let { state.researchDone += it; state.researchActive.removeAll { a -> a.id == it } }
        }
        invalidate()
        afterAction()
        return true
    }

    fun resetGame() {
        val settings = state.settings
        state = GameState(settings = settings, slotName = state.slotName)
        incident = null
        normalize()
        afterAction()
    }
}
