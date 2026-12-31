package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.data.ScriptMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnMigrationTest {
    private val clock = TestClock()
    private val scheduler = Scheduler(clock)
    private fun migrate(vararg scores: Pair<String, Int>) = LearnMigration.fromScores({ scores.toMap()[it] ?: 0 }, clock)

    @Test fun scoreFiveStaysMastered() {
        val s = migrate("h:あ" to 5)
        val k = s.kana.getValue("h:あ")
        assertEquals(3, k.box)
        assertTrue(k.legacyMastered)
        assertEquals(Mastery.MASTERED, scheduler.mastery(k))
        assertFalse(s.onboarded)
        assertTrue(scheduler.overview(s, ScriptMode.MIX).hasLegacy)
    }

    @Test fun scoresMapToBoxes() {
        val s = migrate("h:あ" to 1, "h:い" to 2, "h:う" to 3, "h:え" to 4)
        assertEquals(listOf(1, 2, 3, 3), listOf("h:あ", "h:い", "h:う", "h:え").map { s.kana.getValue(it).box })
        assertTrue(s.kana.values.none { it.legacyMastered })
        assertTrue(scheduler.isDue(s.kana.getValue("h:あ")) && scheduler.isDue(s.kana.getValue("h:い")))
    }

    @Test fun emptyScoresIntroduceNothing() {
        assertEquals(LearnState(), migrate())
    }

    @Test fun dueDatesAreSpread() {
        fun perDay(score: Int): List<Int> {
            val s = LearnMigration.fromScores({ score }, clock)
            assertEquals(142, s.kana.size)
            assertEquals(s, LearnMigration.fromScores({ score }, clock))
            val days = s.kana.values.groupingBy { it.dueAt }.eachCount().toSortedMap()
            // só o primeiro dia está vencido, mesmo com a regra do relógio adiantado
            assertEquals(days.values.first(), scheduler.plan(s, ScriptMode.MIX).due.size)
            return days.values.toList()
        }
        assertEquals(listOf(36, 36, 35, 35), perDay(4))
        assertEquals(listOf(21, 21, 20, 20, 20, 20, 20), perDay(5))
    }

    @Test fun migrationDoesNotUseDailyLimit() {
        assertEquals(0, LearnMigration.fromScores({ 5 }, clock).newCount)
    }
}
