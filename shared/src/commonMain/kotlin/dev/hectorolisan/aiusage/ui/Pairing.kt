package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.SYNC_PORT
import dev.hectorolisan.aiusage.formatCode

/** Value hidden under a blurred bar of its own width until clicked; click again to hide. */
@Composable
private fun Secret(value: String) {
    var shown by remember(value) { mutableStateOf(false) }
    val c = AppTheme.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClickLabel = if (shown) "Ocultar" else "Mostrar") { shown = !shown },
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = if (shown) c.brand else Color.Transparent)
        if (!shown) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(vertical = 4.dp)
                    .blur(6.dp)
                    .background(c.mutedForeground.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
            )
        }
    }
}

@Composable
private fun Chevron(open: Boolean) {
    val color = AppTheme.colors.mutedForeground
    Canvas(Modifier.size(12.dp).rotate(if (open) 180f else 0f)) {
        val path =
            Path().apply {
                moveTo(size.width * 0.2f, size.height * 0.35f)
                lineTo(size.width * 0.5f, size.height * 0.65f)
                lineTo(size.width * 0.8f, size.height * 0.35f)
            }
        drawPath(path, color, style = Stroke(width = 1.5.dp.toPx()))
    }
}

/** Desktop: where the phone should connect. Collapsed by default. */
@Composable
fun PairCard(
    address: String?,
    token: String,
    modifier: Modifier = Modifier,
    initiallyOpen: Boolean = false,
    onRegenerate: (() -> Unit)? = null,
    syncEnabled: Boolean = true,
    onSyncChange: ((Boolean) -> Unit)? = null,
) {
    var open by remember { mutableStateOf(initiallyOpen) }
    var confirm by remember { mutableStateOf(false) }
    val c = AppTheme.colors
    Column(
        modifier
            .clip(CardShape)
            .background(c.card)
            .border(1.dp, c.border, CardShape),
    ) {
        HRow(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = if (open) "Plegar" else "Desplegar") { open = !open }
                .padding(16.dp),
        ) {
            Text(
                if (syncEnabled) "CONECTAR EL MÓVIL" else "CONECTAR EL MÓVIL · DESACTIVADO",
                style = labelStyle(),
                color = c.mutedForeground,
                modifier = Modifier.weight(1f),
            )
            Chevron(open)
        }
        if (open && !syncEnabled) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
                Text(
                    "La sincronización está desactivada: el escritorio no acepta conexiones del móvil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.mutedForeground,
                )
                onSyncChange?.let { Action("Activar sincronización") { it(true) } }
            }
        }
        if (open && syncEnabled) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
                Text(
                    "Abre AI Usage en Android, en la misma red Wi-Fi, e introduce estos datos. " +
                        "Pulsa sobre un dato para mostrarlo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.mutedForeground,
                )
                PairRow("Dirección") {
                    if (address == null) EmptyText("Sin red local detectada") else Secret("$address:$SYNC_PORT")
                }
                PairRow("Código") { Secret(formatCode(token)) }
                if (onRegenerate != null) {
                    if (!confirm) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Action("Regenerar código") { confirm = true }
                            onSyncChange?.let { Action("Desactivar sincronización") { it(false) } }
                        }
                    } else {
                        Text(
                            "El código actual dejará de valer y los móviles vinculados tendrán que introducir el nuevo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.warning,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Action("Regenerar", c.warning) {
                                onRegenerate()
                                confirm = false
                            }
                            Action("Cancelar") { confirm = false }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Action(
    text: String,
    color: Color = AppTheme.colors.brand,
    onClick: () -> Unit,
) {
    Text(
        text.uppercase(),
        style = labelStyle(),
        color = color,
        modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
    )
}

@Composable
private fun PairRow(
    label: String,
    content: @Composable () -> Unit,
) {
    Row {
        Text(
            label.uppercase(),
            style = labelStyle(),
            color = AppTheme.colors.mutedForeground,
            modifier = Modifier.width(110.dp).padding(top = 8.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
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
                    "La dirección y el código están en «Conectar el móvil», arriba en la app de escritorio.",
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
