package de.deepcontainer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.deepcontainer.core.*

fun playerTitle(level: Int, progress: Double): String = when {
    progress >= 1.0 -> "Hüter des Archivs"
    level >= 40 -> "Tiefenarchivar"
    level >= 30 -> "Leerenwandler"
    level >= 22 -> "Quantenkurator"
    level >= 15 -> "Reliktjäger"
    level >= 10 -> "Werkstattmeister"
    level >= 5 -> "Kistenknacker"
    else -> "Neuling der Werkstatt"
}

@Composable
fun StatsScreen() {
    val g = game()
    val e = g.engine
    val s = e.state
    val st = s.stats
    var page by g::statsPage
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Profil & Statistik", page == 0) { page = 0 }
            Chip("Diagramme", page == 1) { page = 1 }
            Chip("Erfolge ${s.achievements.size}/${Achievements.all.size}", page == 2, color = Pal.gold) { page = 2 }
        }
        Spacer(Modifier.height(10.dp))
        when (page) {
            0 -> Row(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Glass(border = Pal.gold.copy(alpha = 0.4f)) {
                        Text(playerTitle(s.level, e.collectionProgress()), style = Type.title.copy(color = Pal.gold))
                        Text("Spielerlevel ${s.level}", style = Type.h2)
                        Bar((s.xp / e.xpForLevel(s.level)).toFloat(), Modifier.fillMaxWidth().padding(vertical = 6.dp), color = Pal.violet, height = 10.dp)
                        Text("${Fmt.num(s.xp)} / ${Fmt.num(e.xpForLevel(s.level))} XP · ${s.skillPoints} Skillpunkte frei", style = Type.small)
                        Spacer(Modifier.height(8.dp))
                        StatLine("Spielzeit", Fmt.duration(st.playtime))
                        StatLine("Sammlung", "${e.discoveredRegularCount()} / ${Items.regular.size} (${Fmt.pct(e.collectionProgress())})")
                        StatLine("Geheimnisse", "${s.discovered.keys.count { Items.byId[it]?.secret == true }} / ${Items.secrets.size}")
                        StatLine("Vollständige Kategorien", "${e.completedCategories()}")
                        StatLine("Erfolge", "${s.achievements.size} / ${Achievements.all.size}")
                        StatLine("Skills", "${s.skills.size} / ${Skills.all.size}")
                        StatLine("Forschung", "${s.researchDone.size} / ${Research.all.size}")
                    }
                    Glass {
                        SectionTitle("Allgemein")
                        StatLine("Geöffnete Container", Fmt.full(st.totalOpens.toDouble()))
                        StatLine("Experimentelle Öffnungen", Fmt.full(st.risky.toDouble()))
                        StatLine("Verkaufte Gegenstände", Fmt.full(st.itemsSold.toDouble()))
                        StatLine("Verdiente Credits", Fmt.num(st.creditsEarned), color = Pal.gold)
                        StatLine("Ausgegebene Credits", Fmt.num(st.creditsSpent))
                        StatLine("Größter Verkauf", Fmt.num(st.maxSale), color = Pal.gold)
                        StatLine("Wertvollster Fund", st.bestName?.let { "$it · ${Fmt.num(st.bestValue)}" } ?: "–")
                        StatLine("Seltenster Fund", st.rarestName ?: "–", color = if (st.rarestOrdinal >= 0) c(Rarity.entries[st.rarestOrdinal].color) else Pal.text)
                        StatLine("Höchster Multiplikator", Fmt.mult(st.highestMult))
                        StatLine("Beste Kombination", st.bestCombo ?: "–")
                        StatLine("Modifikatoren gefunden", Fmt.full(st.modsFound.toDouble()))
                        StatLine("Dreifach-Modifikatoren", Fmt.full(st.tripleMods.toDouble()))
                        StatLine("Upgrades gekauft", Fmt.full(st.upgradesBought.toDouble()))
                        StatLine("Maschinenprozesse", Fmt.full(st.machineProcesses.toDouble()))
                        StatLine("Gutachten / Kopien", "${st.appraisals} / ${st.copies}")
                        StatLine("Fragmente gesammelt", Fmt.full(st.fragmentsTotal.toDouble()))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Glass {
                        SectionTitle("Seltenheiten")
                        val total = Rarity.entries.sumOf { st.rarityCounts[it.name] ?: 0L }.coerceAtLeast(1)
                        for (r in Rarity.entries) {
                            val n = st.rarityCounts[r.name] ?: 0L
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(r.label, style = Type.small.copy(color = c(r.color)), modifier = Modifier.width(110.dp))
                                Bar(n.toFloat() / total, Modifier.weight(1f), color = c(r.color))
                                Text(Fmt.full(n.toDouble()), style = Type.small, modifier = Modifier.width(80.dp).padding(start = 8.dp))
                            }
                        }
                    }
                    Glass {
                        SectionTitle("Container")
                        for (cd in Containers.all) {
                            val cs = s.c(cd.id)
                            if (!cs.unlocked) { StatLine(cd.name, "gesperrt", color = Pal.faint); continue }
                            val (d, t) = e.containerProgress(cd.id)
                            Text(cd.name, style = Type.h3.copy(color = c(cd.accent)), modifier = Modifier.padding(top = 6.dp))
                            StatLine("Level · Öffnungen", "${e.containerLevel(cd.id)} · ${Fmt.full(cs.opens.toDouble())}")
                            StatLine("Ausgegeben / Fundwert", "${Fmt.num(cs.spent)} / ${Fmt.num(cs.valueFound)}")
                            StatLine("Entdeckt", "$d / $t")
                            cs.bestName?.let { StatLine("Bester Fund", "$it · ${Fmt.num(cs.bestValue)}") }
                        }
                    }
                }
            }
            1 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Glass(Modifier.weight(1f)) {
                        SectionTitle("Credits-Verlauf (Minutenwerte)")
                        if (st.creditHistory.size < 2) EmptyNote("Wird während des Spielens jede Minute aufgezeichnet.")
                        else LineChart(st.creditHistory.map { it.toFloat() }, Modifier.fillMaxWidth().height(180.dp), Pal.gold)
                    }
                    Glass(Modifier.weight(1f)) {
                        SectionTitle("Entdeckungen über Zeit")
                        if (st.discoveryHistory.size < 2) EmptyNote("Wird während des Spielens jede Minute aufgezeichnet.")
                        else LineChart(st.discoveryHistory.map { it.toFloat() }, Modifier.fillMaxWidth().height(180.dp), Pal.cyan)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Glass(Modifier.weight(1f)) {
                        SectionTitle("Öffnungen pro Container")
                        val list = Containers.all.filter { s.c(it.id).unlocked }
                        LabeledBars(list.map { it.name.removePrefix("THE ") to s.c(it.id).opens.toFloat() }, list.map { c(it.accent) })
                    }
                    Glass(Modifier.weight(1f)) {
                        SectionTitle("Seltenheitsverteilung")
                        DonutChart(Rarity.entries.map { (st.rarityCounts[it.name] ?: 0L).toFloat() }, Rarity.entries.map { c(it.color) }, Modifier.height(200.dp).fillMaxWidth())
                    }
                }
                Glass {
                    SectionTitle("Sammlung je Container")
                    LabeledBars(Containers.all.map { val (d, t) = e.containerProgress(it.id); it.name.removePrefix("THE ") to (d.toFloat() / t.coerceAtLeast(1)) * 100f }, Containers.all.map { c(it.accent) }, suffix = " %", max = 100f)
                }
            }
            else -> AchievementList()
        }
    }
}

@Composable
private fun AchievementList() {
    val e = game().engine
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (grp in AchGroup.entries) {
            val list = Achievements.all.filter { it.group == grp }
            Glass {
                SectionTitle("${grp.icon} ${grp.title}", trailing = "${list.count { it.id in e.state.achievements }} / ${list.size}")
                FlowRowSimple(list.size, 3) { i ->
                    val a = list[i]
                    val got = a.id in e.state.achievements
                    val hide = a.hidden && !got
                    Row(
                        Modifier.fillMaxWidth().clip(R12).background(if (got) Pal.gold.copy(alpha = 0.08f) else Color(0x08FFFFFF))
                            .border(1.dp, if (got) Pal.gold.copy(alpha = 0.5f) else Pal.stroke, R12).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (got) "🏆" else if (hide) "❔" else "🔒", fontSize = 22.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (hide) "Verborgener Erfolg" else a.name, style = Type.h3.copy(fontSize = 13.sp, color = if (got) Pal.text else Pal.dim))
                            Text(if (hide) "Manche Dinge findet man nur durch Neugier." else a.description, style = Type.tiny, maxLines = 2)
                            val rw = listOfNotNull(e.achievementReward(a).takeIf { it > 0 }?.let { "${Fmt.num(it)} Cr" }, a.sp.takeIf { it > 0 }?.let { "$it SP" }).joinToString(" + ")
                            if (rw.isNotEmpty() && !hide) Text("Belohnung: $rw", style = Type.tiny.copy(color = Pal.gold))
                        }
                    }
                }
            }
        }
    }
}

/** Einfaches Raster ohne experimentelle APIs. */
@Composable
fun FlowRowSimple(count: Int, columns: Int, cell: @Composable (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in 0 until (count + columns - 1) / columns) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (col in 0 until columns) {
                val i = row * columns + col
                Box(Modifier.weight(1f)) { if (i < count) cell(i) }
            }
        }
    }
}

@Composable
fun LineChart(values: List<Float>, modifier: Modifier, color: Color) {
    val vals = if (values.size > 240) values.takeLast(240) else values
    Box(modifier) {
        Canvas(Modifier.fillMaxSize().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
            val mx = (vals.maxOrNull() ?: 1f).coerceAtLeast(1e-6f)
            val mn = (vals.minOrNull() ?: 0f).coerceAtMost(mx * 0.999f)
            for (i in 0..4) { val y = size.height * i / 4; drawLine(Color(0x14FFFFFF), Offset(0f, y), Offset(size.width, y)) }
            val path = Path()
            val fill = Path()
            vals.forEachIndexed { i, v ->
                val x = size.width * i / (vals.size - 1).coerceAtLeast(1)
                val y = size.height * (1 - (v - mn) / (mx - mn))
                if (i == 0) { path.moveTo(x, y); fill.moveTo(x, size.height); fill.lineTo(x, y) } else { path.lineTo(x, y); fill.lineTo(x, y) }
            }
            fill.lineTo(size.width, size.height); fill.close()
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent)))
            drawPath(path, color, style = Stroke(3f))
        }
        Text(Fmt.num((vals.maxOrNull() ?: 0f).toDouble()), style = Type.tiny, modifier = Modifier.align(Alignment.TopStart))
    }
}

@Composable
fun BarChart(values: List<Float>, modifier: Modifier, color: Color) {
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val mx = (values.maxOrNull() ?: 1f).coerceAtLeast(1e-6f)
        val w = size.width / values.size
        values.forEachIndexed { i, v ->
            val h = size.height * (v / mx)
            drawRoundRect(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.4f)), startY = size.height - h, endY = size.height), Offset(i * w + w * 0.15f, size.height - h), Size(w * 0.7f, h), androidx.compose.ui.geometry.CornerRadius(4f, 4f))
        }
    }
}

@Composable
fun LabeledBars(data: List<Pair<String, Float>>, colors: List<Color>, suffix: String = "", max: Float? = null) {
    val mx = (max ?: data.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1e-6f)
    for ((i, d) in data.withIndex()) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
        Text(d.first, style = Type.small, modifier = Modifier.width(130.dp), maxLines = 1)
        Bar(d.second / mx, Modifier.weight(1f), color = colors[i], height = 12.dp)
        Text(if (suffix.isEmpty()) Fmt.num(d.second.toDouble()) else "%.0f".format(d.second.toDouble()) + suffix, style = Type.small, modifier = Modifier.width(80.dp).padding(start = 8.dp))
    }
}

@Composable
fun DonutChart(values: List<Float>, colors: List<Color>, modifier: Modifier) {
    val total = values.sum()
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(180.dp)) {
            val sw = size.minDimension * 0.18f
            val r = size.minDimension / 2 - sw / 2
            if (total <= 0f) { drawCircle(Color(0x22FFFFFF), r, style = Stroke(sw)); return@Canvas }
            var start = -90f
            values.forEachIndexed { i, v ->
                if (v <= 0f) return@forEachIndexed
                // kleine Anteile bleiben sichtbar
                val sweep = (360f * v / total).coerceAtLeast(2f)
                drawArc(colors[i], start, sweep, false, Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = Stroke(sw))
                start += 360f * v / total
            }
        }
        Spacer(Modifier.width(16.dp))
        Column {
            values.forEachIndexed { i, v ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(R50).background(colors[i]))
                    Text("  ${Rarity.entries[i].label}: ${if (total > 0) Fmt.pct((v / total).toDouble()) else "–"}", style = Type.small)
                }
            }
        }
    }
}
