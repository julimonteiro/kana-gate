package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.learn.Answer
import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.CourseOverview
import dev.jcmonteiro.kanagate.learn.IntroSource
import dev.jcmonteiro.kanagate.learn.KanaState
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.learn.LearnState
import dev.jcmonteiro.kanagate.learn.StudyPlan

/** Em memória, com o mínimo das regras do agendador. [calls] guarda a ordem dos efeitos. */
class FakeLearnRepository(
    known: Collection<String> = emptyList(), box: Int = 2,
    due: List<String> = emptyList(), private val fresh: List<String> = emptyList(),
    private val confusion: Pair<String, String>? = null,
) : LearnRepository {
    private var state = LearnState(kana = known.associateWith { KanaState(it, box, 0, 0, 0) })
    private val due = due.toMutableList()
    val answers = mutableListOf<Answer>()
    val introduced = mutableListOf<Pair<String, IntroSource>>()
    val cleared = mutableListOf<Pair<String, String>>()

    override fun state() = state
    override fun plan(mode: ScriptMode) =
        StudyPlan(due.toList(), fresh.filter { it !in state.kana }, confusion, nextDueAt = 42)

    override fun overview(mode: ScriptMode): CourseOverview = throw UnsupportedOperationException()

    override fun introduce(id: String, source: IntroSource) {
        if (id in state.kana) return
        introduced += id to source
        val box = when (source) { IntroSource.LESSON -> 1; IntroSource.ALREADY_KNOWN -> 2; IntroSource.PLACEMENT -> 3 }
        state = state.copy(kana = state.kana + (id to KanaState(id, box, 0, 0, 0)))
    }

    override fun record(answer: Answer): KanaState? {
        answers += answer
        val old = state.kana[answer.kanaId] ?: return null
        val new = if (answer.mode != AnswerMode.REVIEW) old else {
            due -= answer.kanaId
            old.copy(box = if (answer.ok) minOf(6, old.box + 1) else if (old.box < 4) 1 else old.box - 2)
        }
        state = state.copy(kana = state.kana + (old.id to new))
        return new
    }

    override fun clearConfusion(a: String, b: String) { cleared += a to b }
    override fun setOnboarded() { state = state.copy(onboarded = true) }
}
