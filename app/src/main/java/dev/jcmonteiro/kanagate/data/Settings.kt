package dev.jcmonteiro.kanagate.data

enum class ScriptMode { HIRAGANA, KATAKANA, MIX }

data class Settings(
    val apps: Set<String> = emptySet(),
    val graceSeconds: Int = 5,
    val scriptMode: ScriptMode = ScriptMode.MIX,
    val skipEnabled: Boolean = true,
    val skipDailyLimit: Int = 0,
    val newWordFirst: Boolean = true,
)

interface SettingsStore {
    fun load(): Settings
    fun save(settings: Settings)
}

class InMemorySettingsStore(private var settings: Settings = Settings()) : SettingsStore {
    override fun load(): Settings = settings
    override fun save(settings: Settings) { this.settings = settings }
}
