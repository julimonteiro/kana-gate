package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.learn.Answer
import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.IntroSource
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.learn.Response
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.learn.StudyState
import dev.jcmonteiro.kanagate.learn.StudySummary
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudySessionTest {
    private val hiragana = SessionKana.all.keys.filter { it.startsWith("h:") }
    private val lot = hiragana.take(5)

    private fun session(
        repo: LearnRepository, type: SessionType = SessionType.COURSE, mode: ScriptMode = ScriptMode.MIX,
        listen: Boolean = true, seed: Int = 1,
    ) = StudySession(repo, type, mode, Lang.PT, listen, Random(seed)).also { it.begin() }

    private fun right(ex: Exercise): Response =
        if (ex.item.kind!!.typed) Response.Typed(ex.correct) else Response.Choice(ex.options.indexOf(ex.correct))

    private fun wrong(ex: Exercise): Response =
        if (ex.item.kind!!.typed) Response.DontKnow else Response.Choice(ex.options.indices.first { ex.options[it] != ex.correct })

    /** Responde e passa adiante, redigitando se preciso. */
    private fun StudySession.respond(ok: Boolean) {
        val ex = (state.value as StudyState.Asking).exercise
        assertTrue(answer(if (ok) right(ex) else wrong(ex), 1000))
        val f = state.value as StudyState.Feedback
        assertEquals(ok, f.feedback.ok)
        if (f.mustRetype) assertTrue(retype(ex.correct))
        next()
    }

    /** Vai até o fim; devolve os exercícios feitos. */
    private fun StudySession.finish(limit: Int = 400, ok: (Exercise) -> Boolean = { true }): List<Exercise> {
        val out = mutableListOf<Exercise>()
        repeat(limit) {
            when (val s = state.value) {
                is StudyState.Teaching -> next()
                is StudyState.Asking -> { out += s.exercise; respond(ok(s.exercise)) }
                is StudyState.Done -> return out
                else -> error("estado inesperado $s")
            }
        }
        error("não terminou")
    }

    private fun StudySession.summary(): StudySummary = (state.value as StudyState.Done).summary

    @Test fun missReturnsAfterFourAndNine() {
        val s = session(FakeLearnRepository(hiragana, due = hiragana.take(20)))
        var first = true
        val done = s.finish { ex -> (ex.item.ref != "h:あ" || !first).also { if (ex.item.ref == "h:あ") first = false } }
        val typed = done.withIndex().filter { it.value.item.ref == "h:あ" && it.value.item.kind == ExerciseKind.TYPE_ROMAJI }
        assertEquals(listOf(0, 5, 10), typed.map { it.index })
        assertEquals(listOf(AnswerMode.REVIEW, AnswerMode.PRACTICE, AnswerMode.PRACTICE), typed.map { it.value.item.mode })
    }

    @Test fun atMostFourRetriesPerKana() {
        val s = session(FakeLearnRepository(hiragana, due = hiragana.take(20)), listen = false)
        val done = s.finish { it.item.ref != "h:あ" }
        assertEquals(5, done.count { it.item.ref == "h:あ" && it.item.kind == ExerciseKind.TYPE_ROMAJI })
    }

    @Test fun retypeRequired() {
        val s = session(FakeLearnRepository(hiragana, due = listOf("h:ぬ")))
        assertTrue(s.answer(Response.Typed("me"), 900))
        val f = s.state.value as StudyState.Feedback
        assertTrue(f.mustRetype)
        assertEquals("Você digitou me, que é o som de め.", f.feedback.why)
        s.next()
        assertEquals(f, s.state.value)
        assertFalse(s.retype("me"))
        assertFalse(s.retype("kq"))
        s.next()
        assertEquals(f, s.state.value)
        assertTrue(s.retype("nu"))
        assertFalse((s.state.value as StudyState.Feedback).mustRetype)
        s.next()
        assertTrue(s.state.value is StudyState.Asking)
    }

    @Test fun choiceMistakeNeedsNoRetype() {
        val s = session(FakeLearnRepository(fresh = lot))
        repeat(3) { s.next() }
        val ex = (s.state.value as StudyState.Asking).exercise
        s.answer(wrong(ex), null)
        assertFalse((s.state.value as StudyState.Feedback).mustRetype)
        s.next()
        assertFalse(s.state.value is StudyState.Feedback)
    }

    @Test fun nonSyllableKeepsAsking() {
        val repo = FakeLearnRepository(hiragana, due = listOf("h:ぬ"))
        val s = session(repo)
        val before = s.state.value
        assertFalse(s.answer(Response.Typed("kq"), 1))
        assertEquals(before, s.state.value)
        assertTrue(repo.answers.isEmpty())
    }

    @Test fun answersAreRecorded() {
        val repo = FakeLearnRepository(hiragana, due = listOf("h:ぬ", "h:あ"))
        val s = session(repo)
        s.answer(Response.Typed("me"), 900)
        assertEquals(Answer("h:ぬ", ExerciseKind.TYPE_ROMAJI, AnswerMode.REVIEW, false, "h:め", 900), repo.answers.last())
        s.retype("nu"); s.next()
        s.answer(Response.DontKnow, null)
        assertEquals(Answer("h:あ", ExerciseKind.TYPE_ROMAJI, AnswerMode.REVIEW, false, null, null), repo.answers.last())
    }

    @Test fun lessonIntroducesAfterTyping() {
        val repo = FakeLearnRepository(fresh = lot)
        val s = session(repo)
        var typed = 0
        val seenCards = mutableSetOf<String>()
        while (s.state.value !is StudyState.Done) {
            when (val st = s.state.value) {
                is StudyState.Teaching -> { seenCards += SessionKana.idOf(st.card.kana); s.next() }
                is StudyState.Asking -> {
                    assertTrue(st.exercise.item.ref in seenCards)
                    if (st.exercise.item.kind == ExerciseKind.TYPE_ROMAJI) typed++
                    s.respond(true)
                    assertEquals(typed, repo.introduced.size)
                }
                else -> error("$st")
            }
        }
        assertEquals(lot.toSet(), repo.introduced.map { it.first }.toSet())
        assertTrue(repo.introduced.all { it.second == IntroSource.LESSON })
        assertEquals(lot.toSet(), s.summary().introduced.map(SessionKana::idOf).toSet())
    }

    @Test fun lessonNeverTypedRightStaysNew() {
        val repo = FakeLearnRepository(fresh = lot)
        val s = session(repo)
        s.finish { !it.item.kind!!.typed }
        assertTrue(repo.introduced.isEmpty())
        assertEquals(5, s.summary().comingBack.size)
        assertTrue(s.summary().canContinue)
    }

    @Test fun alreadyKnowPaths() {
        val repo = FakeLearnRepository(fresh = lot)
        val s = session(repo)
        s.alreadyKnow()
        val ex = (s.state.value as StudyState.Asking).exercise
        assertEquals("h:あ" to ExerciseKind.TYPE_ROMAJI, ex.item.ref to ex.item.kind)
        s.respond(true)
        assertEquals(listOf("h:あ" to IntroSource.ALREADY_KNOWN), repo.introduced)

        // Errou: volta à apresentação normal, e o botão deixa de pular.
        assertEquals("い", (s.state.value as StudyState.Teaching).card.kana.char)
        s.alreadyKnow()
        s.respond(false)
        assertEquals("い", (s.state.value as StudyState.Teaching).card.kana.char)
        s.alreadyKnow()
        assertEquals("う", (s.state.value as StudyState.Teaching).card.kana.char)

        val rest = s.finish()
        assertTrue(rest.none { it.item.ref == "h:あ" })
        assertEquals(3, rest.count { it.item.ref == "h:い" })
        assertEquals(IntroSource.LESSON, repo.introduced.first { it.first == "h:い" }.second)
    }

    @Test fun alwaysTerminates() {
        for (seed in 1..60) for (type in listOf(SessionType.COURSE, SessionType.FREE)) for (hits in listOf(0, 30, 80, 100)) {
            val random = Random(seed)
            val repo = FakeLearnRepository(
                hiragana.drop(5), box = 1 + seed % 6, due = hiragana.drop(5).take(seed), fresh = lot, confusion = "h:ぬ" to "h:め",
            )
            val s = session(repo, type, seed = seed)
            repeat(600) {
                when (s.state.value) {
                    is StudyState.Teaching -> if (random.nextBoolean()) s.alreadyKnow() else s.next()
                    is StudyState.Asking -> s.respond(random.nextInt(100) < hits)
                    else -> Unit
                }
            }
            assertTrue("$seed $type $hits", s.state.value is StudyState.Done)
        }
    }

    @Test fun contrastFourOfFourClearsConfusion() {
        fun run(ok: (Exercise) -> Boolean): FakeLearnRepository {
            val repo = FakeLearnRepository(hiragana, due = listOf("h:あ"), confusion = "h:ぬ" to "h:め")
            session(repo).finish(ok = ok)
            return repo
        }
        assertEquals(listOf("h:ぬ" to "h:め"), run { true }.cleared)
        var missed = false
        val repo = run { ex -> !(ex.item.kind == ExerciseKind.CONTRAST && !missed).also { if (it) missed = true } }
        assertTrue(repo.cleared.isEmpty())
    }

    @Test fun freeNeverReviews() {
        val repo = FakeLearnRepository(hiragana, due = hiragana)
        val s = session(repo, SessionType.FREE)
        s.finish { it.item.ref != "h:あ" }
        assertTrue(repo.answers.all { it.mode == AnswerMode.PRACTICE })
        assertTrue(s.summary().promoted.isEmpty() && s.summary().comingBack.isEmpty())
    }

    @Test fun wordsRecordEachKana() {
        val repo = FakeLearnRepository(listOf("h:ね", "h:こ"), due = listOf("h:ね"))
        session(repo).finish()
        val words = repo.answers.filter { it.kind == ExerciseKind.WORD }
        assertEquals(listOf("h:ね", "h:こ"), words.map { it.kanaId })
        assertTrue(words.all { it.ok && it.elapsedMs == null && it.mode == AnswerMode.PRACTICE })
    }

    @Test fun modeKeepsOtherScriptOut() {
        val repo = FakeLearnRepository(SessionKana.all.keys, due = listOf("h:あ"))
        val done = session(repo, mode = ScriptMode.HIRAGANA).finish()
        assertTrue(done.none { it.item.ref.startsWith("k:") })
        assertTrue(done.mapNotNull { it.word }.all { w -> w.text.none { it in 'ァ'..'ヺ' } })
    }

    @Test fun cannotListenSwapsUntilTheEnd() {
        val s = session(FakeLearnRepository(hiragana, due = listOf("h:あ")))
        while ((s.state.value as StudyState.Asking).exercise.item.kind != ExerciseKind.LISTEN) s.respond(true)
        val before = (s.state.value as StudyState.Asking).exercise
        s.cannotListen()
        val now = (s.state.value as StudyState.Asking).exercise
        assertEquals(before.item.ref to ExerciseKind.ROMAJI_TO_KANA, now.item.ref to now.item.kind)
        assertEquals(now.kana!!.romaji, now.prompt)
        assertTrue(s.finish().none { it.item.kind == ExerciseKind.LISTEN })
    }

    @Test fun summaryCounts() {
        val repo = FakeLearnRepository(hiragana, due = hiragana.take(20))
        val s = session(repo, listen = false)
        val done = s.finish { it.item.ref != "h:あ" || it.item.kind != ExerciseKind.TYPE_ROMAJI }
        val sum = s.summary()
        assertEquals(done.size - 4, sum.questions)
        assertEquals(sum.questions - 1, sum.firstTryRight)
        assertEquals(19, sum.promoted.size)
        assertEquals(listOf("あ"), sum.comingBack.map { it.char })
        assertEquals(42L, sum.nextDueAt)
        assertFalse(sum.canContinue)
    }

    @Test fun stepNeverPassesTotal() {
        val s = session(FakeLearnRepository(hiragana.drop(5), due = hiragana.drop(5), fresh = lot))
        var last = -1
        while (true) {
            val step = when (val st = s.state.value) {
                is StudyState.Teaching -> st.step
                is StudyState.Asking -> st.step
                else -> break
            }
            assertTrue(step.done > last && step.done < step.total)
            last = step.done
            if (s.state.value is StudyState.Teaching) s.next() else s.respond(last % 4 != 0)
        }
    }

    @Test fun callsOutOfPlaceAreIgnored() {
        val repo = FakeLearnRepository(hiragana, due = listOf("h:あ"))
        val s = StudySession(repo, SessionType.COURSE, ScriptMode.MIX, Lang.PT, true, Random(1))
        s.next(); s.alreadyKnow(); s.cannotListen(); s.stop()
        assertTrue(s.answer(Response.DontKnow, null))
        assertFalse(s.retype("a"))
        assertEquals(StudyState.Loading, s.state.value)
        s.begin()
        val asking = s.state.value
        s.begin(); s.next(); s.alreadyKnow(); s.stop()
        assertEquals(asking, s.state.value)
        assertTrue(repo.answers.isEmpty())
    }

    @Test fun nothingToStudyEndsAtOnce() {
        val s = session(FakeLearnRepository())
        assertEquals(0, s.summary().questions)
        assertFalse(s.summary().canContinue)
        assertNull(s.summary().promoted.firstOrNull())
    }
}
