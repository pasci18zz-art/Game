package de.deepcontainer.core

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** Acht Seltenheitsstufen. [color] als ARGB, damit der Kern frei von Android/Compose bleibt. */
enum class Rarity(val label: String, val color: Long, val glow: Long, val symbol: String) {
    COMMON("Common", 0xFF9AA3AF, 0xFF6B7280, "●"),
    UNCOMMON("Uncommon", 0xFF4ADE80, 0xFF16A34A, "◆"),
    RARE("Rare", 0xFF60A5FA, 0xFF2563EB, "★"),
    EPIC("Epic", 0xFFC084FC, 0xFF9333EA, "✦"),
    LEGENDARY("Legendary", 0xFFFBBF24, 0xFFD97706, "✪"),
    MYTHICAL("Mythical", 0xFFF472B6, 0xFFDB2777, "❖"),
    ANCIENT("Ancient", 0xFFFB7A4B, 0xFFDC2626, "✺"),
    TRANSCENDENT("Transcendent", 0xFFCFFAFE, 0xFF22D3EE, "✧");

    /** Wertfaktor relativ zu den Öffnungskosten des Containers. */
    val valueFactor: Double
        get() = when (this) {
            COMMON -> 0.5; UNCOMMON -> 1.2; RARE -> 3.5; EPIC -> 12.0
            LEGENDARY -> 50.0; MYTHICAL -> 200.0; ANCIENT -> 800.0; TRANSCENDENT -> 4000.0
        }

    /** Wie stark Glück diese Stufe anhebt (Common wird nie direkt erhöht). */
    val luckScale: Double get() = when (this) {
        COMMON -> 0.0; UNCOMMON -> 0.3; RARE -> 0.6; EPIC -> 0.9
        LEGENDARY -> 1.2; MYTHICAL -> 1.4; ANCIENT -> 1.6; TRANSCENDENT -> 1.8
    }
    val xp: Int get() = when (this) {
        COMMON -> 2; UNCOMMON -> 4; RARE -> 9; EPIC -> 20; LEGENDARY -> 45; MYTHICAL -> 100; ANCIENT -> 220; TRANSCENDENT -> 500
    }
}

/** Gegenstandskategorien (Album-Bereiche). */
enum class Category(val label: String, val icon: String, val color: Long) {
    EVERYDAY("Alltagsgegenstände", "🧺", 0xFF94A3B8),
    DOCUMENTS("Alte Dokumente", "📜", 0xFFD6B98C),
    CURIOS("Kuriose Relikte", "🧿", 0xFFA78BFA),
    TECH("Technische Gegenstände", "🔧", 0xFF38BDF8),
    MACHINES("Experimentelle Geräte", "⚙️", 0xFF22D3EE),
    ANTIQUE("Antike Gegenstände", "🏺", 0xFFF59E0B),
    ARTIFACT("Artefakte", "🗿", 0xFFEAB308),
    ORGANIC("Organische Gegenstände", "🍄", 0xFF4ADE80),
    CREATURE("Kreaturen-Fundstücke", "🦎", 0xFF86EFAC),
    ENERGY("Energieobjekte", "⚡", 0xFFE879F9),
    COSMIC("Kosmische Gegenstände", "🌌", 0xFF818CF8),
    DIMENSION("Dimensionsartefakte", "🌀", 0xFFC4B5FD),
    ABSURD("Absurde Gegenstände", "🤡", 0xFFFB7185),
    MYSTERIOUS("Mysteriöse Fundstücke", "❔", 0xFFE2E8F0),
    TRANSCENDENT("Transzendente Gegenstände", "🔆", 0xFFCFFAFE),
    SECRET("Geheimnisse", "🗝️", 0xFFFDE68A),
}

/** Fragmenttypen aus dem Fragment Extractor. */
enum class FragmentType(val label: String, val icon: String, val color: Long) {
    SCRAP("Schrottfragmente", "🔩", 0xFF9CA3AF),
    TECH("Technische Fragmente", "💾", 0xFF38BDF8),
    ANCIENT("Antike Fragmente", "🏛️", 0xFFF59E0B),
    ORGANIC("Organische Fragmente", "🌿", 0xFF4ADE80),
    COSMIC("Kosmische Fragmente", "✨", 0xFF818CF8),
    VOID("Leerenfragmente", "🕳️", 0xFFC4B5FD);

    companion object {
        fun of(c: Category): FragmentType? = when (c) {
            Category.EVERYDAY, Category.ABSURD -> SCRAP
            Category.TECH, Category.MACHINES, Category.ENERGY -> TECH
            Category.ANTIQUE, Category.ARTIFACT, Category.DOCUMENTS, Category.CURIOS -> ANCIENT
            Category.ORGANIC, Category.CREATURE -> ORGANIC
            Category.COSMIC, Category.DIMENSION -> COSMIC
            Category.MYSTERIOUS, Category.TRANSCENDENT -> VOID
            Category.SECRET -> null
        }
    }
}

/** Zahlenanzeige: kompakt (25,4K) oder vollständig (25.400). */
object Fmt {
    var compact: Boolean = true
    private val suffixes = listOf("", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc", "UDc", "DDc", "TDc", "QaDc", "QiDc", "SxDc", "SpDc", "OcDc", "NoDc", "Vg")

    fun num(v: Double, forceCompact: Boolean = false): String {
        if (v.isNaN()) return "0"
        if (v.isInfinite()) return "∞"
        val neg = v < 0
        val a = abs(v)
        val s = if ((compact || forceCompact) && a >= 10_000) compactStr(a) else full(floor(a + 1e-9))
        return if (neg) "-$s" else s
    }

    fun num(v: Long) = num(v.toDouble())
    fun num(v: Int) = num(v.toDouble())

    private fun compactStr(a: Double): String {
        val tier = (log10(a) / 3).toInt().coerceAtMost(suffixes.size - 1)
        val scaled = a / 10.0.pow(tier * 3)
        val digits = when {
            scaled >= 100 -> 0
            scaled >= 10 -> 1
            else -> 2
        }
        val rounded = floor(scaled * 10.0.pow(digits) + 1e-6) / 10.0.pow(digits)
        val txt = if (digits == 0) rounded.toLong().toString() else {
            val str = "%.${digits}f".format(java.util.Locale.ROOT, rounded).trimEnd('0').trimEnd('.')
            str.replace('.', ',')
        }
        return txt + suffixes[tier]
    }

    fun full(v: Double): String {
        if (v >= 1e18) {
            // Sehr große Werte: wissenschaftlich, damit nichts überläuft.
            return "%.3e".format(java.util.Locale.ROOT, v).replace('.', ',')
        }
        val l = v.toLong()
        val s = l.toString()
        val sb = StringBuilder()
        for ((i, ch) in s.withIndex()) {
            if (i > 0 && (s.length - i) % 3 == 0) sb.append('.')
            sb.append(ch)
        }
        return sb.toString()
    }

    fun pct(p: Double): String {
        val v = p * 100
        val str = when {
            v == 0.0 -> "0"
            v >= 10 -> "%.1f".format(java.util.Locale.ROOT, v)
            v >= 1 -> "%.2f".format(java.util.Locale.ROOT, v)
            v >= 0.01 -> "%.3f".format(java.util.Locale.ROOT, v)
            else -> "%.5f".format(java.util.Locale.ROOT, v)
        }
        return str.replace('.', ',') + " %"
    }

    fun mult(m: Double): String {
        val s = if (m >= 100) "%.0f".format(java.util.Locale.ROOT, m) else if (m == floor(m)) m.toLong().toString() else "%.2f".format(java.util.Locale.ROOT, m).trimEnd('0').trimEnd('.')
        return "×" + s.replace('.', ',')
    }

    fun duration(sec: Double): String {
        val s = sec.toLong().coerceAtLeast(0)
        val h = s / 3600; val m = (s % 3600) / 60; val r = s % 60
        return when {
            h > 0 -> "${h} h ${m} min"
            m > 0 -> "${m} min ${r} s"
            else -> "${r} s"
        }
    }
}

/** Deterministischer Hash für stabile Werte aus IDs (z. B. Wertstreuung). */
fun stableHash(s: String): Long {
    var h = 1125899906842597L
    for (c in s) h = 31 * h + c.code
    return h xor (h ushr 29)
}
