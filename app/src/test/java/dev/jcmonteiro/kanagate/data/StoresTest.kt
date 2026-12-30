package dev.jcmonteiro.kanagate.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StoresTest {
    @Test
    fun settingsRoundTrip() {
        val kv = MapKeyValueStore()
        val s = Settings(
            apps = setOf("com.a", "com.b"), graceMinutes = 12, scriptMode = ScriptMode.KATAKANA,
            skipEnabled = false, skipDailyLimit = 3, newWordFirst = false,
        )
        JsonSettingsStore(kv).save(s)
        assertEquals(s, JsonSettingsStore(kv).load())
    }

    @Test
    fun scoresAndSeenWordsRoundTrip() {
        val kv = MapKeyValueStore()
        val p = JsonProgressStore(kv)
        p.setScore("h:あ", 3); p.setScore("k:ア", MAX_SCORE)
        p.markWordSeen("さくら")
        p.setLastGateDay("2026-12-29")
        p.addSkip("2026-12-29")
        val q = JsonProgressStore(kv)
        assertEquals(3, q.score("h:あ"))
        assertEquals(MAX_SCORE, q.score("k:ア"))
        assertEquals(setOf("さくら"), q.seenWords())
        assertEquals("2026-12-29", q.lastGateDay())
        assertEquals(1, q.skipsOn("2026-12-29"))
        assertEquals(Stats(1, 1), q.stats())
    }

    @Test
    fun missingKeysLoadDefaults() {
        val kv = MapKeyValueStore()
        kv.put("schema", "1")
        assertEquals(Settings(), JsonSettingsStore(kv).load())
        val p = JsonProgressStore(kv)
        assertEquals(0, p.score("h:あ"))
        assertEquals(emptySet<String>(), p.seenWords())
        assertEquals(null, p.lastGateDay())
        assertEquals(0, p.skipsOn("2026-12-29"))
    }

    @Test
    fun garbageJsonDoesNotCrashAndKeepsOtherData() {
        val kv = MapKeyValueStore()
        val p = JsonProgressStore(kv)
        p.markWordSeen("さくら")
        kv.put("scores", "{not json")
        val q = JsonProgressStore(kv)
        assertEquals(0, q.score("h:あ"))
        assertEquals(setOf("さくら"), q.seenWords())
        q.setScore("h:あ", 2)
        assertEquals(2, JsonProgressStore(kv).score("h:あ"))
        assertEquals(setOf("さくら"), JsonProgressStore(kv).seenWords())
    }

    @Test
    fun garbageSettingsFieldKeepsOtherFields() {
        val kv = MapKeyValueStore()
        kv.put("settings", """{"schema":1,"graceMinutes":"x","scriptMode":"NOPE","skipDailyLimit":4}""")
        val s = JsonSettingsStore(kv).load()
        assertEquals(5, s.graceMinutes)
        assertEquals(ScriptMode.MIX, s.scriptMode)
        assertEquals(4, s.skipDailyLimit)
        kv.put("settings", "][")
        assertEquals(Settings(), JsonSettingsStore(kv).load())
    }

    @Test
    fun futureSchemaStillLoadsKnownKeys() {
        val kv = MapKeyValueStore()
        kv.put("schema", "99")
        kv.put("settings", """{"schema":99,"graceMinutes":9,"extra":true}""")
        kv.put("scores", """{"h:あ":4}""")
        assertEquals(9, JsonSettingsStore(kv).load().graceMinutes)
        assertEquals(4, JsonProgressStore(kv).score("h:あ"))
    }

    @Test
    fun skipsAreCountedPerDay() {
        val p = JsonProgressStore(MapKeyValueStore())
        p.addSkip("2026-12-29"); p.addSkip("2026-12-29"); p.addSkip("2026-12-30")
        assertEquals(2, p.skipsOn("2026-12-29"))
        assertEquals(1, p.skipsOn("2026-12-30"))
        assertEquals(0, p.skipsOn("2026-12-31"))
    }
}
