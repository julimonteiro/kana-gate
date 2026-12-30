package dev.jcmonteiro.kanagate.gate

import dev.jcmonteiro.kanagate.data.InMemoryProgressStore
import dev.jcmonteiro.kanagate.data.Settings
import dev.jcmonteiro.kanagate.quiz.Explanation
import dev.jcmonteiro.kanagate.quiz.QuizEngine
import dev.jcmonteiro.kanagate.quiz.Texts
import dev.jcmonteiro.kanagate.quiz.TextsEn
import dev.jcmonteiro.kanagate.quiz.TextsPt
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertFalse
import org.junit.Test

class GateSessionLanguageTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-29T15:00:00Z"), ZoneId.of("America/Sao_Paulo"))

    private fun explanationsFor(texts: Texts): List<Explanation> {
        val progress = InMemoryProgressStore()
        val session = GateSession(
            QuizEngine(progress, clock, Random(7)), Settings(newWordFirst = false), progress, clock,
            onPassed = {}, onSkipped = {}, onDismissed = {}, texts = texts,
        )
        session.begin()
        val out = mutableListOf<Explanation>()
        repeat(20) {
            val q = (session.state.value as GateState.Asking).question
            session.answer((q.correctIndex + 1) % q.options.size)
            out += (session.state.value as GateState.Wrong).explanation
            session.continueAfterWrong()
        }
        return out
    }

    @Test
    fun englishSessionNeverShowsPortuguese() {
        explanationsFor(TextsEn).forEach { e ->
            val text = e.how + " " + e.whyNot + " " + (e.tip ?: "")
            listOf("não", "lê-se", "é o som", "escreve-se", "Juntando").forEach { assertFalse("$it em: $text", text.contains(it)) }
        }
    }

    @Test
    fun portugueseSessionNeverShowsEnglish() {
        explanationsFor(TextsPt).forEach { e ->
            val text = e.how + " " + e.whyNot + " " + (e.tip ?: "")
            listOf(" is read", "is the sound", "doesn't fit", "Put together", "Don't mix").forEach { assertFalse("$it em: $text", text.contains(it)) }
        }
    }
}
