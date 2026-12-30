package dev.jcmonteiro.kanagate.quiz

import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.WordScript
import dev.jcmonteiro.kanagate.data.InMemoryProgressStore
import dev.jcmonteiro.kanagate.data.MAX_SCORE
import dev.jcmonteiro.kanagate.data.ProgressStore
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.data.Settings
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class QuizEngineTest {
    private class MutableClock(var instant: Instant, private val zone: ZoneId = ZoneOffset.ofHours(-3)) : Clock() {
        override fun getZone(): ZoneId = zone
        override fun withZone(zone: ZoneId): Clock = MutableClock(instant, zone)
        override fun instant(): Instant = instant
    }

    private val noon = Instant.parse("2026-12-29T15:00:00Z")
    private val progress = InMemoryProgressStore()
    private val clock = MutableClock(noon)
    private fun engine(p: ProgressStore = progress, seed: Int = 1) = QuizEngine(p, clock, Random(seed))
    private val drill = Settings(newWordFirst = false)

    @Test fun firstRoundOfDayHasIntro() {
        val e = engine()
        val r = e.nextRound(Settings())
        assertNotNull(r.intro)
        assertEquals(QuestionKind.WORD_READING, r.question.kind)
        assertEquals("w:" + r.intro!!.text, r.question.itemId)
        assertNull(e.nextRound(Settings()).intro)
    }

    @Test fun newDayGivesNewIntro() {
        val e = engine()
        clock.instant = Instant.parse("2026-12-29T02:59:00Z") // 23:59 local do dia 28
        assertNotNull(e.nextRound(Settings()).intro)
        assertNull(e.nextRound(Settings()).intro)
        clock.instant = Instant.parse("2026-12-29T03:01:00Z") // 00:01 local do dia 29
        assertNotNull(e.nextRound(Settings()).intro)
    }

    @Test fun introNeverRepeatsSeenWord() {
        val e = engine()
        val seen = mutableSetOf<String>()
        repeat(KanaData.words.size) {
            val intro = e.nextRound(Settings()).intro!!
            assertTrue(seen.add(intro.text))
            clock.instant = clock.instant.plusSeconds(86400)
        }
    }

    @Test fun allWordsSeenFallsBackToDrill() {
        KanaData.words.forEach { progress.markWordSeen(it.text) }
        val r = engine().nextRound(Settings())
        assertNull(r.intro)
        assertNotEquals(QuestionKind.WORD_READING, r.question.kind)
    }

    @Test fun introRespectsScriptMode() {
        val e = engine()
        repeat(20) {
            val intro = e.nextRound(Settings(scriptMode = ScriptMode.HIRAGANA)).intro!!
            assertEquals(WordScript.HIRAGANA, intro.script)
            clock.instant = clock.instant.plusSeconds(86400)
        }
    }

    @Test fun optionsAreFourDistinct() {
        val e = engine()
        repeat(200) {
            val q = e.nextRound(drill).question
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.toSet().size)
            assertTrue(q.correctIndex in 0..3)
            val expected = when (q.kind) {
                QuestionKind.KANA_TO_ROMAJI ->
                    (KanaData.hiragana + KanaData.katakana).first { it.char == q.prompt }.romaji
                QuestionKind.ROMAJI_TO_KANA -> q.options[q.correctIndex].let { c ->
                    assertTrue(
                        (KanaData.hiragana + KanaData.katakana).any { it.char == c && it.romaji == q.prompt }
                    )
                    c
                }
                QuestionKind.HIRA_TO_KATA ->
                    KanaData.katakana[KanaData.hiragana.indexOfFirst { it.char == q.prompt }].char
                QuestionKind.WORD_READING -> fail("sem palavra no treino")
            }
            assertEquals(expected, q.options[q.correctIndex])
        }
    }

    @Test fun weakKanaAskedMoreOften() {
        (KanaData.hiragana + KanaData.katakana).forEach {
            progress.setScore((if (it.script.name == "HIRAGANA") "h:" else "k:") + it.char, MAX_SCORE)
        }
        progress.setScore("h:ぬ", 0)
        val e = engine()
        val counts = mutableMapOf<String, Int>()
        repeat(300) {
            val id = e.nextRound(drill).question.itemId
            counts[id] = (counts[id] ?: 0) + 1
        }
        assertEquals("h:ぬ", counts.maxByOrNull { it.value }!!.key)
    }

    @Test fun answerUpdatesScore() {
        val e = engine()
        val q = e.nextRound(drill).question
        progress.setScore(q.itemId, 2)
        assertTrue(e.answer(q, q.correctIndex))
        assertEquals(3, progress.score(q.itemId))
        progress.setScore(q.itemId, 5)
        e.answer(q, q.correctIndex)
        assertEquals(5, progress.score(q.itemId))
        progress.setScore(q.itemId, 4)
        assertFalse(e.answer(q, (q.correctIndex + 1) % 4))
        assertEquals(2, progress.score(q.itemId))
        progress.setScore(q.itemId, 1)
        e.answer(q, (q.correctIndex + 1) % 4)
        assertEquals(0, progress.score(q.itemId))
    }

    @Test fun hiraToKataOnlyInMixMode() {
        val e = engine()
        repeat(400) {
            assertNotEquals(
                QuestionKind.HIRA_TO_KATA,
                e.nextRound(drill.copy(scriptMode = ScriptMode.HIRAGANA)).question.kind,
            )
            assertNotEquals(
                QuestionKind.HIRA_TO_KATA,
                e.nextRound(drill.copy(scriptMode = ScriptMode.KATAKANA)).question.kind,
            )
        }
        assertTrue((1..400).any { e.nextRound(drill).question.kind == QuestionKind.HIRA_TO_KATA })
    }
}
