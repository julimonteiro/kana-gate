package dev.jcmonteiro.kanagate.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryStoresTest {
    @Test
    fun defaultsMatchSpec() {
        val s = Settings()
        assertEquals(Settings.EMERGENCY_DEFAULTS, s.skipApps)
        assertTrue("com.whatsapp" in s.skipApps)
        assertTrue("com.google.android.apps.messaging" in s.skipApps)
        assertTrue("com.ubercab" in s.skipApps)
        assertEquals(5, s.graceSeconds)
        assertEquals(ScriptMode.MIX, s.scriptMode)
        assertTrue(s.newWordFirst)
    }

    @Test
    fun progressStatsCountMasteredAndSeen() {
        val p = InMemoryProgressStore()
        p.setScore("h:あ", MAX_SCORE)
        p.setScore("h:い", MAX_SCORE - 1)
        p.markWordSeen("さくら")
        assertEquals(Stats(mastered = 1, seenWords = 1), p.stats())
    }

    @Test
    fun skipsAreCountedPerDay() {
        val p = InMemoryProgressStore()
        p.addSkip("2026-12-29"); p.addSkip("2026-12-29"); p.addSkip("2026-12-30")
        assertEquals(2, p.skipsOn("2026-12-29"))
        assertEquals(1, p.skipsOn("2026-12-30"))
        assertEquals(0, p.skipsOn("2026-12-31"))
    }
}
