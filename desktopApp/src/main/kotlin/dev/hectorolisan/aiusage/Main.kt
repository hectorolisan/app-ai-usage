package dev.hectorolisan.aiusage

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.util.prefs.Preferences

class DesktopSettings : SettingsStore {
    private val prefs = Preferences.userRoot().node("dev/hectorolisan/aiusage")

    override fun get(key: String): String? = prefs.get(key, null)

    override fun set(
        key: String,
        value: String,
    ) = prefs.put(key, value)
}

fun main() {
    val settings = DesktopSettings()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "AI Usage",
            state = rememberWindowState(width = 1100.dp, height = 760.dp),
        ) {
            App(settings)
        }
    }
}
