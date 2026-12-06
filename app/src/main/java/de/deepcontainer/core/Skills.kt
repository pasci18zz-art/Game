package de.deepcontainer.core

enum class SkillBranch(val title: String, val icon: String, val color: Long, val description: String, val angleDeg: Float) {
    LUCK("LUCK", "🍀", 0xFF4ADE80, "Verbessert Fundmöglichkeiten, Seltenheiten und Modifikatoren.", -90f),
    CONTAINERS("CONTAINERS", "📦", 0xFF38BDF8, "Verbessert Container, Kosten und Containerlevel.", -30f),
    MACHINES("MACHINES", "⚙️", 0xFFF59E0B, "Schaltet Maschinenfunktionen frei und beschleunigt sie.", 30f),
    ECONOMY("ECONOMY", "💰", 0xFFFBBF24, "Mehr Credits aus jedem Fund, günstigere Upgrades.", 90f),
    COLLECTION("COLLECTION", "📖", 0xFFC084FC, "Erweitert das Sammelalbum und Belohnungen.", 150f),
    EXPERIMENT("EXPERIMENTATION", "🧪", 0xFFF472B6, "Ungewöhnliche Fähigkeiten, Geheimnisse und Grenzbereiche.", 210f),
}

/**
 * Effekte sind Schlüssel → Wert (additiv summiert) und Flags (Funktionen freischalten).
 * Siehe [Stat] für alle numerischen Effekte.
 */
data class SkillDef(
    val id: String,
    val branch: SkillBranch,
    val name: String,
    val description: String,
    val cost: Int,
    val requires: List<String>,
    val depth: Int,
    val lane: Float,
    val stats: Map<Stat, Double> = emptyMap(),
    val flags: Set<String> = emptySet(),
    val minLevel: Int = 1,
)

object Skills {
    private fun sk(id: String, b: SkillBranch, name: String, desc: String, cost: Int, req: List<String>, depth: Int, lane: Float, stats: Map<Stat, Double> = emptyMap(), flags: Set<String> = emptySet(), minLevel: Int = 1) =
        SkillDef(id, b, name, desc, cost, req, depth, lane, stats, flags, minLevel)

    val all: List<SkillDef> = buildList {
        val L = SkillBranch.LUCK
        add(sk("luck1", L, "Improved Luck I", "+5 % Glück in allen Containern.", 1, emptyList(), 1, 0f, mapOf(Stat.LUCK to 0.05)))
        add(sk("luck2", L, "Improved Luck II", "+6 % Glück.", 1, listOf("luck1"), 2, 0f, mapOf(Stat.LUCK to 0.06)))
        add(sk("modchance", L, "Modifier Chance", "+2 %-Punkte Chance auf Modifikatoren.", 1, listOf("luck1"), 2, 1f, mapOf(Stat.MOD_CHANCE to 0.02)))
        add(sk("rarediscovery", L, "Rare Discovery", "Zeigt bei seltenen Funden (Epic+) eine Vorahnung vor der Öffnung an und +4 % Glück für Epic+.", 1, listOf("luck1"), 2, -1f, mapOf(Stat.HIGH_LUCK to 0.04), setOf("foresight")))
        add(sk("luck3", L, "Improved Luck III", "+8 % Glück.", 2, listOf("luck2"), 3, 0f, mapOf(Stat.LUCK to 0.08), minLevel = 6))
        add(sk("doublemod", L, "Double Modifier", "Gegenstände können zwei Modifikatoren besitzen.", 2, listOf("modchance"), 3, 1f, flags = setOf("mod2")))
        add(sk("fortune", L, "Fortune Research", "Schaltet Forschungsprojekte rund um Wahrscheinlichkeiten frei.", 2, listOf("rarediscovery"), 3, -1f, flags = setOf("fortune_research")))
        add(sk("luck4", L, "Improved Luck IV", "+10 % Glück.", 3, listOf("luck3"), 4, 0f, mapOf(Stat.LUCK to 0.10), minLevel = 12))
        add(sk("triplemod", L, "Triple Modifier", "Besonders seltene Kombinationen aus drei Modifikatoren werden möglich.", 3, listOf("doublemod"), 4, 1f, flags = setOf("mod3"), minLevel = 12))
        add(sk("hiddenpotential", L, "Hidden Potential", "Schaltet bestimmte versteckte Gegenstände frei…", 3, listOf("fortune"), 4, -1f, flags = setOf("hidden_potential"), minLevel = 15))
        add(sk("luck5", L, "Improved Luck V", "+14 % Glück.", 4, listOf("luck4"), 5, 0f, mapOf(Stat.LUCK to 0.14), minLevel = 20))

        val C = SkillBranch.CONTAINERS
        add(sk("efficient1", C, "Efficient Containers", "−5 % Öffnungskosten.", 1, emptyList(), 1, 0f, mapOf(Stat.COST_RED to 0.05)))
        add(sk("deepinspection", C, "Deep Inspection", "Zeigt im Workshop zusätzlich die Wahrscheinlichkeit jedes einzelnen Gegenstands.", 1, listOf("efficient1"), 2, -1f, flags = setOf("item_odds")))
        add(sk("mastery1", C, "Container Mastery", "Vorteile durch Containerlevel +25 %.", 1, listOf("efficient1"), 2, 1f, mapOf(Stat.LEVEL_MASTERY to 0.25)))
        add(sk("efficient2", C, "Efficient Containers II", "Weitere −5 % Öffnungskosten.", 2, listOf("efficient1"), 2, 0f, mapOf(Stat.COST_RED to 0.05)))
        add(sk("advmech", C, "Advanced Mechanisms", "Schaltet zusätzliche Container-Upgrades frei: Tiefenkammer & Resonanzspule.", 2, listOf("mastery1"), 3, 1f, flags = setOf("adv_mech"), minLevel = 8))
        add(sk("expansion1", C, "Container Expansion", "Ermöglicht THE VOID CONTAINER.", 3, listOf("efficient2"), 3, 0f, flags = setOf("expansion1"), minLevel = 18))
        add(sk("specialize", C, "Container Specialization", "Jeder Container kann auf eine Kategorie spezialisiert werden (Gewicht ×2 für diese Kategorie).", 2, listOf("deepinspection"), 3, -1f, flags = setOf("specialize")))
        add(sk("mastery2", C, "Container Mastery II", "Vorteile durch Containerlevel weitere +35 %.", 3, listOf("advmech"), 4, 1f, mapOf(Stat.LEVEL_MASTERY to 0.35), minLevel = 14))
        add(sk("multiopen", C, "Bulk Opening", "Öffne bis zu 10 Container auf einmal (Mehrfachöffnung).", 2, listOf("efficient2"), 4, 0f, flags = setOf("multi10"), minLevel = 10))
        add(sk("expansion2", C, "Container Expansion II", "Ermöglicht THE INFINITE ARCHIVE.", 4, listOf("expansion1"), 5, 0f, flags = setOf("expansion2"), minLevel = 24))

        val M = SkillBranch.MACHINES
        add(sk("mefficiency", M, "Machine Efficiency", "Maschinen und Forschung arbeiten 15 % schneller.", 1, emptyList(), 1, 0f, mapOf(Stat.MACHINE_SPEED to 0.15, Stat.RESEARCH_SPEED to 0.15)))
        add(sk("automation", M, "Advanced Automation", "Automatic Opener: +3 vorbereitete Öffnungen; Ergebnisse können automatisch nach Regel verkauft werden.", 1, listOf("mefficiency"), 2, -1f, mapOf(Stat.OPENER_SLOTS to 3.0), setOf("opener_rules")))
        add(sk("mexpansion", M, "Machine Expansion", "Schaltet Fragment Extractor und Collection Indexer früher frei.", 2, listOf("mefficiency"), 2, 1f, flags = setOf("machine_expansion")))
        add(sk("mefficiency2", M, "Machine Efficiency II", "Weitere 20 % schneller.", 2, listOf("mefficiency"), 2, 0f, mapOf(Stat.MACHINE_SPEED to 0.20, Stat.RESEARCH_SPEED to 0.20), minLevel = 8))
        add(sk("parallel", M, "Parallel Processing", "+1 gleichzeitige Forschung und +1 Duplicator-Auftrag.", 3, listOf("mefficiency2"), 3, 0f, mapOf(Stat.RESEARCH_SLOTS to 1.0, Stat.DUP_SLOTS to 1.0), minLevel = 12))
        add(sk("improvedprod", M, "Improved Production", "Duplicator-Kopien erhalten mit 25 % Chance einen Modifikator; Extractor liefert +1 Fragment.", 2, listOf("mexpansion"), 3, 1f, mapOf(Stat.EXTRACT_BONUS to 1.0), setOf("dup_quality")))
        add(sk("smart", M, "Smart Systems", "Schnellverkauf-Regeln für Modifikatoren und Kategorien; Opener-Ergebnisse direkt ins Album.", 2, listOf("automation"), 3, -1f, flags = setOf("smart_rules")))
        add(sk("mefficiency3", M, "Machine Efficiency III", "Weitere 25 % schneller.", 3, listOf("parallel"), 4, 0f, mapOf(Stat.MACHINE_SPEED to 0.25, Stat.RESEARCH_SPEED to 0.25), minLevel = 18))
        add(sk("overclock", M, "Overclocking", "Automatic Opener öffnet doppelt so schnell; +3 vorbereitete Öffnungen.", 3, listOf("smart"), 4, -1f, mapOf(Stat.OPENER_SLOTS to 3.0, Stat.OPENER_SPEED to 1.0), minLevel = 14))

        val E = SkillBranch.ECONOMY
        add(sk("selling1", E, "Better Selling", "+8 % Verkaufswert.", 1, emptyList(), 1, 0f, mapOf(Stat.SELL to 0.08)))
        add(sk("valuecalc", E, "Value Calculation", "Value Analyzer: Gutachten bringen +10 % mehr.", 1, listOf("selling1"), 2, 1f, mapOf(Stat.APPRAISAL to 0.10)))
        add(sk("market", E, "Market Knowledge", "Zeigt den erwarteten Gewinn pro Öffnung und Wertspannen im Album.", 1, listOf("selling1"), 2, -1f, flags = setOf("market")))
        add(sk("selling2", E, "Better Selling II", "+12 % Verkaufswert.", 2, listOf("selling1"), 2, 0f, mapOf(Stat.SELL to 0.12), minLevel = 5))
        add(sk("spending", E, "Efficient Spending", "−10 % Kosten für alle Upgrades.", 2, listOf("selling2"), 3, 0f, mapOf(Stat.UPGRADE_RED to 0.10)))
        add(sk("highvalue", E, "High Value Objects", "Gegenstände ab Legendary sind 25 % mehr wert.", 2, listOf("valuecalc"), 3, 1f, mapOf(Stat.HIGH_VALUE to 0.25), minLevel = 10))
        add(sk("creditexp", E, "Credit Expansion", "Neue Einnahmequelle: Erstentdeckungen zahlen einen Finderlohn von 100 % des Basiswerts.", 2, listOf("market"), 3, -1f, mapOf(Stat.DISCOVERY_BONUS to 1.0)))
        add(sk("spending2", E, "Efficient Spending II", "Weitere −12 % Upgrade-Kosten.", 3, listOf("spending"), 4, 0f, mapOf(Stat.UPGRADE_RED to 0.12), minLevel = 14))
        add(sk("selling3", E, "Better Selling III", "+20 % Verkaufswert.", 3, listOf("highvalue"), 4, 1f, mapOf(Stat.SELL to 0.20), minLevel = 16))

        val K = SkillBranch.COLLECTION
        add(sk("catalog", K, "Detailed Catalog", "Detailseiten zeigen Wertspannen, Fragmentart und Fundquote.", 1, emptyList(), 1, 0f, flags = setOf("catalog")))
        add(sk("catresearch", K, "Category Research", "Unentdeckte Gegenstände zeigen ihren ersten Buchstaben und ein Emoji-Schatten.", 1, listOf("catalog"), 2, -1f, flags = setOf("cat_hints")))
        add(sk("modarchive", K, "Modifier Archive", "Fügt dem Album eine Übersicht aller entdeckten Modifikatoren und Kombinationen hinzu.", 1, listOf("catalog"), 2, 1f, flags = setOf("mod_archive")))
        add(sk("discoveryrewards", K, "Discovery Rewards", "Jede Erstentdeckung gibt +50 % zusätzliche Erfahrung.", 2, listOf("catalog"), 2, 0f, mapOf(Stat.DISCOVERY_XP to 0.5)))
        add(sk("hiddenentries", K, "Hidden Entries", "Ermöglicht die Suche nach geheimen Gegenständen; zeigt die Geheimsammlung.", 2, listOf("catresearch"), 3, -1f, flags = setOf("hidden_entries"), minLevel = 10))
        add(sk("completion", K, "Collection Completion", "Abgeschlossene Kategorien geben je +3 % Verkaufswert.", 2, listOf("discoveryrewards"), 3, 0f, flags = setOf("completion_bonus")))
        add(sk("undiscovered", K, "Seeker's Instinct", "Unentdeckte Gegenstände sind in allen Containern 50 % wahrscheinlicher.", 3, listOf("completion"), 4, 0f, mapOf(Stat.UNDISCOVERED to 0.5), minLevel = 12))
        add(sk("archivist", K, "Archivist", "Meilensteinbelohnungen der Sammlung werden verdoppelt.", 2, listOf("modarchive"), 3, 1f, flags = setOf("archivist")))

        val X = SkillBranch.EXPERIMENT
        add(sk("unstable", X, "Unstable Energy", "Schaltet die Modifikatoren Geheimnisvoll, Platin, Schattenhaft und Vergessen frei.", 1, emptyList(), 1, 0f, flags = setOf("mod_t2")))
        add(sk("strange", X, "Strange Combinations", "Kombinations-Boni werden um 50 % verstärkt.", 2, listOf("unstable"), 2, 1f, mapOf(Stat.COMBO_POWER to 0.5)))
        add(sk("experimental", X, "Experimental Opening", "Riskante Öffnung: doppelte Kosten, aber +60 % Glück und garantiert ein Modifikator.", 2, listOf("unstable"), 2, -1f, flags = setOf("risky_open"), minLevel = 7))
        add(sk("quantumres", X, "Quantum Research", "Schaltet die Quantenforschung frei.", 2, listOf("unstable"), 2, 0f, flags = setOf("quantum_research"), minLevel = 10))
        add(sk("unknown", X, "Unknown Results", "Geheime Gegenstände werden 3× wahrscheinlicher; UNDEFINED OBJECT wird möglich.", 3, listOf("quantumres"), 3, 0f, mapOf(Stat.SECRET_CHANCE to 2.0), setOf("unknown_results"), minLevel = 16))
        add(sk("chaos", X, "Controlled Chaos", "+3 %-Punkte Modifikatorchance, Glitch-Modifikatoren möglich.", 2, listOf("strange"), 3, 1f, mapOf(Stat.MOD_CHANCE to 0.03), setOf("mod_t3")))
        add(sk("beyond", X, "Beyond Limits", "Die Multiplikator-Grenze steigt von ×100 auf ×250. Absolut-Modifikator wird möglich.", 5, listOf("unknown", "chaos"), 4, 0f, mapOf(Stat.SOFTCAP to 150.0), setOf("mod_absolute"), minLevel = 25))
    }
    val byId: Map<String, SkillDef> = all.associateBy { it.id }
}
