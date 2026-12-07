package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.Dashboard
import dev.hectorolisan.aiusage.usage.liveSessions
import dev.hectorolisan.aiusage.usage.summarize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone

/** Builds the [Dashboard] from local agent files. */
class DashboardService(
    private val dirs: AgentDirs = AgentDirs.fromEnv(),
) {
    private val scanner = UsageScanner(dirs)
    private val state = MutableStateFlow(Dashboard())
    val dashboard: StateFlow<Dashboard> = state.asStateFlow()

    fun refresh(now: Long = System.currentTimeMillis()) {
        val scan = scanner.scan(now)
        state.value =
            Dashboard(
                agents = dirs.installed(),
                usage = summarize(scan.events, now, TimeZone.currentSystemDefault()),
                sessions = liveSessions(scan.sessions, now),
                updatedAt = now,
            )
    }
}
