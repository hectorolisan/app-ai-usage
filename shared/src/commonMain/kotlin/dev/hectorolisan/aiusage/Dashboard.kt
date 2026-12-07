package dev.hectorolisan.aiusage

import dev.hectorolisan.aiusage.usage.Agent
import dev.hectorolisan.aiusage.usage.AgentLimits
import dev.hectorolisan.aiusage.usage.SessionSnapshot
import dev.hectorolisan.aiusage.usage.UsageSummary
import kotlinx.serialization.Serializable

/** Everything the UI shows; built by the desktop app, served as-is to Android. */
@Serializable
data class Dashboard(
    /** Agents installed on the desktop; only these are shown. */
    val agents: List<Agent> = emptyList(),
    val usage: UsageSummary = UsageSummary(),
    val limits: List<AgentLimits> = emptyList(),
    val sessions: List<SessionSnapshot> = emptyList(),
    val updatedAt: Long = 0,
)
