package de.deepcontainer.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import de.deepcontainer.core.GameState
import de.deepcontainer.ui.Platform
import de.deepcontainer.ui.SlotInfo
import de.deepcontainer.ui.Sfx
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

class AndroidPlatform(private val ctx: Context, store: SaveStore, private val slotStore: Slots) : Platform {
    var store: SaveStore = store
        private set
    /** Wird von der Activity gesetzt (Export/Import über das Android-Dateisystem). */
    var onExport: ((String) -> Unit)? = null
    var onImport: (() -> Unit)? = null

    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "audio").apply { isDaemon = true } }
    private val pool: SoundPool = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val ids = ConcurrentHashMap<Sfx, Int>()
    private val ready = ConcurrentHashMap.newKeySet<Int>()
    private val lastPlayed = HashMap<Sfx, Long>()
    private var sfxVol = 0.8f
    private var sfxOn = true

    private var player: MediaPlayer? = null
    private var playerSpecial = false
    private var musicWanted = false
    private var musicVol = 0.5f
    private var musicSpecial = false
    private var paused = false
    private val audioDir = File(ctx.cacheDir, "audio_v1").apply { mkdirs() }

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) ready += id }
        worker.execute {
            for (s in Sfx.entries) {
                try {
                    val f = File(audioDir, "${s.name}.wav")
                    if (!f.exists() || f.length() < 64) f.writeBytes(Synth.sfx(s))
                    ids[s] = pool.load(f.path, 1)
                } catch (_: Exception) {}
            }
            for (sp in listOf(false, true)) {
                try {
                    val f = musicFile(sp)
                    if (!f.exists() || f.length() < 64) { val t = File(audioDir, f.name + ".tmp"); t.writeBytes(Synth.music(sp)); t.renameTo(f) }
                } catch (_: Exception) {}
            }
            android.os.Handler(ctx.mainLooper).post { updateMusic() }
        }
    }

    private fun musicFile(special: Boolean) = File(audioDir, if (special) "music_finale.wav" else "music_workshop.wav")

    override fun save(text: String, critical: Boolean) = store.save(text)

    override fun play(sfx: Sfx) {
        if (!sfxOn || sfxVol <= 0f) return
        val id = ids[sfx] ?: return
        if (id !in ready) return
        val now = System.currentTimeMillis()
        if (now - (lastPlayed[sfx] ?: 0L) < 45) return
        lastPlayed[sfx] = now
        val prio = if (sfx.ordinal >= Sfx.REVEAL4.ordinal) 2 else 1
        pool.play(id, sfxVol, sfxVol, prio, 0, 1f)
    }

    override fun sfxVolume(v: Float, on: Boolean) { sfxVol = v; sfxOn = on }

    @Suppress("DEPRECATION")
    override fun vibrate(ms: Long, strong: Boolean) {
        try {
            val vib: Vibrator? = if (Build.VERSION.SDK_INT >= 31) (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            else ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vib == null || !vib.hasVibrator()) return
            vib.vibrate(VibrationEffect.createOneShot(ms, if (strong) 255 else 90))
        } catch (_: Exception) {}
    }

    override fun music(on: Boolean, volume: Float, special: Boolean) {
        musicWanted = on && volume > 0f
        musicVol = volume
        musicSpecial = special
        updateMusic()
    }

    fun setPaused(p: Boolean) { paused = p; updateMusic() }

    private fun updateMusic() {
        try {
            if (!musicWanted || paused) { player?.let { if (it.isPlaying) it.pause() }; return }
            val f = musicFile(musicSpecial)
            if (!f.exists()) return
            if (player == null || playerSpecial != musicSpecial) {
                player?.release()
                player = MediaPlayer().apply {
                    setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    setDataSource(f.path)
                    isLooping = true
                    prepare()
                }
                playerSpecial = musicSpecial
            }
            val v = musicVol * musicVol * 0.8f
            player?.setVolume(v, v)
            player?.let { if (!it.isPlaying) it.start() }
        } catch (_: Exception) {
            player?.release(); player = null
        }
    }

    override fun backup(tag: String) = store.backupNow(tag)

    override fun slots(): List<SlotInfo> = slotStore.numbers().map { n ->
        val (st, at) = slotStore.peek(n)
        if (st == null) SlotInfo(n, "Spielstand $n", 1, 0.0, 0.0, 0, 0.0, at, empty = true)
        else SlotInfo(n, st.slotName.ifBlank { "Spielstand $n" }, st.level, Slots.collection(st), st.stats.playtime, st.prestige.level, st.credits, at, empty = false)
    }

    override fun activeSlot(): Int = slotStore.meta.active

    override fun switchSlot(slot: Int): GameState? {
        store.flush()
        store = SaveStore(slotStore.dirFor(slot))
        slotStore.meta.active = slot
        slotStore.saveMeta()
        return store.load()
    }

    override fun deleteSlot(slot: Int) = slotStore.delete(slot)
    override fun changelogSeen(): Int = slotStore.meta.changelogSeen
    override fun setChangelogSeen(v: Int) { slotStore.meta.changelogSeen = v; slotStore.saveMeta() }

    override fun exportSave(text: String) { onExport?.invoke(text) }
    override fun requestImport() { onImport?.invoke() }
}
