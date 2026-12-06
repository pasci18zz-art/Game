package de.deepcontainer

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import de.deepcontainer.ui.DeepContainerApp
import de.deepcontainer.ui.Tab
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val app get() = application as DeepApp
    private var pendingExport: String? = null

    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val text = pendingExport
        pendingExport = null
        if (uri == null || text == null) return@registerForActivityResult
        try {
            contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            app.controller.toast("Spielstand exportiert", "📤", 0xFF4ADE80)
        } catch (e: Exception) {
            app.controller.toast("Export fehlgeschlagen", "⛔", 0xFFF87171)
        }
    }

    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val text = try {
            contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: Exception) { null }
        if (text == null) app.controller.toast("Datei konnte nicht gelesen werden", "⛔", 0xFFF87171)
        else app.controller.importText(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideBars()

        val c = app.controller
        app.platform.onExport = { text ->
            pendingExport = text
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.GERMANY).format(Date())
            exportLauncher.launch("DeepContainer-Spielstand-$stamp.json")
        }
        app.platform.onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) }

        setContent {
            BackHandler(enabled = c.settingsOpen || c.detailItem != null || c.tab != Tab.WORKSHOP) {
                when {
                    c.settingsOpen -> c.settingsOpen = false
                    c.detailItem != null -> c.detailItem = null
                    else -> c.tab = Tab.WORKSHOP
                }
            }
            DeepContainerApp(c)
        }

        // Spielschleife: läuft NUR, solange die App im Vordergrund ist.
        // Maschinen und Forschung pausieren dadurch automatisch – kein Offline-Fortschritt.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var last = System.nanoTime()
                while (true) {
                    delay(100)
                    val now = System.nanoTime()
                    val dt = ((now - last) / 1e9).coerceIn(0.0, 0.5)
                    last = now
                    c.tick(dt)
                }
            }
        }
    }

    private fun hideBars() {
        val ctl = WindowInsetsControllerCompat(window, window.decorView)
        ctl.hide(WindowInsetsCompat.Type.systemBars())
        ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    override fun onResume() {
        super.onResume()
        app.platform.setPaused(false)
        app.controller.applyAudioSettings()
    }

    override fun onPause() {
        val c = app.controller
        c.state.saveCounter++
        app.platform.store.saveBlocking(de.deepcontainer.core.SaveCodec.encode(c.state, System.currentTimeMillis()))
        app.platform.setPaused(true)
        super.onPause()
    }

    override fun onDestroy() {
        if (isFinishing) {
            app.platform.onExport = null
            app.platform.onImport = null
        }
        super.onDestroy()
    }
}
