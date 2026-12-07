package de.deepcontainer.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun DeepContainerApp(controller: GameController, showIntro: Boolean = true) {
    controller.revision
    val look = lookFor(controller.state.prestige.level)
    CompositionLocalProvider(LocalGame provides controller, LocalLook provides look) {
        DeepTheme {
            var intro by remember { mutableStateOf(showIntro) }
            Box(Modifier.fillMaxSize().background(Pal.bg).background(Brush.radialGradient(listOf(look.accent.copy(alpha = if (look.level > 0) 0.10f else 0.04f), look.bg, Pal.bg), radius = 2600f))) {
                Column(Modifier.fillMaxSize()) {
                    TopBar()
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        val g = LocalGame.current
                        AnimatedContent(
                            targetState = g.tab,
                            transitionSpec = {
                                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                                (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { it / 12 * dir }) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { -it / 12 * dir })
                            },
                            label = "tabs",
                        ) { tab ->
                            when (tab) {
                                Tab.WORKSHOP -> WorkshopScreen()
                                Tab.CONTAINERS -> ContainersScreen()
                                Tab.COLLECTION -> CollectionScreen()
                                Tab.SKILLS -> SkillTreeScreen()
                                Tab.MACHINES -> MachinesScreen()
                                Tab.RESEARCH -> ResearchScreen()
                                Tab.PRESTIGE -> PrestigeScreen()
                                Tab.STATS -> StatsScreen()
                            }
                        }
                    }
                    BottomNav()
                }
                Toasts(Modifier.align(Alignment.TopEnd).padding(top = 76.dp, end = 16.dp))
                OverlayHost()
                ItemDetailHost()
                if (LocalGame.current.settingsOpen) SettingsDialog()
                if (LocalGame.current.slotsOpen) SlotsDialog()
                if (LocalGame.current.changelogOpen && !intro) ChangelogDialog()
                GlitchLayer()
                AnimatedVisibility(intro, exit = fadeOut(tween(700))) { Intro { intro = false } }
            }
        }
    }
}

@Composable
private fun TopBar() {
    val g = game()
    val e = g.engine
    val s = e.state
    val shown = rememberCountUp(s.credits)
    val look = LocalLook.current
    Row(
        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(lerpColor(Color(0xFF111A2A), look.bg, 0.6f), lerpColor(Color(0xFF0C121E), look.bg, 0.7f))))
            .border(1.dp, look.accent.copy(alpha = if (look.level > 0) 0.25f else 0.08f)).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(170.dp)) {
            Text("THE DEEP CONTAINER", style = Type.h3.copy(letterSpacing = 2.sp, fontSize = 13.sp, color = if (look.level > 0) look.accent else Pal.teal))
            if (look.level > 0) Text("💎 Aufstieg ${look.level} · ${look.name}", style = Type.tiny.copy(color = look.accent), modifier = Modifier.clickable { g.tab = Tab.PRESTIGE })
            else Text("There is always something deeper.", style = Type.tiny)
        }
        // Credits (Mehrfach-Antippen: Geheimnis)
        Row(
            Modifier.clip(R12).background(Color(0x14FBBF24)).border(1.dp, Color(0x33FBBF24), R12)
                .clickable(remember { MutableInteractionSource() }, null) {
                    if (e.tapCredits()) { g.glitchUntil = System.currentTimeMillis() + 1600; g.play(Sfx.GLITCH); g.buzz(200, true) }
                    g.changed(false)
                }
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("◈", color = Pal.gold, fontSize = 20.sp)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(Fmt.num(shown), style = Type.num.copy(color = Pal.gold))
                Text("Credits", style = Type.tiny)
            }
        }
        Spacer(Modifier.width(14.dp))
        // Level
        Column(Modifier.width(190.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Level ${s.level}", style = Type.h3)
                if (s.skillPoints > 0) Pill("${s.skillPoints} SP", Pal.violet, Modifier.padding(start = 8.dp).clickable { g.tab = Tab.SKILLS })
            }
            Bar((s.xp / e.xpForLevel(s.level)).toFloat(), Modifier.fillMaxWidth().padding(top = 4.dp), color = Pal.violet, height = 6.dp)
            Text("${Fmt.num(s.xp)} / ${Fmt.num(e.xpForLevel(s.level))} EP", style = Type.tiny)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.width(190.dp).clickable { g.tab = Tab.COLLECTION }) {
            Text("Sammlung ${e.discoveredRegularCount()} / ${Items.regular.size}", style = Type.h3)
            Bar(e.collectionProgress().toFloat(), Modifier.fillMaxWidth().padding(top = 4.dp), color = Pal.teal, height = 6.dp)
            Text(Fmt.pct(e.collectionProgress()) + if (e.claimableMilestones().isNotEmpty()) " · Belohnung bereit!" else "", style = Type.tiny.copy(color = if (e.claimableMilestones().isNotEmpty()) Pal.gold else Pal.faint))
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            for (f in FragmentType.entries) {
                val n = s.frag(f)
                if (n > 0) Pill("${f.icon} ${Fmt.num(n.toDouble())}", c(f.color))
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.size(48.dp).clip(R12).background(Color(0x14FFFFFF)).clickable { g.settingsOpen = true; g.play(Sfx.CLICK) }, contentAlignment = Alignment.Center) {
            Text("⚙️", fontSize = 22.sp)
        }
    }
}

fun lerpColor(a: Color, b: Color, f: Float) = androidx.compose.ui.graphics.lerp(a, b, f)

/** Zählt Credits sichtbar hoch/runter. */
@Composable
fun rememberCountUp(target: Double): Double {
    var shown by remember { mutableDoubleStateOf(target) }
    LaunchedEffect(target) {
        val from = shown
        val start = withFrameNanos { it }
        while (true) {
            val done = withFrameNanos { now ->
                val p = ((now - start) / 450_000_000.0).coerceIn(0.0, 1.0)
                val eased = 1 - (1 - p) * (1 - p)
                shown = from + (target - from) * eased
                p >= 1.0
            }
            if (done) break
        }
        shown = target
    }
    return shown
}

@Composable
private fun BottomNav() {
    val g = game()
    val e = g.engine
    val look = LocalLook.current
    Row(
        Modifier.fillMaxWidth().background(lerpColor(Color(0xFF0C121E), look.bg, 0.7f)).border(1.dp, look.accent.copy(alpha = if (look.level > 0) 0.2f else 0.08f)).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (t in Tab.entries) {
            val sel = g.tab == t
            val badge = when (t) {
                Tab.SKILLS -> if (e.state.skillPoints > 0) "${e.state.skillPoints}" else null
                Tab.RESEARCH -> e.state.researchActive.count { it.remaining <= 0 }.takeIf { it > 0 }?.toString()
                Tab.COLLECTION -> if (e.claimableMilestones().isNotEmpty()) "!" else null
                Tab.WORKSHOP -> e.state.tray.size.takeIf { it > 0 }?.toString()
                Tab.PRESTIGE -> when {
                    PrestigeTree.all.any { e.prestigeBuyBlocker(it.id) == null } -> "💎"
                    e.prestigeBlocker() == null -> "!"
                    else -> null
                }
                else -> null
            }
            val accent = if (look.level > 0) look.accent else Pal.cyan
            val bg by animateColorAsState(if (sel) accent.copy(alpha = 0.16f) else Color.Transparent, label = "nav")
            Box(
                Modifier.weight(1f).height(60.dp).clip(R12).background(bg)
                    .border(1.dp, if (sel) accent.copy(alpha = 0.5f) else Color.Transparent, R12)
                    .clickable { if (g.tab != t) { g.tab = t; g.play(Sfx.WHOOSH) } },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t.icon, fontSize = if (sel) 22.sp else 19.sp)
                    Text(t.label, fontSize = 12.sp, color = if (sel) Color.White else Pal.dim, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                }
                if (badge != null) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).clip(R50).background(Pal.gold).padding(horizontal = 6.dp)) {
                    Text(badge, fontSize = 10.sp, color = Color(0xFF231700), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun Toasts(modifier: Modifier) {
    val g = LocalGame.current
    Column(modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
        for (t in g.toasts) key(t.id) {
            var visible by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { visible = true }
            AnimatedVisibility(visible, enter = slideInHorizontally { it / 2 } + fadeIn()) {
                val card = @Composable {
                    Glass(tint = Color(0xFF131C2C), border = c(t.color).copy(alpha = 0.6f), padding = 12.dp, opaque = true, onClick = { if (t.action != null) g.openToast(t) else g.toasts.remove(t) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t.icon, fontSize = if (t.big) 24.sp else 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(t.text, style = Type.small.copy(color = Pal.text, fontSize = if (t.big) 14.sp else 13.sp), modifier = Modifier.weight(1f, fill = false))
                            if (t.action != null) Text("  ›", style = Type.h3.copy(color = c(t.color)))
                        }
                    }
                }
                if (t.action is ToastAction.Item) NewAura(c(t.color), power = 0.7f, ring = 3.dp) { card() } else card()
            }
        }
    }
}

@Composable
private fun OverlayHost() {
    val g = game()
    val ov = g.overlays.firstOrNull() ?: return
    fun close() { g.overlays.remove(ov); g.applyAudioSettings() }
    Box(Modifier.fillMaxSize().background(Color(0xD905080F)).clickable(remember { MutableInteractionSource() }, null) {}, contentAlignment = Alignment.Center) {
        when (ov) {
            is Overlay.LevelUp -> Celebration("LEVEL ${ov.level}", "Spielerlevel aufgestiegen", Pal.violet, ov.rewards) { close() }
            is Overlay.Milestone -> Celebration("${ov.m.percent} %", "Sammlungsmeilenstein: ${ov.m.title}", Pal.teal, listOf(ov.m.reward)) { close() }
            is Overlay.Secret -> SecretReveal(ov.item) { close() }
            Overlay.Completion -> CompletionSequence { close() }
        }
    }
}

@Composable
private fun Celebration(big: String, title: String, color: Color, lines: List<String>, onClose: () -> Unit) {
    val t by rememberClock()
    val sc by animateFloatAsState(1f, spring(dampingRatio = 0.45f, stiffness = 200f), label = "cel")
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(520.dp)) {
            val cx = size.width / 2; val cy = size.height / 2
            for (i in 0 until 16) {
                val a = i * Math.PI.toFloat() / 8 + t * 0.3f
                drawLine(color.copy(alpha = 0.18f), Offset(cx, cy), Offset(cx + kotlin.math.cos(a) * size.width, cy + kotlin.math.sin(a) * size.width), 18f)
            }
            for (i in 0 until 40) {
                val a = i * 2.4f
                val r = (t * 120f + i * 37f) % (size.width / 2)
                drawCircle(color.copy(alpha = 1f - r / (size.width / 2)), 3f, Offset(cx + kotlin.math.cos(a) * r, cy + kotlin.math.sin(a) * r))
            }
        }
        Glass(Modifier.width(460.dp).graphicsLayer { scaleX = if (started) sc else 0.6f; scaleY = if (started) sc else 0.6f }, tint = Color(0xFF121B2B), border = color.copy(alpha = 0.7f), padding = 24.dp, opaque = true) {
            Text(big, style = Type.title.copy(fontSize = 44.sp, color = color), modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(title, style = Type.h2, modifier = Modifier.align(Alignment.CenterHorizontally), textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            for (l in lines) Text("✦ $l", style = Type.body.copy(color = Pal.text), modifier = Modifier.padding(vertical = 2.dp))
            Spacer(Modifier.height(16.dp))
            DButton("Weiter", Modifier.fillMaxWidth()) { onClose() }
        }
    }
}

@Composable
private fun SecretReveal(item: ItemDef, onClose: () -> Unit) {
    val t by rememberClock()
    Glass(Modifier.width(520.dp), tint = Color(0xFF0E0B16), border = Pal.gold.copy(alpha = 0.7f), padding = 24.dp, opaque = true) {
        val glitch = sin(t * 13f) > 0.7f
        Text(if (glitch) "G3H31MN1S" else "GEHEIMNIS ENTDECKT", style = Type.title.copy(color = Pal.gold, fontFamily = FontFamily.Monospace), modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemArt(item, if (item.id == "secret_error") listOf("glitch") else emptyList(), 140.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(item.name, style = Type.h2)
                RarityTag(item.rarity, Modifier.padding(vertical = 4.dp))
                Text(item.description, style = Type.small)
            }
        }
        Text("Geheime Gegenstände zählen zur Geheimsammlung, nicht zum regulären Album.", style = Type.tiny, modifier = Modifier.padding(top = 10.dp))
        DButton("Unglaublich", Modifier.fillMaxWidth().padding(top = 12.dp), kind = BtnKind.GOLD) { onClose() }
    }
}

@Composable
private fun CompletionSequence(onClose: () -> Unit) {
    val g = LocalGame.current
    val t by rememberClock()
    LaunchedEffect(Unit) { g.applyAudioSettings() }
    val lines = listOf(
        "Du hast mit einer einfachen Dose angefangen.",
        "Du hast ${Fmt.num(g.state.stats.totalOpens)} Container geöffnet.",
        "Du hast ${Items.regular.size} Dinge gefunden, die eigentlich niemand gesucht hat.",
        "Löffel. Socken. Sterne. Ein Stein mit Doktortitel.",
        "Das Album ist vollständig.",
        "Aber am Boden des letzten Containers…",
        "…ist noch etwas.",
        "THERE IS ALWAYS SOMETHING DEEPER.",
    )
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF0E2A33), Color(0xFF020409)))), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until 120) {
                val x = ((i * 97) % 1000) / 1000f * size.width
                val y = (((i * 53) % 1000) / 1000f * size.height + t * (10 + i % 30)) % size.height
                drawCircle(Color(0xFFCFFAFE).copy(alpha = 0.2f + 0.6f * ((i % 7) / 7f)), 1.5f + i % 3, Offset(x, size.height - y))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            lines.forEachIndexed { i, l ->
                val a = ((t - i * 2.2f) / 1.2f).coerceIn(0f, 1f)
                Text(l, style = Type.h2.copy(color = if (i == lines.lastIndex) Pal.teal else Pal.text, fontSize = if (i == lines.lastIndex) 28.sp else 20.sp, letterSpacing = if (i == lines.lastIndex) 3.sp else 0.sp), modifier = Modifier.graphicsLayer { alpha = a }.padding(6.dp))
            }
            if (t > lines.size * 2.2f) {
                Text("Titel freigeschaltet: »Hüter der Tiefe« · Geheimer Gegenstand in der Ablage", style = Type.small, modifier = Modifier.padding(top = 18.dp))
                DButton("Weiterspielen", Modifier.padding(top = 16.dp).width(260.dp)) { onClose() }
            }
        }
    }
}

@Composable
private fun GlitchLayer() {
    val g = LocalGame.current
    val until = g.glitchUntil
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) { while (System.currentTimeMillis() < until) { now = System.currentTimeMillis(); delay(40) }; now = System.currentTimeMillis() }
    if (now < until) {
        val t by rememberClock()
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0 until 14) {
                val y = ((i * 137 + (t * 900).toInt()) % size.height.toInt()).toFloat()
                drawRect(if (i % 2 == 0) Color(0x66F43F5E) else Color(0x6622D3EE), Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, 4f + (i % 5) * 6f))
            }
        }
        Text("ERR0R 0x000 · CREDIT_DISPLAY_OVERFLOW", color = Color(0xFFF43F5E), fontFamily = FontFamily.Monospace, fontSize = 22.sp, modifier = Modifier.fillMaxSize().wrapContentSize())
    }
}

@Composable
private fun Intro(onDone: () -> Unit) {
    val t by rememberClock()
    LaunchedEffect(Unit) { delay(2600); onDone() }
    Box(Modifier.fillMaxSize().background(Pal.bg).clickable(remember { MutableInteractionSource() }, null) { onDone() }, contentAlignment = Alignment.Center) {
        ContainerArt(Containers.all.first(), Modifier.size(260.dp), t, open = ((t - 1.0f) / 0.8f).coerceIn(0f, 1f), burst = ((t - 1.4f) / 0.6f).coerceIn(0f, 1f) * (1 - ((t - 2.0f) / 0.6f).coerceIn(0f, 1f)), burstColor = Pal.teal)
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("THE DEEP CONTAINER", style = Type.title.copy(fontSize = 36.sp, letterSpacing = 6.sp, color = Pal.text), modifier = Modifier.graphicsLayer { alpha = (t / 0.8f).coerceIn(0f, 1f) })
            Text("THERE IS ALWAYS SOMETHING DEEPER.", style = Type.small.copy(letterSpacing = 4.sp, color = Pal.teal), modifier = Modifier.graphicsLayer { alpha = ((t - 0.6f) / 0.8f).coerceIn(0f, 1f) })
        }
    }
}
