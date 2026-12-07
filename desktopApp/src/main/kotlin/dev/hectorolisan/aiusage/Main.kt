package dev.hectorolisan.aiusage

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.hectorolisan.aiusage.desktop.DashboardService
import dev.hectorolisan.aiusage.desktop.SyncServer
import dev.hectorolisan.aiusage.desktop.lanAddresses
import dev.hectorolisan.aiusage.desktop.newToken
import dev.hectorolisan.aiusage.goliat.headlineState
import dev.hectorolisan.aiusage.ui.DashboardScreen
import dev.hectorolisan.aiusage.ui.PairDialog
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
    val token = settings.get(TOKEN_KEY) ?: newToken().also { settings.set(TOKEN_KEY, it) }
    val service = DashboardService()
    val server = SyncServer(token, { service.dashboard.value })
    runCatching { server.start() }.onFailure { System.err.println("Sync server not started: ${it.message}") }
    application {
        LaunchedEffect(Unit) {
            while (true) {
                withContext(Dispatchers.IO) { runCatching { service.refresh() } }
                delay(REFRESH_MS)
            }
        }
        val dashboard by service.dashboard.collectAsState()
        var pairing by remember { mutableStateOf(false) }
        Window(
            onCloseRequest = {
                server.stop()
                exitApplication()
            },
            title = "AI Usage",
            state = rememberWindowState(width = 1100.dp, height = 760.dp),
        ) {
            App(
                settings,
                headlineState(dashboard.sessions.map { it.state }),
                actions = { TextButton({ pairing = true }) { Text("Móvil") } },
            ) {
                DashboardScreen(dashboard)
                if (pairing) PairDialog(lanAddresses(), token) { pairing = false }
            }
        }
    }
}
