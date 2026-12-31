package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.KanaState
import dev.jcmonteiro.kanagate.learn.LearnConfig
import dev.jcmonteiro.kanagate.learn.LearnState
import dev.jcmonteiro.kanagate.learn.QueueItem
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.learn.StudyPlan
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionBuilderTest {
    private val hiragana = SessionKana.all.keys.filter { it.startsWith("h:") }
    private val lot = listOf("k:ア", "k:イ", "k:ウ", "k:エ", "k:オ")

    private fun learned(ids: Collection<String>, box: Int = 2) =
        LearnState(kana = ids.associateWith { KanaState(it, box, 0, 0, 0) })

    private fun build(
        due: List<String> = emptyList(), fresh: List<String> = emptyList(), confusion: Pair<String, String>? = null,
        state: LearnState = learned(hiragana), type: SessionType = SessionType.COURSE, listen: Boolean = true, seed: Int = 1,
    ) = SessionBuilder(LearnConfig(), Random(seed)).build(StudyPlan(due, fresh, confusion, null), state, type, listen)

    private fun List<QueueItem>.count(kind: ExerciseKind?) = count { it.kind == kind }

    @Test fun dueBeforeNew() {
        val due = hiragana.take(6)
        val q = build(due, lot)
        assertEquals(due, q.take(6).map { it.ref })
        assertTrue(q.take(6).all { it.kind == ExerciseKind.TYPE_ROMAJI && it.mode == AnswerMode.REVIEW })
        assertEquals(null, q[6].kind)
        assertTrue(q.drop(6).none { it.mode == AnswerMode.REVIEW })
    }

    @Test fun respectsCaps() {
        for (seed in 1..20) {
            val confusion = "h:ぬ" to "h:め"
            val review = build(hiragana, confusion = confusion, seed = seed)
            assertEquals(20, review.count { it.mode == AnswerMode.REVIEW })
            val lesson = build(hiragana, lot, confusion, seed = seed)
            assertEquals(10, lesson.count { it.mode == AnswerMode.REVIEW })
            assertEquals(5, lesson.count(null))
            for (q in listOf(review, lesson, build(hiragana.take(2), seed = seed))) {
                assertTrue(q.count { it.kind != null } in 20..30)
                assertTrue(q.count(ExerciseKind.LISTEN) <= 3)
                assertTrue(q.count(ExerciseKind.WORD) <= 3)
            }
        }
    }

    @Test fun wordsNeedAllKanaInBoxTwo() {
        fun words(state: LearnState) = build(listOf("h:ね"), state = state).filter { it.kind == ExerciseKind.WORD }.map { it.ref }
        assertEquals(listOf("w:ねこ"), words(learned(listOf("h:ね", "h:こ"))))
        val weak = learned(listOf("h:ね")).kana + learned(listOf("h:こ"), box = 1).kana
        assertEquals(emptyList<String>(), words(LearnState(kana = weak)))
        assertEquals(listOf("w:コーヒー"), build(listOf("k:コ"), state = learned(listOf("k:コ", "k:ヒ")))
            .filter { it.kind == ExerciseKind.WORD }.map { it.ref })
        // Pequenos ッ e ャュョ ficam de fora.
        repeat(50) {
            val all = build(listOf("h:あ"), state = learned(SessionKana.all.keys), seed = it)
            assertTrue(all.none { i -> i.ref == "w:ロボット" || i.ref == "w:でんしゃ" })
        }
    }

    @Test fun lessonTeachesBeforeAskingAndEndsTyping() {
        for (seed in 1..20) {
            val q = build(fresh = lot, state = LearnState(), seed = seed)
            assertEquals(lot.take(3), q.take(3).map { it.ref })
            assertTrue(q.take(3).all { it.kind == null } && q[3].kind != null)
            for (id in lot) {
                assertEquals(
                    listOf(null, ExerciseKind.KANA_TO_ROMAJI, ExerciseKind.ROMAJI_TO_KANA, ExerciseKind.TYPE_ROMAJI),
                    q.filter { it.ref == id }.map { it.kind },
                )
            }
        }
        val da = build(fresh = listOf("h:ぢ"), state = LearnState())
        assertEquals(listOf(null, ExerciseKind.KANA_TO_ROMAJI, ExerciseKind.TYPE_ROMAJI), da.map { it.kind })
    }

    @Test fun contrastHasTwoOfEachAndNeedsBothLearned() {
        val q = build(listOf("h:あ"), confusion = "h:ぬ" to "h:め").filter { it.kind == ExerciseKind.CONTRAST }
        assertEquals(listOf("h:ぬ", "h:ぬ", "h:め", "h:め"), q.map { it.ref }.sorted())
        assertTrue(q.all { it.pairId in setOf("h:ぬ", "h:め") && it.pairId != it.ref })
        val none = build(listOf("h:あ"), confusion = "h:ぬ" to "h:め", state = learned(listOf("h:あ", "h:ぬ")))
        assertEquals(0, none.count(ExerciseKind.CONTRAST))
    }

    @Test fun listeningNeedsVoiceAndBoxTwoAndClearSound() {
        assertEquals(0, build(listOf("h:あ"), listen = false).count(ExerciseKind.LISTEN))
        assertEquals(0, build(listOf("h:あ"), state = learned(hiragana, 1)).count(ExerciseKind.LISTEN))
        assertEquals(0, build(listOf("h:を"), state = learned(listOf("h:を", "h:ぢ", "h:づ"))).count(ExerciseKind.LISTEN))
        assertEquals(3, build(listOf("h:あ")).count(ExerciseKind.LISTEN))
    }

    @Test fun onlyLearnedKanaAreAsked() {
        val known = hiragana.take(12).toSet()
        for (type in listOf(SessionType.COURSE, SessionType.FREE)) {
            val q = build(listOf("h:あ", "h:ん"), state = learned(known), type = type)
            assertTrue(q.filter { it.kind != ExerciseKind.WORD }.all { it.ref in known })
        }
    }

    @Test fun freeIsAllPractice() {
        val q = build(hiragana, lot, type = SessionType.FREE)
        assertTrue(q.all { it.mode == AnswerMode.PRACTICE && it.kind != null })
        assertEquals(20, q.size)
        assertTrue(q.count(ExerciseKind.TYPE_ROMAJI) > 0)
        assertTrue(q.zipWithNext().none { (a, b) -> a.ref == b.ref && a.kind != ExerciseKind.CONTRAST })
    }

    @Test fun nothingToStudyIsEmpty() {
        assertEquals(emptyList<QueueItem>(), build())
        assertEquals(emptyList<QueueItem>(), build(state = LearnState(), type = SessionType.FREE))
        assertFalse(build(confusion = "h:ぬ" to "h:め").isEmpty())
    }
}
