package dev.hectorolisan.aiusage

/** Tiny key-value store; each platform backs it (Preferences / SharedPreferences). */
interface SettingsStore {
    fun get(key: String): String?

    fun set(
        key: String,
        value: String,
    )
}

class MemorySettings : SettingsStore {
    private val map = mutableMapOf<String, String>()

    override fun get(key: String) = map[key]

    override fun set(
        key: String,
        value: String,
    ) {
        map[key] = value
    }
}
