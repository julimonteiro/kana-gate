package dev.jcmonteiro.kanagate.content

import org.junit.Assert.*
import org.junit.Test

class KanaDataTest {
    @Test fun hiraganaHas71() = assertEquals(71, KanaData.hiragana.size)
    @Test fun katakanaHas71() = assertEquals(71, KanaData.katakana.size)

    @Test fun katakanaMirrorsHiragana() {
        for (i in KanaData.hiragana.indices) {
            assertEquals(KanaData.hiragana[i].romaji, KanaData.katakana[i].romaji)
        }
    }

    @Test fun romajiSamples() {
        fun r(c: String) = (KanaData.hiragana + KanaData.katakana).first { it.char == c }.romaji
        assertEquals("a", r("あ"))
        assertEquals("shi", r("し"))
        assertEquals("tsu", r("ツ"))
        assertEquals("pa", r("ぱ"))
    }

    @Test fun everyWordUsesKnownKana() {
        val known = (KanaData.hiragana + KanaData.katakana).map { it.char }.toSet() +
            "ーっッゃゅょャュョ".map { it.toString() }
        for (w in KanaData.words) for (c in w.text) {
            assertTrue("${w.text}: $c", c.toString() in known)
        }
    }

    @Test fun wordScript() {
        assertEquals(WordScript.HIRAGANA, KanaData.words.first { it.text == "さくら" }.script)
        assertEquals(WordScript.KATAKANA, KanaData.words.first { it.text == "アイス" }.script)
        assertTrue(KanaData.words.any { it.script == WordScript.MIX })
    }

    @Test fun tipForShiMentionsTsu() {
        assertTrue(KanaData.tip("シ")!!.contains("ツ"))
        val shi = KanaData.katakana.first { it.char == "シ" }
        assertTrue(KanaData.confusables(shi).any { it.char == "ツ" })
        for (k in KanaData.hiragana + KanaData.katakana) {
            assertTrue(k.char, KanaData.confusables(k).isNotEmpty())
        }
    }
}
