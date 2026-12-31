package dev.jcmonteiro.kanagate.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MnemonicsTest {
    private val all = KanaData.hiragana + KanaData.katakana
    private val designPairs = listOf(
        "あお", "ぬめ", "ねれ", "ねわ", "れわ", "るろ", "さち", "きさ", "はほ", "いり",
        "シツ", "ソン", "クケ", "クタ", "ケタ",
    )

    @Test fun designPairsHaveDifferenceInBothLanguages() {
        for (p in designPairs) {
            val (a, b) = p.map { it.toString() }
            for (lang in Lang.values()) {
                val text = Mnemonics.difference(a, b, lang)
                assertNotNull("$p $lang", text)
                assertTrue("$p $lang: $text", text!!.contains(a) && text.contains(b))
                assertEquals(text, Mnemonics.difference(b, a, lang))
            }
            assertNotEquals(Mnemonics.difference(a, b, Lang.PT), Mnemonics.difference(a, b, Lang.EN))
        }
    }

    @Test fun designPairsAreLookalikes() {
        for (p in designPairs) {
            val a = all.first { it.char == p[0].toString() }
            assertTrue(p, KanaData.lookalikes(a).any { it.char == p[1].toString() })
        }
    }

    @Test fun everyLookalikeHasDifference() {
        for (k in all) for (o in KanaData.lookalikes(k)) for (lang in Lang.values()) {
            assertNotNull("${k.char}/${o.char}", Mnemonics.difference(k.char, o.char, lang))
        }
    }

    @Test fun differenceCoversVoicingMarks() {
        assertEquals("が tem dois tracinhos; か não.", Mnemonics.difference("か", "が", Lang.PT))
        assertEquals("ば tem dois tracinhos; ぱ tem uma bolinha.", Mnemonics.difference("ぱ", "ば", Lang.PT))
        val marked = Mnemonics.difference("ジ", "ヅ", Lang.EN)!!
        assertTrue(marked, marked.contains("ジ") && marked.contains("ヅ") && !marked.contains("シ"))
        assertNull(Mnemonics.difference("あ", "も", Lang.PT))
        assertNull(Mnemonics.difference("あ", "あ", Lang.PT))
    }

    @Test fun everyKanaHasMnemonicOrTipInBothLanguages() {
        for (k in all) for (lang in Lang.values()) {
            assertTrue("${k.char} $lang", !(Mnemonics.of(k.char, lang) ?: KanaData.tip(k.char, lang)).isNullOrBlank())
        }
        for (k in all) assertEquals(k.char, Mnemonics.of(k.char, Lang.PT) == null, Mnemonics.of(k.char, Lang.EN) == null)
    }

    @Test fun designVowelText() =
        assertEquals("Dois tracinhos lado a lado, como dois \"i\" sem pingo.", Mnemonics.of("い", Lang.PT))

    @Test fun pronunciationInBothLanguages() {
        for (r in listOf("shi", "chi", "tsu", "fu", "n", "ra", "ri", "ru", "re", "ro", "ji", "zu", "wo", "ha", "he")) {
            for (lang in Lang.values()) assertNotNull("$r $lang", Mnemonics.pronunciation(r, lang))
        }
        assertNull(Mnemonics.pronunciation("ka", Lang.PT))
    }
}
