package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.learn.IntroSource
import dev.jcmonteiro.kanagate.learn.Response
import dev.jcmonteiro.kanagate.learn.StudyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementSessionTest {
    private fun session(repo: FakeLearnRepository, mode: ScriptMode = ScriptMode.MIX) =
        PlacementSession(repo, mode, Lang.PT).also { it.begin() }

    private fun PlacementSession.asking() = state.value as? StudyState.Asking
    private fun PlacementSession.done() = (state.value as StudyState.Done).summary

    /** Responde até acabar; devolve os ids perguntados. */
    private fun PlacementSession.run(ok: (String) -> Boolean): List<String> {
        val out = mutableListOf<String>()
        while (true) {
            val ex = asking()?.exercise ?: return out
            out += ex.item.ref
            assertTrue(answer(if (ok(ex.item.ref)) Response.Typed(ex.correct) else Response.DontKnow, 500))
        }
    }

    @Test fun stopsAfterTwoBadRows() {
        val repo = FakeLearnRepository()
        val s = session(repo)
        val good = "あいうえおかきくけこ".map { "h:$it" }.toSet()
        val asked = s.run { it in good }
        assertEquals(20, asked.size)
        assertEquals("h:と", asked.last())
        assertEquals(good.map { it to IntroSource.PLACEMENT }.toSet(), repo.introduced.toSet())
        assertEquals(10 to 20, s.done().firstTryRight to s.done().questions)
        assertEquals(10, s.done().introduced.size)
    }

    @Test fun goodRowBetweenResetsTheCount() {
        val s = session(FakeLearnRepository())
        // Erra tudo em あ e さ, acerta か; um erro só em た não é linha ruim.
        val asked = s.run { it.drop(2) in "かきくけこたちつてはひふへほ" }
        // な é ruim, は boa, ま e や ruins.
        assertEquals("h:よ", asked.last())
    }

    @Test fun stopKeepsResults() {
        val repo = FakeLearnRepository()
        val s = session(repo)
        assertTrue(s.asking()!!.canStop)
        s.answer(Response.Typed("a"), 500)
        s.stop()
        assertEquals(listOf("h:あ" to IntroSource.PLACEMENT), repo.introduced)
        assertEquals(1 to 1, s.done().firstTryRight to s.done().questions)
    }

    @Test fun onlyNewKanaInOrderByMode() {
        val repo = FakeLearnRepository(known = listOf("h:あ", "k:ア"))
        assertEquals("い", session(repo).asking()!!.exercise.prompt)
        assertEquals("イ", session(repo, ScriptMode.KATAKANA).asking()!!.exercise.prompt)
        val all = session(FakeLearnRepository()).run { true }
        assertEquals(142, all.toSet().size)
        assertEquals(71, all.takeWhile { it.startsWith("h:") }.size)
        assertEquals(71, session(FakeLearnRepository(), ScriptMode.HIRAGANA).run { true }.size)
    }

    @Test fun nonSyllableIsNotAMistake() {
        val s = session(FakeLearnRepository())
        val before = s.state.value
        assertFalse(s.answer(Response.Typed("kq"), 1))
        assertEquals(before, s.state.value)
    }

    @Test fun everythingKnownEndsAtOnce() {
        assertEquals(0, session(FakeLearnRepository(SessionKana.all.keys)).done().questions)
    }
}
