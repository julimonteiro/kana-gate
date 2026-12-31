package dev.jcmonteiro.kanagate.learn

import java.time.Clock

/** Traz a pontuação antiga (0–5) para as caixas. Só lê; as chaves antigas ficam como estão. */
object LearnMigration {
    fun fromScores(score: (String) -> Int, clock: Clock, config: LearnConfig = LearnConfig()): LearnState {
        val now = clock.millis()
        val kana = Lots.all.flatMap { it.kanaIds }.mapIndexedNotNull { index, id ->
            val s = score(id)
            if (s <= 0) return@mapIndexedNotNull null
            val legacy = s >= 5
            val days = when {
                legacy -> index % (LEGACY_SPREAD_DAYS + 1)
                s >= 3 -> index % 4
                else -> 0
            }
            KanaState(
                id, box = minOf(s, 3), dueAt = config.dueInDays(clock, days),
                introducedAt = now, lastSeenAt = now, legacyMastered = legacy,
            )
        }
        return LearnState(kana = kana.associateBy { it.id })
    }
}
