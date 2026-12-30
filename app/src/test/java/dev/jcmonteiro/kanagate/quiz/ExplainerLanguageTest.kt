package dev.jcmonteiro.kanagate.quiz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplainerLanguageTest {
    private val shi = Question(QuestionKind.KANA_TO_ROMAJI, "k:シ", "シ", listOf("shi", "tsu", "so", "n"), 0)

    @Test
    fun englishExplanationUsesEnglishWords() {
        val e = Explainer.explain(shi, 1, TextsEn)
        assertEquals("シ is read shi.", e.how)
        assertEquals("tsu is the sound of ツ, not シ.", e.whyNot)
        assertTrue(e.tip!!.contains("Don't mix it up with ツ"))
    }

    @Test
    fun portugueseExplanationUsesPortugueseWords() {
        val e = Explainer.explain(shi, 1, TextsPt)
        assertEquals("シ lê-se shi.", e.how)
        assertEquals("tsu é o som de ツ, não de シ.", e.whyNot)
        assertTrue(e.tip!!.contains("Não confunde com ツ"))
    }

    @Test
    fun wordExplanationInEnglishDescribesSmallTsu() {
        val q = Question(QuestionKind.WORD_READING, "w:ロボット", "ロボット", listOf("robotto", "roboto", "robotsu", "robotte"), 0)
        val e = Explainer.explain(q, 1, TextsEn)
        assertTrue(e.how, e.how.contains("doubles the next consonant"))
        assertTrue(e.how, e.how.contains("Put together: robotto."))
        assertEquals("roboto is not how ロボット is read; it is read robotto.", e.whyNot)
    }
}
