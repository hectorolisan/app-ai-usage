package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.SYNC_PORT
import dev.hectorolisan.aiusage.formatCode

/** Desktop: where the phone should connect. */
@Composable
fun PairDialog(
    addresses: List<String>,
    token: String,
    onDismiss: () -> Unit,
) {
    val c = AppTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onDismiss) { Text("Cerrar") } },
        title = { Text("Conectar el móvil", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Abre AI Usage en Android, en la misma red Wi-Fi, e introduce estos datos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.mutedForeground,
                )
                Text("DIRECCIÓN", style = labelStyle(), color = c.mutedForeground)
                if (addresses.isEmpty()) EmptyText("Sin red local detectada")
                addresses.forEach {
                    Text("$it:$SYNC_PORT", style = MaterialTheme.typography.headlineMedium, color = c.brand)
                }
                Text("CÓDIGO", style = labelStyle(), color = c.mutedForeground)
                Text(formatCode(token), style = MaterialTheme.typography.headlineMedium, color = c.brand)
            }
        },
    )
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
                    "En la app de escritorio pulsa «Móvil» para ver la dirección y el código.",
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
