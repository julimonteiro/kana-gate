package dev.jcmonteiro.kanagate.quiz

import dev.jcmonteiro.kanagate.data.InMemoryProgressStore
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.data.Settings
import java.time.Clock
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ExplainerTest {
    private fun q(kind: QuestionKind, prompt: String, options: List<String>, correct: Int) =
        Question(kind, "x", prompt, options, correct)

    @Test fun kanaToRomaji() {
        val e = Explainer.explain(q(QuestionKind.KANA_TO_ROMAJI, "シ", listOf("shi", "tsu", "so", "n"), 0), 1)
        assertEquals("シ = shi", e.correct)
        assertTrue(e.whyNot.contains("tsu"))
        assertTrue(e.whyNot.contains("ツ"))
        assertTrue(e.tip!!.contains("ツ"))
    }

    @Test fun romajiToKana() {
        val e = Explainer.explain(q(QuestionKind.ROMAJI_TO_KANA, "tsu", listOf("シ", "ツ", "ソ", "ン"), 1), 0)
        assertTrue(e.whyNot.contains("シ"))
        assertTrue(e.whyNot.contains("shi"))
    }

    @Test fun hiraToKata() {
        val e = Explainer.explain(q(QuestionKind.HIRA_TO_KATA, "し", listOf("シ", "ツ", "ソ", "ン"), 0), 2)
        assertTrue(e.how.contains("し"))
        assertTrue(e.how.contains("シ"))
        assertTrue(e.whyNot.contains("ソ"))
        assertTrue(e.whyNot.contains("so"))
    }

    @Test fun wordReading() {
        val e = Explainer.explain(
            q(QuestionKind.WORD_READING, "さくら", listOf("sakura", "sakuru", "sakara", "sukura"), 0), 1,
        )
        assertEquals("sakura", e.correct)
        assertTrue(e.how.contains("さ=sa"))
        assertTrue(e.how.contains("く=ku"))
        assertTrue(e.how.contains("ら=ra"))
        assertTrue(e.whyNot.contains("sakuru"))
    }

    @Test fun neverBlank() {
        val clock = Clock.systemDefaultZone()
        for (mode in ScriptMode.values()) {
            val engine = QuizEngine(InMemoryProgressStore(), clock, Random(7))
            val settings = Settings(scriptMode = mode, newWordFirst = true)
            repeat(300) { i ->
                val question = engine.nextRound(if (i % 10 == 0) settings else settings.copy(newWordFirst = false)).question
                for (wrong in question.options.indices.filter { it != question.correctIndex }) {
                    val e = Explainer.explain(question, wrong)
                    assertTrue("$question $wrong", e.correct.isNotBlank() && e.how.isNotBlank() && e.whyNot.isNotBlank())
                }
            }
        }
    }
}
