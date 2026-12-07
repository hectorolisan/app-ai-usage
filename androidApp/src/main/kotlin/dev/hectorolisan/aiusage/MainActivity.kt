package dev.hectorolisan.aiusage

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.hectorolisan.aiusage.goliat.headlineState
import dev.hectorolisan.aiusage.ui.DashboardScreen
import dev.hectorolisan.aiusage.ui.PairScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class AndroidSettings(
    private val prefs: SharedPreferences,
) : SettingsStore {
    override fun get(key: String): String? = prefs.getString(key, null)

    override fun set(
        key: String,
        value: String,
    ) = prefs.edit().putString(key, value).apply()
}

class SyncError(
    message: String,
) : Exception(message)

/** GET the desktop dashboard; blocking, call from IO. */
fun fetchDashboard(
    host: String,
    token: String,
): Dashboard {
    val conn = URL(syncUrl(host) + DASHBOARD_PATH).openConnection() as HttpURLConnection
    try {
        conn.connectTimeout = 4000
        conn.readTimeout = 6000
        conn.setRequestProperty("Authorization", "Bearer $token")
        return when (conn.responseCode) {
            200 -> decodeDashboard(conn.inputStream.bufferedReader().readText())
            401 -> throw SyncError("Código incorrecto")
            else -> throw SyncError("Error HTTP ${conn.responseCode}")
        }
    } finally {
        conn.disconnect()
    }
}

const val POLL_MS = 5_000L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = AndroidSettings(getSharedPreferences("settings", Context.MODE_PRIVATE))
        setContent {
            var host by remember { mutableStateOf(settings.get(HOST_KEY).orEmpty()) }
            var token by remember { mutableStateOf(settings.get(TOKEN_KEY).orEmpty()) }
            var dashboard by remember { mutableStateOf<Dashboard?>(null) }
            var error by remember { mutableStateOf<String?>(null) }
            val paired = host.isNotBlank() && token.isNotBlank()

            LaunchedEffect(host, token) {
                while (paired) {
                    val result = withContext(Dispatchers.IO) { runCatching { fetchDashboard(host, token) } }
                    result
                        .onSuccess {
                            dashboard = it
                            error = null
                        }.onFailure { error = (it as? SyncError)?.message ?: "Sin conexión con el escritorio" }
                    delay(POLL_MS)
                }
            }

            App(
                settings,
                headlineState(dashboard?.sessions.orEmpty().map { it.state }),
                actions = {
                    if (paired) {
                        TextButton({
                            token = ""
                            dashboard = null
                            settings.set(TOKEN_KEY, "")
                        }) { Text("Desvincular") }
                    }
                },
            ) {
                val d = dashboard
                if (!paired || d == null) {
                    PairScreen(host, error) { h, code ->
                        host = h.trim()
                        token = normalizeCode(code)
                        settings.set(HOST_KEY, host)
                        settings.set(TOKEN_KEY, token)
                    }
                } else {
                    DashboardScreen(d)
                }
            }
        }
    }
}
