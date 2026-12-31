package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.data.ScriptMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchedulerTest {
    private val clock = TestClock()
    private val scheduler = Scheduler(clock)
    private val a = "h:あ"

    private fun kana(id: String = a, box: Int = 1, dueAt: Long = clock.millis() - 1, legacy: Boolean = false) =
        KanaState(id, box, dueAt, introducedAt = 1, lastSeenAt = 1, legacyMastered = legacy)
    private fun stateOf(vararg k: KanaState) = LearnState(kana = k.associateBy { it.id })
    private fun typed(ok: Boolean, id: String = a, mode: AnswerMode = AnswerMode.REVIEW, answered: String? = null, ms: Long? = null) =
        Answer(id, ExerciseKind.TYPE_ROMAJI, mode, ok, answered, ms)
    private fun LearnState.box(id: String = a) = kana.getValue(id).box
    private fun LearnState.due(id: String = a) = kana.getValue(id).dueAt
    private fun rows(n: Int, mode: ScriptMode = ScriptMode.MIX) = Lots.forMode(mode).take(n).flatMap { it.kanaIds }
    private val later get() = clock.millis() + 60_000

    @Test fun introductionSetsBoxAndDue() {
        val lesson = scheduler.introduce(LearnState(), a, IntroSource.LESSON)
        assertEquals(1, lesson.box())
        assertEquals(clock.at("2026-12-30T12:10"), lesson.due())
        val known = scheduler.introduce(LearnState(), a, IntroSource.ALREADY_KNOWN)
        assertEquals(2, known.box())
        assertEquals(clock.at("2026-12-31T04:00"), known.due())
        val placed = rows(1).fold(LearnState()) { s, id -> scheduler.introduce(s, id, IntroSource.PLACEMENT) }
        assertEquals(setOf(3), placed.kana.values.map { it.box }.toSet())
        assertEquals(
            setOf(clock.at("2026-12-31T04:00"), clock.at("2027-01-01T04:00"), clock.at("2027-01-02T04:00")),
            placed.kana.values.map { it.dueAt }.toSet(),
        )
    }

    @Test fun introducingTwiceOrUnknownDoesNothing() {
        val s = stateOf(kana(box = 5))
        assertEquals(s, scheduler.introduce(s, a, IntroSource.LESSON))
        assertEquals(s, scheduler.introduce(s, "w:ねこ", IntroSource.LESSON))
    }

    @Test fun dueHitMovesUp() {
        val expected = mapOf(
            1 to "2026-12-31T04:00", 2 to "2027-01-02T04:00", 3 to "2027-01-06T04:00",
            4 to "2027-01-15T04:00", 5 to "2027-02-03T04:00", 6 to "2027-02-03T04:00",
        )
        for ((box, due) in expected) {
            val s = scheduler.apply(stateOf(kana(box = box)), typed(true))
            assertEquals(minOf(6, box + 1), s.box())
            assertEquals(clock.at(due), s.due())
        }
    }

    @Test fun earlyHitDoesNotMove() {
        val s = scheduler.apply(stateOf(kana(box = 2, dueAt = later)), typed(true))
        assertEquals(2, s.box())
        assertEquals(later, s.due())
        assertEquals(KindStats(right = 1), s.kana.getValue(a).byKind[ExerciseKind.TYPE_ROMAJI])
    }

    @Test fun practiceNeverMovesBox() {
        val before = stateOf(kana(box = 4))
        for (ok in listOf(true, false)) for (kind in ExerciseKind.entries) {
            val s = scheduler.apply(before, Answer(a, kind, AnswerMode.PRACTICE, ok))
            assertEquals(4, s.box())
            assertEquals(before.due(), s.due())
            assertEquals(1, s.kana.getValue(a).byKind.size)
            assertTrue(s.recentTyped.isEmpty())
        }
    }

    @Test fun onlyTypingCanBeReview() {
        val s = scheduler.apply(stateOf(kana(box = 2)), Answer(a, ExerciseKind.KANA_TO_ROMAJI, AnswerMode.REVIEW, true))
        assertEquals(2, s.box())
    }

    @Test fun missFromFourDropsTwo() {
        for ((from, to) in mapOf(1 to 1, 2 to 1, 3 to 1, 4 to 2, 5 to 3, 6 to 4)) {
            assertEquals(to, scheduler.apply(stateOf(kana(box = from)), typed(false)).box())
        }
        assertEquals(clock.at("2026-12-31T04:00"), scheduler.apply(stateOf(kana(box = 4)), typed(false)).due())
        assertEquals(clock.at("2026-12-30T12:10"), scheduler.apply(stateOf(kana(box = 3)), typed(false)).due())
    }

    @Test fun legacyMissLosesMastered() {
        val before = stateOf(kana(box = 3, legacy = true))
        assertEquals(Mastery.MASTERED, scheduler.mastery(before.kana[a]))
        val miss = scheduler.apply(before, typed(false))
        assertEquals(1, miss.box())
        assertEquals(Mastery.LEARNING, scheduler.mastery(miss.kana[a]))
        val hit = scheduler.apply(before, typed(true)).kana.getValue(a)
        assertFalse(hit.legacyMastered)
        assertEquals(Mastery.MASTERED, scheduler.mastery(hit))
    }

    @Test fun masteryFollowsBoxes() {
        assertEquals(Mastery.NEW, scheduler.mastery(null))
        assertEquals(
            listOf(Mastery.LEARNING, Mastery.LEARNING, Mastery.GOOD, Mastery.MASTERED, Mastery.MASTERED, Mastery.MASTERED),
            (1..6).map { scheduler.mastery(kana(box = it)) },
        )
    }

    @Test fun answerForNewKanaIsIgnored() {
        assertEquals(LearnState(), scheduler.apply(LearnState(), typed(false, answered = "h:お")))
    }

    @Test fun recentTypedKeepsLastTwenty() {
        var s = stateOf(kana(box = 1))
        repeat(20) { s = scheduler.apply(s, typed(false)) }
        s = scheduler.apply(s, typed(true))
        assertEquals(List(19) { false } + true, s.recentTyped)
    }

    @Test fun responseTimeIsAveragedAndNullIgnored() {
        var s = scheduler.apply(stateOf(kana()), typed(true, ms = 1000))
        assertEquals(1000L, s.kana.getValue(a).avgMs)
        s = scheduler.apply(s, typed(true, ms = 2000))
        assertEquals(1250L, s.kana.getValue(a).avgMs)
        s = scheduler.apply(s, typed(true, ms = null))
        assertEquals(1250L, s.kana.getValue(a).avgMs)
    }

    @Test fun duePutsMostLateFirst() {
        val now = clock.millis()
        val s = stateOf(kana("h:あ", dueAt = now), kana("h:い", dueAt = now - 50), kana("h:う", dueAt = later), kana("k:ア", dueAt = now - 99))
        assertEquals(listOf("k:ア", "h:い", "h:あ"), scheduler.plan(s, ScriptMode.MIX).due)
        val hira = scheduler.plan(s, ScriptMode.HIRAGANA)
        assertEquals(listOf("h:い", "h:あ"), hira.due)
        assertTrue("com revisões vencidas, a próxima é agora", hira.nextDueAt!! <= clock.millis())
    }

    @Test fun nextDueIsTheFutureOneOnlyWhenNothingIsDue() {
        val s = stateOf(kana("h:あ", dueAt = later), kana("h:い", dueAt = later + 5_000))
        assertEquals(later, scheduler.plan(s, ScriptMode.MIX).nextDueAt)
    }

    @Test fun newLotConditions() {
        fun fresh(s: LearnState) = scheduler.plan(s, ScriptMode.MIX).fresh
        assertEquals(rows(1), fresh(LearnState()))
        val ready = rows(3).map { kana(it, box = 2, dueAt = later) }
        fun with(change: (Int, KanaState) -> KanaState) = stateOf(*ready.mapIndexed(change).toTypedArray())
        val ok = with { _, k -> k }
        assertEquals(Lots.all[3].kanaIds, fresh(ok))
        // até 10 vencidos
        assertEquals(5, fresh(with { i, k -> if (i < 10) k.copy(dueAt = 0) else k }).size)
        assertEquals(0, fresh(with { i, k -> if (i < 11) k.copy(dueAt = 0) else k }).size)
        // 80% na caixa >= 2 (12 de 15)
        assertEquals(5, fresh(with { i, k -> if (i < 3) k.copy(box = 1) else k }).size)
        assertEquals(0, fresh(with { i, k -> if (i < 4) k.copy(box = 1) else k }).size)
        // 70% nas últimas 20; menos de 20 não conta
        assertEquals(5, fresh(ok.copy(recentTyped = List(20) { it < 14 })).size)
        assertEquals(0, fresh(ok.copy(recentTyped = List(20) { it < 13 })).size)
        assertEquals(5, fresh(ok.copy(recentTyped = List(19) { false })).size)
        // lote começado: só o que falta
        val partial = stateOf(*rows(1).take(2).map { kana(it, box = 2, dueAt = later) }.toTypedArray())
        assertEquals(rows(1).drop(2), fresh(partial))
    }

    @Test fun dailyNewLimit() {
        var s = LearnState()
        rows(2).take(8).forEach { s = scheduler.introduce(s, it, IntroSource.LESSON) }
        s = s.copy(kana = s.kana.mapValues { it.value.copy(box = 2, dueAt = later) })
        assertEquals(8, s.newCount)
        assertEquals(rows(2).takeLast(2), scheduler.plan(s, ScriptMode.MIX).fresh)
        rows(2).takeLast(2).forEach { s = scheduler.introduce(s, it, IntroSource.ALREADY_KNOWN) }
        assertTrue(scheduler.plan(s, ScriptMode.MIX).fresh.isEmpty())
        clock.set("2026-12-31T04:00")
        s = s.copy(kana = s.kana.mapValues { it.value.copy(dueAt = later) })
        assertEquals(5, scheduler.plan(s, ScriptMode.MIX).fresh.size)
        assertEquals(1, scheduler.introduce(s, "h:さ", IntroSource.LESSON).newCount)
    }

    @Test fun placementDoesNotUseDailyLimit() {
        val s = rows(3).fold(LearnState()) { acc, id -> scheduler.introduce(acc, id, IntroSource.PLACEMENT) }
        assertEquals(0, s.newCount)
        assertEquals(5, scheduler.plan(s, ScriptMode.MIX).fresh.size)
    }

    @Test fun katakanaNeedsHiragana() {
        val hira = rows(15, ScriptMode.HIRAGANA)
        fun s(good: Int) = stateOf(*hira.mapIndexed { i, id -> kana(id, box = if (i < good) 3 else 2, dueAt = later) }.toTypedArray())
        assertTrue(scheduler.plan(s(56), ScriptMode.MIX).fresh.isEmpty())
        assertEquals("k:ア", scheduler.plan(s(57), ScriptMode.MIX).fresh.first())
        assertEquals("k:ア", scheduler.plan(LearnState(), ScriptMode.KATAKANA).fresh.first())
        assertTrue(scheduler.plan(s(71), ScriptMode.HIRAGANA).fresh.isEmpty())
    }

    @Test fun clockMovedBackDoesNotFreeze() {
        var s = scheduler.apply(stateOf(kana(box = 1)), typed(true))
        s = scheduler.introduce(s, "h:い", IntroSource.LESSON)
        assertFalse(scheduler.isDue(s.kana.getValue(a)))
        clock.set("2025-01-01T12:00")
        assertTrue(scheduler.isDue(s.kana.getValue(a)))
        assertTrue(scheduler.isDue(s.kana.getValue("h:い")))
        assertEquals(clock.millis(), scheduler.plan(s, ScriptMode.MIX).nextDueAt)
        assertEquals(3, scheduler.apply(s, typed(true)).box())
        assertEquals(1, scheduler.introduce(s, "h:う", IntroSource.LESSON).newCount)
    }

    @Test fun dayStartsAtFour() {
        clock.set("2026-12-31T02:00") // ainda é o dia 30
        assertEquals(clock.at("2026-12-31T04:00"), scheduler.apply(stateOf(kana(box = 1)), typed(true)).due())
        val s = scheduler.introduce(LearnState(), a, IntroSource.LESSON)
        clock.set("2026-12-31T03:59")
        assertEquals(2, scheduler.introduce(s, "h:い", IntroSource.LESSON).newCount)
        clock.set("2026-12-31T04:00")
        assertEquals(1, scheduler.introduce(s, "h:い", IntroSource.LESSON).newCount)
    }

    @Test fun confusionNeedsTwoInSevenDaysInAnyDirection() {
        val base = stateOf(kana("h:ぬ"), kana("h:め"))
        val one = scheduler.apply(base, typed(false, "h:ぬ", answered = "h:め"))
        assertNull(scheduler.plan(one, ScriptMode.MIX).confusion)
        clock.set("2027-01-05T12:00")
        val two = scheduler.apply(one, typed(false, "h:め", AnswerMode.PRACTICE, answered = "h:ぬ"))
        assertEquals(setOf("h:ぬ", "h:め"), scheduler.plan(two, ScriptMode.MIX).confusion!!.toList().toSet())
        assertNull(scheduler.plan(two, ScriptMode.KATAKANA).confusion)
        clock.set("2027-01-06T12:01")
        assertNull(scheduler.plan(two, ScriptMode.MIX).confusion)
    }

    @Test fun confusionPicksWorstPairAmongIntroduced() {
        val now = clock.millis()
        val s = stateOf(kana("h:ぬ"), kana("h:め"), kana("h:る"), kana("h:ろ")).copy(
            confusions = listOf(
                Confusion("h:ぬ", "h:め", List(2) { now }), Confusion("h:る", "h:ろ", List(3) { now }),
                Confusion("h:ぬ", "h:ね", List(9) { now }),
            ),
        )
        assertEquals("h:る" to "h:ろ", scheduler.plan(s, ScriptMode.MIX).confusion)
    }

    @Test fun confusionIgnoresHomophonesOtherScriptAndKeepsTen() {
        var s = stateOf(kana("h:ぢ"), kana("h:ぬ"))
        s = scheduler.apply(s, typed(false, "h:ぢ", answered = "h:じ"))
        s = scheduler.apply(s, typed(false, "h:ぬ", answered = "k:メ"))
        s = scheduler.apply(s, typed(false, "h:ぬ", answered = "h:ぬ"))
        assertTrue(s.confusions.isEmpty())
        repeat(12) { s = scheduler.apply(s, typed(false, "h:ぬ", answered = "h:め")) }
        assertEquals(10, s.confusions.single().times.size)
    }

    @Test fun overviewCountsMasteryAndNextSession() {
        val s = stateOf(
            *rows(5, ScriptMode.HIRAGANA).map { kana(it, box = 4, dueAt = 0) }.toTypedArray(),
            kana("k:ア", box = 3, dueAt = later, legacy = true),
        )
        val o = scheduler.overview(s, ScriptMode.MIX)
        assertEquals(listOf(26, 25, 1, 71), listOf(o.mastered, o.hiraganaMastered, o.katakanaMastered, o.perScript))
        assertEquals(20, o.reviews)
        assertEquals(0, o.fresh)
        assertEquals(clock.millis(), o.nextDueAt) // há revisões vencidas: a próxima é agora
        assertTrue(o.hasLegacy)
        assertEquals(142, o.mastery.size)
        assertEquals(Mastery.NEW, o.mastery["k:イ"])
        val empty = scheduler.overview(LearnState(), ScriptMode.MIX)
        assertEquals(5, empty.fresh)
        assertFalse(empty.hasLegacy)
        assertNotNull(empty.mastery[a])
    }
}
