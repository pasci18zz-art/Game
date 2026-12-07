package de.deepcontainer.core

/** Aggregierte Boni aus Skills, Forschung, Meilensteinen und Maschinen. Wird zentral berechnet und gecacht. */
class Effects(val stats: Map<Stat, Double>, val flags: Set<String>) {
    operator fun get(s: Stat): Double = stats[s] ?: 0.0
    fun has(flag: String) = flag in flags

    companion object {
        fun compute(s: GameState): Effects {
            val st = HashMap<Stat, Double>()
            val fl = HashSet<String>()
            fun add(m: Map<Stat, Double>) = m.forEach { (k, v) -> st[k] = (st[k] ?: 0.0) + v }
            for (id in s.skills) Skills.byId[id]?.let { add(it.stats); fl += it.flags }
            for (id in s.researchDone) Research.byId[id]?.let { add(it.stats); fl += it.flags }
            for (ms in Milestones.all) if (ms.percent in s.milestones) { add(ms.stats); fl += ms.flags }
            // Research Terminal
            val term = s.m("terminal")
            add(mapOf(Stat.RESEARCH_SPEED to 0.10 * (term.upgrades["cores"] ?: 0)))
            add(mapOf(Stat.RESEARCH_SLOTS to (term.upgrades["slot"] ?: 0).toDouble()))
            add(mapOf(Stat.RESEARCH_COST_RED to 0.08 * (term.upgrades["optimize"] ?: 0)))
            fl += s.flags.filter { it.startsWith("perm_") }
            // Geschichte (bleibt über Aufstiege)
            if ("c_lantern" in s.story.notes) add(mapOf(Stat.LUCK to Story.LANTERN_LUCK))
            if ("c_ground" in s.story.notes) add(mapOf(Stat.SELL to Story.GROUND_SELL))
            // Aufstieg (bleibt über Durchläufe)
            val p = s.prestige
            if (p.level > 0) add(mapOf(Stat.SELL to 0.05 * p.level, Stat.LUCK to 0.02 * p.level))
            for ((id, rank) in p.upgrades) PrestigeTree.byId[id]?.let { d ->
                if (rank > 0) { add(d.stats.mapValues { it.value * rank }); fl += d.flags }
            }
            return Effects(st, fl)
        }
    }
}

data class Milestone(val percent: Int, val title: String, val reward: String, val credits: Double = 0.0, val sp: Int = 0, val stats: Map<Stat, Double> = emptyMap(), val flags: Set<String> = emptySet())

object Milestones {
    val all = listOf(
        Milestone(5, "Erste Seiten", "1 Skillpunkt + 500 Credits", credits = 500.0, sp = 1),
        Milestone(10, "Kleines Credit-Paket", "5.000 Credits", credits = 5_000.0),
        Milestone(25, "Sammlerlinse", "Neues Upgrade: +10 % Verkaufswert und +5 % Glück; 2 Skillpunkte", sp = 2, stats = mapOf(Stat.SELL to 0.10, Stat.LUCK to 0.05)),
        Milestone(40, "Archivregal", "+40 Inventarplätze und 1.000.000 Credits", credits = 1_000_000.0, stats = mapOf(Stat.INVENTORY to 40.0)),
        Milestone(50, "Besondere Maschine", "COLLECTION INDEXER wird freigeschaltet; 3 Skillpunkte", sp = 3, flags = setOf("m_indexer")),
        Milestone(75, "Exklusiver Modifikator", "Modifikator »Sammlerstück« (×12) wird möglich; 3 Skillpunkte", sp = 3, flags = setOf("mod_collector")),
        Milestone(90, "Fast am Boden", "5 Skillpunkte, +10 % Glück", sp = 5, stats = mapOf(Stat.LUCK to 0.10)),
        Milestone(100, "Abschluss", "Abschlusssequenz, Titel »Hüter der Tiefe«, geheimer Gegenstand", sp = 10, stats = mapOf(Stat.SELL to 0.5)),
    )
}
