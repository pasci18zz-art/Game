package de.deepcontainer

import android.app.Application
import de.deepcontainer.core.GameEngine
import de.deepcontainer.core.GameState
import de.deepcontainer.platform.AndroidPlatform
import de.deepcontainer.platform.SaveStore
import de.deepcontainer.platform.Slots
import de.deepcontainer.ui.GameController

class DeepApp : Application() {
    lateinit var controller: GameController
        private set
    lateinit var platform: AndroidPlatform
        private set

    override fun onCreate() {
        super.onCreate()
        val slots = Slots(filesDir)
        val store = SaveStore(slots.dirFor(slots.meta.active))
        val loaded = store.load()
        val state = loaded ?: GameState(slotName = "Spielstand ${slots.meta.active}")
        // Ganz neue Installation: »Was ist neu« nicht zeigen
        if (loaded == null && slots.metaIsNew) slots.meta.changelogSeen = de.deepcontainer.ui.CHANGELOG_VERSION
        slots.saveMeta()
        platform = AndroidPlatform(this, store, slots)
        controller = GameController(GameEngine(state), platform)
        controller.applyAudioSettings()
        if (store.loadedFrom == "sicherung" || store.loadedFrom == "temp") {
            controller.toast("Spielstand aus der letzten Sicherung wiederhergestellt", "🛟", 0xFFFBBF24, big = true)
        }
    }
}
