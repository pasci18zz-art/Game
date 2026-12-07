package de.deepcontainer.core

import kotlinx.serialization.Serializable

/** Ein konkretes Exemplar eines Gegenstands (mit Modifikatoren). */
@Serializable
data class ItemInstance(
    val uid: Long,
    val itemId: String,
    val mods: List<String> = emptyList(),
    val containerId: String,
    val foundAt: Long = 0,
    var appraised: Boolean = false,
    /** true, wenn dieses Exemplar die Erstentdeckung war. */
    val firstDiscovery: Boolean = false,
) {
    val def: ItemDef get() = Items.byId[itemId] ?: Items.all.first()
}

@Serializable
class ContainerState(
    var unlocked: Boolean = false,
    var opens: Long = 0,
    var spent: Double = 0.0,
    var valueFound: Double = 0.0,
    var upgrades: MutableMap<String, Int> = mutableMapOf(),
    var bestValue: Double = 0.0,
    var bestName: String? = null,
    var sinceEpic: Int = 0,
    var calibrationLeft: Int = 0,
    var calibrationLevel: Int = 0,
    var focus: String? = null,
    var beamItem: String? = null,
    var beamLeft: Int = 0,
) {
    fun up(t: UpgradeType) = upgrades[t.name] ?: 0
}

@Serializable
class Discovery(
    var firstAt: Long = 0,
    var count: Long = 0,
    var bestValue: Double = 0.0,
    var mods: MutableSet<String> = mutableSetOf(),
)

@Serializable
data class ActiveResearch(val id: String, var remaining: Double, val total: Double)

/** Ein laufender Maschinenauftrag (Duplicator, Analyzer, Extractor, Lab). */
@Serializable
data class Job(
    val id: Long,
    val machine: String,
    val kind: String,
    val itemId: String,
    val mods: List<String> = emptyList(),
    val itemUid: Long = 0,
    var remaining: Double,
    val total: Double,
    val extra: String? = null,
)

@Serializable
class OpenerState(
    var containerId: String = "basic",
    var queued: Int = 0,
    var timer: Double = 0.0,
    var lastBatch: Int = 0,
    var tray: MutableList<Long> = mutableListOf(),
    var processed: Long = 0,
    var refills: Long = 0,
)

/** Tiefenmine: Schichten bringen Skillpunkte. */
@Serializable
class MineState(
    var depth: Int = 0,
    var running: Boolean = false,
    var remaining: Double = 0.0,
    var total: Double = 0.0,
)

/** Aufstieg: bleibt über alle Durchläufe erhalten. */
@Serializable
class PrestigeState(
    /** Anzahl abgeschlossener Aufstiege. */
    var level: Int = 0,
    /** Unverbrauchte Tiefenkristalle. */
    var crystals: Long = 0,
    var totalCrystals: Long = 0,
    var upgrades: MutableMap<String, Int> = mutableMapOf(),
    var bestRunEarned: Double = 0.0,
    var lifetimeOpens: Long = 0,
)

@Serializable
class MachineState(
    var upgrades: MutableMap<String, Int> = mutableMapOf(),
    var uses: Long = 0,
    var taps: Int = 0,
)

@Serializable
class Stats(
    var totalOpens: Long = 0,
    var itemsSold: Long = 0,
    var creditsEarned: Double = 0.0,
    var creditsSpent: Double = 0.0,
    var upgradesBought: Long = 0,
    var researchDone: Long = 0,
    var machineProcesses: Long = 0,
    var rarityCounts: MutableMap<String, Long> = mutableMapOf(),
    var bestValue: Double = 0.0,
    var bestName: String? = null,
    var rarestOrdinal: Int = -1,
    var rarestName: String? = null,
    var highestMult: Double = 1.0,
    var bestCombo: String? = null,
    var modsFound: Long = 0,
    var tripleMods: Long = 0,
    var maxSale: Double = 0.0,
    var playtime: Double = 0.0,
    var creditHistory: MutableList<Double> = mutableListOf(),
    var discoveryHistory: MutableList<Int> = mutableListOf(),
    var historyTimer: Double = 0.0,
    var secretsFound: Long = 0,
    var risky: Long = 0,
    var fragmentsTotal: Long = 0,
    var appraisals: Long = 0,
    var copies: Long = 0,
)

@Serializable
class Settings(
    var musicVolume: Float = 0.5f,
    var sfxVolume: Float = 0.8f,
    var musicOn: Boolean = true,
    var sfxOn: Boolean = true,
    var vibration: Boolean = true,
    var compactNumbers: Boolean = true,
    /** 0 = normal, 1 = schnell, 2 = reduziert */
    var animSpeed: Int = 0,
    var autoResult: Boolean = false,
    /** Automatisch verkaufen bis einschließlich dieser Seltenheit (−1 = aus). */
    var quickSellUpTo: Int = -1,
    var quickSellKeepMods: Boolean = true,
    var quickSellKeepNew: Boolean = true,
    var quickSellCategories: MutableSet<String> = mutableSetOf(),
    var openerAutoSell: Boolean = false,
)

@Serializable
class GameState(
    var version: Int = 1,
    var credits: Double = 400.0,
    var xp: Double = 0.0,
    var level: Int = 1,
    var skillPoints: Int = 0,
    var nextUid: Long = 1,
    var selected: String = "basic",
    var containers: MutableMap<String, ContainerState> = mutableMapOf(),
    var discovered: MutableMap<String, Discovery> = mutableMapOf(),
    /** Ergebnisablage: frisch geöffnete, noch nicht entschiedene Funde. */
    var tray: MutableList<ItemInstance> = mutableListOf(),
    /** Behaltene Gegenstände. */
    var inventory: MutableList<ItemInstance> = mutableListOf(),
    var skills: MutableSet<String> = mutableSetOf(),
    var researchDone: MutableSet<String> = mutableSetOf(),
    var researchActive: MutableList<ActiveResearch> = mutableListOf(),
    var machines: MutableMap<String, MachineState> = mutableMapOf(),
    var opener: OpenerState = OpenerState(),
    var jobs: MutableList<Job> = mutableListOf(),
    var achievements: MutableMap<String, Long> = mutableMapOf(),
    var milestones: MutableSet<Int> = mutableSetOf(),
    var fragments: MutableMap<String, Long> = mutableMapOf(),
    var modMastery: MutableMap<String, Int> = mutableMapOf(),
    var modsSeen: MutableSet<String> = mutableSetOf(),
    var combosSeen: MutableSet<String> = mutableSetOf(),
    var flags: MutableSet<String> = mutableSetOf(),
    var bestFinds: MutableList<Double> = mutableListOf(),
    var stats: Stats = Stats(),
    var settings: Settings = Settings(),
    var createdAt: Long = 0,
    var completedAt: Long = 0,
    var saveCounter: Long = 0,
    var prestige: PrestigeState = PrestigeState(),
    /** Automatiken, die der Spieler ausgeschaltet hat (Standard: an, sobald freigeschaltet). */
    var automationOff: MutableSet<String> = mutableSetOf(),
    /** Letzter Druckauftrag des Duplicators (Container-Id und Anzahl). */
    var lastPrint: String? = null,
    var slotName: String = "",
    var mine: MineState = MineState(),
    /** Geschichte/Notizbuch – bleibt über Aufstiege erhalten. */
    var story: StoryState = StoryState(),
) {
    fun c(id: String): ContainerState = containers.getOrPut(id) { ContainerState(unlocked = id == "basic") }
    fun m(id: String): MachineState = machines.getOrPut(id) { MachineState() }
    fun frag(t: FragmentType): Long = fragments[t.name] ?: 0
}
