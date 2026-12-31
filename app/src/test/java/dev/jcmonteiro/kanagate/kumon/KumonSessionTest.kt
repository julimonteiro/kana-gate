package dev.jcmonteiro.kanagate.kumon

import dev.jcmonteiro.kanagate.data.MapKeyValueStore
import dev.jcmonteiro.kanagate.learn.DailyGoal
import dev.jcmonteiro.kanagate.learn.TestClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KumonSessionTest {
    private val clock = TestClock("2026-12-31T12:00")
    private val kv = MapKeyValueStore()
    private val progress = KumonProgress(kv, clock)
    private val goal = DailyGoal(kv, clock)
    private fun session(lang: KumonLang = KumonLang.PT) = KumonSession(progress, lang, goal)
    private val deck = KumonDeck.units.flatMap { it.words }

    private fun KumonSession.state() = state.value
    private fun KumonSession.asking() = state() as KumonState.Ask
    private fun KumonSession.answerRight(): Boolean {
        val q = asking().question
        return if (q.kind == KumonKind.READ) answerTyped(q.word.romaji) else answerChoice(q.options.indexOf(q.correct))
    }
    private fun KumonSession.answerWrong() {
        val q = asking().question
        if (q.kind == KumonKind.READ) answerTyped("zzz") else answerChoice(q.options.indexOfFirst { it != q.correct })
    }

    // A primeira abertura marca as folhas já feitas como vistas; as palavras novas são as da próxima linha.
    private val firstUpcoming = KumonDeck.units.first { !it.fromKumon }.words.first()

    @Test fun firstOpeningTeachesTheUpcomingWordsNotTheOnesAlreadySeen() {
        val s = session().also { it.begin() }
        val first = s.state() as KumonState.Teach
        assertEquals(firstUpcoming.text, first.word.text)
        assertEquals(KumonSession.MAX_NEW, first.step.total)
        s.next()
        val q = s.asking().question
        assertEquals(firstUpcoming.text, q.word.text)
        assertEquals(KumonKind.FIND, q.kind)
    }

    @Test fun findOffersFourDistinctOptionsIncludingTheAnswer() {
        val s = session().also { it.begin(); it.next() }
        val q = s.asking().question
        assertEquals(4, q.options.size)
        assertEquals(4, q.options.toSet().size)
        assertTrue(q.correct in q.options)
    }

    @Test fun rightAnswerGivesFeedbackAndRecordsProgress() {
        val s = session().also { it.begin(); it.next() }
        val id = s.asking().question.word.text
        assertTrue(s.answerRight())
        val fb = s.state() as KumonState.Feedback
        assertTrue(fb.ok)
        assertEquals(2, progress.states().getValue(id).box)
        assertEquals(1, goal.today())
    }

    @Test fun wrongAnswerDropsBoxShowsCorrectAndReturnsOnceAtTheEnd() {
        val s = session().also { it.begin(); it.next() }
        val id = s.asking().question.word.text
        s.answerWrong()
        val fb = s.state() as KumonState.Feedback
        assertFalse(fb.ok)
        assertEquals(id, fb.question.word.text)
        assertEquals(1, progress.states().getValue(id).box)
        assertEquals(1, goal.today())
    }

    @Test fun retryDoesNotCountForTheGoalNorMoveTheBox() {
        val s = session().also { it.begin(); it.next() }
        val id = s.asking().question.word.text
        s.answerWrong(); s.next()
        var guard = 0
        while (s.state() !is KumonState.Done && guard++ < 60) {
            val st = s.state()
            when (st) {
                is KumonState.Teach -> s.next()
                is KumonState.Ask -> { s.answerRight() }
                is KumonState.Feedback -> s.next()
                else -> Unit
            }
        }
        assertTrue(s.state() is KumonState.Done)
        assertEquals(KumonSession.MAX_NEW, goal.today())
        assertEquals(1, progress.states().getValue(id).box)
    }

    @Test fun invalidTypedAnswerIsRejectedWithoutPenalty() {
        progress.introduce(deck.first().text)
        clock.set("2026-12-31T12:30")
        val s = session().also { it.begin() }
        val q = s.asking().question
        assertEquals(KumonKind.FIND, q.kind)
        progress.record(q.word.text, true) // sobe para a caixa 2: próxima sessão pergunta digitando
        clock.set("2027-01-02T12:00")
        val s2 = session().also { it.begin() }
        var st = s2.state()
        while (st is KumonState.Teach) { s2.next(); st = s2.state() }
        val typed = (s2.state() as KumonState.Ask).question
        assertEquals(KumonKind.READ, typed.kind)
        assertFalse(s2.answerTyped("???"))
        assertTrue(s2.state() is KumonState.Ask)
    }

    @Test fun typedReadingAcceptsRomajiLongVowelsAndCase() {
        val w = deck.first { it.text == "コーヒー" }
        assertEquals("koohii", w.romaji)
        progress.introduce(w.text); progress.record(w.text, true)
        clock.set("2027-01-02T12:00")
        val s = session().also { it.begin() }
        var st = s.state()
        while (st is KumonState.Teach) { s.next(); st = s.state() }
        val q = (s.state() as KumonState.Ask).question
        if (q.word.text == w.text) {
            assertEquals(KumonKind.READ, q.kind)
            assertTrue(s.answerTyped("Kōhī"))
        }
    }

    @Test fun masteredWordsGetSentenceQuestionsWhenOneExists() {
        val w = deck.first { it.text == "パン" }
        progress.introduce(w.text)
        repeat(3) { progress.record(w.text, true) }
        clock.set("2027-03-01T12:00")
        val s = session().also { it.begin() }
        var st = s.state()
        while (st is KumonState.Teach) { s.next(); st = s.state() }
        val q = (s.state() as KumonState.Ask).question
        assertEquals(w.text, q.word.text)
        assertEquals(KumonKind.SENTENCE, q.kind)
        assertNotNull(q.sentence)
        assertEquals("パン", q.correct)
    }

    @Test fun emptyDeckStateGoesStraightToDoneWhenNothingIsDueNorFresh() {
        deck.forEach { progress.introduce(it.text); progress.record(it.text, true) }
        val s = session().also { it.begin() }
        assertTrue(s.state() is KumonState.Done)
    }

    @Test fun summaryCountsFirstTryAndMastered() {
        val w = deck.first()
        progress.introduce(w.text)
        repeat(2) { progress.record(w.text, true) }
        clock.set("2027-01-20T12:00")
        val s = session(KumonLang.EN).also { it.begin() }
        var guard = 0
        while (s.state() !is KumonState.Done && guard++ < 80) when (s.state()) {
            is KumonState.Teach, is KumonState.Feedback -> s.next()
            is KumonState.Ask -> s.answerRight()
            else -> Unit
        }
        val sum = (s.state() as KumonState.Done).summary
        assertTrue(sum.questions > 0)
        assertEquals(sum.questions, sum.firstTryRight)
        assertTrue(w.text in sum.mastered.map { it.text })
    }
}
