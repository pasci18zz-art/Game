package de.deepcontainer.platform

import de.deepcontainer.core.GameState
import de.deepcontainer.core.SaveCodec
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Robuste Speicherung:
 * - atomar (temporäre Datei + Umbenennen), nie halb geschriebene Hauptdatei
 * - Prüfsumme im Umschlag (SaveCodec)
 * - rotierende Sicherungen (alle 3 Minuten, 6 Stück) + Sicherung vor jedem Import/Reset
 * - Laden fällt automatisch auf die neueste gültige Sicherung zurück
 */
class SaveStore(private val dir: File) {
    companion object { const val MAIN = "deepcontainer_save.json" }
    private val main = File(dir, MAIN)
    private val tmp = File(dir, "$MAIN.tmp")
    private val backups = File(dir, "backups").apply { mkdirs() }
    private val exec = Executors.newSingleThreadExecutor { r -> Thread(r, "save").apply { isDaemon = true } }
    @Volatile private var lastBackup = 0L

    var loadedFrom: String = "neu"
        private set

    fun load(): GameState? {
        val candidates = buildList {
            add(main)
            add(tmp)
            addAll(backups.listFiles { f -> f.name.endsWith(".json") }.orEmpty().sortedByDescending { it.lastModified() })
        }
        for (f in candidates) {
            if (!f.exists() || f.length() == 0L) continue
            val st = try { SaveCodec.decode(f.readText()) } catch (e: Exception) { null } ?: continue
            loadedFrom = when (f) { main -> "haupt"; tmp -> "temp"; else -> "sicherung" }
            return st
        }
        return null
    }

    fun save(text: String) {
        exec.execute { write(text) }
    }

    /** Beim Pausieren: warten, bis geschrieben ist. */
    fun saveBlocking(text: String) {
        val f = exec.submit { write(text) }
        try { f.get(3, TimeUnit.SECONDS) } catch (_: Exception) {}
    }

    /** Wartet, bis alle ausstehenden Schreibvorgänge erledigt sind. */
    fun flush() {
        try { exec.submit {}.get(3, TimeUnit.SECONDS) } catch (_: Exception) {}
    }

    fun backupNow(tag: String) {
        exec.execute { if (main.exists()) main.copyTo(File(backups, "backup_${System.currentTimeMillis()}_$tag.json"), overwrite = true); prune() }
    }

    private fun write(text: String) {
        try {
            tmp.writeText(text)
            val now = System.currentTimeMillis()
            if (main.exists() && now - lastBackup > 180_000) {
                main.copyTo(File(backups, "backup_$now.json"), overwrite = true)
                lastBackup = now
                prune()
            }
            if (!tmp.renameTo(main)) { main.writeText(text); tmp.delete() }
        } catch (_: Exception) {
            // Speicher voll o. Ä. – alter Stand bleibt erhalten
        }
    }

    private fun prune() {
        val list = backups.listFiles { f -> f.name.endsWith(".json") }.orEmpty().sortedByDescending { it.lastModified() }
        list.drop(8).forEach { it.delete() }
    }
}
