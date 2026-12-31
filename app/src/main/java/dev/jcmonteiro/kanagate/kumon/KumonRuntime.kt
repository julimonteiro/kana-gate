package dev.jcmonteiro.kanagate.kumon

import android.content.Context
import dev.jcmonteiro.kanagate.data.SharedPreferencesKeyValueStore
import dev.jcmonteiro.kanagate.learn.LearnRuntime

/** Instância única do trilho Kumon no processo. */
object KumonRuntime {
    private var progressOrNull: KumonProgress? = null

    @Synchronized
    fun progress(context: Context): KumonProgress {
        LearnRuntime.init(context)
        return progressOrNull ?: KumonProgress(
            SharedPreferencesKeyValueStore(context.applicationContext), LearnRuntime.clock,
        ).also { progressOrNull = it }
    }
}
