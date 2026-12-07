package dev.hectorolisan.aiusage

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.ui.AiUsageTheme
import dev.hectorolisan.aiusage.ui.AppTheme
import dev.hectorolisan.aiusage.ui.Credit

@Composable
fun App(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit = {},
) {
    AiUsageTheme(dark) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                HorizontalDivider(color = AppTheme.colors.border)
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) { Credit() }
            }
        }
    }
}
