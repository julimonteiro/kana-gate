package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.data.ScriptMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LotsTest {
    private fun chars(lot: Lot) = lot.kanaIds.joinToString("") { it.drop(2) }

    @Test fun coversAll142Once() {
        val ids = Lots.all.flatMap { it.kanaIds }
        assertEquals(142, ids.size)
        assertEquals((KanaData.hiragana + KanaData.katakana).map(Lots::idOf).toSet(), ids.toSet())
        assertEquals(Lots.all.size, Lots.all.map { it.id }.toSet().size)
    }

    @Test fun followsDesignOrder() {
        assertEquals(
            listOf(
                "あいうえお", "かきくけこ", "さしすせそ", "たちつてと", "なにぬねの", "はひふへほ", "まみむめも",
                "やゆよ", "らりるれろ", "わをん", "がぎぐげご", "ざじずぜぞ", "だぢづでど", "ばびぶべぼ", "ぱぴぷぺぽ",
                "アイウエオ", "カキクケコ", "サスセ", "タチテト", "ナニヌネノ", "ハヒフヘホ", "マミムメモ",
                "ヤユヨ", "ラリルレロ", "ワヲシン", "ツソ", "ガギグゲゴ", "ザジズゼゾ", "ダヂヅデド", "バビブベボ", "パピプペポ",
            ),
            Lots.all.map(::chars),
        )
    }

    @Test fun modeSelectsScript() {
        assertTrue(Lots.forMode(ScriptMode.HIRAGANA).flatMap { it.kanaIds }.all { it.startsWith("h:") })
        assertEquals("アイウエオ", chars(Lots.forMode(ScriptMode.KATAKANA).first()))
        assertEquals(Lots.all, Lots.forMode(ScriptMode.MIX))
    }

    @Test fun idsRoundTrip() {
        val a = Lots.kana("k:ア")!!
        assertEquals(Script.KATAKANA, a.script)
        assertEquals("k:ア", Lots.idOf(a))
        assertNull(Lots.kana("w:ねこ"))
    }
}
