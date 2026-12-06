package de.deepcontainer.core

enum class AchGroup(val title: String, val icon: String) {
    START("Erste Schritte", "👣"), COLLECTOR("Sammler", "📖"), LUCK("Glückspilz", "🍀"), ECONOMY("Wirtschaft", "💰"),
    MACHINES("Maschinen", "⚙️"), PROGRESS("Fortschritt", "📈"), SECRETS("Geheimnisse", "🗝️"),
}

class AchievementDef(
    val id: String,
    val group: AchGroup,
    val name: String,
    val description: String,
    val credits: Double = 0.0,
    val sp: Int = 0,
    val hidden: Boolean = false,
    val check: (GameEngine) -> Boolean,
)

object Achievements {
    private fun a(id: String, g: AchGroup, name: String, desc: String, credits: Double = 0.0, sp: Int = 0, hidden: Boolean = false, check: (GameEngine) -> Boolean) =
        AchievementDef(id, g, name, desc, credits, sp, hidden, check)

    private fun GameEngine.rc(r: Rarity) = state.stats.rarityCounts[r.name] ?: 0L
    private fun GameEngine.discoveredRegular() = discoveredRegularCount()
    private fun GameEngine.maxContainerLevel() = Containers.all.maxOf { containerLevel(it.id) }

    val all: List<AchievementDef> = listOf(
        a("first_open", AchGroup.START, "Der erste Deckel", "Öffne deinen ersten Container.", 50.0) { it.state.stats.totalOpens >= 1 },
        a("first_discovery", AchGroup.START, "Was ist das?", "Entdecke deinen ersten Gegenstand.", 50.0) { it.state.discovered.isNotEmpty() },
        a("first_sale", AchGroup.START, "Geschäftsmann", "Verkaufe deinen ersten Gegenstand.", 50.0) { it.state.stats.itemsSold >= 1 },
        a("first_upgrade", AchGroup.START, "Schraubenschlüssel", "Kaufe dein erstes Upgrade.", 100.0) { it.state.stats.upgradesBought >= 1 },
        a("container_lvl5", AchGroup.START, "Eingespielt", "Erreiche Container-Level 5.", 500.0, 1) { it.maxContainerLevel() >= 5 },
        a("first_skill", AchGroup.START, "Ein neuer Ast", "Schalte deine erste Fähigkeit frei.", 200.0) { it.state.skills.isNotEmpty() },
        a("first_research", AchGroup.START, "Forschergeist", "Schließe deine erste Forschung ab.", 300.0) { it.state.researchDone.isNotEmpty() },
        a("second_container", AchGroup.START, "Mehr als eine Dose", "Schalte einen zweiten Container frei.", 500.0, 1) { it.unlockedContainerCount() >= 2 },

        a("disc25", AchGroup.COLLECTOR, "Kleine Sammlung", "Entdecke 25 Gegenstände.", 1_000.0, 1) { it.discoveredRegular() >= 25 },
        a("disc50", AchGroup.COLLECTOR, "Regal füllt sich", "Entdecke 50 Gegenstände.", 3_000.0) { it.discoveredRegular() >= 50 },
        a("disc100", AchGroup.COLLECTOR, "Hundert Dinge", "Entdecke 100 Gegenstände.", 20_000.0, 1) { it.discoveredRegular() >= 100 },
        a("disc250", AchGroup.COLLECTOR, "Halbes Archiv", "Entdecke 250 Gegenstände.", 2_000_000.0, 2) { it.discoveredRegular() >= 250 },
        a("disc400", AchGroup.COLLECTOR, "Kurator", "Entdecke 400 Gegenstände.", 5e8, 2) { it.discoveredRegular() >= 400 },
        a("cat_complete", AchGroup.COLLECTOR, "Vollständig!", "Vervollständige eine Kategorie.", 5_000.0, 1) { it.completedCategories() >= 1 },
        a("cat_complete5", AchGroup.COLLECTOR, "Ordnung muss sein", "Vervollständige 5 Kategorien.", 5e6, 2) { it.completedCategories() >= 5 },
        a("container_complete", AchGroup.COLLECTOR, "Dose leergeräumt", "Vervollständige die Sammlung eines Containers.", 10_000.0, 1) { it.completedContainers() >= 1 },
        a("all_complete", AchGroup.COLLECTOR, "Es gibt immer etwas Tieferes", "Vervollständige die gesamte Sammlung.", 0.0, 5) { it.collectionProgress() >= 1.0 },
        a("mods10", AchGroup.COLLECTOR, "Modifikator-Kenner", "Entdecke 10 verschiedene Modifikatoren.", 5_000.0, 1) { it.state.modsSeen.size >= 10 },
        a("mods25", AchGroup.COLLECTOR, "Oberflächenforscher", "Entdecke 25 verschiedene Modifikatoren.", 5e6, 2) { it.state.modsSeen.size >= 25 },

        a("epic", AchGroup.LUCK, "Violettes Leuchten", "Finde deinen ersten Epic-Gegenstand.", 300.0) { it.rc(Rarity.EPIC) >= 1 },
        a("legendary", AchGroup.LUCK, "Goldene Strahlen", "Finde deinen ersten Legendary-Gegenstand.", 1_000.0, 1) { it.rc(Rarity.LEGENDARY) >= 1 },
        a("mythical", AchGroup.LUCK, "Magenta-Moment", "Finde einen Mythical-Gegenstand.", 10_000.0, 1) { it.rc(Rarity.MYTHICAL) >= 1 },
        a("ancient", AchGroup.LUCK, "Uralt", "Finde einen Ancient-Gegenstand.", 100_000.0, 2) { it.rc(Rarity.ANCIENT) >= 1 },
        a("transcendent", AchGroup.LUCK, "Jenseits", "Finde einen Transcendent-Gegenstand.", 1e7, 3) { it.rc(Rarity.TRANSCENDENT) >= 1 },
        a("first_mod", AchGroup.LUCK, "Glänzend", "Finde einen Gegenstand mit Modifikator.", 200.0) { it.state.stats.modsFound >= 1 },
        a("triple", AchGroup.LUCK, "Dreifach veredelt", "Finde einen Gegenstand mit drei Modifikatoren.", 1e6, 2) { it.state.stats.tripleMods >= 1 },
        a("combo", AchGroup.LUCK, "Ungewöhnliche Kombination", "Entdecke eine besondere Modifikator-Kombination.", 5_000.0, 1) { it.state.combosSeen.isNotEmpty() },
        a("combo5", AchGroup.LUCK, "Alchemist", "Entdecke 5 besondere Kombinationen.", 5e7, 2) { it.state.combosSeen.size >= 5 },
        a("mult100", AchGroup.LUCK, "Hundertfach", "Erreiche einen Modifikator-Multiplikator von ×100.", 1e6, 1) { it.state.stats.highestMult >= 100 },

        a("earn10k", AchGroup.ECONOMY, "Taschengeld", "Verdiene insgesamt 10.000 Credits.", 1_000.0) { it.state.stats.creditsEarned >= 1e4 },
        a("earn1m", AchGroup.ECONOMY, "Millionär", "Verdiene insgesamt 1 Million Credits.", 50_000.0, 1) { it.state.stats.creditsEarned >= 1e6 },
        a("earn1b", AchGroup.ECONOMY, "Milliardär", "Verdiene insgesamt 1 Milliarde Credits.", 5e7, 2) { it.state.stats.creditsEarned >= 1e9 },
        a("earn1t", AchGroup.ECONOMY, "Billionär", "Verdiene insgesamt 1 Billion Credits.", 5e10, 3) { it.state.stats.creditsEarned >= 1e12 },
        a("sale1m", AchGroup.ECONOMY, "Großer Deal", "Verkaufe einen Gegenstand für 1 Million Credits.", 100_000.0, 1) { it.state.stats.maxSale >= 1e6 },
        a("sale1b", AchGroup.ECONOMY, "Auktion des Jahrhunderts", "Verkaufe einen Gegenstand für 1 Milliarde Credits.", 1e8, 2) { it.state.stats.maxSale >= 1e9 },
        a("invvalue", AchGroup.ECONOMY, "Schatzkammer", "Besitze Gegenstände im Gesamtwert von 10 Millionen Credits.", 1e6, 1) { it.inventoryValue() >= 1e7 },
        a("spend1m", AchGroup.ECONOMY, "Investor", "Gib insgesamt 1 Million Credits aus.", 50_000.0) { it.state.stats.creditsSpent >= 1e6 },
        a("sold1000", AchGroup.ECONOMY, "Flohmarktkönig", "Verkaufe 1.000 Gegenstände.", 25_000.0, 1) { it.state.stats.itemsSold >= 1000 },

        a("machine1", AchGroup.MACHINES, "Es lebt!", "Schalte deine erste Maschine frei.", 2_000.0, 1) { it.unlockedMachineCount() >= 2 },
        a("machine_max", AchGroup.MACHINES, "Feinmechaniker", "Verbessere eine Maschine vollständig.", 1e6, 2) { e -> Machines.all.any { e.machineFullyUpgraded(it.id) } },
        a("machine_all", AchGroup.MACHINES, "Maschinenpark", "Schalte alle Maschinen frei.", 1e7, 2) { it.unlockedMachineCount() >= Machines.all.size },
        a("process100", AchGroup.MACHINES, "Fließbandarbeit", "Schließe 100 Maschinenprozesse ab.", 200_000.0, 1) { it.state.stats.machineProcesses >= 100 },
        a("process1000", AchGroup.MACHINES, "Industrie", "Schließe 1.000 Maschinenprozesse ab.", 1e8, 2) { it.state.stats.machineProcesses >= 1000 },
        a("fragments100", AchGroup.MACHINES, "Bruchstücke", "Sammle insgesamt 100 Fragmente.", 500_000.0, 1) { it.state.stats.fragmentsTotal >= 100 },

        a("opens100", AchGroup.PROGRESS, "Dosenöffner", "Öffne 100 Container.", 2_000.0) { it.state.stats.totalOpens >= 100 },
        a("opens1000", AchGroup.PROGRESS, "Profi-Öffner", "Öffne 1.000 Container.", 50_000.0, 1) { it.state.stats.totalOpens >= 1000 },
        a("opens10000", AchGroup.PROGRESS, "Unaufhaltsam", "Öffne 10.000 Container.", 1e8, 2) { it.state.stats.totalOpens >= 10000 },
        a("level10", AchGroup.PROGRESS, "Werkstattmeister", "Erreiche Spielerlevel 10.", 20_000.0, 1) { it.state.level >= 10 },
        a("level25", AchGroup.PROGRESS, "Tiefenforscher", "Erreiche Spielerlevel 25.", 1e8, 2) { it.state.level >= 25 },
        a("container_lvl10", AchGroup.PROGRESS, "Resonanz", "Erreiche Container-Level 10.", 100_000.0, 1) { it.maxContainerLevel() >= 10 },
        a("container_lvl20", AchGroup.PROGRESS, "Tiefenecho", "Erreiche Container-Level 20.", 1e9, 2) { it.maxContainerLevel() >= 20 },
        a("all_containers", AchGroup.PROGRESS, "Alle Türen offen", "Schalte alle 8 Container frei.", 1e9, 3) { it.unlockedContainerCount() >= 8 },
        a("skills20", AchGroup.PROGRESS, "Dichter Baum", "Schalte 20 Fähigkeiten frei.", 1e6, 1) { it.state.skills.size >= 20 },
        a("research20", AchGroup.PROGRESS, "Akademie", "Schließe 20 Forschungen ab.", 1e7, 2) { it.state.researchDone.size >= 20 },
        a("risky", AchGroup.PROGRESS, "Risikofreudig", "Führe 25 experimentelle Öffnungen durch.", 100_000.0, 1) { it.state.stats.risky >= 25 },

        a("secret1", AchGroup.SECRETS, "Das hätte es nicht geben dürfen", "Entdecke einen versteckten Gegenstand.", 10_000.0, 1, hidden = true) { it.state.stats.secretsFound >= 1 },
        a("secret_hint", AchGroup.SECRETS, "Zwischen den Zeilen", "Finde einen geheimen Hinweis in der Werkstatt.", 2_000.0, 0, hidden = true) { "hint_seen" in it.state.flags },
        a("secret_puzzle", AchGroup.SECRETS, "Wartungsarbeiten", "Löse ein verstecktes Rätsel.", 50_000.0, 2, hidden = true) { "code_solved" in it.state.flags },
        a("secret_glitch", AchGroup.SECRETS, "Fehler im System", "Bringe die Anzeige zum Absturz.", 5_000.0, 1, hidden = true) { "glitch_seen" in it.state.flags },
        a("secret_machine", AchGroup.SECRETS, "Nicht so fest!", "Ärgere eine Maschine.", 1_000.0, 0, hidden = true) { "machine_annoyed" in it.state.flags },
        a("secret_all", AchGroup.SECRETS, "Hüter aller Geheimnisse", "Finde alle geheimen Gegenstände.", 1e12, 5, hidden = true) { e -> Items.secrets.all { it.id in e.state.discovered } },
    )
    val byId = all.associateBy { it.id }
}
