package dev.hectorolisan.aiusage

import kotlin.math.roundToLong

/** Time until [at] as "2 h 05 min", "3 d 4 h" or "ahora". */
fun formatUntil(
    at: Long,
    now: Long,
): String {
    val min = (at - now) / 60_000
    return when {
        min <= 0 -> "ahora"
        min < 60 -> "$min min"
        min < 1440 -> "${min / 60} h ${(min % 60).toString().padStart(2, '0')} min"
        else -> "${min / 1440} d ${min % 1440 / 60} h"
    }
}

/** Compact token count: 950, 1.2K, 3.4M, 1.1B. */
fun formatTokens(n: Long): String {
    if (n < 1_000) return n.toString()
    val (value, suffix) =
        when {
            n < 1_000_000 -> n / 1e3 to "K"
            n < 1_000_000_000 -> n / 1e6 to "M"
            else -> n / 1e9 to "B"
        }
    val rounded = (value * 10).roundToLong() / 10.0
    val text = if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
    return text + suffix
}
