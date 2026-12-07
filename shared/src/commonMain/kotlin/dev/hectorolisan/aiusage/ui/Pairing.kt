package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.SYNC_PORT
import dev.hectorolisan.aiusage.formatCode

/** Same shape, no data: what is drawn while a secret is hidden. */
fun mask(text: String): String = text.map { if (it.isLetterOrDigit()) '•' else it }.joinToString("")

/** Blurred and masked until clicked; click again to hide. */
@Composable
private fun Secret(value: String) {
    var shown by remember { mutableStateOf(false) }
    val c = AppTheme.colors
    Column(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClickLabel = if (shown) "Ocultar" else "Mostrar") { shown = !shown },
    ) {
        Text(
            if (shown) value else mask(value),
            style = MaterialTheme.typography.titleLarge,
            color = c.brand,
            modifier = if (shown) Modifier else Modifier.blur(6.dp),
        )
        Text(if (shown) "Pulsa para ocultar" else "Pulsa para mostrar", style = labelStyle(), color = c.mutedForeground)
    }
}

/** Desktop: where the phone should connect. */
@Composable
fun PairCard(
    addresses: List<String>,
    token: String,
    modifier: Modifier = Modifier,
) {
    val c = AppTheme.colors
    Card(modifier, "Conectar el móvil") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Abre AI Usage en Android, en la misma red Wi-Fi, e introduce estos datos.",
                style = MaterialTheme.typography.bodySmall,
                color = c.mutedForeground,
            )
            HRow(gap = 24) {
                Column {
                    Text("DIRECCIÓN", style = labelStyle(), color = c.mutedForeground)
                    if (addresses.isEmpty()) EmptyText("Sin red local detectada")
                    addresses.forEach { Secret("$it:$SYNC_PORT") }
                }
                Column {
                    Text("CÓDIGO", style = labelStyle(), color = c.mutedForeground)
                    Secret(formatCode(token))
                }
            }
        }
    }
}

/** Android: enter the desktop address and code. */
@Composable
fun PairScreen(
    initialHost: String,
    error: String?,
    onConnect: (host: String, code: String) -> Unit,
) {
    var host by remember { mutableStateOf(initialHost) }
    var code by remember { mutableStateOf("") }
    val c = AppTheme.colors
    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Card(Modifier.widthIn(max = 420.dp).fillMaxWidth(), "Conectar con el escritorio") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "La dirección y el código aparecen al final de la app de escritorio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.mutedForeground,
                )
                OutlinedTextField(
                    host,
                    { host = it },
                    label = { Text("Dirección") },
                    placeholder = { Text("192.168.1.20:$SYNC_PORT") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    code,
                    { code = it },
                    label = { Text("Código") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.destructive) }
                Button(
                    { onConnect(host, code) },
                    enabled = host.isNotBlank() && code.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Conectar") }
            }
        }
    }
}
