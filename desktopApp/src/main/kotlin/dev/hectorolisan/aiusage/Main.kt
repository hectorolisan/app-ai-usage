package dev.hectorolisan.aiusage

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.hectorolisan.aiusage.desktop.DashboardService
import dev.hectorolisan.aiusage.desktop.SyncServer
import dev.hectorolisan.aiusage.desktop.lanAddress
import dev.hectorolisan.aiusage.desktop.newToken
import dev.hectorolisan.aiusage.goliat.GoliatIcon
import dev.hectorolisan.aiusage.ui.DashboardScreen
import dev.hectorolisan.aiusage.ui.PairCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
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
    val token = MutableStateFlow(settings.get(TOKEN_KEY) ?: newToken().also { settings.set(TOKEN_KEY, it) })
    val service = DashboardService()
    val server = SyncServer({ token.value }, { service.dashboard.value })
    val sync = MutableStateFlow(settings.get(SYNC_KEY) != "off")

    fun applySync(on: Boolean) {
        sync.value = on
        settings.set(SYNC_KEY, if (on) "on" else "off")
        server.stop()
        if (on) {
            runCatching { server.start() }.onFailure {
                System.err.println("Sync server not started: ${it.message}")
            }
        }
    }
    applySync(sync.value)
    application {
        LaunchedEffect(Unit) {
            while (true) {
                withContext(Dispatchers.IO) { runCatching { service.refresh() } }
                delay(REFRESH_MS)
            }
        }
        val dashboard by service.dashboard.collectAsState()
        val code by token.collectAsState()
        val syncOn by sync.collectAsState()
        val address = remember { lanAddress() }
        val icon = remember { GoliatIcon() }
        Window(
            onCloseRequest = {
                server.stop()
                exitApplication()
            },
            title = "AI Usage",
            icon = icon,
            state = rememberWindowState(width = 1100.dp, height = 760.dp),
        ) {
            App {
                DashboardScreen(
                    dashboard,
                    header = {
                        PairCard(
                            address,
                            code,
                            Modifier.fillMaxWidth(),
                            onRegenerate = { token.value = newToken().also { settings.set(TOKEN_KEY, it) } },
                            syncEnabled = syncOn,
                            onSyncChange = ::applySync,
                        )
                    },
                )
            }
        }
    }
}
