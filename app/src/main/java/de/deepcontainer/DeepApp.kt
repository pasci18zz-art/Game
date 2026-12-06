package de.deepcontainer

import android.app.Application
import de.deepcontainer.core.GameEngine
import de.deepcontainer.core.GameState
import de.deepcontainer.platform.AndroidPlatform
import de.deepcontainer.platform.SaveStore
import de.deepcontainer.ui.GameController

class DeepApp : Application() {
    lateinit var controller: GameController
        private set
    lateinit var platform: AndroidPlatform
        private set

    override fun onCreate() {
        super.onCreate()
        val store = SaveStore(filesDir)
        val state = store.load() ?: GameState()
        platform = AndroidPlatform(this, store)
        controller = GameController(GameEngine(state), platform)
        controller.applyAudioSettings()
        if (store.loadedFrom == "sicherung" || store.loadedFrom == "temp") {
            controller.toast("Spielstand aus der letzten Sicherung wiederhergestellt", "🛟", 0xFFFBBF24, big = true)
        }
    }
}
