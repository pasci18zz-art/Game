package de.deepcontainer.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.zip.CRC32

/** Speicherformat: Umschlag mit Version und Prüfsumme, damit beschädigte Stände erkannt werden. */
@Serializable
class SaveEnvelope(val format: Int = 1, val savedAt: Long = 0, val checksum: Long = 0, val payload: String = "")

object SaveCodec {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

    fun crc(s: String): Long = CRC32().apply { update(s.toByteArray(Charsets.UTF_8)) }.value

    fun encode(state: GameState, now: Long): String {
        val payload = json.encodeToString(GameState.serializer(), state)
        return json.encodeToString(SaveEnvelope.serializer(), SaveEnvelope(1, now, crc(payload), payload))
    }

    /** Liefert null, wenn die Datei beschädigt ist oder die Prüfsumme nicht stimmt. */
    fun decode(text: String): GameState? = try {
        val env = json.decodeFromString(SaveEnvelope.serializer(), text)
        if (env.payload.isEmpty() || crc(env.payload) != env.checksum) null
        else json.decodeFromString(GameState.serializer(), env.payload)
    } catch (e: Exception) {
        null
    }
}
