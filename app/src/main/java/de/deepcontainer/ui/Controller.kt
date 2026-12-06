package de.deepcontainer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
}

enum class Tab(val label: String, val icon: String) {
    WORKSHOP("Werkstatt", "🛠️"), CONTAINERS("Container", "📦"), COLLECTION("Sammlung", "📖"), SKILLS("Skill Tree", "🌳"),
    MACHINES("Maschinen", "⚙️"), RESEARCH("Forschung", "🔬"), STATS("Statistiken", "📊"),
}

data class ToastItem(val id: Long, val text: String, val icon: String, val color: Long, val big: Boolean = false)

sealed class Overlay {
    data class LevelUp(val level: Int, val rewards: List<String>) : Overlay()
    data class Milestone(val m: de.deepcontainer.core.Milestone) : Overlay()
    data object Completion : Overlay()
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
        if (toasts.isNotEmpty()) {
            val now = System.currentTimeMillis()
            toasts.removeAll { now - it.id > if (it.big) 5200 else 3800 }
        }
    }

    fun toast(text: String, icon: String = "ℹ️", color: Long = 0xFF38BDF8, big: Boolean = false) {
        var id = System.currentTimeMillis()
        if (id <= toastId) id = toastId + 1
        toastId = id
        toasts += ToastItem(id, text, icon, color, big)
        while (toasts.size > 5) toasts.removeAt(0)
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
                    toast("Erfolg: ${e.def.name}" + rewardText(e.def.credits, e.def.sp), "🏆", 0xFFFBBF24, big = true); play(Sfx.ACHIEVEMENT)
                }
                is GameEvent.ResearchReady -> { toast("Forschung bereit zum Abholen: ${e.def.name}", "🔬", e.def.area.color); play(Sfx.RESEARCH) }
                is GameEvent.Discovered -> Unit
                is GameEvent.SecretFound -> { overlays += Overlay.Secret(e.item); play(Sfx.SECRET); buzz(120, true) }
                is GameEvent.MilestoneReached -> { overlays += Overlay.Milestone(e.m); play(Sfx.ACHIEVEMENT) }
                is GameEvent.MachineDone -> { toast(e.text, Machines.byId[e.machine]?.icon ?: "⚙️", Machines.byId[e.machine]?.color ?: 0xFF94A3B8); play(Sfx.MACHINE) }
                GameEvent.CollectionComplete -> { overlays += Overlay.Completion }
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
        platform.music(settings.musicOn, settings.musicVolume, special = overlays.any { it is Overlay.Completion })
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
