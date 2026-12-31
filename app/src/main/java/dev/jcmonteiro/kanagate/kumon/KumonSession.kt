package dev.jcmonteiro.kanagate.kumon

import dev.jcmonteiro.kanagate.learn.DailyGoal
import dev.jcmonteiro.kanagate.learn.Step
import dev.jcmonteiro.kanagate.learn.session.Grade
import dev.jcmonteiro.kanagate.learn.session.Grader
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class KumonKind { FIND, READ, SENTENCE }

/**
 * [prompt]: o que aparece (significado em FIND, a palavra em READ, a frase em SENTENCE).
 * [options] vazio em READ (digita). [correct]: katakana em FIND/SENTENCE, romaji em READ.
 */
data class KumonQuestion(
    val word: KumonWord, val kind: KumonKind, val prompt: String,
    val options: List<String>, val correct: String, val sentence: KumonSentence? = null,
)

data class KumonSummary(
    val questions: Int, val firstTryRight: Int,
    val introduced: List<KumonWord>, val mastered: List<KumonWord>, val comingBack: List<KumonWord>,
)

sealed interface KumonState {
    data object Loading : KumonState
    data class Teach(val word: KumonWord, val step: Step) : KumonState
    data class Ask(val question: KumonQuestion, val step: Step) : KumonState
    data class Feedback(val question: KumonQuestion, val ok: Boolean, val justMastered: Boolean, val step: Step) : KumonState
    data class Done(val summary: KumonSummary) : KumonState
}

/**
 * Uma sessão do trilho Kumon: revisões atrasadas primeiro, depois até [MAX_NEW] palavras novas
 * (cartão de apresentação + pergunta). Errou: a palavra volta uma vez no fim, sem contar de novo.
 */
class KumonSession(
    private val progress: KumonProgress,
    private val lang: KumonLang,
    private val goal: DailyGoal? = null,
    private val deck: List<KumonUnit> = KumonDeck.units,
    private val sentences: List<KumonSentence> = KumonDeck.sentences,
) {
    private class Item(val word: KumonWord, val kind: KumonKind?, val retry: Boolean = false)

    private val _state = MutableStateFlow<KumonState>(KumonState.Loading)
    val state: StateFlow<KumonState> = _state

    private val words = deck.flatMap { it.words }.associateBy { it.text }
    private val queue = ArrayDeque<Item>()
    private var total = 0
    private var done = 0
    private var firstTryRight = 0
    private var questions = 0
    private val introduced = mutableListOf<KumonWord>()
    private val mastered = mutableListOf<KumonWord>()
    private val comingBack = mutableListOf<KumonWord>()
    private var current: Item? = null

    fun begin() {
        if (_state.value != KumonState.Loading) return
        progress.seedKnown()
        val states = progress.states()
        for (id in progress.due().take(MAX_DUE)) {
            val w = words[id] ?: continue
            queue += Item(w, kindFor(w, states.getValue(id).box))
        }
        for (id in progress.fresh(MAX_NEW)) {
            val w = words[id] ?: continue
            queue += Item(w, null)
            queue += Item(w, KumonKind.FIND)
        }
        total = queue.count { it.kind != null }
        advance()
    }

    private fun kindFor(w: KumonWord, box: Int): KumonKind = when {
        box <= 1 -> KumonKind.FIND
        box >= 4 && sentences.any { it.answer == w.text } -> KumonKind.SENTENCE
        else -> KumonKind.READ
    }

    private fun step() = Step(done, total)

    private fun advance() {
        val item = queue.removeFirstOrNull()
        current = item
        _state.value = when {
            item == null -> KumonState.Done(KumonSummary(questions, firstTryRight, introduced.toList(), mastered.toList(), comingBack.toList()))
            item.kind == null -> KumonState.Teach(item.word, step())
            else -> KumonState.Ask(question(item.word, item.kind), step())
        }
    }

    /** Distratores da mesma unidade (e vizinhas, se faltar), fixos por palavra para não mudarem ao girar a tela. */
    private fun distractors(w: KumonWord): List<KumonWord> {
        val unit = deck.first { u -> u.words.any { it.text == w.text } }
        val pool = (unit.words + deck.flatMap { it.words }).filter { it.text != w.text }.distinct()
        return pool.take(unit.words.size - 1).shuffled(Random(w.text.hashCode())).take(3)
    }

    private fun question(w: KumonWord, kind: KumonKind): KumonQuestion = when (kind) {
        KumonKind.READ -> KumonQuestion(w, kind, w.text, emptyList(), w.romaji)
        KumonKind.FIND -> KumonQuestion(
            w, kind, w.emoji + "  " + w.meaning(lang),
            (distractors(w).map { it.text } + w.text).shuffled(Random(w.text.hashCode() + 1)), w.text,
        )
        KumonKind.SENTENCE -> {
            val s = sentences.first { it.answer == w.text }
            KumonQuestion(
                w, kind, s.jp,
                (distractors(w).map { it.text } + w.text).shuffled(Random(w.text.hashCode() + 2)), w.text, s,
            )
        }
    }

    /** Em Teach e Feedback segue para o próximo; sem efeito em Ask. */
    fun next() {
        when (_state.value) {
            is KumonState.Teach -> {
                current?.word?.let { introduced += it; progress.introduce(it.text) }
                advance()
            }
            is KumonState.Feedback -> advance()
            else -> Unit
        }
    }

    fun answerChoice(index: Int): Boolean {
        val ask = _state.value as? KumonState.Ask ?: return false
        val q = ask.question
        if (q.kind == KumonKind.READ) return false
        val picked = q.options.getOrNull(index) ?: return false
        grade(q, picked == q.correct)
        return true
    }

    /** Falso = o que foi digitado não é romaji legível: avisa e deixa tentar de novo, sem penalidade. */
    fun answerTyped(text: String): Boolean {
        val ask = _state.value as? KumonState.Ask ?: return false
        val q = ask.question
        if (q.kind != KumonKind.READ) return false
        return when (Grader.gradeWord(q.correct, text)) {
            Grade.NotASyllable -> false
            Grade.Right -> { grade(q, true); true }
            is Grade.Wrong -> { grade(q, false); true }
        }
    }

    fun dontKnow() {
        val ask = _state.value as? KumonState.Ask ?: return
        grade(ask.question, false)
    }

    private fun grade(q: KumonQuestion, ok: Boolean) {
        val retry = current?.retry == true
        var justMastered = false
        if (!retry) {
            questions++
            if (ok) firstTryRight++
            goal?.add()
            val before = progress.states()[q.word.text]?.box ?: 0
            val after = progress.record(q.word.text, ok).box
            justMastered = ok && before < MASTERED_BOX && after >= MASTERED_BOX
            if (justMastered) mastered += q.word
            if (!ok) {
                comingBack += q.word
                queue += Item(q.word, q.kind, retry = true)
                total++
            }
        }
        done++
        _state.value = KumonState.Feedback(q, ok, justMastered, step())
    }

    companion object {
        /** Palavras novas por sessão = o que uma folha do Kumon traz (nas folhas do usuário: ~1 palavra por folha, a+b = 2). */
        const val MAX_NEW = 2
        const val MAX_DUE = 15
        private const val MASTERED_BOX = 4
    }
}
