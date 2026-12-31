package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.data.MapKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyGoalTest {
    private val clock = TestClock("2026-12-30T12:00")
    private val kv = MapKeyValueStore()
    private val goal = DailyGoal(kv, clock)

    @Test fun startsAtZero() = assertEquals(0, goal.today())

    @Test fun addCountsToday() {
        assertEquals(1, goal.add())
        assertEquals(4, goal.add(3))
        assertEquals(4, goal.today())
    }

    @Test fun countSurvivesANewInstance() {
        goal.add(5)
        assertEquals(5, DailyGoal(kv, clock).today())
    }

    @Test fun dayTurnsAtFourInTheMorningNotAtMidnight() {
        goal.add(2)
        clock.set("2026-12-31T02:00")
        assertEquals(2, goal.today())
        clock.set("2026-12-31T04:00")
        assertEquals(0, goal.today())
    }

    @Test fun missingDaysCostNothing() {
        goal.add(7)
        clock.set("2027-01-05T12:00")
        assertEquals(0, goal.today())
        assertEquals(1, goal.add())
    }

    @Test fun weekHasSevenDaysOldestFirstEndingToday() {
        goal.add(3)
        clock.set("2026-12-31T12:00")
        goal.add(1)
        clock.set("2027-01-02T12:00")
        goal.add(9)
        assertEquals(listOf(0, 0, 0, 3, 1, 0, 9), goal.week())
    }

    @Test fun oldDaysAreTrimmed() {
        goal.add(1)
        clock.set("2027-02-15T12:00")
        goal.add(1)
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 1), goal.week())
        assertTrue(kv.get("dailyGoal")!!.length < 200)
    }

    @Test fun celebrationIsRememberedOnlyForTheDay() {
        assertFalse(goal.celebrated())
        goal.markCelebrated()
        assertTrue(goal.celebrated())
        clock.set("2026-12-31T12:00")
        assertFalse(goal.celebrated())
    }

    @Test fun corruptDataStartsFresh() {
        kv.put("dailyGoal", "{não é json")
        assertEquals(0, goal.today())
        assertEquals(1, goal.add())
    }
}
