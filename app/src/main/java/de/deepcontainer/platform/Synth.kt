package de.deepcontainer.platform

import de.deepcontainer.ui.Sfx
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Prozedurale Klangerzeugung: alle Effekte und die Musik werden beim ersten Start
 * berechnet – keine fremden Audiodateien, keine Lizenzfragen, winzige APK.
 */
object Synth {
    const val RATE = 22050

    enum class Wave { SINE, TRI, SQUARE, SAW, NOISE }

    class Buf(seconds: Double) {
        val d = FloatArray((seconds * RATE).toInt().coerceAtLeast(1))
        private val rnd = Random(7)

        /** Ton mit Exponential-Abklingen, optionalem Frequenzverlauf und weichem Anschlag. */
        fun tone(f0: Double, start: Double, dur: Double, vol: Double, wave: Wave = Wave.SINE, decay: Double = 6.0, f1: Double = f0, attack: Double = 0.004, vib: Double = 0.0) {
            val s0 = (start * RATE).toInt(); val n = (dur * RATE).toInt()
            var ph = 0.0
            for (i in 0 until n) {
                val idx = s0 + i; if (idx < 0 || idx >= d.size) continue
                val t = i.toDouble() / RATE
                val p = i.toDouble() / n
                val f = (if (f1 == f0) f0 else f0 * (f1 / f0).pow(p)) * (if (vib > 0) 1 + vib * sin(2 * PI * 5.5 * t) else 1.0)
                ph += 2 * PI * f / RATE
                val x = when (wave) {
                    Wave.SINE -> sin(ph)
                    Wave.TRI -> 2 / PI * kotlin.math.asin(sin(ph))
                    Wave.SQUARE -> if (sin(ph) >= 0) 0.6 else -0.6
                    Wave.SAW -> 2 * ((ph / (2 * PI)) - floor(ph / (2 * PI) + 0.5)) * 0.6
                    Wave.NOISE -> rnd.nextDouble(-1.0, 1.0)
                }
                val env = minOf(1.0, t / attack) * exp(-decay * t) * minOf(1.0, (n - i).toDouble() / (RATE * 0.01))
                d[idx] += (x * env * vol).toFloat()
            }
        }

        /** Glocke: Grundton plus unharmonische Obertöne. */
        fun bell(f: Double, start: Double, vol: Double, len: Double = 1.2) {
            tone(f, start, len, vol, decay = 3.5)
            tone(f * 2.76, start, len * 0.6, vol * 0.35, decay = 6.0)
            tone(f * 5.4, start, len * 0.3, vol * 0.15, decay = 10.0)
        }

        fun echo(delay: Double, fb: Double) {
            val k = (delay * RATE).toInt()
            for (i in k until d.size) d[i] += (d[i - k] * fb).toFloat()
        }

        fun lowpass(a: Double) {
            var y = 0.0
            for (i in d.indices) { y += a * (d[i] - y); d[i] = y.toFloat() }
        }

        fun normalize(peak: Double = 0.85) {
            val m = d.maxOf { abs(it) }
            if (m > 0) { val k = (peak / m).toFloat(); for (i in d.indices) d[i] *= k }
        }

        fun wav(): ByteArray = toWav(d)
    }

    private val PENTA = doubleArrayOf(0.0, 2.0, 4.0, 7.0, 9.0)
    fun note(semi: Double, base: Double = 440.0) = base * 2.0.pow(semi / 12)

    fun sfx(s: Sfx): ByteArray {
        val b: Buf
        when (s) {
            Sfx.CLICK -> { b = Buf(0.06); b.tone(1900.0, 0.0, 0.05, 0.5, decay = 70.0); b.tone(300.0, 0.0, 0.04, 0.3, decay = 80.0) }
            Sfx.TAP -> { b = Buf(0.08); b.tone(820.0, 0.0, 0.07, 0.6, Wave.TRI, decay = 50.0, f1 = 600.0) }
            Sfx.OPEN -> { b = Buf(0.7); b.tone(90.0, 0.0, 0.4, 0.8, decay = 9.0, f1 = 55.0); b.tone(0.0 + 1.0, 0.0, 0.5, 0.25, Wave.NOISE, decay = 7.0); b.lowpass(0.25); b.tone(1400.0, 0.03, 0.4, 0.15, decay = 9.0, f1 = 2400.0) }
            Sfx.LATCH -> { b = Buf(0.25); b.tone(2600.0, 0.0, 0.03, 0.5, Wave.SQUARE, decay = 120.0); b.tone(1800.0, 0.09, 0.05, 0.6, Wave.SQUARE, decay = 90.0); b.tone(140.0, 0.09, 0.12, 0.5, decay = 30.0) }
            Sfx.SHAKE -> { b = Buf(0.45); for (k in 0 until 7) b.tone(1.0, k * 0.055, 0.05, 0.45, Wave.NOISE, decay = 60.0); b.lowpass(0.35); for (k in 0 until 7) b.tone(220.0 + k * 13, k * 0.055, 0.04, 0.2, Wave.TRI, decay = 70.0) }
            Sfx.REVEAL0, Sfx.REVEAL1, Sfx.REVEAL2, Sfx.REVEAL3, Sfx.REVEAL4, Sfx.REVEAL5, Sfx.REVEAL6, Sfx.REVEAL7 -> {
                val r = s.ordinal - Sfx.REVEAL0.ordinal
                val len = 0.45 + r * 0.28
                b = Buf(len + 0.6)
                val chord = listOf(0.0, 4.0, 7.0, 12.0, 16.0, 19.0, 24.0, 28.0)
                val base = -9.0 + r * 1.0
                for (k in 0..minOf(7, 1 + r)) b.tone(note(base + chord[k]), k * (0.07 - r * 0.004), len, 0.32, if (r >= 5) Wave.TRI else Wave.SINE, decay = 4.5 - r * 0.35)
                if (r >= 3) for (k in 0 until r * 3) b.tone(note(12 + PENTA[k % 5] + 12 * (k / 5)), 0.15 + k * 0.045, 0.3, 0.12, decay = 9.0)
                if (r >= 6) { b.tone(55.0, 0.0, len, 0.5, decay = 2.0); b.tone(1.0, 0.0, 0.5, 0.12, Wave.NOISE, decay = 5.0) }
                if (r >= 2) b.echo(0.17, 0.3)
            }
            Sfx.MODIFIER -> { b = Buf(0.9); for (k in 0 until 10) b.tone(note(PENTA[k % 5] + 12 * (k / 5) + 3), k * 0.04, 0.35, 0.22, decay = 8.0); b.echo(0.12, 0.35) }
            Sfx.SELL -> { b = Buf(0.5); b.bell(1318.5, 0.0, 0.4, 0.4); b.bell(1760.0, 0.07, 0.45, 0.4) }
            Sfx.COINS -> { b = Buf(0.9); val r = Random(3); for (k in 0 until 7) b.bell(1200.0 + r.nextDouble(0.0, 900.0), k * 0.06 + r.nextDouble(0.0, 0.02), 0.25, 0.35) }
            Sfx.LEVELUP -> { b = Buf(1.6); val ns = listOf(0.0, 4.0, 7.0, 12.0); for ((k, n) in ns.withIndex()) b.tone(note(n + 3), k * 0.11, 0.9, 0.35, Wave.TRI, decay = 3.0); b.tone(note(15.0), 0.45, 1.0, 0.25, decay = 2.5); b.tone(note(-21.0), 0.0, 1.2, 0.35, decay = 2.0); b.echo(0.2, 0.3) }
            Sfx.ACHIEVEMENT -> { b = Buf(1.6); b.bell(note(3.0), 0.0, 0.4); b.bell(note(10.0), 0.12, 0.35); b.bell(note(15.0), 0.24, 0.35); b.echo(0.21, 0.35) }
            Sfx.RESEARCH -> { b = Buf(0.7); for (k in 0 until 4) b.tone(note(PENTA[(k * 2) % 5] + 5), k * 0.08, 0.2, 0.3, Wave.SQUARE, decay = 14.0); b.lowpass(0.4); b.bell(note(17.0), 0.34, 0.3, 0.4) }
            Sfx.MACHINE -> { b = Buf(0.6); b.tone(70.0, 0.0, 0.5, 0.5, Wave.SAW, decay = 4.0, f1 = 110.0); b.lowpass(0.15); b.tone(2100.0, 0.0, 0.03, 0.3, Wave.SQUARE, decay = 100.0); b.tone(2100.0, 0.25, 0.03, 0.3, Wave.SQUARE, decay = 100.0) }
            Sfx.UNLOCK -> { b = Buf(0.8); b.tone(note(-2.0), 0.0, 0.3, 0.4, Wave.TRI, decay = 6.0); b.tone(note(5.0), 0.12, 0.6, 0.4, Wave.TRI, decay = 4.0); b.tone(note(10.0), 0.12, 0.6, 0.2, decay = 4.0); b.echo(0.15, 0.25) }
            Sfx.ERROR -> { b = Buf(0.3); b.tone(180.0, 0.0, 0.12, 0.4, Wave.SQUARE, decay = 12.0, f1 = 150.0); b.tone(140.0, 0.13, 0.15, 0.4, Wave.SQUARE, decay = 12.0, f1 = 110.0); b.lowpass(0.3) }
            Sfx.GLITCH -> {
                b = Buf(0.8); val r = Random(41)
                for (k in 0 until 16) b.tone(r.nextDouble(80.0, 3000.0), k * 0.045, 0.05, 0.35, if (k % 3 == 0) Wave.NOISE else Wave.SQUARE, decay = 20.0, f1 = r.nextDouble(80.0, 3000.0))
                for (i in b.d.indices) b.d[i] = (floor(b.d[i] * 6.0) / 6.0).toFloat()
            }
            Sfx.SECRET -> { b = Buf(2.4); val ns = listOf(0.0, 3.0, 7.0, 10.0, 14.0, 15.0); for ((k, n) in ns.withIndex()) b.tone(note(n - 9), k * 0.16, 1.4, 0.26, Wave.TRI, decay = 2.0, vib = 0.004); b.tone(note(-33.0), 0.0, 2.2, 0.35, decay = 1.2); b.echo(0.31, 0.45) }
            Sfx.DISCOVERY -> { b = Buf(0.9); b.bell(note(10.0), 0.0, 0.3, 0.6); b.bell(note(17.0), 0.09, 0.3, 0.6); b.bell(note(22.0), 0.18, 0.25, 0.6); b.echo(0.14, 0.3) }
            Sfx.WHOOSH -> { b = Buf(0.6); b.tone(1.0, 0.0, 0.55, 0.6, Wave.NOISE, decay = 2.0, attack = 0.25); b.lowpass(0.12) }
        }
        b.normalize(if (s == Sfx.CLICK || s == Sfx.TAP) 0.6 else 0.85)
        return b.wav()
    }

    /**
     * Ruhige, generative Werkstattmusik: Flächen, Bass, gezupfte Pentatonik.
     * special = hellere Variante für das Finale.
     */
    fun music(special: Boolean, seconds: Int = 64): ByteArray {
        val total = seconds.toDouble()
        val b = Buf(total)
        val rnd = Random(if (special) 99 else 17)
        val prog = if (special) listOf(listOf(0.0, 4.0, 7.0, 11.0), listOf(7.0, 11.0, 14.0, 17.0), listOf(9.0, 12.0, 16.0, 19.0), listOf(5.0, 9.0, 12.0, 16.0))
        else listOf(listOf(9.0, 12.0, 16.0, 19.0), listOf(5.0, 9.0, 12.0, 16.0), listOf(0.0, 4.0, 7.0, 11.0), listOf(7.0, 11.0, 14.0, 17.0))
        val chordLen = total / 8
        val base = if (special) -12.0 else -17.0
        for (k in 0 until 8) {
            val ch = prog[k % 4]
            val t0 = k * chordLen
            for (n in ch) {
                b.tone(note(base + n), t0, chordLen + 0.8, 0.09, Wave.TRI, decay = 0.25, attack = 1.6, vib = 0.003)
                b.tone(note(base + n) * 1.004, t0, chordLen + 0.8, 0.06, decay = 0.25, attack = 2.0)
            }
            b.tone(note(base - 12 + ch[0]), t0, chordLen, 0.16, decay = 0.35, attack = 0.6)
            val plucks = if (special) 10 else 5
            for (p in 0 until plucks) if (rnd.nextDouble() < 0.75) {
                val semi = base + 24 + PENTA[rnd.nextInt(5)] + ch[0] - ch[0] % 12 + if (rnd.nextBoolean()) 12 else 0
                b.tone(note(semi), t0 + p * chordLen / plucks + rnd.nextDouble(0.0, 0.2), 1.6, 0.07, decay = 3.0)
            }
        }
        // Überhang des letzten Akkords an den Anfang falten -> nahtlose Schleife
        b.lowpass(0.35)
        val n = b.d.size
        val k = (0.37 * RATE).toInt()
        val out = b.d.copyOf()
        repeat(2) { for (i in 0 until n) out[i] += (out[(i - k + n) % n] * 0.33f) }
        System.arraycopy(out, 0, b.d, 0, n)
        b.normalize(0.7)
        return b.wav()
    }

    fun toWav(d: FloatArray): ByteArray {
        val bos = ByteArrayOutputStream(44 + d.size * 2)
        val out = DataOutputStream(bos)
        fun le32(v: Int) { out.write(v and 0xFF); out.write(v shr 8 and 0xFF); out.write(v shr 16 and 0xFF); out.write(v shr 24 and 0xFF) }
        fun le16(v: Int) { out.write(v and 0xFF); out.write(v shr 8 and 0xFF) }
        out.writeBytes("RIFF"); le32(36 + d.size * 2); out.writeBytes("WAVE")
        out.writeBytes("fmt "); le32(16); le16(1); le16(1); le32(RATE); le32(RATE * 2); le16(2); le16(16)
        out.writeBytes("data"); le32(d.size * 2)
        for (x in d) le16((x.coerceIn(-1f, 1f) * 32767).toInt())
        out.flush()
        return bos.toByteArray()
    }
}
