package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.QueueItem
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseFactoryTest {
    private val factory = ExerciseFactory(Random(3))
    private val choices = ExerciseKind.values().filter { !it.typed }
    private fun make(ref: String, kind: ExerciseKind, seen: Set<String>) =
        factory.create(QueueItem(ref, kind, AnswerMode.PRACTICE), seen)

    /** Ids das opções, no silabário do exercício. */
    private fun ids(ex: Exercise): List<String> = ex.options.map { o ->
        SessionKana.all.entries.first { (_, k) -> k.script == ex.kana!!.script && (k.char == o || k.romaji == o) }.key
    }

    @Test fun optionsDistinctAndNoHomophones() {
        val seen = SessionKana.all.keys
        for (id in seen) for (kind in choices) {
            val ex = make(id, kind, seen)
            assertEquals("$id $kind", 4, ex.options.size)
            assertEquals("$id $kind ${ex.options}", 4, ids(ex).map { SessionKana.sound(SessionKana.all.getValue(it)) }.toSet().size)
            assertEquals(1, ex.options.count { it == ex.correct })
        }
    }

    @Test fun onlySeenKana() {
        val seen = setOf("h:あ", "h:い", "h:う", "h:え", "h:ぬ", "h:め", "k:ア", "k:シ")
        repeat(50) {
            for (id in seen.filter { it.startsWith("h:") }) for (kind in choices) {
                assertTrue(ids(make(id, kind, seen)).all { it in seen })
            }
        }
    }

    @Test fun firstLotHasFourOptions() {
        val lot = setOf("h:あ", "h:い", "h:う", "h:え", "h:お")
        for (seen in listOf(setOf("h:あ"), setOf("h:あ", "h:い"))) for (kind in choices) {
            val got = ids(make("h:あ", kind, seen))
            assertEquals(4, got.size)
            assertTrue(got.all { it in lot })
            assertTrue(got.containsAll(seen))
        }
    }

    @Test fun noAmbiguousListening() {
        val seen = SessionKana.all.keys
        for (id in listOf("h:ぢ", "h:づ", "k:ヂ", "k:ヅ")) {
            assertEquals(ExerciseKind.KANA_TO_ROMAJI, make(id, ExerciseKind.LISTEN, seen).item.kind)
            assertEquals(ExerciseKind.KANA_TO_ROMAJI, make(id, ExerciseKind.ROMAJI_TO_KANA, seen).item.kind)
        }
        assertEquals(ExerciseKind.ROMAJI_TO_KANA, make("h:を", ExerciseKind.LISTEN, seen).item.kind)
        repeat(100) {
            assertTrue("を" !in make("h:お", ExerciseKind.LISTEN, seen).options)
            assertTrue("ぢ" !in make("h:じ", ExerciseKind.LISTEN, seen).options)
        }
    }

    @Test fun lookalikesComeFirst() = repeat(20) {
        val ex = make("k:シ", ExerciseKind.ROMAJI_TO_KANA, SessionKana.all.keys)
        assertTrue("ツ" in ex.options && "ン" in ex.options)
    }

    @Test fun listeningHidesTheAnswerAndSpeaksKatakana() {
        val ex = make("h:は", ExerciseKind.LISTEN, SessionKana.all.keys)
        assertEquals("", ex.prompt)
        assertEquals("ハ", ex.speech)
        assertEquals("は", ex.correct)
        assertNull(make("h:は", ExerciseKind.TYPE_ROMAJI, SessionKana.all.keys).speech)
    }

    @Test fun typedHasNoOptionsAndExactlyOneSubject() {
        val kana = make("k:シ", ExerciseKind.TYPE_ROMAJI, emptySet())
        assertEquals("シ" to "shi", kana.prompt to kana.correct)
        assertTrue(kana.options.isEmpty() && kana.word == null)
        assertNotEquals(null, kana.kana)
        val word = make("w:ねこ", ExerciseKind.WORD, emptySet())
        assertEquals("ねこ" to "neko", word.prompt to word.correct)
        assertTrue(word.options.isEmpty() && word.kana == null && word.word != null)
    }

    @Test fun helperCoversAllKanaOnce() {
        val inLots = SessionKana.lots.flatten()
        assertEquals(142, inLots.size)
        assertEquals(SessionKana.all.keys, inLots.toSet())
    }
}
