package dev.hectorolisan.aiusage

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.hectorolisan.aiusage.ui.DashboardScreen

class AndroidSettings(
    private val prefs: SharedPreferences,
) : SettingsStore {
    override fun get(key: String): String? = prefs.getString(key, null)

    override fun set(
        key: String,
        value: String,
    ) = prefs.edit().putString(key, value).apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = AndroidSettings(getSharedPreferences("settings", Context.MODE_PRIVATE))
        setContent { App(settings) { DashboardScreen(Dashboard()) } }
    }
}
