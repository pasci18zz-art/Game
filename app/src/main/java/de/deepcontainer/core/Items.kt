package de.deepcontainer.core

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Ein Gegenstand im Katalog. Alle Inhalte sind datengetrieben: neue Gegenstände = neue Zeile in einer Pool-Datei.
 * @param tier Gegenstandsstufe 0..3 – höhere Stufen werden über Containerlevel/Advanced Core freigeschaltet.
 * @param condition Sonderbedingung (Flag), ohne die der Gegenstand nie fällt (z. B. Geheimnisse).
 */
data class ItemDef(
    val id: String,
    val name: String,
    val emoji: String,
    val description: String,
    val category: Category,
    val rarity: Rarity,
    val containerId: String,
    val tier: Int,
    val baseValue: Double,
    val secret: Boolean = false,
    val condition: String? = null,
) {
    val fragment: FragmentType? get() = if (secret) null else FragmentType.of(category)
}

class PoolBuilder(private val container: ContainerDef) {
    private class Raw(val name: String, val emoji: String, val cat: Category, val desc: String, val rarity: Rarity)
    private val raws = mutableListOf<Raw>()

    private fun add(r: Rarity, name: String, emoji: String, cat: Category, desc: String) { raws += Raw(name, emoji, cat, desc, r) }
    fun c(name: String, emoji: String, cat: Category, desc: String) = add(Rarity.COMMON, name, emoji, cat, desc)
    fun u(name: String, emoji: String, cat: Category, desc: String) = add(Rarity.UNCOMMON, name, emoji, cat, desc)
    fun r(name: String, emoji: String, cat: Category, desc: String) = add(Rarity.RARE, name, emoji, cat, desc)
    fun e(name: String, emoji: String, cat: Category, desc: String) = add(Rarity.EPIC, name, emoji, cat, desc)
    fun l(name: String, emoji: String, cat: Category, desc: String) = add(Rarity.LEGENDARY, name, emoji, cat, desc)
    fun m(name: String, emoji: String, cat: Category, desc: String) = add(Rarity.MYTHICAL, name, emoji, cat, desc)
    fun a(name: String, emoji: String, cat: Category, desc: String) = add(Rarity.ANCIENT, name, emoji, cat, desc)
    fun t(name: String, emoji: String, cat: Category, desc: String) = add(Rarity.TRANSCENDENT, name, emoji, cat, desc)

    fun build(used: MutableSet<String>): List<ItemDef> {
        val out = mutableListOf<ItemDef>()
        for (rarity in Rarity.entries) {
            val group = raws.filter { it.rarity == rarity }
            group.forEachIndexed { idx, raw ->
                val frac = idx.toDouble() / group.size
                val tier = when {
                    group.size <= 2 -> 0
                    frac < 0.5 -> 0
                    frac < 0.7 -> 1
                    frac < 0.85 -> 2
                    else -> 3
                }
                var id = container.id + "_" + slug(raw.name)
                var n = 2
                while (!used.add(id)) { id = container.id + "_" + slug(raw.name) + n; n++ }
                out += ItemDef(id, raw.name, raw.emoji, raw.desc, raw.cat, rarity, container.id, tier, baseValue(id, rarity))
            }
        }
        return out
    }

    /**
     * Basiswerte werden je Container so normiert, dass der erwartete Verkaufswert einer Öffnung ohne Boni
     * bei [TARGET_EV] × Öffnungskosten liegt. Glück, Level und Upgrades heben ihn dann spürbar, aber kontrolliert.
     */
    private val evScale: Double by lazy {
        val total = container.weights.values.sum()
        val ev = container.weights.entries.sumOf { (r, w) -> w / total * r.valueFactor }
        val target = when (container.id) { "basic" -> 1.30; "lost" -> 1.20; else -> TARGET_EV }
        target / ev
    }

    private fun baseValue(id: String, rarity: Rarity): Double {
        val variance = 0.8 + ((stableHash(id) and 0xFFFF).toDouble() / 0xFFFF) * 0.4
        return niceRound(container.baseCost * rarity.valueFactor * evScale * variance)
    }

    companion object {
        const val TARGET_EV = 1.12
        fun slug(s: String): String = s.lowercase()
            .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
            .replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)

        /** Rundet auf zwei signifikante Stellen (z. B. 1234 → 1200), mindestens 1. */
        fun niceRound(v: Double): Double {
            if (v < 10) return floor(v).coerceAtLeast(1.0)
            val mag = 10.0.pow(floor(log10(v)) - 1)
            return floor(v / mag) * mag
        }
    }
}

object Items {
    val all: List<ItemDef>
    val byId: Map<String, ItemDef>
    val byContainer: Map<String, List<ItemDef>>
    val regular: List<ItemDef>
    val secrets: List<ItemDef>

    init {
        val used = mutableSetOf<String>()
        val list = mutableListOf<ItemDef>()
        val pools: List<Pair<String, (PoolBuilder) -> Unit>> = listOf(
            "basic" to ::basicPool, "lost" to ::lostPool, "tech" to ::techPool, "relic" to ::relicPool,
            "organic" to ::organicPool, "quantum" to ::quantumPool, "void" to ::voidPool, "archive" to ::archivePool,
        )
        for ((cid, fill) in pools) {
            val b = PoolBuilder(Containers.byId.getValue(cid))
            fill(b)
            list += b.build(used)
        }
        list += Secrets.items
        all = list
        byId = list.associateBy { it.id }
        regular = list.filter { !it.secret }
        secrets = list.filter { it.secret }
        byContainer = regular.groupBy { it.containerId }
    }
}
