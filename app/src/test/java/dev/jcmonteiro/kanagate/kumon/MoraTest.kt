package dev.jcmonteiro.kanagate.kumon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoraTest {
    private fun split(t: String, @Suppress("UNUSED_PARAMETER") r: String) = Morae.split(t).map { it.kana to it.romaji }

    @Test fun plainWordsSplitOneKanaPerMora() =
        assertEquals(listOf("パ" to "pa", "ン" to "n"), split("パン", "pan"))

    @Test fun smallYaYuYoJoinTheKanaBefore() {
        assertEquals(listOf("ジャ" to "ja", "ム" to "mu"), split("ジャム", "jamu"))
        assertEquals(listOf("ニュ" to "nyu", "ー" to "u", "ス" to "su"), split("ニュース", "nyuusu"))
    }

    @Test fun smallVowelsJoinTheKanaBefore() =
        assertEquals(listOf("ソ" to "so", "ファ" to "fa", "ー" to "a"), split("ソファー", "sofaa"))

    @Test fun longVowelMarkRepeatsTheVowelBefore() =
        assertEquals(listOf("コ" to "ko", "ー" to "o", "ヒ" to "hi", "ー" to "i"), split("コーヒー", "koohii"))

    @Test fun smallTsuIsItsOwnMoraWithTheDoubledConsonant() =
        assertEquals(listOf("コ" to "ko", "ッ" to "p", "プ" to "pu"), split("コップ", "koppu"))

    @Test fun everyDeckWordSplitsAndRejoinsToItsRomaji() {
        for (w in KumonDeck.units.flatMap { it.words }) {
            val m = Morae.split(w.text)
            assertEquals(w.text, w.romaji, m.joinToString("") { it.romaji })
            assertEquals(w.text, w.text, m.joinToString("") { it.kana })
            assertTrue(w.text, m.all { it.romaji.isNotEmpty() })
        }
    }
}
