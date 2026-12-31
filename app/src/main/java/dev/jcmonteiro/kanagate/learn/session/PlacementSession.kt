package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.learn.Answer
import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.IntroSource
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.learn.QueueItem
import dev.jcmonteiro.kanagate.learn.Response
import dev.jcmonteiro.kanagate.learn.Step
import dev.jcmonteiro.kanagate.learn.StudyController
import dev.jcmonteiro.kanagate.learn.StudyState
import dev.jcmonteiro.kanagate.learn.StudySummary
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private const val BAD_ROW_MISTAKES = 2
private const val BAD_ROWS_TO_STOP = 2

/**
 * Nivelamento: digita os kana ainda novos, linha por linha, sem [StudyState.Feedback] entre eles.
 * Cada acerto é gravado na hora; erros e não testados seguem novos.
 */
class PlacementSession(
    private val repository: LearnRepository,
    private val mode: ScriptMode,
    @Suppress("UNUSED_PARAMETER") lang: Lang, // do contrato; o teste não mostra textos
) : StudyController {
    private val factory = ExerciseFactory(Random.Default)
    private val _state = MutableStateFlow<StudyState>(StudyState.Loading)
    override val state: StateFlow<StudyState> = _state

    private var rows: List<List<String>> = emptyList()
    private var row = 0
    private var column = 0
    private var mistakes = 0
    private var badRows = 0
    private var asked = 0
    private val right = mutableListOf<String>()

    override fun begin() {
        if (_state.value != StudyState.Loading) return
        val known = repository.state().kana.keys
        rows = SessionKana.lots.filter { fitsMode(it.first()) }
            .map { lot -> lot.filter { it !in known } }.filter { it.isNotEmpty() }
        show()
    }

    private fun fitsMode(id: String) = when (mode) {
        ScriptMode.MIX -> true
        ScriptMode.HIRAGANA -> id.startsWith("h:")
        ScriptMode.KATAKANA -> id.startsWith("k:")
    }

    private fun show() {
        val id = rows.getOrNull(row)?.get(column) ?: return finish()
        val item = QueueItem(id, ExerciseKind.TYPE_ROMAJI, AnswerMode.PRACTICE)
        _state.value = StudyState.Asking(factory.create(item, emptySet()), Step(asked, rows.sumOf { it.size }), canStop = true)
    }

    override fun answer(response: Response, elapsedMs: Long?): Boolean {
        val asking = _state.value as? StudyState.Asking ?: return true
        val grade = Grader.grade(asking.exercise, response)
        if (grade == Grade.NotASyllable) return false
        val id = asking.exercise.item.ref
        asked++
        if (grade == Grade.Right) {
            repository.introduce(id, IntroSource.PLACEMENT)
            repository.record(Answer(id, ExerciseKind.TYPE_ROMAJI, AnswerMode.PRACTICE, ok = true, elapsedMs = elapsedMs))
            right += id
        } else {
            mistakes++
        }
        if (++column == rows[row].size) endRow()
        if (badRows == BAD_ROWS_TO_STOP) finish() else show()
        return true
    }

    private fun endRow() {
        badRows = if (mistakes >= BAD_ROW_MISTAKES) badRows + 1 else 0
        mistakes = 0
        column = 0
        row++
    }

    override fun stop() {
        if (_state.value is StudyState.Asking) finish()
    }

    private fun finish() {
        val plan = repository.plan(mode)
        _state.value = StudyState.Done(
            StudySummary(
                right.size, asked, promoted = emptyList(), comingBack = emptyList(),
                introduced = right.map { SessionKana.all.getValue(it) }, nextDueAt = plan.nextDueAt,
                canContinue = plan.due.isNotEmpty() || plan.fresh.isNotEmpty(),
            ),
        )
    }

    override fun retype(text: String) = false
    override fun next() = Unit
    override fun alreadyKnow() = Unit
    override fun cannotListen() = Unit
}
