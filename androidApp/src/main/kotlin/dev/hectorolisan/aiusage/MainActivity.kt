package dev.hectorolisan.aiusage

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val unauthorized: Boolean = false,
) : Exception(message)

private const val MAX_BODY = 4 shl 20

/** GET the sealed desktop dashboard; blocking, call from IO. */
fun fetchDashboard(
    host: String,
    keys: SyncKeys,
): Dashboard {
    val conn = URL(syncUrl(host) + DASHBOARD_PATH).openConnection() as HttpURLConnection
    try {
        conn.connectTimeout = 4000
        conn.readTimeout = 6000
        conn.setRequestProperty("Authorization", "Bearer ${keys.auth}")
        return when (conn.responseCode) {
            200 -> {
                val body = conn.inputStream.use { it.readNBytes(MAX_BODY + 1) }
                if (body.size > MAX_BODY) throw SyncError("Respuesta demasiado grande")
                val json =
                    runCatching { keys.open(body) }.getOrElse { throw SyncError("Respuesta no válida del escritorio") }
                decodeDashboard(json)
            }

            401 -> {
                throw SyncError("Código incorrecto o regenerado en el escritorio", unauthorized = true)
            }

            else -> {
                throw SyncError("Error HTTP ${conn.responseCode}")
            }
        }
    } finally {
        conn.disconnect()
    }
}

const val POLL_MS = 5_000L

class MainActivity : ComponentActivity() {
    // Android 17+ blocks LAN access for apps targeting API 37 without this runtime permission.
    private fun hasLocalNetwork() =
        Build.VERSION.SDK_INT < 37 ||
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED

    private fun requestLocalNetwork() {
        if (!hasLocalNetwork()) requestPermissions(arrayOf(Manifest.permission.ACCESS_LOCAL_NETWORK), 1)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = AndroidSettings(getSharedPreferences("settings", Context.MODE_PRIVATE))
        requestLocalNetwork()
        setContent {
            var host by remember { mutableStateOf(settings.get(HOST_KEY).orEmpty()) }
            var token by remember { mutableStateOf(settings.get(TOKEN_KEY).orEmpty()) }
            var dashboard by remember { mutableStateOf<Dashboard?>(null) }
            var error by remember { mutableStateOf<String?>(null) }
            val paired = host.isNotBlank() && token.isNotBlank()

            LaunchedEffect(host, token) {
                if (!paired) return@LaunchedEffect
                val keys = withContext(Dispatchers.Default) { SyncKeys.derive(token) }
                while (true) {
                    val result = withContext(Dispatchers.IO) { runCatching { fetchDashboard(host, keys) } }
                    result
                        .onSuccess {
                            dashboard = it
                            error = null
                        }.onFailure {
                            if ((it as? SyncError)?.unauthorized == true) dashboard = null
                            error =
                                when {
                                    it is SyncError -> it.message
                                    !hasLocalNetwork() -> "Permite «Dispositivos cercanos» en los ajustes de la app"
                                    else -> "Sin conexión con el escritorio"
                                }
                        }
                    delay(POLL_MS)
                }
            }

            App {
                val d = dashboard
                if (!paired || d == null) {
                    PairScreen(host, error) { h, code ->
                        requestLocalNetwork()
                        host = h.trim()
                        token = normalizeCode(code)
                        settings.set(HOST_KEY, host)
                        settings.set(TOKEN_KEY, token)
                    }
                } else {
                    DashboardScreen(d) {
                        TextButton(
                            {
                                token = ""
                                dashboard = null
                                settings.set(TOKEN_KEY, "")
                            },
                            Modifier.align(Alignment.CenterHorizontally),
                        ) { Text("Desvincular") }
                    }
                }
            }
        }
    }
}
