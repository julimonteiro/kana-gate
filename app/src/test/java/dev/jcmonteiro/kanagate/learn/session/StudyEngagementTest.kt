package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.data.MapKeyValueStore
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.learn.DailyGoal
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.Response
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.learn.StudyState
import dev.jcmonteiro.kanagate.learn.TestClock
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyEngagementTest {
    private val hiragana = SessionKana.all.keys.filter { it.startsWith("h:") }
    private val clock = TestClock()
    private val goal = DailyGoal(MapKeyValueStore(), clock)

    private fun session(repo: FakeLearnRepository, target: Int) =
        StudySession(repo, SessionType.COURSE, ScriptMode.MIX, Lang.PT, false, Random(1), goal = goal, goalTarget = target)
            .also { it.begin() }

    private fun right(ex: Exercise): Response =
        if (ex.item.kind!!.typed) Response.Typed(ex.correct) else Response.Choice(ex.options.indexOf(ex.correct))

    private fun StudySession.answerRight() {
        val ex = (state.value as StudyState.Asking).exercise
        assertTrue(answer(right(ex), 1000))
    }

    private fun StudySession.finishAllRight() {
        repeat(300) {
            when (val s = state.value) {
                is StudyState.Teaching -> next()
                is StudyState.Asking -> { answerRight(); next() }
                is StudyState.Done -> return
                else -> error("estado inesperado $s")
            }
        }
        error("não terminou")
    }

    private fun repo(box: Int = 3, due: Int = 6) =
        FakeLearnRepository(hiragana.take(due), box = box, due = hiragana.take(due))

    @Test fun goalCountsEachQuestionAndSummaryReportsIt() {
        val s = session(repo(), target = 4)
        s.finishAllRight()
        val sum = (s.state.value as StudyState.Done).summary
        assertTrue(sum.questions > 4)
        assertEquals(sum.questions, goal.today())
        assertEquals(4, sum.goalTarget)
        assertEquals(sum.questions, sum.goalDone)
        assertTrue(sum.goalReached)
    }

    @Test fun goalIsNotReachedWhenTheSessionIsShorterThanTheTarget() {
        val s = session(repo(due = 3), target = 20)
        s.finishAllRight()
        val sum = (s.state.value as StudyState.Done).summary
        assertEquals(sum.questions, sum.goalDone)
        assertTrue(sum.goalDone < 20)
        assertFalse(sum.goalReached)
    }

    @Test fun reachingTheGoalIsCelebratedOnlyInTheSessionThatCrossesIt() {
        session(repo(), target = 4).finishAllRight()
        val again = session(repo(), target = 4)
        again.finishAllRight()
        assertFalse((again.state.value as StudyState.Done).summary.goalReached)
    }

    @Test fun goalOffMeansNothingToReport() {
        val s = session(repo(), target = 0)
        s.finishAllRight()
        val sum = (s.state.value as StudyState.Done).summary
        assertEquals(0, sum.goalTarget)
        assertFalse(sum.goalReached)
    }

    @Test fun missesStillCountAsStudyButNeverBreakAnything() {
        val s = session(repo(due = 2), target = 20)
        val ex = (s.state.value as StudyState.Asking).exercise
        assertTrue(s.answer(Response.DontKnow, 500))
        assertEquals(1, goal.today())
        assertTrue(ex.item.kind!!.typed)
    }

    @Test fun climbingIntoTheMasteredBoxIsCelebratedOnce() {
        val s = session(repo(box = 3, due = 1), target = 0)
        s.answerRight()
        val f = s.state.value as StudyState.Feedback
        assertTrue(f.feedback.justMastered)
        s.next()
        while (s.state.value !is StudyState.Done) {
            if (s.state.value is StudyState.Asking) s.answerRight()
            s.next()
        }
        assertEquals(listOf("あ"), (s.state.value as StudyState.Done).summary.mastered.map { it.char })
    }

    @Test fun alreadyMasteredKanaDoNotCelebrateAgain() {
        val s = session(repo(box = 4, due = 1), target = 0)
        s.answerRight()
        assertFalse((s.state.value as StudyState.Feedback).feedback.justMastered)
    }

    @Test fun aMissNeverCelebrates() {
        val s = session(repo(box = 3, due = 1), target = 0)
        assertTrue(s.answer(Response.DontKnow, 500))
        assertFalse((s.state.value as StudyState.Feedback).feedback.justMastered)
    }
}
