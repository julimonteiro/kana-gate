package dev.jcmonteiro.kanagate.gate

import dev.jcmonteiro.kanagate.content.Word
import dev.jcmonteiro.kanagate.data.ProgressStore
import dev.jcmonteiro.kanagate.data.Settings
import dev.jcmonteiro.kanagate.quiz.Explainer
import dev.jcmonteiro.kanagate.quiz.Explanation
import dev.jcmonteiro.kanagate.quiz.Question
import dev.jcmonteiro.kanagate.quiz.QuizEngine
import dev.jcmonteiro.kanagate.quiz.Texts
import dev.jcmonteiro.kanagate.quiz.TextsEn
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface GateState {
    object Idle : GateState
    data class Intro(val word: Word, val question: Question) : GateState
    data class Asking(val question: Question) : GateState
    data class Wrong(val explanation: Explanation, val next: Question) : GateState
    object Passed : GateState
}

/** Uma abertura de app bloqueado: quizzes em sequência até acertar (ou pular/desistir). */
class GateSession(
    private val engine: QuizEngine,
    private val settings: Settings,
    private val progress: ProgressStore,
    private val clock: Clock,
    private val onPassed: () -> Unit,
    private val onSkipped: () -> Unit,
    private val onDismissed: () -> Unit,
    private val texts: Texts = TextsEn,
) {
    private val _state = MutableStateFlow<GateState>(GateState.Idle)
    val state: StateFlow<GateState> = _state
    private var finished = false

    private fun today() = LocalDate.now(clock).toString()

    val canSkip: Boolean
        get() = settings.skipEnabled &&
            (settings.skipDailyLimit == 0 || progress.skipsOn(today()) < settings.skipDailyLimit)

    fun begin() {
        if (_state.value != GateState.Idle) return
        val round = engine.nextRound(settings)
        _state.value = round.intro?.let { GateState.Intro(it, round.question) } ?: GateState.Asking(round.question)
    }

    fun startQuestion() {
        val s = _state.value as? GateState.Intro ?: return
        _state.value = GateState.Asking(s.question)
    }

    fun answer(index: Int) {
        val s = _state.value as? GateState.Asking ?: return
        if (index !in s.question.options.indices) return
        if (engine.answer(s.question, index)) {
            finished = true
            _state.value = GateState.Passed
            onPassed()
        } else {
            val explanation = Explainer.explain(s.question, index, texts)
            _state.value = GateState.Wrong(explanation, engine.nextRound(settings).question)
        }
    }

    fun continueAfterWrong() {
        val s = _state.value as? GateState.Wrong ?: return
        _state.value = GateState.Asking(s.next)
    }

    fun skip() {
        if (finished || _state.value == GateState.Idle || !canSkip) return
        finished = true
        progress.addSkip(today())
        _state.value = GateState.Passed
        onSkipped()
    }

    fun dismiss() {
        if (finished) return
        finished = true
        onDismissed()
    }
}
