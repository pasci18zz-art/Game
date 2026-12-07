package de.deepcontainer.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Pal {
    val bg = Color(0xFF0B0F17)
    val bg2 = Color(0xFF101826)
    val panel = Color(0xFF141C2B)
    val panel2 = Color(0xFF1A2436)
    val glass = Color(0x33FFFFFF)
    val stroke = Color(0x22FFFFFF)
    val petrol = Color(0xFF0E7490)
    val cyan = Color(0xFF22D3EE)
    val teal = Color(0xFF5EEAD4)
    val violet = Color(0xFFA78BFA)
    val gold = Color(0xFFFBBF24)
    val warm = Color(0xFFFFD08A)
    val text = Color(0xFFE6EDF7)
    val dim = Color(0xFF94A3B8)
    val faint = Color(0xFF64748B)
    val good = Color(0xFF4ADE80)
    val bad = Color(0xFFF87171)
}

fun c(v: Long) = Color(v)

/** Design je Aufstiegsstufe: Hintergrund und Akzentfarbe wechseln mit jedem Aufstieg. */
data class Look(val name: String, val bg: Color, val accent: Color, val level: Int)

fun lookFor(prestigeLevel: Int): Look {
    val (n, bg, ac) = de.deepcontainer.core.PrestigeTree.theme(prestigeLevel)
    return Look(n, Color(bg), Color(ac), prestigeLevel)
}

val LocalLook = androidx.compose.runtime.staticCompositionLocalOf { lookFor(0) }

@Composable
fun DeepTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pal.cyan, secondary = Pal.violet, tertiary = Pal.gold,
            background = Pal.bg, surface = Pal.panel, onPrimary = Color(0xFF04131A),
            onBackground = Pal.text, onSurface = Pal.text, surfaceVariant = Pal.panel2, onSurfaceVariant = Pal.dim,
        ),
        content = content,
    )
}

object Type {
    val title = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = Pal.text)
    val h2 = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Pal.text)
    val h3 = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Pal.text)
    val body = TextStyle(fontSize = 14.sp, color = Pal.text)
    val small = TextStyle(fontSize = 12.sp, color = Pal.dim)
    val tiny = TextStyle(fontSize = 10.5.sp, color = Pal.faint)
    val num = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Pal.text)
}
