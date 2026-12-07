package de.deepcontainer.core

enum class Stat(val label: String) {
    LUCK("Glück"), HIGH_LUCK("Glück (Epic+)"), MOD_CHANCE("Modifikatorchance"), COST_RED("Kostenreduktion"),
    LEVEL_MASTERY("Container-Meisterschaft"), MACHINE_SPEED("Maschinentempo"), RESEARCH_SPEED("Forschungstempo"),
    OPENER_SLOTS("Opener-Magazin"), OPENER_SPEED("Opener-Tempo"), RESEARCH_SLOTS("Forschungsplätze"), DUP_SLOTS("Duplicator-Plätze"),
    EXTRACT_BONUS("Extraktionsbonus"), SELL("Verkaufswert"), APPRAISAL("Gutachtenbonus"), UPGRADE_RED("Upgrade-Rabatt"),
    HIGH_VALUE("Wert Legendary+"), DISCOVERY_BONUS("Finderlohn"), DISCOVERY_XP("Entdeckungs-EP"), UNDISCOVERED("Unentdeckt-Bonus"),
    COMBO_POWER("Kombinationsstärke"), SECRET_CHANCE("Geheimnis-Chance"), SOFTCAP("Multiplikatorgrenze"), XP("Erfahrung"),
    BONUS_FIND("Bonusfund-Chance"), PITY_RED("Resonanz-Verkürzung"), RESEARCH_COST_RED("Forschungsrabatt"), INVENTORY("Inventarplätze"),
    UNLOCK_RED("Freischaltrabatt"), TIER_BONUS("Gegenstandsstufe"), OPENER_LUCK("Opener-Glück"), PRINT_LUCK("Druck-Glück"),
    RISKY_LUCK("Riskant-Glück"), FREE_OPEN("Gratis-Öffnung"), CRYSTAL_GAIN("Kristallgewinn"), MOD_VALUE("Modifikatorwert"),
    CATEGORY_LUCK("Glück je Kategorie"),
}

enum class ResearchArea(val title: String, val icon: String, val color: Long) {
    CONTAINER("Container Research", "📦", 0xFF38BDF8),
    MODIFIER("Modifier Research", "✨", 0xFFF0ABFC),
    OBJECT("Object Research", "🏺", 0xFFF59E0B),
    MACHINE("Machine Research", "⚙️", 0xFF94A3B8),
    QUANTUM("Quantum Research", "⚛️", 0xFF818CF8),
}

data class ResearchDef(
    val id: String,
    val area: ResearchArea,
    val name: String,
    val description: String,
    val reward: String,
    val cost: Double,
    val fragments: Map<FragmentType, Int>,
    val seconds: Double,
    val requires: List<String>,
    val requiresFlag: String? = null,
    val minLevel: Int = 1,
    val stats: Map<Stat, Double> = emptyMap(),
    val flags: Set<String> = emptySet(),
    val tier: Int = 1,
)

object Research {
    private fun r(id: String, area: ResearchArea, name: String, desc: String, reward: String, cost: Double, sec: Double, req: List<String> = emptyList(),
                  frag: Map<FragmentType, Int> = emptyMap(), flag: String? = null, lvl: Int = 1, stats: Map<Stat, Double> = emptyMap(), flags: Set<String> = emptySet(), tier: Int = 1) =
        ResearchDef(id, area, name, desc, reward, cost, frag, sec, req, flag, lvl, stats, flags, tier)

    private val CA = ResearchArea.CONTAINER
    private val MO = ResearchArea.MODIFIER
    private val OB = ResearchArea.OBJECT
    private val MA = ResearchArea.MACHINE
    private val QU = ResearchArea.QUANTUM
    private val F = FragmentType.entries

    val all: List<ResearchDef> = listOf(
        // Container Research
        r("cr1", CA, "Basic Container Analysis", "Die Dose wird mit einem Stethoskop abgehört.", "+3 % Glück", 400.0, 45.0, stats = mapOf(Stat.LUCK to 0.03)),
        r("cr_locks", CA, "Verbesserte Verschlüsse", "Geschmierte Scharniere öffnen schneller und günstiger.", "−3 % Öffnungskosten", 2_500.0, 120.0, listOf("cr1"), stats = mapOf(Stat.COST_RED to 0.03)),
        r("cr2", CA, "Advanced Container Analysis", "Röntgenbilder von Containern. Einer winkt.", "+4 % Glück, −3 % Kosten", 15_000.0, 300.0, listOf("cr1"), lvl = 5, stats = mapOf(Stat.LUCK to 0.04, Stat.COST_RED to 0.03), tier = 2),
        r("cr_pity", CA, "Resonanztheorie", "Container erinnern sich an Pechsträhnen.", "Resonanz greift 5 Öffnungen früher", 250_000.0, 600.0, listOf("cr2"), stats = mapOf(Stat.PITY_RED to 5.0), tier = 2),
        r("cr3", CA, "Quantum Container Analysis", "Ein Container, gleichzeitig offen und zu. Wir messen beides.", "+5 % Glück", 2_000_000.0, 900.0, listOf("cr2"), frag = mapOf(F[1] to 15), lvl = 14, stats = mapOf(Stat.LUCK to 0.05), tier = 3),
        r("cr_bonus", CA, "Doppelboden-Theorie", "Jeder Container hat einen zweiten Boden. Mindestens.", "+2 % Bonusfund-Chance", 20_000_000.0, 1200.0, listOf("cr_pity"), frag = mapOf(F[2] to 20), stats = mapOf(Stat.BONUS_FIND to 0.02), tier = 3),
        r("cr4", CA, "Deep Container Analysis", "Wir analysieren, was unter dem Boden ist.", "+6 % Glück, +5 % Glück (Epic+)", 200_000_000.0, 1800.0, listOf("cr3"), frag = mapOf(F[5] to 20), lvl = 22, stats = mapOf(Stat.LUCK to 0.06, Stat.HIGH_LUCK to 0.05), tier = 4),
        r("fr1", CA, "Wahrscheinlichkeitslehre", "Glück, sauber in Formeln verpackt.", "+4 % Glück (Epic+)", 50_000.0, 300.0, flag = "fortune_research", stats = mapOf(Stat.HIGH_LUCK to 0.04), tier = 2),
        r("fr2", CA, "Glücksfelder", "Kleine Felder, in denen Glück wächst.", "+6 % Glück", 2_000_000.0, 900.0, listOf("fr1"), flag = "fortune_research", stats = mapOf(Stat.LUCK to 0.06), tier = 3),
        r("fr3", CA, "Schicksalsmathematik", "Wir rechnen das Schicksal nach. Es rundet auf.", "+8 % Glück (Epic+)", 200_000_000.0, 1800.0, listOf("fr2"), flag = "fortune_research", frag = mapOf(F[4] to 25), stats = mapOf(Stat.HIGH_LUCK to 0.08), tier = 4),
        // Modifier Research
        r("mr1", MO, "Modifikator-Grundlagen", "Warum ist der Löffel golden? Erste Antworten.", "+1 %-Punkt Modifikatorchance", 2_000.0, 120.0, stats = mapOf(Stat.MOD_CHANCE to 0.01)),
        r("mr2", MO, "Seltene Oberflächen", "Platin, Schatten, Vergessen – neue Oberflächen.", "Modifikatoren der Stufe 2", 60_000.0, 480.0, listOf("mr1"), lvl = 6, flags = setOf("mod_t2"), tier = 2),
        r("mr7", MO, "Modifikator-Resonanz", "Modifikatoren ziehen sich gegenseitig an.", "+2 %-Punkte Modifikatorchance", 250_000.0, 600.0, listOf("mr2"), stats = mapOf(Stat.MOD_CHANCE to 0.02), tier = 2),
        r("mr3", MO, "Kombinationslehre", "Manche Modifikatoren mögen sich besonders.", "+25 % Kombinationsstärke, Kombinationshinweise", 500_000.0, 720.0, listOf("mr2"), stats = mapOf(Stat.COMBO_POWER to 0.25), flags = setOf("combo_hints"), tier = 3),
        r("mr4", MO, "Glitch-Theorie", "Fehler in der Wirklichkeit – aber hübsch.", "Modifikatoren der Stufe 3", 5_000_000.0, 1200.0, listOf("mr3"), frag = mapOf(F[1] to 20), lvl = 12, flags = setOf("mod_t3"), tier = 3),
        r("mr5", MO, "Chronomodifikatoren", "Zeitverzerrt, Echo, Unendlich.", "Modifikatoren der Stufe 4", 80_000_000.0, 1800.0, listOf("mr4"), frag = mapOf(F[4] to 30), lvl = 18, flags = setOf("mod_t4"), tier = 4),
        r("mr6", MO, "Göttliche Varianten", "Ein Heiligenschein, wissenschaftlich betrachtet.", "Modifikator »Göttlich«", 2_000_000_000.0, 2700.0, listOf("mr5"), frag = mapOf(F[5] to 25), lvl = 24, flags = setOf("mod_t5"), tier = 5),
        // Object Research
        r("or1", OB, "Gegenstandskunde", "Was ist das? Wofür ist das? Wie viel bringt das?", "+5 % Verkaufswert", 1_000.0, 90.0, stats = mapOf(Stat.SELL to 0.05)),
        r("or5", OB, "Fundstück-Archäologie", "Mit Pinsel und Geduld.", "+20 % Erfahrung", 200_000.0, 600.0, listOf("or1"), frag = mapOf(F[2] to 10), stats = mapOf(Stat.XP to 0.20), tier = 2),
        r("or2", OB, "Materialanalyse", "Schrott ist nur ungeordneter Wert.", "+8 % Verkaufswert", 40_000.0, 360.0, listOf("or1"), frag = mapOf(F[0] to 10), stats = mapOf(Stat.SELL to 0.08), tier = 2),
        r("or3", OB, "Exotische Kategorien", "Neue Ordnungssysteme für Unordentliches.", "Unentdeckte Gegenstände +25 % wahrscheinlicher", 1_500_000.0, 900.0, listOf("or2"), frag = mapOf(F[2] to 15, F[3] to 15), stats = mapOf(Stat.UNDISCOVERED to 0.25), tier = 3),
        r("or4", OB, "Variantenforschung", "Jeder Gegenstand hat Geschwister.", "Legendary+ +15 % Wert", 60_000_000.0, 1800.0, listOf("or3"), stats = mapOf(Stat.HIGH_VALUE to 0.15), tier = 4),
        r("or6", OB, "Wertschöpfung", "Wert entsteht durch Betrachtung. Wir betrachten sehr genau.", "+20 % Verkaufswert", 3_000_000_000.0, 2700.0, listOf("or4"), frag = mapOf(F[5] to 30), stats = mapOf(Stat.SELL to 0.20), tier = 5),
        // Machine Research
        r("mar_opener", MA, "Automatisierung", "Ein Hebel, der Hebel betätigt.", "Maschine: Automatic Opener", 600.0, 45.0, lvl = 2, flags = setOf("m_opener")),
        r("mar_scanner", MA, "Spektralanalyse", "Seltenheiten haben eine Farbe. Man muss sie nur messen.", "Maschine: Rarity Scanner", 6_000.0, 180.0, lvl = 5, flags = setOf("m_scanner")),
        r("mar_analyzer", MA, "Tiefenbohrung", "Unter der Werkstatt ist noch mehr.", "Maschine: Tiefenmine (Skillpunkte)", 8_000.0, 180.0, lvl = 5, flags = setOf("m_mine")),
        r("mar_speed", MA, "Getriebeoptimierung", "Mehr Öl, weniger Quietschen.", "+15 % Maschinentempo", 30_000.0, 360.0, listOf("mar_opener"), stats = mapOf(Stat.MACHINE_SPEED to 0.15), tier = 2),
        r("mar_dup", MA, "Replikationstechnik", "Zweimal ist besser als einmal.", "Maschine: Duplicator", 60_000.0, 480.0, listOf("mar_analyzer"), lvl = 9, flags = setOf("m_dup"), tier = 2),
        r("mar_lab", MA, "Modifikatorphysik", "Oberflächen sind auch nur Physik.", "Maschine: Modifier Lab", 1_500_000.0, 900.0, listOf("mr1"), lvl = 13, flags = setOf("m_lab"), tier = 2),
        r("mar_extractor", MA, "Zerlegungstechnik", "Alles besteht aus Fragmenten.", "Maschine: Fragment Extractor", 400_000.0, 720.0, listOf("mar_dup"), lvl = 13, flags = setOf("m_extractor"), tier = 3),
        r("mar_indexer", MA, "Katalogsysteme", "Ein Register für alles, was fehlt.", "Maschine: Collection Indexer", 1_000_000.0, 900.0, listOf("mar_extractor"), lvl = 15, flags = setOf("m_indexer"), tier = 3),
        r("mar_speed2", MA, "Supraleitende Getriebe", "Reibung ist eine Frage der Einstellung.", "+25 % Maschinentempo", 20_000_000.0, 1500.0, listOf("mar_speed"), frag = mapOf(F[1] to 25), stats = mapOf(Stat.MACHINE_SPEED to 0.25), tier = 3),
        r("mar_slots", MA, "Parallele Labore", "Ein zweites Labor im ersten Labor.", "+1 Forschungsplatz", 500_000_000.0, 2400.0, listOf("mar_speed2"), frag = mapOf(F[1] to 40), stats = mapOf(Stat.RESEARCH_SLOTS to 1.0), tier = 4),
        // Quantum Research
        r("qr1", QU, "Superposition", "Ein Fund in mehreren Zuständen.", "+5 % Glück", 5_000_000.0, 600.0, flag = "quantum_research", frag = mapOf(F[4] to 10), stats = mapOf(Stat.LUCK to 0.05), tier = 3),
        r("qr2", QU, "Verschränkte Funde", "Wer einen findet, findet manchmal zwei.", "+2 % Bonusfund-Chance", 50_000_000.0, 1200.0, listOf("qr1"), flag = "quantum_research", stats = mapOf(Stat.BONUS_FIND to 0.02), tier = 4),
        r("qr3", QU, "Dimensionsfalten", "Platz für mehr Glück, gefaltet.", "+8 % Glück (Epic+)", 1_000_000_000.0, 2400.0, listOf("qr2"), flag = "quantum_research", frag = mapOf(F[5] to 20), stats = mapOf(Stat.HIGH_LUCK to 0.08), tier = 4),
        r("qr4", QU, "Das Tiefere", "Es gibt immer etwas Tieferes. Wir graben.", "+10 % Glück, Geheimnisse ×2", 50_000_000_000.0, 3600.0, listOf("qr3"), flag = "quantum_research", frag = mapOf(F[5] to 50), stats = mapOf(Stat.LUCK to 0.10, Stat.SECRET_CHANCE to 1.0), tier = 5),
    )
    val byId: Map<String, ResearchDef> = all.associateBy { it.id }
}
