package de.deepcontainer.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Erhöhen, wenn es Neuigkeiten gibt: »Was ist neu« erscheint dann einmal beim Start. */
const val CHANGELOG_VERSION = 4

val CHANGELOG: List<Pair<String, List<String>>> = listOf(
    "📓 Neu in Update 4: Die Geschichte der Werkstatt" to listOf(
        "Jemand war vor dir in der Werkstatt – und hat Zettel hinterlassen. Hinweise erscheinen als Zwischensequenz (erst lesen, dann weiter) und landen im Notizbuch (📓 oben rechts).",
        "Nach der ersten Klappe geht es weiter: vier Zeichen, eine zweite Klappe, eine Laterne (+10 % Glück für immer) – und ein echtes Ziel nach den 100 %: das wahre Ende.",
        "Das Notizbuch zeigt immer die aktuelle Spur. Auch »Als Nächstes« weist darauf hin.",
        "Randnotizen mit Humor für besondere Momente.",
    ),
    "⚡ Mehr Action" to listOf(
        "Unerwartete Vorfälle: Lieferungen mit Gratis-Öffnungen, ein goldener Container (garantiert Epic+), Glückssträhne, Marktfieber, Störsignale zum Schnell-Antippen, ein Händler, der das Dreifache bietet – und der Werkstatt-Funk.",
        "Öffnen knallt mehr: Aufladen mit Funken, Schockwelle, Lichtstrahlen, Blitz und Konfetti ab Epic, der Seltenheitsname als Knall ab Legendary, die Bühne bebt ab Mythical.",
        "Neue Abschlusssequenz: Container kreisen ein und springen auf, Abstieg in die Tiefe, Logo und Bilanz.",
        "Die Maschinen unten arbeiten sichtbar: Terminal mit laufendem Code, Greifarm am Fließband, Drucker spuckt Blätter aus, Spitzhacke mit Funken.",
    ),
    "🧹 Einfacher & fairer" to listOf(
        "Fragmente und der Fragment Extractor sind weg. Forschung und Upgrades kosten nur noch Credits. »Zerlegungstechnik« ist jetzt »Lagertechnik« (+40 Inventarplätze).",
        "Einnahmen von Opener/Drucker laufen oben neben den Credits mit – keine Meldungen mehr, die den Bildschirm verdecken.",
        "×5-Öffnen gibt es erst ab Spielerlevel 8.",
        "Späte Level gehen langsamer (ab Level 10 steigt der EP-Bedarf stärker; späte Container geben weniger Extra-EP), damit Level und Freischaltungen zusammenpassen.",
    ),
    "⛏️ Neu in Update 3" to listOf(
        "Tiefenmine: neue Maschine für Skillpunkte. Jede Schicht bringt 1 SP, wird aber härter (teurer und länger). Ausbaubar mit Bohrkopf, Förderband und Grubenlampe.",
        "Leveln wieder fast wie früher – nur etwas schneller als vor Update 2.",
        "Duplicator/Drucker wird richtig stark: Druckpresse (+2 Container pro Paket je Stufe), Tiefentinte (+20 % Glück je Stufe), Qualitätskontrolle (jedes Paket mindestens ein Epic+) und die Evolution »Druckstraße«.",
        "Value Analyzer entfernt; seine Fähigkeiten geben jetzt direkt Verkaufswert. Die Forschung »Tiefenbohrung« schaltet stattdessen die Mine frei.",
        "Modifier Lab ist teurer (Forschung 1,5 Mio., ab Level 13).",
        "Mehrfach öffnen entschärft: ×5 für alle, ×10 mit »Bulk Opening« (kein ×100 mehr).",
        "Maschinenleiste unten zeigt nur noch Terminal, Opener, Duplicator/Drucker und Mine.",
    ),
    "💎 Aufstieg (neu!)" to listOf(
        "Ab Spielerlevel 10 kannst du aufsteigen: alles wird zurückgesetzt, dafür bekommst du Tiefenkristalle.",
        "Kristalle gibt es für alles im Durchlauf: Credits, Entdeckungen, Level, Container, Erfolge, Forschung, Meilensteine, Geheimnisse.",
        "Eigener Aufstiegsbaum: mehr Glück, Startkapital, günstigere Forschung & Upgrades, mehr EP, Maschinengedächtnis u. v. m.",
        "Jeder Aufstieg bringt ein neues Design (Farben der Werkstatt).",
    ),
    "🌳 Skilltree fast verdoppelt" to listOf(
        "101 statt 54 Fähigkeiten, bis Tiefe 7.",
        "Der Baum wächst mit: sichtbar ist, was du erreicht hast – die nächste Ebene erscheint als Knospe, neue Äste wachsen beim Kauf heraus.",
        "Maschinen-Evolutionen: Container-Drucker (druckt Pakete mit besseren Chancen), Auto-Nachladen, Auto-Kalibrierung, Laborassistent, Auto-Gutachter, Auto-Indexer, Dauerdruck.",
        "Gold leuchtend = jetzt kaufbar, plus Liste »Jetzt kaufbar« an der Seite.",
        "Bereichsnamen sitzen jetzt am Kern – nichts überlappt mehr.",
    ),
    "🛠️ Werkstatt" to listOf(
        "Maschinenleiste unten: animiert, wenn eine Maschine arbeitet; Tippen führt direkt hin.",
        "Unten rechts: »Als Nächstes« – was als Nächstes kommt, mit Fortschritt (Reiter »Ziele«).",
        "Rechts oben: Gefunden X / Y in diesem Container.",
        "Mehrfach öffnen: ×5 für alle, ×10 mit »Bulk Opening«.",
        "Neue Funde knallen: leuchtende, umlaufende Umrandung in der Seltenheitsfarbe, Funken und »NEU ENTDECKT«. Je seltener, desto heftiger.",
        "Neue Funde aus Maschinen (Opener/Drucker) melden sich ebenfalls – antippen öffnet den Album-Eintrag.",
    ),
    "🔔 Meldungen" to listOf(
        "Automatische Verkäufe landen in einer Meldung, deren Betrag wächst.",
        "Meldungen antippen führt zur Maschine / Forschung / zum Erfolg.",
    ),
    "💾 Spielstände" to listOf(
        "Mehrere Spielstände mit Übersicht (Einstellungen → Spielstände verwalten).",
        "Dein bisheriger Stand ist Spielstand 1 – unverändert übernommen.",
    ),
    "⚖️ Balance & Fixes" to listOf(
        "Absturz bei »Diagramme« behoben.",
        "Erfolgsbelohnungen wachsen sanft mit deinem besten Container statt riesiger Sprünge.",
        "Erster Container großzügiger, Automatic Opener früher (Level 2, günstiger).",
        "Kalibrieren stapelt: jeder Druck +30 Öffnungen.",
        "Anzeigen aktualisieren sich sofort (z. B. Container-Upgrades).",
    ),
)

@Composable
private fun DialogFrame(onClose: () -> Unit, widthFrac: Float = 0.7f, content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xCC05080D)).clickable(remember { MutableInteractionSource() }, null) { onClose() },
        contentAlignment = Alignment.Center,
    ) {
        Glass(Modifier.fillMaxWidth(widthFrac).fillMaxHeight(0.88f).clickable(remember { MutableInteractionSource() }, null) {}, shape = R20, tint = Pal.bg2, opaque = true, content = content)
    }
}

@Composable
fun ChangelogDialog() {
    val g = game()
    val look = LocalLook.current
    DialogFrame({ g.closeChangelog() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Was ist neu?", style = Type.title.copy(color = look.accent))
                Text("Update ${CHANGELOG_VERSION} · There is always something deeper.", style = Type.small)
            }
            DButton("Los geht's", kind = BtnKind.PRIMARY, height = 48.dp) { g.closeChangelog() }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp)) {
            for ((title, lines) in CHANGELOG) {
                SectionTitle(title)
                for (l in lines) Text("• $l", style = Type.body, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

@Composable
fun SlotsDialog() {
    val g = game()
    val slots = remember(g.revision) { g.platform.slots() }
    val active = g.platform.activeSlot()
    var confirmDelete by remember { mutableStateOf<Int?>(null) }
    DialogFrame({ g.slotsOpen = false }, 0.78f) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Spielstände", style = Type.title, modifier = Modifier.weight(1f))
            DButton("Neuer Spielstand", kind = BtnKind.GOLD, height = 46.dp) {
                val n = (slots.maxOfOrNull { it.slot } ?: 1) + 1
                g.slotsOpen = false
                g.switchSlot(n)
            }
            Spacer(Modifier.width(8.dp))
            DButton("Schließen", kind = BtnKind.GHOST, height = 46.dp) { g.slotsOpen = false }
        }
        Text("Jeder Spielstand hat eigenen Fortschritt, eigene Aufstiege und Sicherungen. Gewechselt wird sofort – der aktuelle Stand wird vorher gespeichert.", style = Type.small, modifier = Modifier.padding(vertical = 6.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val list = if (slots.isEmpty()) listOf(currentSlotInfo(g, active)) else slots
            for (si in list) {
                val isActive = si.slot == active
                val info = if (isActive) currentSlotInfo(g, active) else si
                Row(
                    Modifier.fillMaxWidth().clip(R12).background(if (isActive) Pal.cyan.copy(alpha = 0.08f) else Color(0x0AFFFFFF))
                        .border(1.dp, if (isActive) Pal.cyan.copy(alpha = 0.6f) else Pal.stroke, R12).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (info.prestige > 0) "💎" else "💾", fontSize = 30.sp, modifier = Modifier.width(48.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(info.name, style = Type.h2)
                            if (isActive) Pill("aktiv", Pal.cyan, Modifier.padding(start = 8.dp))
                        }
                        if (info.empty) Text("Leer", style = Type.small)
                        else {
                            Text(
                                "Level ${info.level} · Sammlung ${de.deepcontainer.core.Fmt.pct(info.collection)} · Spielzeit ${de.deepcontainer.core.Fmt.duration(info.playtime)}" +
                                    (if (info.prestige > 0) " · Aufstieg ${info.prestige}" else ""),
                                style = Type.small.copy(color = Pal.text),
                            )
                            Text("${de.deepcontainer.core.Fmt.num(info.credits)} Credits" + if (info.savedAt > 0) " · gespeichert ${SimpleDateFormat("dd.MM. HH:mm", Locale.GERMANY).format(Date(info.savedAt))}" else "", style = Type.tiny)
                        }
                    }
                    if (!isActive) {
                        if (confirmDelete == si.slot) {
                            DButton("Endgültig löschen", kind = BtnKind.GHOST, height = 44.dp) { g.platform.deleteSlot(si.slot); confirmDelete = null; g.changed(false) }
                            Spacer(Modifier.width(6.dp))
                            DButton("Nein", kind = BtnKind.SECONDARY, height = 44.dp) { confirmDelete = null }
                        } else {
                            DButton("Löschen", kind = BtnKind.GHOST, height = 44.dp) { confirmDelete = si.slot }
                            Spacer(Modifier.width(6.dp))
                            DButton("Laden", kind = BtnKind.PRIMARY, height = 44.dp) { g.slotsOpen = false; g.switchSlot(si.slot) }
                        }
                    }
                }
            }
        }
    }
}

private fun currentSlotInfo(g: GameController, slot: Int): SlotInfo {
    val s = g.state
    return SlotInfo(slot, s.slotName.ifBlank { "Spielstand $slot" }, s.level, g.engine.collectionProgress(), s.stats.playtime, s.prestige.level, s.credits, System.currentTimeMillis(), false)
}
