package dev.jcmonteiro.kanagate.kumon

import dev.jcmonteiro.kanagate.data.MapKeyValueStore
import dev.jcmonteiro.kanagate.learn.TestClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KumonProgressTest {
    private val clock = TestClock("2026-12-31T12:00")
    private val kv = MapKeyValueStore()
    private val p = KumonProgress(kv, clock)
    private val first = KumonDeck.units.first().words.first().text

    @Test fun startsEmpty() {
        assertTrue(p.states().isEmpty())
        assertTrue(p.due().isEmpty())
    }

    @Test fun freshComesInDeckOrderAndIsCapped() {
        val f = p.fresh(5)
        assertEquals(5, f.size)
        assertEquals(first, f.first())
        assertEquals(KumonDeck.units.flatMap { it.words }.map { it.text }.take(5), f)
    }

    @Test fun introduceOpensBoxOneDueInTenMinutes() {
        p.introduce(first)
        val s = p.states().getValue(first)
        assertEquals(1, s.box)
        assertEquals(clock.millis() + 10 * 60_000, s.dueAt)
        assertFalse(first in p.fresh(50))
    }

    @Test fun aFreshInstallStartsEmptyAndNothingIsMarkedSeenOnItsOwn() {
        assertTrue(p.states().isEmpty())
        assertEquals(first, p.fresh(1).single())
        assertEquals(0, p.overview().seen)
    }

    @Test fun progressSavedByAnOlderVersionStillLoads() {
        kv.put("kumon", """{"seeded":true,"w":{"$first":[2,${clock.millis() + 86_400_000},${clock.millis()}]}}""")
        val loaded = KumonProgress(kv, clock)
        assertEquals(2, loaded.states().getValue(first).box)
        assertEquals(KumonDeck.units.first().words[1].text, loaded.fresh(1).single())
    }

    @Test fun rightClimbsWrongDropsAndBigDropsTwoBoxes() {
        p.introduce(first)
        assertEquals(2, p.record(first, true).box)
        assertEquals(1, p.record(first, false).box)
        repeat(4) { p.record(first, true) }
        assertEquals(5, p.states().getValue(first).box)
        assertEquals(3, p.record(first, false).box)
    }

    @Test fun boxNeverPassesSix() {
        p.introduce(first)
        repeat(10) { p.record(first, true) }
        assertEquals(6, p.states().getValue(first).box)
    }

    @Test fun dueListsLateOnesMostLateFirst() {
        p.introduce(first)
        val second = KumonDeck.units.first().words[1].text
        clock.set("2026-12-31T12:05")
        p.introduce(second)
        clock.set("2026-12-31T12:45")
        assertEquals(listOf(first, second), p.due())
    }

    @Test fun masteredNeedsBoxFour() {
        p.introduce(first)
        repeat(2) { p.record(first, true) }
        assertEquals(0, p.overview().mastered)
        p.record(first, true)
        assertEquals(1, p.overview().mastered)
    }

    @Test fun noFreshWordsWhileTooManyAreDue() {
        KumonDeck.units.flatMap { it.words }.take(12).forEach { p.introduce(it.text) }
        clock.set("2026-12-31T13:00")
        assertTrue(p.fresh(5).isEmpty())
    }

    @Test fun progressSurvivesANewInstanceAndCorruptDataStartsFresh() {
        p.introduce(first)
        assertEquals(1, KumonProgress(kv, clock).states().size)
        kv.put("kumon", "{nope")
        assertTrue(KumonProgress(kv, clock).states().isEmpty())
    }
}
