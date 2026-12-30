package dev.jcmonteiro.kanagate.gate

import android.content.Context
import dev.jcmonteiro.kanagate.data.JsonProgressStore
import dev.jcmonteiro.kanagate.data.JsonSettingsStore
import dev.jcmonteiro.kanagate.data.ProgressStore
import dev.jcmonteiro.kanagate.data.SettingsStore
import dev.jcmonteiro.kanagate.data.SharedPreferencesKeyValueStore
import dev.jcmonteiro.kanagate.quiz.QuizEngine
import java.time.Clock

/** Estado do processo, compartilhado entre o serviço de acessibilidade e a GateActivity. */
object GateRuntime {
    private var started = false
    val clock: Clock = Clock.systemDefaultZone()
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var progressStore: ProgressStore
        private set
    lateinit var engine: QuizEngine
        private set
    lateinit var policy: GatePolicy
        private set

    @Synchronized
    fun init(context: Context) {
        if (started) return
        val app = context.applicationContext
        val kv = SharedPreferencesKeyValueStore(app)
        settingsStore = JsonSettingsStore(kv)
        progressStore = JsonProgressStore(kv)
        engine = QuizEngine(progressStore, clock)
        val (ignored, neverGate) = Essentials.resolve(app.packageManager, app.packageName)
        policy = GatePolicy(ignored, neverGate, clock)
        started = true
    }
}
