package dev.hectorolisan.aiusage

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.hectorolisan.aiusage.goliat.Goliat
import dev.hectorolisan.aiusage.ui.Accent
import dev.hectorolisan.aiusage.ui.AccentPicker
import dev.hectorolisan.aiusage.ui.AiUsageTheme
import dev.hectorolisan.aiusage.ui.AppTheme
import dev.hectorolisan.aiusage.ui.Credit
import dev.hectorolisan.aiusage.usage.AgentState

const val ACCENT_KEY = "accent"

@Composable
fun App(
    settings: SettingsStore,
    goliatState: AgentState? = null,
    dark: Boolean = isSystemInDarkTheme(),
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit = {},
) {
    var accent by remember { mutableStateOf(Accent.fromKey(settings.get(ACCENT_KEY))) }
    AiUsageTheme(accent, dark) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Goliat(goliatState, 36.dp)
                    Text("AI Usage", style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.brand)
                    Spacer(Modifier.weight(1f))
                    actions()
                    AccentPicker(accent) {
                        accent = it
                        settings.set(ACCENT_KEY, it.name)
                    }
                }
                HorizontalDivider(color = AppTheme.colors.border)
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                HorizontalDivider(color = AppTheme.colors.border)
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) { Credit() }
            }
        }
    }
}
