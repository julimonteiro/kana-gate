package dev.jcmonteiro.kanagate.data

enum class ScriptMode { HIRAGANA, KATAKANA, MIX }

data class Settings(
    /** Apps emergenciais: o quiz aparece neles, mas com botão Skip sem limite. Os demais não têm Skip. */
    val skipApps: Set<String> = EMERGENCY_DEFAULTS,
    val graceSeconds: Int = 5,
    val scriptMode: ScriptMode = ScriptMode.MIX,
    val newWordFirst: Boolean = true,
    /** Meta diária de perguntas; 0 = desligada. */
    val dailyGoal: Int = 20,
) {
    companion object {
        /** Apps de emergência de partida (mensagens, carteiras, transporte, 2FA, alarmes, remédio). */
        val EMERGENCY_DEFAULTS: Set<String> = setOf(
            "com.google.android.apps.messaging", "com.whatsapp", "com.google.android.contacts",
            "com.google.android.apps.walletnfcrel", "com.mercadopago.wallet", "com.ubercab",
            "com.google.android.apps.adm", "com.beemdevelopment.aegis", "com.okta.android.auth",
            "proton.android.pass", "com.google.android.deskclock", "com.verisure.securitasdirect.owa",
            "com.futsch1.medtimer",
        )
    }
}

interface SettingsStore {
    fun load(): Settings
    fun save(settings: Settings)
}

class InMemorySettingsStore(private var settings: Settings = Settings()) : SettingsStore {
    override fun load(): Settings = settings
    override fun save(settings: Settings) { this.settings = settings }
}
