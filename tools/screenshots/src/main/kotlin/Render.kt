import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import de.deepcontainer.core.*
import de.deepcontainer.ui.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.random.Random

object NoPlatform : Platform {
    override fun save(text: String, critical: Boolean) {}
    override fun play(sfx: Sfx) {}
    override fun vibrate(ms: Long, strong: Boolean) {}
    override fun music(on: Boolean, volume: Float, special: Boolean) {}
    override fun exportSave(text: String) {}
    override fun requestImport() {}
    override fun sfxVolume(v: Float, on: Boolean) {}
}

const val W = 2800
const val H = 1752
const val DENSITY = 2.2f

lateinit var out: File

fun shot(name: String, content: @Composable () -> Unit) {
    try {
        ImageComposeScene(W, H, Density(DENSITY)) { content() }.use { scene ->
            var t = 0L
            repeat(30) { scene.render(t); t += 100_000_000L }
            val img = scene.render(t)
            File(out, "$name.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
        println("ok $name")
    } catch (e: Throwable) {
        println("FEHLER $name: $e")
        e.printStackTrace()
    }
}

fun shotAt(name: String, seconds: Float, content: @Composable () -> Unit) {
    try {
        ImageComposeScene(W, H, Density(DENSITY)) { content() }.use { scene ->
            var t = 0L
            repeat((seconds * 20).toInt()) { scene.render(t); t += 50_000_000L }
            File(out, "$name.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
        println("ok $name")
    } catch (e: Throwable) {
        println("FEHLER $name: $e")
        e.printStackTrace()
    }
}

fun midGameState(): GameEngine {
    val st = GameState()
    val e = GameEngine(st, Random(5), { 1_700_000_000_000L }, { 15 })
    st.credits = 5e6
    repeat(500) { e.open("basic"); e.sellAllTray() }
    st.credits = 5e8
    e.unlockContainer("lost"); e.unlockContainer("tech")
    repeat(300) { e.open("lost"); e.open("tech"); e.sellAllTray() }
    st.level = maxOf(st.level, 12); st.skillPoints = 8
    for (s in Skills.all.filter { it.requires.isEmpty() }) e.unlockSkill(s.id)
    repeat(6) { e.open("tech") }
    for (it in st.tray.toList().take(3)) e.keep(it.uid)
    for (r in Research.all.take(6)) { st.researchDone += r.id }
    Research.all.drop(6).firstOrNull { e.researchBlocker(it.id) == null }?.let { e.startResearch(it.id) }
    st.credits = 1.234e7
    st.stats.creditHistory = MutableList(60) { 1e5 * (1 + it * it * 0.3) }
    st.stats.discoveryHistory = MutableList(60) { it * 2 }
    e.invalidate()
    e.events.clear()
    return e
}

fun main(args: Array<String>) {
    out = File(args.getOrElse(0) { "shots" }).apply { mkdirs() }
    out.listFiles()?.forEach { it.delete() }

    val fresh = GameController(GameEngine(GameState()), NoPlatform)
    shot("00_start") { DeepContainerApp(fresh, showIntro = false) }

    val e = midGameState()
    val c = GameController(e, NoPlatform)
    for (tab in Tab.entries) {
        c.tab = tab
        if (tab == Tab.MACHINES) c.focusMachine = "terminal"
        shot("${tab.ordinal + 1}_${tab.name.lowercase()}") { DeepContainerApp(c, showIntro = false) }
    }
    c.tab = Tab.COLLECTION
    c.detailItem = e.state.discovered.keys.firstOrNull { Items.byId[it]?.rarity == Rarity.RARE } ?: e.state.discovered.keys.first()
    shot("10_detail") { DeepContainerApp(c, showIntro = false) }
    c.detailItem = null
    c.settingsOpen = true
    shot("11_settings") { DeepContainerApp(c, showIntro = false) }
    c.settingsOpen = false
    c.tab = Tab.WORKSHOP
    c.overlays += Overlay.LevelUp(13, listOf("+1 Skillpunkt", "Neue Forschung verfügbar"))
    shot("12_levelup") { DeepContainerApp(c, showIntro = false) }
    c.overlays.clear()
    c.overlays += Overlay.Secret(Items.secrets.first())
    shot("13_secret") { DeepContainerApp(c, showIntro = false) }
    c.overlays.clear()

    // Galerie: je Seltenheit Beispiele, mit und ohne Modifikatoren
    shot("14_gallery") {
        CompositionLocalProvider(LocalGame provides c) {
            DeepTheme {
                Column(Modifier.fillMaxSize().background(Pal.bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (r in Rarity.entries) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(r.label, style = Type.h3, modifier = Modifier.width(120.dp))
                            val items = Items.regular.filter { it.rarity == r }.shuffled(Random(r.ordinal)).take(6)
                            for ((i, it) in items.withIndex()) {
                                val mods = when (i) { 0, 1 -> emptyList(); 2 -> listOf(Modifiers.all[r.ordinal % Modifiers.all.size].id); 3 -> listOf(Modifiers.all[(r.ordinal * 3 + 5) % Modifiers.all.size].id); else -> listOf(Modifiers.all[(r.ordinal * 7 + i) % Modifiers.all.size].id, Modifiers.all[(r.ordinal * 5 + i * 3) % Modifiers.all.size].id) }
                                ItemArt(it, mods, 84.dp)
                            }
                        }
                    }
                }
            }
        }
    }
    // Alle Maschinen freigeschaltet
    run {
        val me = midGameState()
        for (r in Research.all) if (r.flags.any { it.startsWith("m_") }) me.state.researchDone += r.id
        for (m in Machines.all) for (u in m.upgrades) me.state.m(m.id).upgrades[u.id] = 1
        me.invalidate()
        me.loadOpener("lost", 8)
        me.state.inventory.firstOrNull()?.let { me.startAppraisal(it.uid) }
        repeat(30) { me.tick(1.0) }
        me.events.clear()
        val mc = GameController(me, NoPlatform)
        mc.tab = Tab.MACHINES
        for (m in Machines.all) {
            mc.focusMachine = m.id
            shot("16_maschine_${m.id}") { DeepContainerApp(mc, showIntro = false) }
        }
        mc.tab = Tab.STATS
        mc.statsPage = 1
        shot("17_statistik_diagramme") { DeepContainerApp(mc, showIntro = false) }
        mc.statsPage = 2
        shot("17_statistik_erfolge") { DeepContainerApp(mc, showIntro = false) }
        // Evolutionen: Drucker und Automatik
        me.state.skills += listOf("mefficiency", "mexpansion", "improvedprod", "printer", "automation", "autorefill", "autocalib", "autoresearch")
        me.state.credits = 1e9
        me.invalidate()
        me.startPrint("lost")
        me.events.clear()
        mc.tab = Tab.MACHINES
        mc.focusMachine = "duplicator"
        shot("18_drucker") { DeepContainerApp(mc, showIntro = false) }
        mc.tab = Tab.WORKSHOP
        shot("19_werkstatt_leiste") { DeepContainerApp(mc, showIntro = false) }
        me.state.skillPoints = 6
        me.state.level = 14
        mc.tab = Tab.SKILLS
        mc.focusSkill = "printer2"
        shot("20_skilltree") { DeepContainerApp(mc, showIntro = false) }
        me.state.prestige.crystals = 40
        me.state.prestige.upgrades["p_luck"] = 2
        me.state.prestige.upgrades["p_sell"] = 1
        me.state.stats.creditsEarned = 5e8
        me.invalidate()
        mc.tab = Tab.PRESTIGE
        shot("21_aufstieg") { DeepContainerApp(mc, showIntro = false) }
        me.state.prestige.level = 2
        me.invalidate()
        mc.tab = Tab.WORKSHOP
        shot("22_design_stufe2") { DeepContainerApp(mc, showIntro = false) }
        mc.changelogOpen = true
        shot("23_was_ist_neu") { DeepContainerApp(mc, showIntro = false) }
        mc.changelogOpen = false
        mc.slotsOpen = true
        shot("24_spielstaende") { DeepContainerApp(mc, showIntro = false) }
        mc.slotsOpen = false
        // Update 4: Geschichte, Vorfälle, Ende
        for (id in listOf("c_welcome", "c_hatch", "c_sign1")) me.state.story.notes[id] = 1_700_000_000_000L
        me.state.story.notes["s_prestige"] = 1L
        me.events.clear(); mc.overlays.clear()
        mc.overlays += Overlay.Cutscene(Story.byId.getValue("c_sign1"))
        shotAt("25_zwischensequenz", 3f) { DeepContainerApp(mc, showIntro = false) }
        shotAt("25_zwischensequenz_fertig", 9f) { DeepContainerApp(mc, showIntro = false) }
        mc.overlays.clear()
        mc.notesOpen = true
        shot("26_notizbuch") { DeepContainerApp(mc, showIntro = false) }
        mc.notesOpen = false
        mc.overlays.clear()
        me.startIncident(IncidentKind.GOLDEN)
        mc.soldTicker(48_250.0, 7)
        shot("27_vorfall_und_einnahmen") { DeepContainerApp(mc, showIntro = false) }
        me.claimIncident()
        me.startIncident(IncidentKind.DEALER) ?: me.startIncident(IncidentKind.LUCKY)
        mc.overlays.clear()
        shot("27_vorfall2") { DeepContainerApp(mc, showIntro = false) }
        me.events.clear(); mc.changed(false); mc.overlays.clear()
        mc.overlays += Overlay.Completion(false)
        for (sec in listOf(2.5f, 5f, 10f, 15.5f, 20f)) shotAt("28_ende_${(sec * 10).toInt()}", sec) { DeepContainerApp(mc, showIntro = false) }
        mc.overlays.clear()
        mc.overlays += Overlay.Completion(true)
        shotAt("29_wahres_ende", 20f) { DeepContainerApp(mc, showIntro = false) }
        mc.overlays.clear()
        mc.overlays += Overlay.Cutscene(Story.byId.getValue("c_sign4"))
        shotAt("30_terminal", 9f) { DeepContainerApp(mc, showIntro = false) }
        mc.overlays.clear()
        mc.settingsOpen = true
        shot("31_zweite_klappe") { DeepContainerApp(mc, showIntro = false) }
        mc.settingsOpen = false
    }

    // Öffnungsanimation: Tippen auf OPEN, Bilder aus mehreren Phasen
    class FixedRng(val v: Int) : Random() { override fun nextBits(bitCount: Int) = if (v == 0) 0 else (-1 ushr (32 - bitCount)) }
    for ((tag, rng) in listOf("hoch" to FixedRng(1), "niedrig" to FixedRng(0))) {
        val base = midGameState()
        base.state.selected = "lost"
        val ce = GameController(GameEngine(base.state, rng, { 1_700_000_000_000L }, { 15 }), NoPlatform)
        try {
            ImageComposeScene(W, H, Density(DENSITY)) { DeepContainerApp(ce, showIntro = false) }.use { scene ->
                var t = 0L
                val step = 50_000_000L
                repeat(20) { scene.render(t); t += step }
                val p = Offset(W * 0.6f, H * 0.749f)
                scene.sendPointerEvent(PointerEventType.Press, p)
                scene.render(t); t += step
                scene.sendPointerEvent(PointerEventType.Release, p)
                val t0 = t
                for (ms in listOf(400, 1300, 1900, 2600, 5000)) {
                    while (t < t0 + ms * 1_000_000L) { scene.render(t); t += step }
                    File(out, "15_oeffnen_${tag}_$ms.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
                }
            }
            println("ok oeffnen $tag")
        } catch (e: Throwable) { println("FEHLER oeffnen $tag: $e"); e.printStackTrace() }
    }
    println("fertig")
}
