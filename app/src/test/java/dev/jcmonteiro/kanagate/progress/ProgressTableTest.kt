package dev.jcmonteiro.kanagate.progress

import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.data.InMemoryProgressStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressTableTest {
    private val progress = InMemoryProgressStore()

    @Test
    fun levelBoundaries() {
        assertEquals(Level.NEW, ProgressTables.levelOf(0))
        assertEquals(Level.LEARNING, ProgressTables.levelOf(1))
        assertEquals(Level.LEARNING, ProgressTables.levelOf(2))
        assertEquals(Level.GOOD, ProgressTables.levelOf(3))
        assertEquals(Level.GOOD, ProgressTables.levelOf(4))
        assertEquals(Level.MASTERED, ProgressTables.levelOf(5))
    }

    @Test
    fun hiraganaTableCoversAll71Once() {
        val chars = ProgressTables.build(Script.HIRAGANA, progress).rows.flatMap { it.cells }.filterNotNull().map { it.kana.char }
        assertEquals(71, chars.size)
        assertEquals(KanaData.hiragana.map { it.char }.toSet(), chars.toSet())
    }

    @Test
    fun gapsAreWhereGojuonHasNoKana() {
        val rows = ProgressTables.build(Script.HIRAGANA, progress).rows.associateBy { it.label to it.cells.first()?.kana?.char }
        val y = rows.getValue("y" to "や").cells.map { it?.kana?.char }
        assertEquals(listOf("や", null, "ゆ", null, "よ"), y)
        val w = rows.getValue("w" to "わ").cells.map { it?.kana?.char }
        assertEquals(listOf("わ", null, null, null, "を"), w)
        val n = rows.getValue("n" to "ん").cells.map { it?.kana?.char }
        assertEquals(listOf("ん", null, null, null, null), n)
    }

    @Test
    fun rowLabelsAreRomajiConsonants() {
        val labels = ProgressTables.build(Script.HIRAGANA, progress).rows.map { it.label }
        assertEquals(listOf("", "k", "s", "t", "n", "h", "m", "y", "r", "w", "n", "g", "z", "d", "b", "p"), labels)
    }

    @Test
    fun cellsReflectScores() {
        progress.setScore("h:あ", 5)
        progress.setScore("h:か", 2)
        val cells = ProgressTables.build(Script.HIRAGANA, progress).rows.flatMap { it.cells }.filterNotNull().associateBy { it.kana.char }
        assertEquals(Level.MASTERED, cells.getValue("あ").level)
        assertEquals(5, cells.getValue("あ").score)
        assertEquals(Level.LEARNING, cells.getValue("か").level)
        assertEquals(Level.NEW, cells.getValue("い").level)
    }

    @Test
    fun katakanaTableUsesKatakanaScores() {
        progress.setScore("k:ア", 3)
        val kata = ProgressTables.build(Script.KATAKANA, progress).rows.flatMap { it.cells }.filterNotNull().associateBy { it.kana.char }
        val hira = ProgressTables.build(Script.HIRAGANA, progress).rows.flatMap { it.cells }.filterNotNull().associateBy { it.kana.char }
        assertEquals(Level.GOOD, kata.getValue("ア").level)
        assertEquals(Level.NEW, hira.getValue("あ").level)
        assertNull(kata["あ"])
    }

    @Test
    fun overviewCountsMasteredPerScript() {
        progress.setScore("h:あ", 5); progress.setScore("h:い", 5); progress.setScore("k:ア", 5); progress.setScore("k:イ", 4)
        val o = ProgressTables.overview(progress)
        assertEquals(2, o.hiraganaMastered)
        assertEquals(1, o.katakanaMastered)
        assertEquals(71, o.perScriptTotal)
        assertEquals(3, o.mastered)
        assertEquals(142, o.total)
    }
}
