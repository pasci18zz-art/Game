package de.deepcontainer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import de.deepcontainer.core.*

enum class Sfx { CLICK, TAP, OPEN, LATCH, SHAKE, REVEAL0, REVEAL1, REVEAL2, REVEAL3, REVEAL4, REVEAL5, REVEAL6, REVEAL7, MODIFIER, SELL, COINS, LEVELUP, ACHIEVEMENT, RESEARCH, MACHINE, UNLOCK, ERROR, GLITCH, SECRET, DISCOVERY, WHOOSH }

/** Plattformfunktionen (Android-Implementierung in de.deepcontainer.platform). */
interface Platform {
    fun save(text: String, critical: Boolean)
    fun play(sfx: Sfx)
    fun vibrate(ms: Long, strong: Boolean = false)
    fun music(on: Boolean, volume: Float, special: Boolean = false)
    fun exportSave(text: String)
    fun requestImport()
    fun sfxVolume(v: Float, on: Boolean)
    fun backup(tag: String) {}
    /** Spielstände (Slots). Standard-Implementierung: nur ein Slot. */
    fun slots(): List<SlotInfo> = emptyList()
    fun activeSlot(): Int = 1
    /** Speichert den aktuellen Stand und lädt den gewählten Slot (null = leerer/neuer Slot). */
    fun switchSlot(slot: Int): GameState? = null
    fun deleteSlot(slot: Int) {}
    fun changelogSeen(): Int = CHANGELOG_VERSION
    fun setChangelogSeen(v: Int) {}
}

/** Übersicht eines Spielstands. */
data class SlotInfo(val slot: Int, val name: String, val level: Int, val collection: Double, val playtime: Double, val prestige: Int, val credits: Double, val savedAt: Long, val empty: Boolean)

enum class Tab(val label: String, val icon: String) {
    WORKSHOP("Werkstatt", "🛠️"), CONTAINERS("Container", "📦"), COLLECTION("Sammlung", "📖"), SKILLS("Skill Tree", "🌳"),
    MACHINES("Maschinen", "⚙️"), RESEARCH("Forschung", "🔬"), PRESTIGE("Aufstieg", "💎"), STATS("Statistiken", "📊"),
}

/** Wohin ein Tipp auf eine Meldung führt. */
sealed class ToastAction {
    data class Machine(val id: String) : ToastAction()
    data object Research : ToastAction()
    data object Workshop : ToastAction()
    data object Achievements : ToastAction()
    data class Item(val id: String) : ToastAction()
}

/**
 * Meldung. [group] fasst gleichartige Meldungen zusammen (z. B. Verkäufe): statt vieler Meldungen wächst der Betrag.
 * [shownAt] wird bei jeder Aktualisierung erneuert, damit die Meldung sichtbar bleibt.
 */
data class ToastItem(
    val id: Long, val text: String, val icon: String, val color: Long, val big: Boolean = false,
    val shownAt: Long = id, val group: String? = null, val amount: Double = 0.0, val count: Int = 0, val action: ToastAction? = null,
)

sealed class Overlay {
    data class LevelUp(val level: Int, val rewards: List<String>) : Overlay()
    data class Milestone(val m: de.deepcontainer.core.Milestone) : Overlay()
    data class Completion(val trueEnding: Boolean = false) : Overlay()
    data class Cutscene(val clue: ClueDef) : Overlay()
    data class Secret(val item: ItemDef) : Overlay()
}

class GameController(var engine: GameEngine, val platform: Platform) {
    var revision by mutableIntStateOf(0)
        private set
    var tickRev by mutableIntStateOf(0)
        private set
    var tab by mutableStateOf(Tab.WORKSHOP)
    var settingsOpen by mutableStateOf(false)
    var glitchUntil by mutableStateOf(0L)
    val toasts = mutableStateListOf<ToastItem>()
    val overlays = mutableStateListOf<Overlay>()
    var detailItem by mutableStateOf<String?>(null)
    var focusSkill by mutableStateOf<String?>(null)
    var focusMachine by mutableStateOf("terminal")
    var statsPage by mutableStateOf(0)
    var slotsOpen by mutableStateOf(false)
    var changelogOpen by mutableStateOf(platform.changelogSeen() < CHANGELOG_VERSION)
    var notesOpen by mutableStateOf(false)
    /** Ergebnis einer Gratis-Öffnung (Lieferung), das die Bühne abspielen soll. */
    var pendingResult by mutableStateOf<OpenOutcome?>(null)
    /** Einnahmen-Anzeige oben (automatische Verkäufe), wächst und blendet aus. */
    var tickerAmount by mutableDoubleStateOf(0.0)
    var tickerCount by mutableIntStateOf(0)
    var tickerAt by mutableLongStateOf(0L)
    private var toastId = 0L
    private var lastSavedCounter = -1L
    private var saveTimer = 0.0

    val state get() = engine.state
    val settings get() = engine.state.settings

    /** Nach jeder Aktion: neu zeichnen, Ereignisse verarbeiten, speichern. */
    fun changed(critical: Boolean = true) {
        revision++
        drainEvents()
        if (critical) saveNow()
    }

    fun act(sfx: Sfx? = Sfx.CLICK, block: GameEngine.() -> Boolean): Boolean {
        val ok = engine.block()
        if (ok) sfx?.let { play(it) } else play(Sfx.ERROR)
        changed()
        return ok
    }

    fun play(s: Sfx) = platform.play(s)
    fun buzz(ms: Long = 20, strong: Boolean = false) { if (settings.vibration) platform.vibrate(ms, strong) }

    fun saveNow() {
        if (state.saveCounter == lastSavedCounter) return
        lastSavedCounter = state.saveCounter
        platform.save(SaveCodec.encode(state, System.currentTimeMillis()), true)
    }

    fun tick(dt: Double) {
        if (engine.tick(dt)) {
            tickRev++
            drainEvents()
            if (engine.events.isEmpty()) Unit
        }
        saveTimer += dt
        if (saveTimer >= 10) {
            saveTimer = 0.0
            state.saveCounter++
            saveNow()
        }
        if (tickerAmount > 0 && System.currentTimeMillis() - tickerAt > 4500) { tickerAmount = 0.0; tickerCount = 0 }
        if (toasts.isNotEmpty()) {
            val now = System.currentTimeMillis()
            toasts.removeAll { now - it.shownAt > if (it.big || it.action != null) 5200 else 3800 }
        }
    }

    private fun nextId(): Long {
        var id = System.currentTimeMillis()
        if (id <= toastId) id = toastId + 1
        toastId = id
        return id
    }

    fun toast(text: String, icon: String = "ℹ️", color: Long = 0xFF38BDF8, big: Boolean = false, action: ToastAction? = null) {
        toasts += ToastItem(nextId(), text, icon, color, big, action = action)
        while (toasts.size > 5) toasts.removeAt(0)
    }

    /** Automatische Verkäufe laufen oben in der Leiste mit (keine Meldung, damit nichts verdeckt wird). */
    fun soldTicker(amount: Double, count: Int) {
        tickerAmount += amount
        tickerCount += count
        tickerAt = System.currentTimeMillis()
    }

    /** Vorfall antippen (Lieferung, Händler, Signal …). */
    fun claimIncident() {
        val (ok, out) = engine.claimIncident()
        if (!ok) { play(Sfx.ERROR); changed(); return }
        play(Sfx.COINS); buzz(40)
        if (out != null) { tab = Tab.WORKSHOP; pendingResult = out }
        changed()
    }

    /** Tipp auf eine Meldung: zur passenden Stelle springen. */
    fun openToast(t: ToastItem) {
        toasts.remove(t)
        when (val a = t.action) {
            is ToastAction.Machine -> { focusMachine = a.id; tab = Tab.MACHINES }
            ToastAction.Research -> tab = Tab.RESEARCH
            ToastAction.Workshop -> tab = Tab.WORKSHOP
            ToastAction.Achievements -> { statsPage = 2; tab = Tab.STATS }
            is ToastAction.Item -> { tab = Tab.COLLECTION; detailItem = a.id }
            null -> return
        }
        play(Sfx.TAP)
    }

    private fun drainEvents() {
        var any = false
        while (engine.events.isNotEmpty()) {
            any = true
            when (val e = engine.events.removeFirst()) {
                is GameEvent.Toast -> toast(e.text, e.icon, e.color)
                is GameEvent.LevelUp -> { overlays += Overlay.LevelUp(e.level, e.rewards); play(Sfx.LEVELUP); buzz(60, true) }
                is GameEvent.ContainerLevelUp -> {
                    val name = Containers.byId[e.containerId]?.name ?: ""
                    toast("$name erreicht Level ${e.level}" + (e.perk?.let { " · $it" } ?: ""), "⬆️", Containers.byId[e.containerId]?.accent ?: 0xFF38BDF8, big = true)
                    play(Sfx.LEVELUP)
                }
                is GameEvent.AchievementUnlocked -> {
                    toast("Erfolg: ${e.def.name}" + rewardText(e.credits, e.def.sp), "🏆", 0xFFFBBF24, big = true, action = ToastAction.Achievements); play(Sfx.ACHIEVEMENT)
                }
                is GameEvent.ResearchReady -> { toast("Forschung bereit zum Abholen: ${e.def.name} · tippen", "🔬", e.def.area.color, action = ToastAction.Research); play(Sfx.RESEARCH) }
                is GameEvent.Discovered -> if (e.viaMachine) {
                    toast("NEU ENTDECKT: ${e.item.name} (${e.item.rarity.label})", "✨", e.item.rarity.color, big = true, action = ToastAction.Item(e.item.id))
                    play(Sfx.DISCOVERY)
                }
                is GameEvent.SecretFound -> { overlays += Overlay.Secret(e.item); play(Sfx.SECRET); buzz(120, true) }
                is GameEvent.MilestoneReached -> { overlays += Overlay.Milestone(e.m); play(Sfx.ACHIEVEMENT) }
                is GameEvent.MachineDone -> { toast(e.text, Machines.byId[e.machine]?.icon ?: "⚙️", Machines.byId[e.machine]?.color ?: 0xFF94A3B8, action = ToastAction.Machine(e.machine)); play(Sfx.MACHINE) }
                is GameEvent.Sold -> soldTicker(e.amount, e.count)
                GameEvent.CollectionComplete -> { overlays += Overlay.Completion() }
                is GameEvent.Clue -> { overlays += Overlay.Cutscene(e.clue); play(Sfx.SECRET); buzz(80, true) }
                is GameEvent.IncidentStarted -> { play(if (e.incident.kind == IncidentKind.SIGNAL) Sfx.GLITCH else Sfx.UNLOCK); buzz(60) }
                GameEvent.TrueEnding -> { overlays += Overlay.Completion(true) }
            }
        }
        if (any) revision++
    }

    private fun rewardText(cr: Double, sp: Int): String {
        val parts = mutableListOf<String>()
        if (cr > 0) parts += "+${Fmt.num(cr)} Credits"
        if (sp > 0) parts += "+$sp SP"
        return if (parts.isEmpty()) "" else " (" + parts.joinToString(", ") + ")"
    }

    fun applyAudioSettings() {
        platform.music(settings.musicOn, settings.musicVolume, special = overlays.firstOrNull() is Overlay.Completion)
        platform.sfxVolume(settings.sfxVolume, settings.sfxOn)
        Fmt.compact = settings.compactNumbers
    }

    fun exportSave() { saveNow(); platform.exportSave(SaveCodec.encode(state, System.currentTimeMillis())) }

    /** Import: nur gültige Stände (Prüfsumme) werden übernommen. */
    fun importText(text: String): Boolean {
        platform.backup("vor_import")
        val st = SaveCodec.decode(text) ?: run { toast("Import fehlgeschlagen: Datei ungültig oder beschädigt", "⛔", 0xFFF87171); return false }
        engine.state = st
        engine.normalize()
        state.saveCounter++
        applyAudioSettings()
        changed()
        toast("Spielstand importiert", "📥", 0xFF4ADE80)
        return true
    }

    /** Wechselt den Spielstand (Slot). */
    fun switchSlot(slot: Int) {
        saveNow()
        val st = platform.switchSlot(slot) ?: GameState(settings = settings, slotName = "Spielstand $slot")
        engine.state = st
        engine.normalize()
        engine.events.clear()
        lastSavedCounter = -1
        state.saveCounter++
        overlays.clear(); toasts.clear()
        tab = Tab.WORKSHOP
        detailItem = null
        applyAudioSettings()
        changed()
        toast("Spielstand ${state.slotName.ifBlank { "$slot" }} geladen", "💾", 0xFF4ADE80)
    }

    fun prestige() {
        saveNow()
        platform.backup("vor_aufstieg")
        if (act(Sfx.LEVELUP) { doPrestige() }) {
            overlays.clear()
            tab = Tab.WORKSHOP
            buzz(200, true)
        }
    }

    fun closeChangelog() {
        changelogOpen = false
        platform.setChangelogSeen(CHANGELOG_VERSION)
    }

    fun resetGame() {
        saveNow()
        platform.backup("vor_reset")
        engine.resetGame()
        overlays.clear(); toasts.clear()
        tab = Tab.WORKSHOP
        changed()
    }
}

val LocalGame = staticCompositionLocalOf<GameController> { error("kein Spiel") }

/** Liest den Spielstand und abonniert Änderungen (Recomposition bei jeder Aktion). */
@Composable
fun game(): GameController {
    val g = LocalGame.current
    g.revision
    return g
}

/** Wie [game], zusätzlich für laufende Timer (Maschinen/Forschung). */
@Composable
fun gameTicking(): GameController {
    val g = LocalGame.current
    g.revision; g.tickRev
    return g
}
