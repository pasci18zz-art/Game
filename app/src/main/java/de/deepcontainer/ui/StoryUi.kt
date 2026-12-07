package de.deepcontainer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PAPER = Color(0xFFF3E7C9)
private val INK = Color(0xFF2B2117)

/**
 * Zwischensequenz für einen Hinweis: Kinobalken, Zeile für Zeile getippter Text, leuchtendes Zeichen.
 * Schließen erst nach [ClueDef.minSeconds] – der Hinweis landet im Notizbuch.
 */
@Composable
fun CutsceneView(clue: ClueDef, onClose: () -> Unit) {
    val g = LocalGame.current
    val t by rememberClock()
    var skipTyping by remember { mutableStateOf(false) }
    val side = clue.chapter == 0
    val terminal = clue.id == "c_sign4"
    val accent = when {
        clue.sign != null -> Pal.gold
        side -> Pal.warm
        clue.chapter >= 4 -> Color(0xFFFF9F43)
        else -> Pal.teal
    }
    // Zeitplan der Zeilen (Schreibmaschine)
    val starts = remember(clue.id) {
        var acc = 1.4f
        clue.lines.map { l -> val s = acc; acc += 0.35f + l.length * 0.028f; s }
    }
    val textDone = starts.last() + 0.35f + clue.lines.last().length * 0.028f
    val elapsed = t
    val canClose = elapsed >= clue.minSeconds
    val bars = (t / 0.8f).coerceIn(0f, 1f)

    Box(
        Modifier.fillMaxSize().background(Color(0xF2030509)).clickable(remember { MutableInteractionSource() }, null) { skipTyping = true },
        contentAlignment = Alignment.Center,
    ) {
        // Hintergrund: Staub, Lichtkegel, Kinobalken
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.16f + 0.04f * sin(t * 1.3f)), Color.Transparent), Offset(w / 2, h * 0.42f), w * 0.45f), w * 0.45f, Offset(w / 2, h * 0.42f))
            for (i in 0 until 70) {
                val x = ((i * 131) % 1000) / 1000f * w + sin(t * 0.4f + i) * 18f
                val y = (((i * 71) % 1000) / 1000f * h - t * (6f + i % 9)).mod(h)
                drawCircle(accent.copy(alpha = 0.10f + 0.25f * ((i % 5) / 5f)), 1.2f + (i % 3), Offset(x, y))
            }
            val bh = h * 0.11f * bars
            drawRect(Color.Black, Offset.Zero, Size(w, bh))
            drawRect(Color.Black, Offset(0f, h - bh), Size(w, bh))
        }
        Column(Modifier.fillMaxWidth(0.62f), horizontalAlignment = Alignment.CenterHorizontally) {
            val headA = ((t - 0.4f) / 0.8f).coerceIn(0f, 1f)
            Text(
                if (side) "RANDNOTIZ GEFUNDEN" else Story.chapters.firstOrNull { it.first == clue.chapter }?.second?.uppercase() ?: "",
                style = Type.tiny.copy(color = accent, letterSpacing = 4.sp, fontSize = 12.sp),
                modifier = Modifier.graphicsLayer { alpha = headA },
            )
            Row(Modifier.padding(top = 6.dp).graphicsLayer { alpha = headA; translationY = (1 - headA) * 30f }, verticalAlignment = Alignment.CenterVertically) {
                Text(clue.icon, fontSize = 30.sp)
                Spacer(Modifier.width(10.dp))
                Text(clue.title, style = Type.title.copy(fontSize = 26.sp, color = Pal.text, shadow = Shadow(accent, blurRadius = 16f)))
            }
            Spacer(Modifier.height(18.dp))
            // Der Zettel
            val paperA = ((t - 0.9f) / 0.6f).coerceIn(0f, 1f)
            val tilt = if (terminal) 0f else -1.2f + 0.3f * sin(t * 0.7f)
            Box(
                Modifier.fillMaxWidth().graphicsLayer { alpha = paperA; rotationZ = tilt; scaleX = 0.9f + 0.1f * paperA; scaleY = 0.9f + 0.1f * paperA }
                    .clip(R12)
                    .background(if (terminal) Color(0xFF04110B) else PAPER)
                    .border(1.dp, if (terminal) Color(0x6634D399) else Color(0x55000000), R12)
                    .padding(horizontal = 26.dp, vertical = 20.dp),
            ) {
                Column {
                    clue.lines.forEachIndexed { i, line ->
                        val chars = if (skipTyping) line.length else (((t - starts[i]) / 0.028f).toInt()).coerceIn(0, line.length)
                        if (chars > 0 || skipTyping) {
                            val shown = line.take(chars)
                            val cursor = if (!skipTyping && chars < line.length && sin(t * 18f) > 0) "▌" else ""
                            Text(
                                shown + cursor,
                                style = if (terminal) Type.body.copy(color = Color(0xFF34D399), fontFamily = FontFamily.Monospace, fontSize = 15.sp)
                                else Type.body.copy(color = INK, fontSize = 16.sp, fontStyle = if (line.startsWith("»") || line.startsWith("–")) FontStyle.Italic else FontStyle.Normal, lineHeight = 22.sp),
                                modifier = Modifier.padding(vertical = 3.dp),
                            )
                        }
                    }
                }
            }
            // Zeichen
            if (clue.sign != null) {
                val sa = ((t - textDone) / 0.6f).coerceIn(0f, 1f)
                val pulse = 1f + 0.08f * sin(t * 4f)
                Box(Modifier.padding(top = 18.dp).size(110.dp).graphicsLayer { alpha = if (skipTyping) 1f else sa; scaleX = pulse * (0.4f + 0.6f * sa); scaleY = pulse * (0.4f + 0.6f * sa) }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Brush.radialGradient(listOf(Pal.gold.copy(alpha = 0.45f), Color.Transparent)), size.minDimension / 2)
                        for (k in 0 until 12) {
                            val a = k * PI.toFloat() / 6 + t * 0.6f
                            drawLine(Pal.gold.copy(alpha = 0.3f), center, Offset(center.x + cos(a) * size.width * 0.5f, center.y + sin(a) * size.width * 0.5f), 3f)
                        }
                    }
                    Text(clue.sign, fontSize = 54.sp, color = Color.White, fontWeight = FontWeight.Bold, style = Type.title.copy(shadow = Shadow(Pal.gold, blurRadius = 24f)))
                }
                Text("ZEICHEN ${Story.SIGNS.indexOf(clue.sign) + 1} VON 4", style = Type.tiny.copy(color = Pal.gold, letterSpacing = 3.sp))
            }
            if (clue.reward != null && (elapsed > textDone || skipTyping)) {
                Pill("✦ ${clue.reward}", Pal.gold, Modifier.padding(top = 12.dp))
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📓 Im Notizbuch gespeichert", style = Type.small.copy(color = Pal.dim))
                Spacer(Modifier.width(16.dp))
                if (canClose) DButton("Weiter", Modifier.width(200.dp), kind = BtnKind.GOLD) { onClose() }
                else {
                    val left = (clue.minSeconds - elapsed).coerceAtLeast(0f)
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(Color(0x22FFFFFF), size.minDimension / 2 - 3f, style = Stroke(5f))
                            drawArc(accent, -90f, 360f * (elapsed / clue.minSeconds).coerceIn(0f, 1f), false, Offset(3f, 3f), Size(size.width - 6f, size.height - 6f), style = Stroke(5f))
                        }
                        Text("${kotlin.math.ceil(left).toInt()}", style = Type.h3.copy(color = accent))
                    }
                }
            }
            if (!canClose) Text("In Ruhe lesen – gleich geht's weiter.", style = Type.tiny, modifier = Modifier.padding(top = 6.dp))
        }
    }
    LaunchedEffect(Unit) { g.buzz(30) }
}

/** Notizbuch: alle gefundenen Hinweise, nach Kapiteln, mit der aktuellen Spur. */
@Composable
fun NotebookDialog() {
    val g = game()
    val e = g.engine
    val notes = e.state.story.notes
    LaunchedEffect(Unit) { e.markNotesSeen(); g.changed(false) }
    var selected by remember { mutableStateOf(Story.main.lastOrNull { it.id in notes }?.id ?: Story.side.firstOrNull { it.id in notes }?.id) }
    Box(
        Modifier.fillMaxSize().background(Color(0xCC05080D)).clickable(remember { MutableInteractionSource() }, null) { g.notesOpen = false },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.fillMaxWidth(0.82f).fillMaxHeight(0.88f).clip(R20).background(Color(0xFF1B1510)).border(1.dp, Color(0x66D6B98C), R20)
                .clickable(remember { MutableInteractionSource() }, null) {}.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Inhaltsverzeichnis
            Column(Modifier.width(330.dp).fillMaxHeight().verticalScroll(rememberScrollState())) {
                Text("📓 NOTIZBUCH", style = Type.title.copy(color = Color(0xFFE8D2A6), letterSpacing = 3.sp))
                Text("${notes.size} Notizen gefunden", style = Type.small)
                // Zeichen
                Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val ids = listOf("c_sign1", "c_sign2", "c_sign3", "c_sign4")
                    for ((i, id) in ids.withIndex()) {
                        val has = id in notes
                        Box(Modifier.size(54.dp).clip(R12).background(if (has) Color(0x33FBBF24) else Color(0x14FFFFFF)).border(1.dp, if (has) Pal.gold.copy(alpha = 0.6f) else Pal.stroke, R12), contentAlignment = Alignment.Center) {
                            Text(if (has) Story.SIGNS[i] else "?", fontSize = 24.sp, color = if (has) Pal.gold else Pal.faint, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                // Aktuelle Spur
                val current = Story.main.lastOrNull { it.id in notes }
                val trail = when {
                    current == null -> "Noch keine Spur. Öffne ein paar Container – irgendwo in der Werkstatt liegt ein Zettel."
                    current.id == "c_ground" -> "Die Geschichte ist erzählt. Oder fängt sie gerade erst an?"
                    else -> current.next
                }
                if (trail != null) Glass(Modifier.fillMaxWidth(), tint = Color(0xFF241B12), border = Color(0x55FBBF24), padding = 10.dp) {
                    Text("🔎 AKTUELLE SPUR", style = Type.tiny.copy(color = Pal.gold, letterSpacing = 2.sp))
                    Text(trail, style = Type.small.copy(color = Color(0xFFE8D2A6)), modifier = Modifier.padding(top = 4.dp))
                }
                for ((ch, name) in Story.chapters.drop(1) + Story.chapters.take(1)) {
                    val list = Story.all.filter { it.chapter == ch }
                    if (ch == 0 && list.none { it.id in notes }) continue
                    Text(name, style = Type.h3.copy(color = Color(0xFFD6B98C)), modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
                    for (c in list) {
                        val has = c.id in notes
                        if (!has && ch == 0) continue
                        val sel = selected == c.id
                        Row(
                            Modifier.fillMaxWidth().clip(R12).background(if (sel) Color(0x22FBBF24) else Color.Transparent)
                                .clickable(enabled = has) { selected = c.id; g.play(Sfx.TAP) }.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (has) c.icon else "🔒", fontSize = 16.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(if (has) c.title else "???", style = Type.body.copy(color = if (has) Color(0xFFE8D2A6) else Pal.faint))
                            if (has && c.sign != null) Text("  ${c.sign}", style = Type.body.copy(color = Pal.gold))
                        }
                    }
                }
            }
            // Seite
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    DButton("Schließen", kind = BtnKind.GHOST, height = 40.dp) { g.notesOpen = false }
                }
                val c = selected?.let { Story.byId[it] }
                Box(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp).clip(R16).background(PAPER).padding(28.dp),
                ) {
                    if (c == null) Text("Leere Seiten. Noch.", style = Type.body.copy(color = INK, fontStyle = FontStyle.Italic))
                    else Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text("${c.icon}  ${c.title}", style = Type.title.copy(color = INK))
                        notes[c.id]?.let { Text("gefunden am " + java.text.SimpleDateFormat("dd.MM.yyyy, HH:mm", java.util.Locale.GERMANY).format(java.util.Date(it)), style = Type.small.copy(color = INK.copy(alpha = 0.6f))) }
                        Spacer(Modifier.height(14.dp))
                        for (l in c.lines) Text(l, style = Type.body.copy(color = INK, fontSize = 16.sp, lineHeight = 23.sp, fontStyle = if (l.startsWith("»") || l.startsWith("–")) FontStyle.Italic else FontStyle.Normal), modifier = Modifier.padding(vertical = 3.dp))
                        if (c.sign != null) Text(c.sign, fontSize = 48.sp, color = Color(0xFF8A5A00), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                        if (c.reward != null) Text("✦ ${c.reward}", style = Type.body.copy(color = Color(0xFF8A5A00), fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }
        }
    }
}

/** Banner für Vorfälle (oben mittig, überall sichtbar). */
@Composable
fun IncidentBanner(modifier: Modifier) {
    val g = gameTicking()
    val inc = g.engine.incident
    val t by rememberClock(inc != null)
    AnimatedVisibility(inc != null, modifier, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
        val i = inc ?: return@AnimatedVisibility
        val col = c(i.kind.color)
        val wobble = if (i.kind == IncidentKind.SIGNAL) sin(t * 40f) * 3f else 0f
        val glow = 0.5f + 0.5f * sin(t * 5f)
        Row(
            Modifier.widthIn(max = 640.dp).graphicsLayer { translationX = wobble }.clip(R16)
                .background(Brush.horizontalGradient(listOf(Color(0xFF131C2C), col.copy(alpha = 0.25f), Color(0xFF131C2C))))
                .border(2.dp, col.copy(alpha = 0.5f + 0.4f * glow), R16)
                .then(if (i.kind.tap) Modifier.clickable { g.claimIncident() } else Modifier)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(i.kind.icon, fontSize = 30.sp, modifier = Modifier.graphicsLayer { val s = 1f + 0.12f * glow; scaleX = s; scaleY = s; rotationZ = if (i.kind == IncidentKind.DELIVERY) sin(t * 9f) * 8f else 0f })
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f, fill = false)) {
                Text(i.kind.title, style = Type.h3.copy(color = col))
                Text(i.text, style = Type.small.copy(color = Pal.text))
                Bar((i.left / i.total).toFloat(), Modifier.width(260.dp).padding(top = 5.dp), color = col, height = 4.dp)
            }
            if (i.kind.tap) {
                Spacer(Modifier.width(12.dp))
                Box(Modifier.clip(R12).background(col).padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(if (i.kind == IncidentKind.DEALER) "Annehmen" else "Tippen!", color = Color(0xFF0B0F17), fontWeight = FontWeight.Bold)
                }
            } else Text("  ${kotlin.math.ceil(i.left).toInt()} s", style = Type.h3.copy(color = col))
        }
    }
}

/** Zweite Klappe (Einstellungen): vier Zeichen eingeben. */
@Composable
fun SignsInput() {
    val g = game()
    val e = g.engine
    var seq by remember { mutableStateOf(listOf<String>()) }
    var reply by remember { mutableStateOf<String?>(null) }
    if (e.hasNote("c_lantern")) {
        Text("Die zweite Klappe steht offen. 🏮 Die Laterne leuchtet (+10 % Glück).", style = Type.small.copy(color = Pal.gold))
        return
    }
    Text("Unter der ersten Klappe: eine zweite. Vier leere Felder.", style = Type.small)
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until 4) Box(Modifier.size(48.dp).clip(R12).background(Color(0x14FFFFFF)).border(1.dp, if (i < seq.size) Pal.gold else Pal.stroke, R12), contentAlignment = Alignment.Center) {
            Text(seq.getOrNull(i) ?: "", fontSize = 24.sp, color = Pal.gold, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        for (s in Story.ALL_SIGNS) DButton(s, kind = BtnKind.SECONDARY, height = 48.dp, modifier = Modifier.width(56.dp), enabled = seq.size < 4) {
            g.play(Sfx.TAP)
            seq = seq + s
            if (seq.size == 4) {
                val (ok, msg) = e.enterSigns(seq)
                reply = msg
                if (ok) { g.play(Sfx.SECRET); g.settingsOpen = false } else { g.play(Sfx.ERROR); g.buzz(80) }
                seq = emptyList()
                g.changed()
            }
        }
        DButton("⌫", kind = BtnKind.GHOST, height = 48.dp, enabled = seq.isNotEmpty()) { seq = seq.dropLast(1) }
    }
    reply?.let { Text(it, style = Type.small.copy(color = Pal.warm, fontStyle = FontStyle.Italic)) }
}

/**
 * Abschlusssequenz (100 %) und wahres Ende: Container kreisen ein und springen auf, Abstieg durch den Tunnel,
 * Logo, Bilanz. Beim normalen Ende ein Hinweis aufs Notizbuch.
 */
@Composable
fun CompletionSequence(trueEnding: Boolean, onClose: () -> Unit) {
    val g = LocalGame.current
    val t by rememberClock()
    LaunchedEffect(Unit) { g.applyAudioSettings(); g.play(Sfx.REVEAL7); g.buzz(200, true) }
    val st = g.state.stats
    var skip by remember { mutableStateOf(false) }
    val time = if (skip) maxOf(t, 19f) else t
    val lines = if (trueEnding) listOf(
        "Du bist am Grund angekommen.",
        "Die Werkstatt unten ist deine eigene.",
        "Der Zettel war von dir. Für dich.",
        "Jemand wird ihn finden. Vielleicht wieder du.",
    ) else listOf(
        "Du hast mit einer einfachen Dose angefangen.",
        "${Fmt.num(st.totalOpens)} Container später…",
        "Löffel. Socken. Sterne. Ein Stein mit Doktortitel.",
        "Das Album ist vollständig.",
    )
    val accent = if (trueEnding) Color(0xFFFF9F43) else Pal.teal
    Box(Modifier.fillMaxSize().background(Color(0xFF020409)).clickable(remember { MutableInteractionSource() }, null) { if (t > 3f) skip = true }, contentAlignment = Alignment.Center) {
        // Phase 1+2: Container-Ring, Phase 3: Tunnel, Phase 4: Blitz
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val cx = w / 2; val cy = h / 2
            // Sterne
            for (i in 0 until 160) {
                val a = (i * 2.399f)
                val speed = if (time in 8f..14f) 3.5f else 0.25f
                val r = ((i * 37f + time * 60f * speed) % (w * 0.8f))
                val al = (r / (w * 0.8f)).coerceIn(0f, 1f)
                drawCircle(Color(0xFFCFFAFE).copy(alpha = 0.15f + 0.6f * al), 1f + 2f * al, Offset(cx + cos(a) * r, cy + sin(a) * r * 0.7f))
            }
            // Tunnel (Abstieg)
            if (time in 7.5f..15f) {
                val p = ((time - 7.5f) / 7.5f)
                for (k in 0 until 14) {
                    val z = ((k / 14f + time * 0.5f) % 1f)
                    val rr = z * z * w * 0.9f
                    val col = lerpColor(accent, Color(0xFFA78BFA), k / 14f)
                    drawCircle(col.copy(alpha = (0.5f * z) * (1f - ((p - 0.85f) / 0.15f).coerceIn(0f, 1f))), rr, Offset(cx, cy), style = Stroke(2f + 10f * z))
                }
            }
            // Blitz
            if (time in 14.5f..16.5f) {
                val f = 1f - kotlin.math.abs(time - 15f) / 1.5f
                drawRect(Color.White.copy(alpha = f.coerceIn(0f, 1f) * 0.9f))
            }
            // Lichtstrahlen hinter dem Logo
            if (time > 15f) {
                for (k in 0 until 18) {
                    val a = k * PI.toFloat() / 9 + time * 0.15f
                    drawLine(accent.copy(alpha = 0.10f), Offset(cx, cy), Offset(cx + cos(a) * w, cy + sin(a) * w), 30f)
                }
            }
        }
        // Container kreisen ein und öffnen sich
        if (time < 8.5f) {
            val ringA = (1f - ((time - 7.5f) / 1f).coerceIn(0f, 1f))
            for ((i, def) in Containers.all.withIndex()) {
                val n = Containers.all.size
                val fly = ((time - 0.3f - i * 0.25f) / 1.2f).coerceIn(0f, 1f)
                val ease = 1 - (1 - fly) * (1 - fly) * (1 - fly)
                val ang = i * 2 * PI.toFloat() / n + time * 0.35f
                val rad = 300f * (2.6f - 1.6f * ease) * (0.3f + 0.7f * ringA)
                val openP = ((time - 3.0f - i * 0.4f) / 0.5f).coerceIn(0f, 1f)
                val burst = if (openP > 0f) (1f - ((time - 3.5f - i * 0.4f) / 0.8f).coerceIn(0f, 1f)) else 0f
                ContainerArt(
                    def,
                    Modifier.size(130.dp).graphicsLayer {
                        translationX = cos(ang) * rad; translationY = sin(ang) * rad * 0.55f
                        alpha = ease * ringA; val s = 0.6f + 0.4f * ease; scaleX = s; scaleY = s
                    },
                    time, open = openP, shake = if (openP == 0f && time > 2.5f) 0.5f else 0f, burst = burst, burstColor = c(def.accent),
                )
            }
        }
        // Texte
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 90.dp)) {
            lines.forEachIndexed { i, l ->
                val start = 1.5f + i * 3.0f
                val a = (((time - start) / 0.6f).coerceIn(0f, 1f)) * (1f - ((time - start - 2.6f) / 0.5f).coerceIn(0f, 1f))
                if (a > 0f && time < 14f) {
                    val chars = ((time - start) / 0.035f).toInt().coerceIn(0, l.length)
                    Text(l.take(chars), style = Type.h2.copy(fontSize = 24.sp, color = Pal.text, shadow = Shadow(accent, blurRadius = 12f)), modifier = Modifier.graphicsLayer { alpha = a })
                }
            }
        }
        // Logo + Bilanz
        if (time > 15f) {
            val la = ((time - 15f) / 1.2f).coerceIn(0f, 1f)
            val sc = 1.4f - 0.4f * la
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (trueEnding) Text("WAHRES ENDE", style = Type.title.copy(color = accent, letterSpacing = 8.sp), modifier = Modifier.graphicsLayer { alpha = la })
                Text("THE DEEP CONTAINER", style = Type.title.copy(fontSize = 52.sp, letterSpacing = 8.sp, color = Color.White, shadow = Shadow(accent, blurRadius = 30f + 10f * sin(time * 2f))),
                    modifier = Modifier.graphicsLayer { alpha = la; scaleX = sc; scaleY = sc })
                Text("THERE IS ALWAYS SOMETHING DEEPER.", style = Type.h3.copy(letterSpacing = 5.sp, color = accent), modifier = Modifier.graphicsLayer { alpha = ((time - 16f) / 1f).coerceIn(0f, 1f) })
                if (time > 17.5f) {
                    val ba = ((time - 17.5f) / 0.8f).coerceIn(0f, 1f)
                    Glass(Modifier.padding(top = 24.dp).width(560.dp).graphicsLayer { alpha = ba; translationY = (1 - ba) * 40f }, tint = Color(0xFF0D1522), border = accent.copy(alpha = 0.5f), padding = 18.dp, opaque = true) {
                        Text("BILANZ", style = Type.tiny.copy(color = accent, letterSpacing = 3.sp))
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            for ((v, l) in listOf(Fmt.num(st.totalOpens) to "Öffnungen", Fmt.duration(st.playtime) to "Spielzeit", Fmt.num(st.creditsEarned) to "Credits verdient", "${g.state.level}" to "Level", "${st.secretsFound}" to "Geheimnisse")) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(v, style = Type.h2.copy(color = Pal.text))
                                    Text(l, style = Type.tiny)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (trueEnding) {
                            Text("Belohnung: +25 % Verkaufswert dauerhaft · »Ein Zettel in deiner Handschrift« in der Ablage.", style = Type.small.copy(color = Pal.gold))
                            Text("Danke fürs Spielen. Die Container sind trotzdem noch nicht leer.", style = Type.small, modifier = Modifier.padding(top = 4.dp))
                        } else {
                            Text("Titel »Hüter der Tiefe« · Geheimer Gegenstand in der Ablage", style = Type.small.copy(color = Pal.gold))
                            val story = g.engine.hasNote("c_lantern")
                            Text(
                                if (story) "Die Laterne flackert. Die Leiter unter der zweiten Klappe wartet…"
                                else "Aber das ist nicht das Ende. Irgendwer war vor dir hier – und hat Notizen hinterlassen. 📓",
                                style = Type.small.copy(color = Pal.warm, fontStyle = FontStyle.Italic), modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!trueEnding) DButton("📓 Notizbuch", Modifier.weight(1f), kind = BtnKind.SECONDARY) { onClose(); g.notesOpen = true }
                            DButton("Weiterspielen", Modifier.weight(1f), kind = BtnKind.GOLD) { onClose() }
                        }
                    }
                }
            }
        }
        if (time in 3f..15f) Text("Tippen zum Überspringen", style = Type.tiny, modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp))
    }
}
