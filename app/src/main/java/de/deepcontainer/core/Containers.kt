package de.deepcontainer.core

enum class ContainerStyle { CAN, BOX, VAULT, RELIC, ORGANIC, QUANTUM, VOID, ARCHIVE }

data class ContainerDef(
    val id: String,
    val index: Int,
    val name: String,
    val tagline: String,
    val description: String,
    val design: List<String>,
    val baseCost: Double,
    val unlockCost: Double,
    val unlockLevel: Int,
    val unlockFlag: String?,
    val weights: Map<Rarity, Double>,
    val style: ContainerStyle,
    val body: Long,
    val accent: Long,
    val glow: Long,
    val categories: List<Category>,
)

enum class UpgradeType(val title: String, val icon: String, val maxLevel: Int, val costBase: Double, val growth: Double, val requiresFlag: String? = null) {
    LUCKY("Lucky Mechanism", "🍀", 5, 15.0, 2.4),
    EFFICIENT("Efficient Opening", "⚙️", 5, 12.0, 2.3),
    MODSCAN("Modifier Scanner", "🔬", 5, 18.0, 2.5),
    DETECTOR("Rare Object Detector", "📡", 3, 40.0, 3.2),
    CORE("Advanced Container Core", "🧩", 3, 60.0, 3.5),
    INTERIOR("Refined Interior", "🛋️", 3, 30.0, 3.0),
    DEPTH("Tiefenkammer", "🕳️", 3, 120.0, 3.5, requiresFlag = "adv_mech"),
    RESONATOR("Resonanzspule", "🔔", 3, 90.0, 3.0, requiresFlag = "adv_mech");

    /** Für Core: benötigtes Containerlevel je Stufe. */
    fun levelReq(nextLevel: Int): Int = when (this) {
        CORE -> listOf(2, 5, 9).getOrElse(nextLevel - 1) { 99 }
        DETECTOR -> listOf(2, 4, 7).getOrElse(nextLevel - 1) { 99 }
        DEPTH -> listOf(6, 10, 14).getOrElse(nextLevel - 1) { 99 }
        RESONATOR -> listOf(5, 9, 13).getOrElse(nextLevel - 1) { 99 }
        else -> (nextLevel - 1) * 2 + 1  // 1,3,5,7,9
    }

    fun describe(level: Int): String = when (this) {
        LUCKY -> "+${level * 6} % Glück (seltene Stufen werden wahrscheinlicher)"
        EFFICIENT -> "−${level * 4} % Öffnungskosten"
        MODSCAN -> "+${"%.1f".format(level * 1.5).replace('.', ',')} %-Punkte Modifikatorchance"
        DETECTOR -> "Epic und höher: Gewicht ×${listOf("1", "1,2", "1,45", "1,8")[level]}; unentdeckte Gegenstände bevorzugt"
        CORE -> "+$level zusätzliche Gegenstandsstufe(n) im Pool"
        INTERIOR -> "+${level * 10} % Verkaufswert für Funde aus diesem Container"
        DEPTH -> "${level * 2} % Chance auf einen Bonusfund pro Öffnung"
        RESONATOR -> "Garantiert Epic+ nach spätestens ${Containers.pityBase - level * 5} Öffnungen ohne Epic+"
    }
}

object Containers {
    /** Benötigte Gesamtöffnungen für Containerlevel 1..25. */
    val levelTable: List<Int> = listOf(0, 10, 30, 65, 120, 200, 350, 550, 800, 1200, 1700, 2300, 3000, 3800, 4800, 6000, 7500, 9200, 11200, 13500, 16000, 19000, 22500, 26500, 31000)
    val maxLevel get() = levelTable.size
    const val pityBase = 40

    fun levelFor(opens: Long): Int {
        var lvl = 1
        for (i in levelTable.indices) if (opens >= levelTable[i]) lvl = i + 1
        return lvl
    }

    /** Stufe der freigeschalteten Gegenstände durch das Containerlevel. */
    fun levelTier(level: Int): Int = when {
        level >= 12 -> 3
        level >= 8 -> 2
        level >= 4 -> 1
        else -> 0
    }

    /** Was ein Containerlevel freischaltet (für Anzeige und Levelaufstieg). */
    fun levelPerk(level: Int): String? = when (level) {
        4 -> "Neue Gegenstände (Stufe 1)"
        8 -> "Neue Gegenstände (Stufe 2)"
        10 -> "Spezialmechanik: Resonanz – garantiertes Epic+ nach ${pityBase} Öffnungen ohne Epic+"
        12 -> "Neue Gegenstände (Stufe 3)"
        15 -> "Spezialmechanik: Doppelfund – 3 % Chance auf einen zweiten Gegenstand"
        20 -> "Spezialmechanik: Tiefenecho – zusätzliche Modifikatorchance"
        25 -> "Meisterschaft: +10 % Verkaufswert"
        else -> null
    }

    private fun w(vararg v: Double): Map<Rarity, Double> = Rarity.entries.zip(v.toList()).toMap().filterValues { it > 0 }

    val all: List<ContainerDef> = listOf(
        ContainerDef(
            "basic", 0, "THE BASIC CAN", "Eine ehrliche Dose.",
            "Einfaches Metall, kleine Kratzer, leichte Roststellen und ein klassischer Verschluss. Hier fängt jede große Sammlung an.",
            listOf("Einfaches Metall", "Kleine Kratzer", "Leichte Roststellen", "Klassischer Verschluss"),
            25.0, 0.0, 1, null, w(65.0, 25.0, 8.0, 1.7, 0.3), ContainerStyle.CAN, 0xFF8B95A5, 0xFFB45309, 0xFF94A3B8,
            listOf(Category.EVERYDAY, Category.ABSURD, Category.CURIOS),
        ),
        ContainerDef(
            "lost", 1, "THE LOST BOX", "Niemand weiß, wem sie gehörte.",
            "Ein alter Karton mit Klebeband, beschädigten Ecken und geheimnisvollen Beschriftungen. Riecht nach Dachboden.",
            listOf("Alte Pappe", "Klebeband", "Beschädigte Ecken", "Geheimnisvolle Beschriftungen"),
            150.0, 2_500.0, 3, null, w(58.0, 27.0, 10.5, 3.5, 0.9, 0.1), ContainerStyle.BOX, 0xFFA47A4B, 0xFFE8D5A3, 0xFFD6B98C,
            listOf(Category.EVERYDAY, Category.DOCUMENTS, Category.CURIOS, Category.ABSURD),
        ),
        ContainerDef(
            "tech", 2, "THE TECH VAULT", "Summt leise. Immer.",
            "Ein moderner Behälter aus dunklem Metall mit leuchtenden Anzeigen, elektronischen Verschlüssen und blauen Lichtakzenten.",
            listOf("Dunkles Metall", "Leuchtende Anzeigen", "Elektronische Verschlüsse", "Blaue Lichtakzente"),
            750.0, 60_000.0, 6, null, w(52.0, 28.0, 13.0, 5.0, 1.6, 0.38, 0.02), ContainerStyle.VAULT, 0xFF1F2937, 0xFF38BDF8, 0xFF0EA5E9,
            listOf(Category.TECH, Category.MACHINES, Category.ENERGY, Category.ABSURD),
        ),
        ContainerDef(
            "relic", 3, "THE ANCIENT RELIC", "Älter als die Werkstatt. Vielleicht älter als alles.",
            "Dunkles Gestein mit goldenen Verzierungen, alten Symbolen und leise schwebenden Lichtpartikeln.",
            listOf("Dunkles Gestein", "Goldene Verzierungen", "Alte Symbole", "Leichte Lichtpartikel"),
            4_000.0, 1_500_000.0, 10, null, w(48.0, 28.0, 15.0, 6.0, 2.3, 0.6, 0.1), ContainerStyle.RELIC, 0xFF3F3A36, 0xFFEAB308, 0xFFF59E0B,
            listOf(Category.ANTIQUE, Category.ARTIFACT, Category.DOCUMENTS, Category.CURIOS),
        ),
        ContainerDef(
            "organic", 4, "THE ORGANIC VAULT", "Er atmet. Ganz sicher.",
            "Ein ungewöhnlicher Behälter mit organischen Oberflächen, fremden Strukturen und dezent grüner Beleuchtung.",
            listOf("Organische Oberflächen", "Ungewöhnliche Strukturen", "Dezente grüne Beleuchtung"),
            20_000.0, 30_000_000.0, 14, null, w(45.0, 28.0, 16.0, 7.5, 2.6, 0.7, 0.18, 0.02), ContainerStyle.ORGANIC, 0xFF1F3B2D, 0xFF4ADE80, 0xFF22C55E,
            listOf(Category.ORGANIC, Category.CREATURE, Category.ABSURD),
        ),
        ContainerDef(
            "quantum", 5, "THE QUANTUM CASE", "Gleichzeitig offen und geschlossen.",
            "Ein futuristischer Behälter mit schwebenden Elementen, geometrischen Mustern, violetten Lichtakzenten und verzerrten Oberflächen.",
            listOf("Schwebende Elemente", "Geometrische Muster", "Violette Lichtakzente", "Verzerrte Oberflächen"),
            125_000.0, 600_000_000.0, 18, null, w(40.0, 29.0, 18.0, 8.6, 3.2, 0.9, 0.25, 0.05), ContainerStyle.QUANTUM, 0xFF2E1065, 0xFFA78BFA, 0xFF8B5CF6,
            listOf(Category.ENERGY, Category.DIMENSION, Category.MACHINES, Category.COSMIC),
        ),
        ContainerDef(
            "void", 6, "THE VOID CONTAINER", "Er schaut zurück.",
            "Fast vollständig schwarzes Material, dezente Lichtlinien, ungewöhnliche Animationen und Geräusche, die eigentlich nicht da sein dürften.",
            listOf("Fast schwarzes Material", "Dezente Lichtlinien", "Ungewöhnliche Animationen", "Geheimnisvolle Geräusche"),
            1_000_000.0, 15_000_000_000.0, 22, "expansion1", w(35.0, 30.0, 20.0, 10.0, 3.6, 1.0, 0.32, 0.08), ContainerStyle.VOID, 0xFF05060A, 0xFF94A3B8, 0xFF64748B,
            listOf(Category.MYSTERIOUS, Category.COSMIC, Category.DIMENSION),
        ),
        ContainerDef(
            "archive", 7, "THE INFINITE ARCHIVE", "Es gibt immer etwas Tieferes.",
            "Schwebende geometrische Elemente, mehrere Lichtschichten und eine Ruhe, die man fast hören kann.",
            listOf("Schwebende Geometrie", "Mehrere Lichtschichten", "Besonders hochwertige Animationen"),
            10_000_000.0, 150_000_000_000.0, 26, "expansion2", w(30.0, 30.0, 22.0, 11.5, 4.6, 1.4, 0.4, 0.1), ContainerStyle.ARCHIVE, 0xFF0C1A2B, 0xFFCFFAFE, 0xFF22D3EE,
            listOf(Category.TRANSCENDENT, Category.MYSTERIOUS, Category.COSMIC, Category.ARTIFACT),
        ),
    )
    val byId: Map<String, ContainerDef> = all.associateBy { it.id }
}
