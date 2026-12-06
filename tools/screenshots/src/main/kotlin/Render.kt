import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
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
    println("fertig")
}
