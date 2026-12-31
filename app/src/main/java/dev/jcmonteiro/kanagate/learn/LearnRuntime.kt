package dev.jcmonteiro.kanagate.learn

import android.content.Context
import dev.jcmonteiro.kanagate.data.JsonProgressStore
import dev.jcmonteiro.kanagate.data.SharedPreferencesKeyValueStore
import java.time.Clock

/** Instância única do curso no processo, compartilhada entre o gate e as telas. */
object LearnRuntime {
    private var started = false
    val clock: Clock = Clock.systemDefaultZone()
    lateinit var repository: LearnRepository
        private set
    lateinit var dailyGoal: DailyGoal
        private set

    @Synchronized
    fun init(context: Context) {
        if (started) return
        val kv = SharedPreferencesKeyValueStore(context.applicationContext)
        repository = JsonLearnRepository(kv, JsonProgressStore(kv), clock)
        dailyGoal = DailyGoal(kv, clock)
        started = true
        // Migra já: um erro no gate antes da primeira leitura baixaria o score que seria importado.
        repository.state()
    }
}
