package dev.hectorolisan.aiusage

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.hectorolisan.aiusage.desktop.DashboardService
import dev.hectorolisan.aiusage.goliat.headlineState
import dev.hectorolisan.aiusage.ui.DashboardScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.prefs.Preferences

class DesktopSettings : SettingsStore {
    private val prefs = Preferences.userRoot().node("dev/hectorolisan/aiusage")

    override fun get(key: String): String? = prefs.get(key, null)

    override fun set(
        key: String,
        value: String,
    ) = prefs.put(key, value)
}

const val REFRESH_MS = 15_000L

fun main() {
    val settings = DesktopSettings()
    val service = DashboardService()
    application {
        LaunchedEffect(Unit) {
            while (true) {
                withContext(Dispatchers.IO) { runCatching { service.refresh() } }
                delay(REFRESH_MS)
            }
        }
        val dashboard by service.dashboard.collectAsState()
        Window(
            onCloseRequest = ::exitApplication,
            title = "AI Usage",
            state = rememberWindowState(width = 1100.dp, height = 760.dp),
        ) {
            App(settings, headlineState(dashboard.sessions.map { it.state })) { DashboardScreen(dashboard) }
        }
    }
}
