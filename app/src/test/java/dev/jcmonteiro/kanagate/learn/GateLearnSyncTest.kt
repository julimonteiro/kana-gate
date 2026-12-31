package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.data.JsonProgressStore
import dev.jcmonteiro.kanagate.data.MapKeyValueStore
import dev.jcmonteiro.kanagate.data.Settings
import dev.jcmonteiro.kanagate.gate.GateSession
import dev.jcmonteiro.kanagate.gate.GateState
import dev.jcmonteiro.kanagate.quiz.Question
import dev.jcmonteiro.kanagate.quiz.QuestionKind
import dev.jcmonteiro.kanagate.quiz.QuizEngine
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GateLearnSyncTest {
    private val clock = TestClock()
    private val kv = MapKeyValueStore()
    private val progress = JsonProgressStore(kv)
    // Como em LearnRuntime.init: a migração acontece antes da primeira resposta do gate.
    private val repo = JsonLearnRepository(kv, progress, clock).also { it.state() }
    private val engine = QuizEngine(progress, clock, Random(1)) { q, chosen, ok ->
        GateAnswers.toAnswer(q, chosen, ok)?.let(repo::record)
    }
    private val nu = Question(QuestionKind.KANA_TO_ROMAJI, "h:ぬ", "ぬ", listOf("nu", "me", "ne", "no"), 0)

    @Test fun gateMissMakesDueKeepsBox() {
        repo.introduce("h:ぬ", IntroSource.PLACEMENT)
        val before = repo.state().kana.getValue("h:ぬ")
        assertTrue(engine.answer(nu, 0))
        assertEquals(before, repo.state().kana.getValue("h:ぬ"))
        assertFalse(engine.answer(nu, 1))
        assertEquals(before.copy(dueAt = clock.millis()), repo.state().kana.getValue("h:ぬ"))
        assertEquals(Confusion("h:ぬ", "h:め", listOf(clock.millis())), repo.state().confusions.single())
        assertEquals(0, repo.state().recentTyped.size)
        assertEquals(0, progress.score("h:ぬ")) // +1 e depois -2, como sempre
    }

    @Test fun gateNeverIntroduces() {
        engine.answer(nu, 0)
        engine.answer(nu, 1)
        assertEquals(LearnState(), repo.state())
    }

    @Test fun callbackFailureStillPasses() {
        val broken = QuizEngine(progress, clock, Random(1)) { _, _, _ -> error("curso quebrado") }
        var passed = false
        val session = GateSession(
            broken, Settings(newWordFirst = false), progress, clock,
            onPassed = { passed = true }, onSkipped = {}, onDismissed = {},
        )
        session.begin()
        val first = (session.state.value as GateState.Asking).question
        session.answer((first.correctIndex + 1) % 4)
        session.continueAfterWrong()
        session.answer((session.state.value as GateState.Asking).question.correctIndex)
        assertTrue(passed)
    }

    @Test fun onlyKanaAndRomajiQuestionsAreTranslated() {
        assertEquals(
            Answer("h:ぬ", ExerciseKind.KANA_TO_ROMAJI, AnswerMode.GATE, false, "h:め"),
            GateAnswers.toAnswer(nu, 1, false),
        )
        assertEquals(
            Answer("k:シ", ExerciseKind.ROMAJI_TO_KANA, AnswerMode.GATE, false, "k:ツ"),
            GateAnswers.toAnswer(Question(QuestionKind.ROMAJI_TO_KANA, "k:シ", "shi", listOf("ツ", "シ", "ソ", "ン"), 1), 0, false),
        )
        assertNull(GateAnswers.toAnswer(nu, 0, true)!!.answeredId)
        assertNull(GateAnswers.toAnswer(nu.copy(kind = QuestionKind.HIRA_TO_KATA), 1, false))
        assertNull(GateAnswers.toAnswer(nu.copy(kind = QuestionKind.WORD_READING, itemId = "w:ねこ"), 1, false))
    }
}
