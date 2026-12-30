package dev.jcmonteiro.kanagate.gate

import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.data.InMemoryProgressStore
import dev.jcmonteiro.kanagate.data.ProgressStore
import dev.jcmonteiro.kanagate.data.Settings
import dev.jcmonteiro.kanagate.data.Stats
import dev.jcmonteiro.kanagate.quiz.QuestionKind
import dev.jcmonteiro.kanagate.quiz.QuizEngine
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GateSessionTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-29T15:00:00Z"), ZoneId.of("America/Sao_Paulo"))
    private val noIntro = Settings(newWordFirst = false)

    private class Rig(settings: Settings, val progress: ProgressStore, clock: Clock, seed: Int = 1) {
        val events = mutableListOf<String>()
        val session = GateSession(
            QuizEngine(progress, clock, Random(seed)), settings, progress, clock,
            onPassed = { events += "passed" },
            onSkipped = { events += "skipped" },
            onDismissed = { events += "dismissed" },
        )
    }

    private fun rig(settings: Settings = noIntro, progress: ProgressStore = InMemoryProgressStore()) =
        Rig(settings, progress, clock)

    private fun GateSession.asking() = (state.value as GateState.Asking).question

    @Test
    fun introThenAskingOnFirstRoundOfDay() {
        val r = rig(Settings())
        r.session.begin()
        val intro = r.session.state.value as GateState.Intro
        assertEquals(QuestionKind.WORD_READING, intro.question.kind)
        assertTrue(KanaData.words.any { it.text == intro.word.text })
        r.session.startQuestion()
        assertEquals(intro.question, r.session.asking())
    }

    @Test
    fun noIntroGoesStraightToAsking() {
        val r = rig()
        r.session.begin()
        assertTrue(r.session.state.value is GateState.Asking)
    }

    @Test
    fun correctAnswerPassesAndCallsOnPassed() {
        val r = rig()
        r.session.begin()
        r.session.answer(r.session.asking().correctIndex)
        assertEquals(GateState.Passed, r.session.state.value)
        assertEquals(listOf("passed"), r.events)
    }

    @Test
    fun wrongAnswerShowsExplanationThenNewQuestionUntilCorrect() {
        val r = rig()
        r.session.begin()
        repeat(3) {
            val q = r.session.asking()
            r.session.answer((q.correctIndex + 1) % q.options.size)
            val wrong = r.session.state.value as GateState.Wrong
            assertTrue(wrong.explanation.whyNot.isNotBlank())
            assertTrue(r.events.isEmpty())
            r.session.continueAfterWrong()
            assertEquals(wrong.next, r.session.asking())
        }
        r.session.answer(r.session.asking().correctIndex)
        assertEquals(listOf("passed"), r.events)
    }

    @Test
    fun skipAllowedByDefaultAndDoesNotChangeScores() {
        val r = rig()
        assertTrue(r.session.canSkip)
        r.session.begin()
        val itemId = r.session.asking().itemId
        r.session.skip()
        assertEquals(listOf("skipped"), r.events)
        assertEquals(0, r.progress.score(itemId))
        assertEquals(Stats(0, 0), r.progress.stats())
    }

    @Test
    fun skipBlockedWhenDisabled() {
        val r = rig(Settings(newWordFirst = false, skipEnabled = false))
        assertFalse(r.session.canSkip)
        r.session.begin()
        r.session.skip()
        assertTrue(r.events.isEmpty())
        assertTrue(r.session.state.value is GateState.Asking)
    }

    @Test
    fun skipDailyLimitStopsSkipping() {
        val progress = InMemoryProgressStore()
        val settings = Settings(newWordFirst = false, skipDailyLimit = 2)
        repeat(2) {
            val r = rig(settings, progress)
            r.session.begin(); r.session.skip()
            assertEquals(listOf("skipped"), r.events)
        }
        val third = rig(settings, progress)
        assertFalse(third.session.canSkip)
        third.session.begin(); third.session.skip()
        assertTrue(third.events.isEmpty())
    }

    @Test
    fun dismissNeverPasses() {
        val r = rig()
        r.session.begin()
        r.session.dismiss()
        assertEquals(listOf("dismissed"), r.events)
    }

    @Test
    fun answersAfterPassedAreIgnored() {
        val r = rig()
        r.session.begin()
        r.session.answer(r.session.asking().correctIndex)
        r.session.answer(0)
        r.session.dismiss()
        assertEquals(listOf("passed"), r.events)
    }
}
