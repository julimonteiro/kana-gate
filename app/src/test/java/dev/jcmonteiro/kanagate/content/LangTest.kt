package dev.jcmonteiro.kanagate.content

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LangTest {
    @Test
    fun portugueseLocalesUsePortuguese() {
        assertEquals(Lang.PT, Lang.of(Locale("pt", "BR")))
        assertEquals(Lang.PT, Lang.of(Locale("pt", "PT")))
    }

    @Test
    fun otherLocalesUseEnglish() {
        assertEquals(Lang.EN, Lang.of(Locale.UK))
        assertEquals(Lang.EN, Lang.of(Locale("es")))
    }

    @Test
    fun tipsExistInBothLanguages() {
        for (k in KanaData.hiragana + KanaData.katakana) {
            assertEquals(k.char, KanaData.tip(k.char, Lang.PT) == null, KanaData.tip(k.char, Lang.EN) == null)
        }
        assertTrue(KanaData.tip("シ", Lang.EN)!!.contains("Don't mix it up with ツ"))
        assertTrue(KanaData.tip("シ", Lang.PT)!!.contains("Não confunde com ツ"))
    }

    @Test
    fun everyWordHasBothMeanings() {
        for (w in KanaData.words) {
            assertTrue(w.text, w.meaning(Lang.PT).isNotBlank())
            assertTrue(w.text, w.meaning(Lang.EN).isNotBlank())
        }
    }

    @Test
    fun meaningsFollowLanguage() {
        val w = KanaData.words.first { it.text == "さくら" }
        assertEquals("cherry blossom", w.meaning(Lang.EN))
        assertEquals("cerejeira", w.meaning(Lang.PT))
    }
}
