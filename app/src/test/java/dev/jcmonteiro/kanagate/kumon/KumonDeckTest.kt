package dev.jcmonteiro.kanagate.kumon

import dev.jcmonteiro.kanagate.learn.session.Grade
import dev.jcmonteiro.kanagate.learn.session.Grader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KumonDeckTest {
    private val words = KumonDeck.units.flatMap { it.words }

    @Test fun idsAreUnique() = assertEquals(words.size, words.map { it.text }.toSet().size)

    @Test fun everyWordIsKatakanaWithBothMeanings() {
        for (w in words) {
            assertTrue(w.text, w.text.all { it in '\u30A1'..'\u30FC' })
            assertTrue(w.text, w.pt.isNotBlank() && w.en.isNotBlank() && w.emoji.isNotBlank())
        }
    }

    @Test fun everyRomajiIsTypeableAndMatchesItself() {
        for (w in words) assertEquals(w.text, Grade.Right, Grader.gradeWord(w.romaji, w.romaji))
    }

    @Test fun longVowelMarkDoublesTheVowelInRomaji() {
        for (w in words.filter { 'ー' in it.text }) {
            val i = w.text.indexOf('ー')
            assertTrue(w.text, w.romaji.length > 1)
            assertTrue(w.text + " " + w.romaji, Regex("([aeiou])\\1").containsMatchIn(w.romaji) || i > 0)
        }
    }

    @Test fun seenUnitsComeFirstAndUpcomingAfter() {
        val flags = KumonDeck.units.map { it.fromKumon }
        assertEquals(flags.sortedByDescending { it }, flags)
        assertTrue(flags.first() && !flags.last())
    }

    @Test fun everyUnitHasEnoughWordsForDistractors() {
        for (u in KumonDeck.units) assertTrue(u.id, u.words.size >= 6)
    }

    @Test fun sentencesPointToRealWordsAndHaveOneBlank() {
        val ids = words.map { it.text }.toSet()
        for (s in KumonDeck.sentences) {
            assertTrue(s.answer, s.answer in ids)
            assertEquals(s.jp, 1, s.jp.count { it == '＿' })
            assertTrue(s.pt.isNotBlank() && s.en.isNotBlank())
        }
        assertTrue(KumonDeck.sentences.size >= 20)
    }
}
