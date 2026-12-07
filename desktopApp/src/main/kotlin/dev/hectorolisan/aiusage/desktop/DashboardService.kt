package dev.hectorolisan.aiusage.desktop

import dev.hectorolisan.aiusage.Dashboard
import dev.hectorolisan.aiusage.usage.Agent
import dev.hectorolisan.aiusage.usage.liveSessions
import dev.hectorolisan.aiusage.usage.summarize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone

/** Builds the [Dashboard] from local agent files. */
class DashboardService(
    dirs: AgentDirs = AgentDirs.fromEnv(),
) {
    private val scanner = UsageScanner(dirs)
    private val limits = LimitsReader(dirs)
    private val state = MutableStateFlow(Dashboard())
    val dashboard: StateFlow<Dashboard> = state.asStateFlow()

    fun refresh(now: Long = System.currentTimeMillis()) {
        val scan = scanner.scan(now)
        val codexFiles = scanner.files(now).filter { it.first == Agent.Codex }.map { it.second }
        state.value =
            Dashboard(
                usage = summarize(scan.events, now, TimeZone.currentSystemDefault()),
                limits = listOf(limits.claude(now), limits.codex(codexFiles)),
                sessions = liveSessions(scan.sessions, now),
                updatedAt = now,
            )
    }
}
