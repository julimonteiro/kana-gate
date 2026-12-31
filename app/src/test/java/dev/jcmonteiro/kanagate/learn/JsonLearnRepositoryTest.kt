package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.data.JsonProgressStore
import dev.jcmonteiro.kanagate.data.JsonSettingsStore
import dev.jcmonteiro.kanagate.data.KeyValueStore
import dev.jcmonteiro.kanagate.data.MapKeyValueStore
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonLearnRepositoryTest {
    private class SpyStore(private val kv: KeyValueStore = MapKeyValueStore()) : KeyValueStore {
        val writes = mutableListOf<String>()
        override fun get(key: String) = kv.get(key)
        override fun put(key: String, value: String) { writes += key; kv.put(key, value) }
        override fun all() = kv.all()
        override fun replaceAll(data: Map<String, String>) = kv.replaceAll(data)
    }

    private val clock = TestClock()
    private val kv = SpyStore()
    private val progress = JsonProgressStore(kv)
    private fun repo() = JsonLearnRepository(kv, progress, clock)
    private val a = "h:あ"
    private fun typed(ok: Boolean, mode: AnswerMode = AnswerMode.REVIEW, answered: String? = null) =
        Answer(a, ExerciseKind.TYPE_ROMAJI, mode, ok, answered, 900)

    @Test fun oldKeysAreNeverRewrittenByMigration() {
        JsonSettingsStore(kv).save(Settings(graceSeconds = 9))
        progress.setScore(a, 5); progress.setScore("w:ねこ", 2)
        progress.markWordSeen("ねこ"); progress.setLastGateDay("2026-12-29"); progress.addSkip("2026-12-29")
        val old = listOf("schema", "settings", "scores", "seen", "skips", "lastGateDay")
        val before = old.associateWith { kv.get(it) }
        kv.writes.clear()
        assertTrue(repo().state().kana.getValue(a).legacyMastered)
        assertEquals(listOf("learn"), kv.writes.distinct())
        assertEquals(before, old.associateWith { kv.get(it) })
    }

    @Test fun loadIsIdempotent() {
        progress.setScore(a, 4)
        val first = repo().state()
        clock.set("2027-02-01T12:00")
        progress.setScore("h:い", 5) // depois de migrado, scores não entra mais no curso
        kv.writes.clear()
        assertEquals(first, repo().state())
        assertEquals(first, repo().state())
        assertTrue(kv.writes.isEmpty())
    }

    @Test fun everythingRoundTrips() {
        val r = repo()
        r.introduce(a, IntroSource.LESSON)
        r.setOnboarded()
        clock.set("2026-12-30T13:00")
        r.record(typed(false, answered = "h:お"))
        r.record(Answer(a, ExerciseKind.LISTEN, AnswerMode.PRACTICE, true))
        assertEquals(
            LearnState(
                kana = mapOf(
                    a to KanaState(
                        a, 1, clock.at("2026-12-30T13:10"), clock.at("2026-12-30T12:00"), clock.at("2026-12-30T13:00"),
                        mapOf(ExerciseKind.TYPE_ROMAJI to KindStats(0, 1), ExerciseKind.LISTEN to KindStats(1, 0)), 900,
                    ),
                ),
                confusions = listOf(Confusion(a, "h:お", listOf(clock.millis()))),
                recentTyped = listOf(false), newDay = "2026-12-30", newCount = 1, onboarded = true,
            ),
            repo().state(),
        )
    }

    @Test fun corruptLearnIsKeptAndRebuilt() {
        progress.setScore(a, 5)
        for (bad in listOf("{not json", "[]", "", "{}", """{"v":1,"kana":3}""")) {
            kv.put("learn", bad)
            val s = repo().state()
            assertEquals(bad, kv.get("learn.corrupt"))
            assertTrue(s.kana.getValue(a).legacyMastered)
            assertEquals(s, repo().state())
        }
    }

    @Test fun badEntryDropsOnlyItself() {
        kv.put(
            "learn",
            """{"v":1,"onboarded":"x","newCount":"y","typed":[true,"z",false],
            "kana":{"h:あ":{"box":4,"due":123,"kinds":{"NOPE":[1,2],"LISTEN":[3,4],"WORD":7}},
            "h:い":{"box":9,"due":1},"h:う":{"due":1},"h:え":5,"x:?":{"box":1,"due":1},"h:お":{"box":2,"due":"abc"}},
            "confusions":[7,{"shown":"h:ぬ","answered":"h:め","times":[5,"q"]},{"shown":"h:ぬ"}]}""",
        )
        val s = repo().state()
        assertEquals(setOf(a), s.kana.keys)
        assertEquals(4, s.kana.getValue(a).box)
        assertEquals(mapOf(ExerciseKind.LISTEN to KindStats(3, 4)), s.kana.getValue(a).byKind)
        assertEquals(listOf(Confusion("h:ぬ", "h:め", listOf(5L))), s.confusions)
        assertEquals(listOf(true, false), s.recentTyped)
        assertNull(kv.get("learn.corrupt"))
    }

    @Test fun futureVersionLoads() {
        kv.put("learn", """{"v":9,"new":{},"onboarded":true,"kana":{"h:あ":{"box":5,"due":77,"extra":[1]}}}""")
        val s = repo().state()
        assertEquals(5, s.kana.getValue(a).box)
        assertTrue(s.onboarded)
    }

    @Test fun courseMirrorsScore() {
        fun run(score: Int, box: Int, answer: Answer): Int {
            progress.setScore(a, score)
            kv.put("learn", """{"v":1,"kana":{"h:あ":{"box":$box,"due":1}}}""")
            repo().record(answer)
            return progress.score(a)
        }
        assertEquals(3, run(1, 2, typed(true)))
        assertEquals(5, run(5, 2, typed(true)))
        assertEquals(5, run(0, 6, typed(true)))
        assertEquals(2, run(5, 4, typed(false)))
        assertEquals(0, run(0, 4, typed(false)))
        assertEquals(1, run(1, 4, typed(true, AnswerMode.PRACTICE)))
        assertEquals(4, run(4, 1, typed(false, AnswerMode.PRACTICE)))
    }

    @Test fun recordForNewKanaReturnsNull() {
        assertNull(repo().record(typed(true)))
        assertEquals(0, progress.score(a))
    }

    @Test fun clearConfusionRemovesBothDirections() {
        kv.put(
            "learn",
            """{"v":1,"kana":{},"confusions":[{"shown":"h:ぬ","answered":"h:め","times":[1]},
            {"shown":"h:め","answered":"h:ぬ","times":[1]},{"shown":"h:る","answered":"h:ろ","times":[1]}]}""",
        )
        repo().clearConfusion("h:め", "h:ぬ")
        assertEquals(listOf("h:る"), repo().state().confusions.map { it.shownId })
    }

    @Test fun planAndOverviewReadStoredState() {
        val r = repo()
        assertEquals(5, r.plan(ScriptMode.MIX).fresh.size)
        assertFalse(r.overview(ScriptMode.MIX).onboarded)
        r.introduce(a, IntroSource.LESSON)
        assertEquals(clock.at("2026-12-30T12:10"), r.overview(ScriptMode.MIX).nextDueAt)
    }
}
