package de.deepcontainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*

@Composable
fun SettingsDialog() {
    val g = game()
    val s = g.settings
    fun upd(block: () -> Unit) { block(); g.state.saveCounter++; g.applyAudioSettings(); g.changed() }
    var confirmReset by remember { mutableIntStateOf(0) }
    var code by remember { mutableStateOf("") }
    Box(
        Modifier.fillMaxSize().background(Color(0xCC05080D)).clickable(remember { MutableInteractionSource() }, null) { g.settingsOpen = false },
        contentAlignment = Alignment.Center,
    ) {
        Glass(Modifier.fillMaxWidth(0.82f).fillMaxHeight(0.9f).clickable(remember { MutableInteractionSource() }, null) {}, shape = R20, tint = Pal.bg2, opaque = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Einstellungen", style = Type.title, modifier = Modifier.weight(1f))
                DButton("Schließen", kind = BtnKind.GHOST, height = 44.dp) { g.settingsOpen = false }
            }
            Row(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.weight(1f)) {
                    SectionTitle("Audio")
                    Toggle("Musik", s.musicOn) { upd { s.musicOn = it } }
                    VolumeSlider("Musiklautstärke", s.musicVolume) { upd { s.musicVolume = it } }
                    Toggle("Soundeffekte", s.sfxOn) { upd { s.sfxOn = it } }
                    VolumeSlider("Effektlautstärke", s.sfxVolume) { upd { s.sfxVolume = it } }
                    Toggle("Vibration", s.vibration) { upd { s.vibration = it } }
                    SectionTitle("Darstellung")
                    Toggle("Kompakte Zahlen (1,2 Mio. statt 1.200.000)", s.compactNumbers) { upd { s.compactNumbers = it; Fmt.compact = it } }
                    Text("Öffnungsanimation", style = Type.small.copy(color = Pal.text), modifier = Modifier.padding(top = 6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                        Chip("Normal", s.animSpeed == 0) { upd { s.animSpeed = 0 } }
                        Chip("Schnell", s.animSpeed == 1) { upd { s.animSpeed = 1 } }
                        Chip("Reduziert", s.animSpeed == 2) { upd { s.animSpeed = 2 } }
                    }
                    Toggle("Ergebnis automatisch anzeigen (Animation überspringen)", s.autoResult) { upd { s.autoResult = it } }
                    Text("Tipp: Ein Tippen auf die Bühne überspringt jede Animation.", style = Type.tiny)

                    SectionTitle("Wartungszugang")
                    Text("Irgendwo in der Werkstatt steht ein Code. Die Wartungsklappe wartet.", style = Type.small)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        BasicTextField(
                            code, { code = it.filter(Char::isDigit).take(4) },
                            singleLine = true,
                            textStyle = Type.h2.copy(fontFamily = FontFamily.Monospace, letterSpacing = 8.sp),
                            cursorBrush = SolidColor(Pal.cyan),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.width(150.dp).clip(R12).background(Color(0x14FFFFFF)).padding(12.dp),
                            decorationBox = { inner -> if (code.isEmpty()) Text("____", style = Type.h2.copy(color = Pal.faint, fontFamily = FontFamily.Monospace, letterSpacing = 8.sp)); inner() },
                        )
                        Spacer(Modifier.width(10.dp))
                        DButton("Eingeben", kind = BtnKind.SECONDARY, height = 48.dp) {
                            if (g.engine.enterCode(code)) { g.play(Sfx.SECRET); g.settingsOpen = false; g.changed() }
                            else { g.play(Sfx.ERROR); g.toast("Code abgelehnt. Die Klappe bleibt zu.", "🔒", 0xFFF87171) }
                            code = ""
                        }
                    }
                    if (g.engine.secondHatchOpen()) {
                        SectionTitle("Zweite Klappe", Modifier.padding(top = 10.dp))
                        SignsInput()
                    }
                }
                Column(Modifier.weight(1f)) {
                    SectionTitle("Schnellverkauf beim Öffnen")
                    Text("Neue Funde bis einschließlich dieser Seltenheit werden sofort verkauft:", style = Type.small)
                    Row(Modifier.horizontalScrollRow().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Aus", s.quickSellUpTo < 0) { upd { s.quickSellUpTo = -1 } }
                        for (r in Rarity.entries.take(5)) Chip(r.label, s.quickSellUpTo == r.ordinal, color = c(r.color)) { upd { s.quickSellUpTo = r.ordinal } }
                    }
                    Toggle("Gegenstände mit Modifikatoren behalten", s.quickSellKeepMods) { upd { s.quickSellKeepMods = it } }
                    Toggle("Neue Entdeckungen behalten", s.quickSellKeepNew) { upd { s.quickSellKeepNew = it } }
                    if (g.engine.effects().has("smart_rules")) {
                        Text("Diese Kategorien immer automatisch verkaufen:", style = Type.small, modifier = Modifier.padding(top = 6.dp))
                        FlowRowSimple(Category.entries.size - 1, 4) { i ->
                            val cat = Category.entries.filter { it != Category.SECRET }[i]
                            Chip("${cat.icon} ${cat.label}", cat.name in s.quickSellCategories, color = c(cat.color)) {
                                upd { if (!s.quickSellCategories.remove(cat.name)) s.quickSellCategories.add(cat.name) }
                            }
                        }
                    } else Text("Kategorie-Regeln: Skill »Smart Systems« (Maschinenzweig).", style = Type.tiny)

                    SectionTitle("Spielstand")
                    Text("Aktiv: ${g.state.slotName.ifBlank { "Spielstand ${g.platform.activeSlot()}" }}", style = Type.h3)
                    DButton("Spielstände verwalten", Modifier.fillMaxWidth().padding(vertical = 6.dp), kind = BtnKind.PRIMARY, height = 48.dp) { g.settingsOpen = false; g.slotsOpen = true }
                    DButton("Was ist neu?", Modifier.fillMaxWidth().padding(bottom = 6.dp), kind = BtnKind.GHOST, height = 44.dp) { g.settingsOpen = false; g.changelogOpen = true }
                    Text("Automatisch gespeichert alle 10 s, bei wichtigen Aktionen und beim Verlassen. Es werden mehrere Sicherungen vorgehalten.", style = Type.small)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        DButton("Jetzt speichern", kind = BtnKind.SECONDARY, height = 46.dp) { g.saveNow(); g.toast("Gespeichert", "💾", 0xFF4ADE80) }
                        DButton("Exportieren", kind = BtnKind.SECONDARY, height = 46.dp) { g.exportSave() }
                        DButton("Importieren", kind = BtnKind.SECONDARY, height = 46.dp) { g.platform.requestImport() }
                    }
                    SectionTitle("Gefahrenzone")
                    DButton(
                        when (confirmReset) { 0 -> "Spielstand zurücksetzen"; 1 -> "Wirklich? Alles geht verloren."; else -> "Letzte Chance: Endgültig löschen" },
                        Modifier.fillMaxWidth(), kind = BtnKind.DANGER, height = 48.dp,
                    ) {
                        if (confirmReset < 2) confirmReset++ else { g.resetGame(); confirmReset = 0; g.settingsOpen = false }
                    }
                    if (confirmReset > 0) DButton("Abbrechen", Modifier.fillMaxWidth().padding(top = 6.dp), kind = BtnKind.GHOST, height = 44.dp) { confirmReset = 0 }
                    Text("Vor dem Zurücksetzen wird automatisch eine interne Sicherung angelegt.", style = Type.tiny, modifier = Modifier.padding(top = 4.dp))
                    SectionTitle("Über")
                    Text("THE DEEP CONTAINER · offline · ohne Werbung · ohne Echtgeld", style = Type.small)
                    Text("${Items.regular.size} Gegenstände · ${Modifiers.all.size} Modifikatoren · ${Skills.all.size} Skills · ${Research.all.size} Forschungen · ${Achievements.all.size} Erfolge", style = Type.tiny)
                }
            }
        }
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Type.body, modifier = Modifier.weight(1f))
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Pal.petrol, checkedThumbColor = Pal.cyan))
    }
}

@Composable
private fun VolumeSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Type.small, modifier = Modifier.width(130.dp))
        Slider(v, { v = it }, onValueChangeFinished = { onChange(v) }, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = Pal.cyan, activeTrackColor = Pal.cyan))
        Text("${(v * 100).toInt()} %", style = Type.small, modifier = Modifier.width(48.dp))
    }
}
