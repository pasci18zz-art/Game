package de.deepcontainer.platform

import de.deepcontainer.core.GameState
import de.deepcontainer.core.Items
import de.deepcontainer.core.SaveCodec
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
class SlotMeta(var active: Int = 1, var changelogSeen: Int = 0)

/**
 * Mehrere Spielstände. Spielstand 1 liegt exakt dort, wo der Stand schon immer lag
 * (files/deepcontainer_save.json + files/backups) – ein bestehender Stand wird dadurch ohne jede Umwandlung zu Spielstand 1.
 * Weitere Spielstände liegen in files/slot2, files/slot3, …
 */
class Slots(private val root: File) {
    private val metaFile = File(root, "slots_meta.json")
    val meta: SlotMeta = try {
        if (metaFile.exists()) SaveCodec.json.decodeFromString(SlotMeta.serializer(), metaFile.readText()) else SlotMeta()
    } catch (_: Exception) { SlotMeta() }
    /** true, wenn die Meta-Datei neu ist (erster Start mit dieser Version). */
    val metaIsNew = !metaFile.exists()

    fun dirFor(slot: Int): File = if (slot <= 1) root else File(root, "slot$slot").apply { mkdirs() }

    fun saveMeta() {
        try {
            val tmp = File(root, "slots_meta.json.tmp")
            tmp.writeText(SaveCodec.json.encodeToString(SlotMeta.serializer(), meta))
            if (!tmp.renameTo(metaFile)) { metaFile.writeText(tmp.readText()); tmp.delete() }
        } catch (_: Exception) {}
    }

    /** Alle vorhandenen Spielstände (inkl. des aktiven, auch wenn noch leer). */
    fun numbers(): List<Int> {
        val list = sortedSetOf<Int>()
        if (hasSave(root)) list += 1
        root.listFiles { f -> f.isDirectory && f.name.matches(Regex("slot\\d+")) }.orEmpty().forEach { d ->
            val n = d.name.removePrefix("slot").toInt()
            if (hasSave(d)) list += n
        }
        list += meta.active
        return list.toList()
    }

    private fun hasSave(dir: File) = File(dir, SaveStore.MAIN).let { it.exists() && it.length() > 0 } || File(dir, "backups").listFiles().orEmpty().isNotEmpty()

    /** Liest einen Spielstand nur für die Übersicht. */
    fun peek(slot: Int): Pair<GameState?, Long> {
        val f = File(dirFor(slot), SaveStore.MAIN)
        if (!f.exists()) return null to 0L
        return try { SaveCodec.decode(f.readText()) to f.lastModified() } catch (_: Exception) { null to 0L }
    }

    /** Löschen verschiebt nur in den Papierkorb (files/trash) – nichts geht unwiderruflich verloren. */
    fun delete(slot: Int) {
        if (slot == meta.active) return
        val trash = File(root, "trash/slot${slot}_${System.currentTimeMillis()}").apply { mkdirs() }
        val dir = dirFor(slot)
        if (slot <= 1) {
            listOf(SaveStore.MAIN, SaveStore.MAIN + ".tmp").map { File(root, it) }.filter { it.exists() }.forEach { it.copyTo(File(trash, it.name), overwrite = true); it.delete() }
            File(root, "backups").let { b -> if (b.exists()) { b.copyRecursively(File(trash, "backups"), overwrite = true); b.deleteRecursively() } }
        } else {
            dir.copyRecursively(trash, overwrite = true)
            dir.deleteRecursively()
        }
    }

    companion object {
        fun collection(st: GameState): Double = st.discovered.keys.count { Items.byId[it]?.secret == false }.toDouble() / Items.regular.size
    }
}
