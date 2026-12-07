package dev.hectorolisan.aiusage

import dev.hectorolisan.aiusage.usage.AgentLimits
import dev.hectorolisan.aiusage.usage.UsageSummary
import kotlinx.serialization.Serializable

/** Everything the UI shows; built by the desktop app, served as-is to Android. */
@Serializable
data class Dashboard(
    val usage: UsageSummary = UsageSummary(),
    val limits: List<AgentLimits> = emptyList(),
    val updatedAt: Long = 0,
)
