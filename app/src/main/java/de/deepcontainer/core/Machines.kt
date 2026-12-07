package de.deepcontainer.core

data class MachineUpgradeDef(
    val id: String,
    val name: String,
    val description: String,
    val maxLevel: Int,
    val costBase: Double,
    val growth: Double,
    val fragment: FragmentType? = null,
    val fragmentBase: Int = 0,
)

data class MachineDef(
    val id: String,
    val name: String,
    val icon: String,
    val tagline: String,
    val description: String,
    val color: Long,
    /** Flag, das die Maschine freischaltet; null = von Anfang an. */
    val unlockFlag: String?,
    val unlockHint: String,
    val upgrades: List<MachineUpgradeDef>,
)

object Machines {
    val all: List<MachineDef> = listOf(
        MachineDef("terminal", "RESEARCH TERMINAL", "🖥️", "Das Gehirn der Werkstatt.",
            "Die zentrale Forschungsmaschine. Hier werden Technologien, Modifikatoren und neue Maschinen erforscht.", 0xFF38BDF8, null, "Von Anfang an verfügbar",
            listOf(
                MachineUpgradeDef("cores", "Rechenkerne", "+10 % Forschungstempo je Stufe.", 5, 2_000.0, 4.0),
                MachineUpgradeDef("slot", "Zusatzslot", "+1 gleichzeitige Forschung je Stufe.", 2, 250_000.0, 80.0, FragmentType.TECH, 10),
                MachineUpgradeDef("optimize", "Kostenoptimierung", "−8 % Forschungskosten je Stufe.", 3, 50_000.0, 12.0),
            )),
        MachineDef("opener", "AUTOMATIC OPENER", "🦾", "Öffnet für dich – aber nur, was du einlegst.",
            "Lege bezahlte Öffnungen in das Magazin. Der Arm öffnet sie nacheinander mit sichtbarer Sequenz. Die Funde landen in der Ablage, du entscheidest über jeden einzelnen.",
            0xFFF59E0B, "m_opener", "Forschung: Automatisierung",
            listOf(
                MachineUpgradeDef("speed", "Kürzere Öffnungszeit", "−15 % Zeit pro Öffnung je Stufe.", 5, 3_000.0, 3.5),
                MachineUpgradeDef("mag", "Größeres Magazin", "+3 vorbereitete Öffnungen je Stufe.", 5, 5_000.0, 3.8),
                MachineUpgradeDef("display", "Verbesserte Anzeige", "Zeigt Gesamtwert, Seltenheitsverteilung und Bestfund der Ablage.", 1, 20_000.0, 1.0),
                MachineUpgradeDef("comfort", "Bessere Bedienung", "»Nachladen«: dieselbe Ladung mit einem Tippen erneut kaufen; Ablage mit einem Tippen verkaufen.", 1, 60_000.0, 1.0),
            )),
        MachineDef("scanner", "RARITY SCANNER", "📡", "Sieht, was im Container schlummert.",
            "Analysiert Container: genaue Wahrscheinlichkeiten, Kategorien, seltene Restfunde. Eine Kalibrierung erhöht kurzzeitig das Glück eines Containers.",
            0xFF4ADE80, "m_scanner", "Forschung: Spektralanalyse",
            listOf(
                MachineUpgradeDef("precision", "Genauere Wahrscheinlichkeiten", "Zeigt die Chance jedes einzelnen Gegenstands.", 1, 8_000.0, 1.0),
                MachineUpgradeDef("categories", "Kategorie-Analyse", "Zeigt die Verteilung der Kategorien.", 1, 15_000.0, 1.0),
                MachineUpgradeDef("radar", "Seltenheitsradar", "Hinweise auf seltene, noch fehlende Gegenstände und Geheimnisse.", 1, 120_000.0, 1.0, FragmentType.TECH, 5),
                MachineUpgradeDef("calib", "Kalibrierung", "Kalibrierung: +15 % Glück je Stufe für die nächsten 30 Öffnungen.", 5, 10_000.0, 4.0),
            )),
        MachineDef("mine", "TIEFENMINE", "⛏️", "Je tiefer, desto härter – und desto mehr Wissen.",
            "Gräbt Schicht für Schicht unter der Werkstatt nach unten. Jede durchbrochene Schicht bringt 1 Skillpunkt. Aber jede Schicht ist härter als die letzte: Sie kostet mehr Credits und dauert länger. Gräbt nur, solange das Spiel offen ist.",
            0xFFD97706, "m_mine", "Forschung: Tiefenbohrung",
            listOf(
                MachineUpgradeDef("drill", "Diamantbohrkopf", "−12 % Grabzeit je Stufe.", 5, 25_000.0, 4.5),
                MachineUpgradeDef("conveyor", "Förderband", "−10 % Kosten je Schicht je Stufe.", 5, 40_000.0, 4.5),
                MachineUpgradeDef("lamp", "Grubenlampe", "Jede Schicht bringt zusätzlich Fragmente und einen kleinen Credits-Fund.", 3, 80_000.0, 6.0),
            )),
        MachineDef("duplicator", "DUPLICATOR / PRINTER", "🖨️", "Zweimal ist besser als einmal.",
            "Kopiert bereits entdeckte Gegenstände – und druckt mit der Evolution »Container-Drucker« ganze Container-Pakete mit besseren Chancen. Druckpresse, Tiefentinte und Qualitätskontrolle machen ihn richtig stark.",
            0xFF22D3EE, "m_dup", "Forschung: Replikationstechnik",
            listOf(
                MachineUpgradeDef("speed", "Schnellere Produktion", "−15 % Produktionszeit je Stufe.", 5, 40_000.0, 3.5),
                MachineUpgradeDef("cost", "Geringere Kosten", "−10 % Kopierkosten je Stufe.", 5, 60_000.0, 3.5),
                MachineUpgradeDef("quality", "Bessere Qualität", "Höchste kopierbare Seltenheit +1 je Stufe (Start: Rare).", 4, 150_000.0, 10.0, FragmentType.TECH, 5),
                MachineUpgradeDef("mods", "Modifikator-Kopie", "Kopiert Gegenstände aus dem Inventar inklusive Modifikatoren.", 1, 2_000_000.0, 1.0, FragmentType.COSMIC, 10),
                MachineUpgradeDef("press", "Druckpresse", "Container-Drucker: +2 Container pro Paket je Stufe.", 5, 400_000.0, 4.5),
                MachineUpgradeDef("ink", "Tiefentinte", "Container-Drucker: +20 % Glück je Stufe.", 5, 750_000.0, 4.5, FragmentType.TECH, 4),
                MachineUpgradeDef("guarantee", "Qualitätskontrolle", "Jedes Druckpaket enthält garantiert mindestens einen Epic-Fund (oder besser).", 1, 25_000_000.0, 1.0, FragmentType.COSMIC, 15),
            )),
        MachineDef("lab", "MODIFIER LAB", "🧪", "Wissenschaft der Oberflächen.",
            "Analysiert Modifikatoren (verbraucht einen Gegenstand): jede Analysestufe macht diesen Modifikator dauerhaft wertvoller. Später: Modifikatoren synthetisieren.",
            0xFFF0ABFC, "m_lab", "Forschung: Modifikatorphysik",
            listOf(
                MachineUpgradeDef("speed", "Analysetempo", "−15 % Analysezeit je Stufe.", 5, 100_000.0, 3.5),
                MachineUpgradeDef("depth", "Tiefenanalyse", "+5 maximale Analysestufen je Stufe (Start: 5).", 3, 300_000.0, 8.0, FragmentType.ANCIENT, 8),
                MachineUpgradeDef("sensor", "Kombinationssensor", "Zeigt alle Modifikator-Kombinationen, auch unentdeckte.", 1, 250_000.0, 1.0),
                MachineUpgradeDef("synth", "Synthese", "Trägt einen analysierten Modifikator auf einen Gegenstand ohne Modifikator auf.", 1, 5_000_000.0, 1.0, FragmentType.COSMIC, 20),
            )),
        MachineDef("extractor", "FRAGMENT EXTRACTOR", "⚒️", "Alles besteht aus Teilen.",
            "Zerlegt Gegenstände in Fragmente (Schrott, Technik, Antik, Organisch, Kosmisch, Leere). Fragmente werden für Forschung und Maschinen-Upgrades gebraucht. Geheime Gegenstände sind nicht zerlegbar.",
            0xFFFB923C, "m_extractor", "Forschung: Zerlegungstechnik",
            listOf(
                MachineUpgradeDef("speed", "Schnellere Zerlegung", "−15 % Zeit je Stufe.", 5, 200_000.0, 3.5),
                MachineUpgradeDef("yield", "Höhere Ausbeute", "+20 % Fragmente je Stufe.", 5, 300_000.0, 4.0),
                MachineUpgradeDef("queue", "Fließband", "Warteschlange für bis zu 10 Gegenstände.", 1, 500_000.0, 1.0),
                MachineUpgradeDef("voidfilter", "Leerenfilter", "Mythical+ Gegenstände liefern zusätzlich Leerenfragmente.", 1, 5_000_000.0, 1.0, FragmentType.COSMIC, 15),
            )),
        MachineDef("indexer", "COLLECTION INDEXER", "🗂️", "Ein Register für alles, was fehlt.",
            "Zeigt Hinweise auf unentdeckte Gegenstände, fehlende Kategorien und Modifikatoren. Der Suchstrahl macht einen gewählten fehlenden Gegenstand deutlich wahrscheinlicher.",
            0xFFC084FC, "m_indexer", "Forschung: Katalogsysteme oder 50 % Sammlung",
            listOf(
                MachineUpgradeDef("hints", "Hinweisstufe", "1: Anfangsbuchstabe · 2: Beschreibungsanfang · 3: Name.", 3, 1_000_000.0, 6.0),
                MachineUpgradeDef("beam", "Suchstrahl-Stärke", "Gewicht des Ziels ×5 / ×8 / ×12 / ×18.", 3, 2_000_000.0, 5.0, FragmentType.ANCIENT, 10),
                MachineUpgradeDef("mods", "Fehlende Modifikatoren", "Listet nicht entdeckte Modifikatoren auf.", 1, 1_500_000.0, 1.0),
                MachineUpgradeDef("analysis", "Fortschrittsanalyse", "Zeigt Fortschritt je Container, Kategorie und Seltenheit.", 1, 800_000.0, 1.0),
            )),
    )
    val byId: Map<String, MachineDef> = all.associateBy { it.id }
}
