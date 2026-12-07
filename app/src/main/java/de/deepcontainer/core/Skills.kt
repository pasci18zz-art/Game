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
        add(sk("highluck1", L, "Glanzlicht I", "+5 % Glück für Epic und seltener.", 1, listOf("rarediscovery"), 3, -2f, mapOf(Stat.HIGH_LUCK to 0.05), minLevel = 5))
        add(sk("bonusfind1", L, "Doppelter Fund", "+3 % Chance auf einen Bonusfund pro Öffnung.", 2, listOf("highluck1"), 4, -2f, mapOf(Stat.BONUS_FIND to 0.03), minLevel = 8))
        add(sk("modchance2", L, "Modifier Chance II", "+2 %-Punkte Modifikatorchance.", 2, listOf("doublemod"), 4, 2f, mapOf(Stat.MOD_CHANCE to 0.02), minLevel = 8))
        add(sk("highluck2", L, "Glanzlicht II", "+8 % Glück für Epic und seltener.", 3, listOf("bonusfind1"), 5, -1.5f, mapOf(Stat.HIGH_LUCK to 0.08), minLevel = 15))
        add(sk("modchance3", L, "Modifier Chance III", "+3 %-Punkte Modifikatorchance.", 3, listOf("modchance2"), 5, 1.5f, mapOf(Stat.MOD_CHANCE to 0.03), minLevel = 15))
        add(sk("pity1", L, "Resonanzgespür", "Garantierter Epic-Fund kommt 10 Öffnungen früher.", 3, listOf("highluck2"), 6, -1.5f, mapOf(Stat.PITY_RED to 10.0), minLevel = 18))
        add(sk("luck6", L, "Improved Luck VI", "+16 % Glück.", 4, listOf("luck5"), 6, 0f, mapOf(Stat.LUCK to 0.16), minLevel = 26))
        add(sk("luck7", L, "Improved Luck VII", "+20 % Glück.", 5, listOf("luck6"), 7, 0f, mapOf(Stat.LUCK to 0.20), minLevel = 32))

        val C = SkillBranch.CONTAINERS
        add(sk("efficient1", C, "Efficient Containers", "−5 % Öffnungskosten.", 1, emptyList(), 1, 0f, mapOf(Stat.COST_RED to 0.05)))
        add(sk("deepinspection", C, "Deep Inspection", "Zeigt im Workshop zusätzlich die Wahrscheinlichkeit jedes einzelnen Gegenstands.", 1, listOf("efficient1"), 2, -1f, flags = setOf("item_odds")))
        add(sk("mastery1", C, "Container Mastery", "Vorteile durch Containerlevel +25 %.", 1, listOf("efficient1"), 2, 1f, mapOf(Stat.LEVEL_MASTERY to 0.25)))
        add(sk("efficient2", C, "Efficient Containers II", "Weitere −5 % Öffnungskosten.", 2, listOf("efficient1"), 2, 0f, mapOf(Stat.COST_RED to 0.05)))
        add(sk("advmech", C, "Advanced Mechanisms", "Schaltet zusätzliche Container-Upgrades frei: Tiefenkammer & Resonanzspule.", 2, listOf("mastery1"), 3, 1f, flags = setOf("adv_mech"), minLevel = 8))
        add(sk("expansion1", C, "Container Expansion", "Ermöglicht THE VOID CONTAINER.", 3, listOf("efficient2"), 3, 0f, flags = setOf("expansion1"), minLevel = 18))
        add(sk("specialize", C, "Container Specialization", "Jeder Container kann auf eine Kategorie spezialisiert werden (Gewicht ×2 für diese Kategorie).", 2, listOf("deepinspection"), 3, -1f, flags = setOf("specialize")))
        add(sk("mastery2", C, "Container Mastery II", "Vorteile durch Containerlevel weitere +35 %.", 3, listOf("advmech"), 4, 1f, mapOf(Stat.LEVEL_MASTERY to 0.35), minLevel = 14))
        add(sk("multiopen", C, "Bulk Opening", "Öffne bis zu 100 Container auf einmal (×100-Öffnung).", 2, listOf("efficient2"), 4, 0f, flags = setOf("multi10"), minLevel = 10))
        add(sk("expansion2", C, "Container Expansion II", "Ermöglicht THE INFINITE ARCHIVE.", 4, listOf("expansion1"), 5, 0f, flags = setOf("expansion2"), minLevel = 24))
        add(sk("xpcontainers", C, "Erfahrene Hände", "+15 % Erfahrung aus allem.", 1, listOf("deepinspection"), 3, -2f, mapOf(Stat.XP to 0.15), minLevel = 4))
        add(sk("cheapunlock", C, "Generalschlüssel", "Neue Container freizuschalten kostet −25 %.", 2, listOf("specialize"), 4, -1f, mapOf(Stat.UNLOCK_RED to 0.25), minLevel = 6))
        add(sk("efficient3", C, "Efficient Containers III", "Weitere −6 % Öffnungskosten (Obergrenze steigt auf 40 %).", 2, listOf("cheapunlock"), 5, -1f, mapOf(Stat.COST_RED to 0.06), minLevel = 12))
        add(sk("mastery3", C, "Container Mastery III", "Vorteile durch Containerlevel weitere +50 %.", 3, listOf("mastery2"), 5, 1f, mapOf(Stat.LEVEL_MASTERY to 0.5), minLevel = 20))
        add(sk("deepcore", C, "Tiefenkern", "Alle Container liefern eine Gegenstandsstufe früher (seltene Stufen eher erreichbar).", 4, listOf("efficient3"), 6, -1f, mapOf(Stat.TIER_BONUS to 1.0), minLevel = 16))
        add(sk("freeopen", C, "Glückliche Dose", "3 % Chance, dass eine Öffnung gratis ist (Kosten zurück).", 3, listOf("mastery3"), 6, 1f, mapOf(Stat.FREE_OPEN to 0.03), minLevel = 20))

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
        add(sk("autorefill", M, "Evolution: Nachlademechanik", "Der Automatic Opener lädt sich automatisch mit derselben Menge nach, solange Credits reichen.", 1, listOf("automation"), 3, -2f, flags = setOf("opener_autorefill"), minLevel = 4))
        add(sk("autocalib", M, "Evolution: Auto-Kalibrierung", "Der Rarity Scanner kalibriert den gewählten Container automatisch neu, wenn die Kalibrierung abläuft.", 1, listOf("mexpansion"), 3, 2f, flags = setOf("scanner_auto"), minLevel = 6))
        add(sk("openerluck", M, "Feinabstimmung", "Automatic Opener: +25 % Glück und +5 vorbereitete Öffnungen.", 2, listOf("autorefill"), 4, -2f, mapOf(Stat.OPENER_LUCK to 0.25, Stat.OPENER_SLOTS to 5.0), minLevel = 8))
        add(sk("printer", M, "Evolution: Container-Drucker", "Der Duplicator druckt ganze Container-Pakete (5 Stück) mit +40 % Glück.", 2, listOf("improvedprod"), 4, 1f, flags = setOf("dup_print"), minLevel = 9))
        add(sk("autoresearch", M, "Evolution: Laborassistent", "Fertige Forschung wird automatisch abgeholt.", 2, listOf("autocalib"), 4, 2f, flags = setOf("research_autoclaim"), minLevel = 8))
        add(sk("openerplus", M, "Magazinerweiterung", "Automatic Opener: +10 vorbereitete Öffnungen.", 2, listOf("openerluck"), 5, -2f, mapOf(Stat.OPENER_SLOTS to 10.0), minLevel = 12))
        add(sk("overclock2", M, "Overclocking II", "Automatic Opener öffnet nochmals doppelt so schnell.", 3, listOf("overclock"), 5, -1f, mapOf(Stat.OPENER_SPEED to 1.0), minLevel = 20))
        add(sk("mefficiency4", M, "Machine Efficiency IV", "Weitere 30 % schneller.", 4, listOf("mefficiency3"), 5, 0f, mapOf(Stat.MACHINE_SPEED to 0.30, Stat.RESEARCH_SPEED to 0.30), minLevel = 24))
        add(sk("printer2", M, "Evolution: Hochleistungsdruck", "Container-Drucker: 10 Container pro Paket und weitere +30 % Glück.", 3, listOf("printer"), 5, 1f, flags = setOf("dup_print2"), minLevel = 14))
        add(sk("autoprint", M, "Evolution: Dauerdruck", "Der Container-Drucker startet nach jedem Paket automatisch das nächste.", 2, listOf("printer"), 5, 2f, flags = setOf("dup_autoprint"), minLevel = 12))
        add(sk("autobeam", M, "Evolution: Auto-Indexer", "Der Collection Indexer peilt im gewählten Container automatisch den nächsten fehlenden Gegenstand an.", 3, listOf("openerplus"), 6, -1.5f, flags = setOf("indexer_auto"), minLevel = 16))
        add(sk("parallel2", M, "Parallel Processing II", "+1 Forschungsplatz und +1 Duplicator-Auftrag.", 4, listOf("mefficiency4"), 6, 0f, mapOf(Stat.RESEARCH_SLOTS to 1.0, Stat.DUP_SLOTS to 1.0), minLevel = 28))
        add(sk("autoappraise", M, "Evolution: Auto-Gutachter", "Der Value Analyzer begutachtet wertvolle Inventar-Gegenstände automatisch.", 3, listOf("printer2"), 6, 1.5f, flags = setOf("analyzer_auto"), minLevel = 16))
        add(sk("printluck", M, "Präzisionsdruck", "Container-Drucker: weitere +40 % Glück.", 4, listOf("autoappraise"), 7, 1f, mapOf(Stat.PRINT_LUCK to 0.4), minLevel = 22))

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
        add(sk("appraisal2", E, "Gutachterkammer", "Gutachten bringen weitere +15 %.", 1, listOf("valuecalc"), 3, 2f, mapOf(Stat.APPRAISAL to 0.15), minLevel = 6))
        add(sk("finder2", E, "Finderlohn II", "Erstentdeckungen zahlen zusätzlich 100 % des Basiswerts.", 2, listOf("creditexp"), 4, -1f, mapOf(Stat.DISCOVERY_BONUS to 1.0), minLevel = 10))
        add(sk("modvalue", E, "Modifikatorhandel", "Alle Modifikatoren sind 10 % stärker.", 2, listOf("appraisal2"), 4, 2f, mapOf(Stat.MOD_VALUE to 0.10), minLevel = 12))
        add(sk("researchdiscount", E, "Forschungsbudget", "Forschung kostet 15 % weniger.", 2, listOf("finder2"), 5, -1f, mapOf(Stat.RESEARCH_COST_RED to 0.15), minLevel = 12))
        add(sk("spending3", E, "Efficient Spending III", "Weitere −12 % Upgrade-Kosten.", 3, listOf("spending2"), 5, 0f, mapOf(Stat.UPGRADE_RED to 0.12), minLevel = 20))
        add(sk("highvalue2", E, "High Value Objects II", "Gegenstände ab Legendary sind weitere 40 % mehr wert.", 3, listOf("selling3"), 5, 1f, mapOf(Stat.HIGH_VALUE to 0.40), minLevel = 20))
        add(sk("selling4", E, "Better Selling IV", "+30 % Verkaufswert.", 4, listOf("spending3"), 6, 0f, mapOf(Stat.SELL to 0.30), minLevel = 26))

        val K = SkillBranch.COLLECTION
        add(sk("catalog", K, "Detailed Catalog", "Detailseiten zeigen Wertspannen, Fragmentart und Fundquote.", 1, emptyList(), 1, 0f, flags = setOf("catalog")))
        add(sk("catresearch", K, "Category Research", "Unentdeckte Gegenstände zeigen ihren ersten Buchstaben und ein Emoji-Schatten.", 1, listOf("catalog"), 2, -1f, flags = setOf("cat_hints")))
        add(sk("modarchive", K, "Modifier Archive", "Fügt dem Album eine Übersicht aller entdeckten Modifikatoren und Kombinationen hinzu.", 1, listOf("catalog"), 2, 1f, flags = setOf("mod_archive")))
        add(sk("discoveryrewards", K, "Discovery Rewards", "Jede Erstentdeckung gibt +50 % zusätzliche Erfahrung.", 2, listOf("catalog"), 2, 0f, mapOf(Stat.DISCOVERY_XP to 0.5)))
        add(sk("hiddenentries", K, "Hidden Entries", "Ermöglicht die Suche nach geheimen Gegenständen; zeigt die Geheimsammlung.", 2, listOf("catresearch"), 3, -1f, flags = setOf("hidden_entries"), minLevel = 10))
        add(sk("completion", K, "Collection Completion", "Abgeschlossene Kategorien geben je +3 % Verkaufswert.", 2, listOf("discoveryrewards"), 3, 0f, flags = setOf("completion_bonus")))
        add(sk("undiscovered", K, "Seeker's Instinct", "Unentdeckte Gegenstände sind in allen Containern 50 % wahrscheinlicher.", 3, listOf("completion"), 4, 0f, mapOf(Stat.UNDISCOVERED to 0.5), minLevel = 12))
        add(sk("archivist", K, "Archivist", "Meilensteinbelohnungen der Sammlung werden verdoppelt.", 2, listOf("modarchive"), 3, 1f, flags = setOf("archivist")))
        add(sk("secretsense", K, "Geheimnisgespür", "Geheime Gegenstände werden doppelt so wahrscheinlich.", 2, listOf("hiddenentries"), 4, -1f, mapOf(Stat.SECRET_CHANCE to 1.0), minLevel = 14))
        add(sk("archivist2", K, "Großes Archiv", "+40 Inventarplätze.", 1, listOf("archivist"), 4, 1f, mapOf(Stat.INVENTORY to 40.0), minLevel = 8))
        add(sk("categorybonus", K, "Kategoriekenner", "+2 % Glück für jede vollständig gesammelte Kategorie.", 2, listOf("secretsense"), 5, -1f, flags = setOf("category_luck"), minLevel = 12))
        add(sk("undiscovered2", K, "Seeker's Instinct II", "Unentdeckte Gegenstände sind weitere 75 % wahrscheinlicher.", 3, listOf("undiscovered"), 5, 0f, mapOf(Stat.UNDISCOVERED to 0.75), minLevel = 18))
        add(sk("discoveryxp2", K, "Entdeckerdrang", "Erstentdeckungen geben weitere +75 % Erfahrung.", 2, listOf("archivist2"), 5, 1f, mapOf(Stat.DISCOVERY_XP to 0.75), minLevel = 10))
        add(sk("catalog2", K, "Lebendes Archiv", "+15 % Tiefenkristalle beim Aufsteigen.", 3, listOf("undiscovered2"), 6, 0f, mapOf(Stat.CRYSTAL_GAIN to 0.15), minLevel = 22))

        val X = SkillBranch.EXPERIMENT
        add(sk("unstable", X, "Unstable Energy", "Schaltet die Modifikatoren Geheimnisvoll, Platin, Schattenhaft und Vergessen frei.", 1, emptyList(), 1, 0f, flags = setOf("mod_t2")))
        add(sk("strange", X, "Strange Combinations", "Kombinations-Boni werden um 50 % verstärkt.", 2, listOf("unstable"), 2, 1f, mapOf(Stat.COMBO_POWER to 0.5)))
        add(sk("experimental", X, "Experimental Opening", "Riskante Öffnung: doppelte Kosten, aber +60 % Glück und garantiert ein Modifikator.", 2, listOf("unstable"), 2, -1f, flags = setOf("risky_open"), minLevel = 7))
        add(sk("quantumres", X, "Quantum Research", "Schaltet die Quantenforschung frei.", 2, listOf("unstable"), 2, 0f, flags = setOf("quantum_research"), minLevel = 10))
        add(sk("unknown", X, "Unknown Results", "Geheime Gegenstände werden 3× wahrscheinlicher; UNDEFINED OBJECT wird möglich.", 3, listOf("quantumres"), 3, 0f, mapOf(Stat.SECRET_CHANCE to 2.0), setOf("unknown_results"), minLevel = 16))
        add(sk("chaos", X, "Controlled Chaos", "+3 %-Punkte Modifikatorchance, Glitch-Modifikatoren möglich.", 2, listOf("strange"), 3, 1f, mapOf(Stat.MOD_CHANCE to 0.03), setOf("mod_t3")))
        add(sk("risky2", X, "Kalkuliertes Risiko", "Riskante Öffnungen kosten nur noch ×1,6 statt ×2.", 2, listOf("experimental"), 3, -1f, flags = setOf("risky_cheap"), minLevel = 9))
        add(sk("risky3", X, "Waghalsig", "Riskante Öffnungen: weitere +40 % Glück.", 2, listOf("risky2"), 4, -1f, mapOf(Stat.RISKY_LUCK to 0.4), minLevel = 13))
        add(sk("combo2", X, "Resonante Kombinationen", "Kombinations-Boni nochmals +50 % stärker.", 2, listOf("chaos"), 4, 1f, mapOf(Stat.COMBO_POWER to 0.5), minLevel = 14))
        add(sk("quantumluck", X, "Quantenglück", "+12 % Glück in allen Containern.", 3, listOf("risky3"), 5, -1f, mapOf(Stat.LUCK to 0.12), minLevel = 18))
        add(sk("glitchluck", X, "Störsignal", "+3 %-Punkte Modifikatorchance, Modifikatoren +10 % stärker.", 3, listOf("combo2"), 5, 1f, mapOf(Stat.MOD_CHANCE to 0.03, Stat.MOD_VALUE to 0.10), minLevel = 18))
        add(sk("beyond", X, "Beyond Limits", "Die Multiplikator-Grenze steigt von ×100 auf ×250. Absolut-Modifikator wird möglich.", 5, listOf("unknown", "chaos"), 4, 0f, mapOf(Stat.SOFTCAP to 150.0), setOf("mod_absolute"), minLevel = 25))
        add(sk("beyond2", X, "Beyond Limits II", "Die Multiplikator-Grenze steigt auf ×500.", 6, listOf("beyond"), 5, 0f, mapOf(Stat.SOFTCAP to 250.0), minLevel = 30))
    }
    val byId: Map<String, SkillDef> = all.associateBy { it.id }
}

/** Radiale Baum-Anordnung (Skilltree und Aufstiegsbaum teilen sie sich). */
object TreeLayout {
    const val RING0 = 150f
    const val RING = 148f
    const val LANE = 132f
    fun radius(depth: Int) = RING0 + depth * RING
    /** Position relativ zum Mittelpunkt. */
    fun pos(angleDeg: Float, depth: Int, lane: Float): Pair<Float, Float> {
        val a = Math.toRadians(angleDeg.toDouble())
        val r = radius(depth).toDouble()
        val l = (lane * LANE).toDouble()
        return (Math.cos(a) * r - Math.sin(a) * l).toFloat() to (Math.sin(a) * r + Math.cos(a) * l).toFloat()
    }
    fun pos(s: SkillDef) = pos(s.branch.angleDeg, s.depth, s.lane)
    fun pos(p: PrestigeDef) = pos(p.branch.angleDeg, p.depth, p.lane)
}
