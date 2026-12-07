package de.deepcontainer.core

import kotlin.math.ceil
import kotlin.math.pow

/** Äste des Aufstiegsbaums (Tiefenkristalle). */
enum class PrestigeBranch(val title: String, val icon: String, val color: Long, val angleDeg: Float) {
    LUCK("GLÜCK", "🍀", 0xFF4ADE80, -90f),
    CAPITAL("KAPITAL", "💰", 0xFFFBBF24, 0f),
    KNOWLEDGE("WISSEN", "📚", 0xFF38BDF8, 90f),
    MACHINES("MASCHINEN", "⚙️", 0xFFF59E0B, 180f),
}

data class PrestigeDef(
    val id: String,
    val branch: PrestigeBranch,
    val name: String,
    val icon: String,
    /** Beschreibung je Rang. */
    val description: String,
    val maxRank: Int,
    val baseCost: Double,
    val growth: Double,
    val requires: List<String>,
    val depth: Int,
    val lane: Float,
    val stats: Map<Stat, Double> = emptyMap(),
    val flags: Set<String> = emptySet(),
) {
    fun cost(rank: Int): Long = ceil(baseCost * growth.pow(rank)).toLong()
}

object PrestigeTree {
    /** Startkapital je Rang von »Startkapital«. */
    val startCredits = listOf(0.0, 2_000.0, 20_000.0, 200_000.0, 2_000_000.0, 20_000_000.0)
    /** Forschung, die »Maschinengedächtnis« je Rang sofort abschließt. */
    val memory = listOf("mar_opener", "mar_scanner", "mar_analyzer", "mar_speed", "mar_dup")
    const val MIN_LEVEL = 10

    private fun p(id: String, b: PrestigeBranch, name: String, icon: String, desc: String, max: Int, base: Double, growth: Double, req: List<String>, depth: Int, lane: Float,
                  stats: Map<Stat, Double> = emptyMap(), flags: Set<String> = emptySet()) =
        PrestigeDef(id, b, name, icon, desc, max, base, growth, req, depth, lane, stats, flags)

    val all: List<PrestigeDef> = buildList {
        val L = PrestigeBranch.LUCK
        add(p("p_luck", L, "Tiefenglück", "🍀", "+5 % Glück je Rang.", 10, 2.0, 1.35, emptyList(), 1, 0f, mapOf(Stat.LUCK to 0.05)))
        add(p("p_mod", L, "Schillernde Tiefe", "✨", "+1 %-Punkt Modifikatorchance je Rang.", 5, 3.0, 1.5, listOf("p_luck"), 2, -1f, mapOf(Stat.MOD_CHANCE to 0.01)))
        add(p("p_odds", L, "Klare Sicht", "🔍", "Zeigt von Anfang an die Chance jedes einzelnen Gegenstands.", 1, 4.0, 1.0, listOf("p_luck"), 2, 1f, flags = setOf("item_odds")))
        add(p("p_bonus", L, "Doppelter Boden", "🎁", "+2 % Chance auf einen Bonusfund je Rang.", 5, 4.0, 1.5, listOf("p_mod"), 3, -1f, mapOf(Stat.BONUS_FIND to 0.02)))
        add(p("p_high", L, "Glanzstücke", "🌟", "+4 % Glück für Epic und seltener je Rang.", 5, 5.0, 1.5, listOf("p_odds"), 3, 1f, mapOf(Stat.HIGH_LUCK to 0.04)))

        val C = PrestigeBranch.CAPITAL
        add(p("p_sell", C, "Händlerruf", "🏷️", "+10 % Verkaufswert je Rang.", 10, 2.0, 1.35, emptyList(), 1, 0f, mapOf(Stat.SELL to 0.10)))
        add(p("p_start", C, "Startkapital", "💵", "Jeder Durchlauf beginnt mit mehr Credits: 2.000 → 20.000 → 200.000 → 2 Mio. → 20 Mio.", 5, 3.0, 1.8, listOf("p_sell"), 2, -1f))
        add(p("p_upgrade", C, "Gute Kontakte", "🤝", "−5 % Kosten für alle Upgrades je Rang.", 8, 3.0, 1.4, listOf("p_sell"), 2, 1f, mapOf(Stat.UPGRADE_RED to 0.05)))
        add(p("p_finder", C, "Finderlohn", "🪙", "Erstentdeckungen zahlen +50 % ihres Basiswerts je Rang.", 4, 4.0, 1.6, listOf("p_start"), 3, -1f, mapOf(Stat.DISCOVERY_BONUS to 0.5)))
        add(p("p_unlock", C, "Generalschlüssel", "🗝️", "Container freischalten kostet −15 % je Rang.", 3, 5.0, 1.7, listOf("p_upgrade"), 3, 1f, mapOf(Stat.UNLOCK_RED to 0.15)))

        val K = PrestigeBranch.KNOWLEDGE
        add(p("p_xp", K, "Erinnerung", "🧠", "+15 % Erfahrung je Rang.", 10, 2.0, 1.35, emptyList(), 1, 0f, mapOf(Stat.XP to 0.15)))
        add(p("p_research", K, "Laborbuch", "🔬", "Forschung −6 % günstiger und +15 % schneller je Rang.", 8, 3.0, 1.4, listOf("p_xp"), 2, -1f, mapOf(Stat.RESEARCH_COST_RED to 0.06, Stat.RESEARCH_SPEED to 0.15)))
        add(p("p_sp", K, "Vorwissen", "🎓", "+1 Skillpunkt zu Beginn jedes Durchlaufs je Rang.", 10, 3.0, 1.3, listOf("p_xp"), 2, 1f))
        add(p("p_mastery", K, "Alte Hände", "🖐️", "Vorteile durch Containerlevel +25 % je Rang.", 4, 5.0, 1.6, listOf("p_sp"), 3, 1f, mapOf(Stat.LEVEL_MASTERY to 0.25)))
        add(p("p_crystal", K, "Kristallresonanz", "💎", "+10 % Tiefenkristalle beim Aufsteigen je Rang.", 10, 6.0, 1.4, listOf("p_research"), 3, -1f, mapOf(Stat.CRYSTAL_GAIN to 0.10)))

        val M = PrestigeBranch.MACHINES
        add(p("p_speed", M, "Eingefahrene Getriebe", "⚙️", "+10 % Maschinen- und Forschungstempo je Rang.", 10, 2.0, 1.35, emptyList(), 1, 0f, mapOf(Stat.MACHINE_SPEED to 0.10, Stat.RESEARCH_SPEED to 0.05)))
        add(p("p_memory", M, "Maschinengedächtnis", "💾", "Maschinenforschung ist sofort erledigt: Opener → Scanner → Analyzer → Getriebe → Duplicator.", 5, 4.0, 1.6, listOf("p_speed"), 2, -1f))
        add(p("p_refill", M, "Dauerbetrieb", "🔁", "Der Automatic Opener lädt sich von Anfang an selbst nach.", 1, 6.0, 1.0, listOf("p_speed"), 2, 1f, flags = setOf("opener_autorefill")))
        add(p("p_autoclaim", M, "Laborassistent", "📋", "Fertige Forschung wird automatisch abgeholt.", 1, 6.0, 1.0, listOf("p_refill"), 3, 1f, flags = setOf("research_autoclaim")))
        add(p("p_magazine", M, "Großes Magazin", "📦", "+5 vorbereitete Öffnungen im Automatic Opener je Rang.", 5, 4.0, 1.5, listOf("p_memory"), 3, -1f, mapOf(Stat.OPENER_SLOTS to 5.0)))
    }
    val byId: Map<String, PrestigeDef> = all.associateBy { it.id }

    /** Hintergrundfarben je Aufstiegsstufe (Designwechsel). */
    val themes = listOf(
        Triple("Werkstatt", 0xFF0B1220, 0xFF38BDF8),
        Triple("Smaragdtiefe", 0xFF06140F, 0xFF34D399),
        Triple("Amethystschacht", 0xFF120A1F, 0xFFC084FC),
        Triple("Glutkammer", 0xFF1A0B08, 0xFFFB923C),
        Triple("Eisgrund", 0xFF061418, 0xFF67E8F9),
        Triple("Goldader", 0xFF16120A, 0xFFFBBF24),
        Triple("Rubinherz", 0xFF19070D, 0xFFF43F5E),
        Triple("Abgrund", 0xFF040406, 0xFFE2E8F0),
    )
    fun theme(level: Int) = themes[level.coerceAtLeast(0) % themes.size]
}
