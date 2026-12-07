package dev.hectorolisan.aiusage.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
private fun Swatch(
    accent: Accent,
    size: Int = 14,
) {
    Box(
        Modifier
            .size(size.dp)
            .background(accent.primary, CircleShape)
            .border(1.dp, AppTheme.colors.border, CircleShape),
    )
}

@Composable
fun AccentPicker(
    accent: Accent,
    onChange: (Accent) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier
                .size(32.dp)
                .border(1.dp, AppTheme.colors.border, CircleShape)
                .clickable { open = true }
                .semantics { contentDescription = "Color principal" },
            contentAlignment = Alignment.Center,
        ) { Swatch(accent, 16) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Accent.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Swatch(option)
                            Text(option.label)
                        }
                    },
                    onClick = {
                        onChange(option)
                        open = false
                    },
                )
            }
        }
    }
}
