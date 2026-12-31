package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.learn.Answer
import dev.jcmonteiro.kanagate.learn.DailyGoal
import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.IntroSource
import dev.jcmonteiro.kanagate.learn.LearnConfig
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.learn.QueueItem
import dev.jcmonteiro.kanagate.learn.Response
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.learn.Step
import dev.jcmonteiro.kanagate.learn.StudyController
import dev.jcmonteiro.kanagate.learn.StudyState
import dev.jcmonteiro.kanagate.learn.StudySummary
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Sessão do curso ou treino livre. Cada resposta é gravada antes de aparecer o feedback. */
class StudySession(
    private val repository: LearnRepository,
    private val type: SessionType,
    private val mode: ScriptMode,
    lang: Lang,
    private val canListen: Boolean,
    random: Random = Random.Default,
    private val config: LearnConfig = LearnConfig(),
    private val goal: DailyGoal? = null,
    private val goalTarget: Int = 0,
) : StudyController {
    private class Entry(val item: QueueItem, val retry: Boolean = false)

    private val builder = SessionBuilder(config, random)
    private val factory = ExerciseFactory(random)
    private val feedback = FeedbackBuilder(lang)

    private val _state = MutableStateFlow<StudyState>(StudyState.Loading)
    override val state: StateFlow<StudyState> = _state

    private val queue = mutableListOf<Entry>()
    private lateinit var current: Entry
    private var completed = 0

    /** Verdadeiro entre "Já sei" e a volta à lição; cada kana só tem uma chance. */
    private var probing = false
    private val probed = mutableSetOf<String>()

    private val taught = linkedSetOf<String>()
    private val retriesShown = mutableMapOf<String, Int>()
    private var contrastRight = 0

    private var questions = 0
    private var firstTryRight = 0
    private val promoted = linkedSetOf<String>()
    private val missedReviews = linkedSetOf<String>()
    private val introduced = linkedSetOf<String>()
    private val masteredNow = linkedSetOf<String>()
    private var goalAtStart = 0

    override fun begin() {
        if (_state.value != StudyState.Loading) return
        goalAtStart = goal?.today() ?: 0
        val all = repository.state()
        val inMode = all.copy(kana = all.kana.filterKeys(::fitsMode))
        queue += builder.build(repository.plan(mode), inMode, type, canListen).map { Entry(it) }
        advance()
    }

    private fun fitsMode(id: String): Boolean {
        val script = SessionKana.all[id]?.script ?: return false
        return when (mode) {
            ScriptMode.MIX -> true
            ScriptMode.HIRAGANA -> script == Script.HIRAGANA
            ScriptMode.KATAKANA -> script == Script.KATAKANA
        }
    }

    private fun advance() {
        current = queue.removeFirstOrNull() ?: return finish()
        if (current.retry) retriesShown.merge(current.item.ref, 1, Int::plus)
        if (current.item.kind == null) teach() else ask(current.item)
    }

    private fun teach() {
        taught += current.item.ref
        _state.value = StudyState.Teaching(feedback.teach(SessionKana.all.getValue(current.item.ref)), step())
    }

    private fun ask(item: QueueItem) {
        val seen = repository.state().kana.keys + taught
        _state.value = StudyState.Asking(factory.create(item, seen), step())
    }

    private fun step(done: Int = completed) = Step(done, completed + 1 + queue.size)

    override fun answer(response: Response, elapsedMs: Long?): Boolean {
        val asking = _state.value as? StudyState.Asking ?: return true
        val exercise = asking.exercise
        val grade = Grader.grade(exercise, response)
        if (grade == Grade.NotASyllable) return false

        val ok = grade == Grade.Right
        if (!current.retry) {
            questions++
            if (ok) firstTryRight++
            goal?.add()
        }
        val justMastered = save(exercise.item, ok, (grade as? Grade.Wrong)?.answeredId, elapsedMs)
        when {
            probing && ok -> queue.removeAll { it.item.ref == exercise.item.ref }
            !probing && !ok -> scheduleRetries(exercise.item)
        }
        if (exercise.item.kind == ExerciseKind.CONTRAST && ok) contrastDone(exercise.item)

        val typed = (response as? Response.Typed)?.text
        _state.value = StudyState.Feedback(
            exercise, feedback.feedback(exercise, grade, typed).copy(justMastered = justMastered),
            mustRetype = !ok && exercise.item.kind!!.typed, step = step(completed + 1),
        )
        return true
    }

    /** Devolve verdadeiro quando este acerto levou o kana a dominado pela primeira vez. */
    private fun save(item: QueueItem, ok: Boolean, answeredId: String?, elapsedMs: Long?): Boolean {
        val kind = item.kind!!
        if (kind == ExerciseKind.WORD) {
            // O contrato guarda por kana; o tempo da palavra não é o de nenhum deles.
            SessionKana.idsOf(SessionKana.word(item.ref)).orEmpty()
                .forEach { repository.record(Answer(it, kind, item.mode, ok)) }
            return false
        }
        val id = item.ref
        if (ok && kind == ExerciseKind.TYPE_ROMAJI && id in taught && id !in repository.state().kana) {
            repository.introduce(id, if (probing) IntroSource.ALREADY_KNOWN else IntroSource.LESSON)
            introduced += id
        }
        val before = repository.state().kana[id]
        val after = repository.record(Answer(id, kind, item.mode, ok, answeredId, elapsedMs))
        if (before != null && after != null && after.box > before.box) promoted += id
        if (!ok && item.mode == AnswerMode.REVIEW) missedReviews += id
        val wasMastered = before == null || before.legacyMastered || before.box >= config.masteredBox
        val isMastered = ok && after != null && !after.legacyMastered && after.box >= config.masteredBox
        if (!wasMastered && isMastered) masteredNow += id
        return !wasMastered && isMastered
    }

    /** O erro volta após 4 e após 9 itens (ou no fim, se faltarem itens). Novo erro recomeça a conta, até o teto. */
    private fun scheduleRetries(item: QueueItem) {
        queue.removeAll { it.retry && it.item.ref == item.ref }
        val kind = if (item.kind == ExerciseKind.CONTRAST) ExerciseKind.TYPE_ROMAJI else item.kind
        val again = QueueItem(item.ref, kind, AnswerMode.PRACTICE)
        val left = config.maxRetries - (retriesShown[item.ref] ?: 0)
        config.retryGaps.take(left.coerceAtLeast(0)).forEach { gap ->
            queue.add(minOf(gap, queue.size), Entry(again, retry = true))
        }
    }

    /** Só conta acerto de primeira: a reaparição de um contraste volta como digitação comum. */
    private fun contrastDone(item: QueueItem) {
        contrastRight++
        val pending = queue.any { it.item.kind == ExerciseKind.CONTRAST }
        if (pending || contrastRight < CONTRAST_SIZE) return
        val pair = repository.plan(mode).confusion?.takeIf { item.ref in it.toList() } ?: (item.ref to item.pairId!!)
        repository.clearConfusion(pair.first, pair.second)
    }

    override fun retype(text: String): Boolean {
        val shown = _state.value as? StudyState.Feedback ?: return false
        if (!shown.mustRetype || Grader.grade(shown.exercise, Response.Typed(text)) != Grade.Right) return false
        _state.value = shown.copy(mustRetype = false)
        return true
    }

    override fun next() {
        when (val shown = _state.value) {
            is StudyState.Teaching -> complete()
            is StudyState.Feedback -> when {
                shown.mustRetype -> Unit
                probing && !shown.feedback.ok -> { probing = false; teach() }
                else -> complete()
            }
            else -> Unit
        }
    }

    private fun complete() {
        probing = false
        completed++
        advance()
    }

    override fun alreadyKnow() {
        if (_state.value !is StudyState.Teaching) return
        // Depois de errar, a resposta acabou de ser mostrada: o botão só segue a lição.
        if (!probed.add(current.item.ref)) return complete()
        probing = true
        ask(QueueItem(current.item.ref, ExerciseKind.TYPE_ROMAJI, AnswerMode.PRACTICE))
    }

    override fun cannotListen() {
        queue.replaceAll { if (it.item.kind == ExerciseKind.LISTEN) Entry(silent(it.item), it.retry) else it }
        val asking = _state.value as? StudyState.Asking ?: return
        if (asking.exercise.item.kind == ExerciseKind.LISTEN) ask(silent(asking.exercise.item))
    }

    private fun silent(item: QueueItem) = item.copy(kind = ExerciseKind.ROMAJI_TO_KANA)

    /** Só o nivelamento tem "Parar aqui". */
    override fun stop() = Unit

    private fun finish() {
        val plan = repository.plan(mode)
        val comingBack = missedReviews + (taught - introduced)
        val done = goal?.today() ?: 0
        _state.value = StudyState.Done(
            StudySummary(
                firstTryRight, questions, kana(promoted), kana(comingBack), kana(introduced), plan.nextDueAt,
                canContinue = if (type == SessionType.FREE) questions > 0 else plan.due.isNotEmpty() || plan.fresh.isNotEmpty(),
                mastered = kana(masteredNow),
                goalTarget = goalTarget, goalDone = done,
                goalReached = goalTarget > 0 && goalAtStart < goalTarget && done >= goalTarget,
            ),
        )
    }

    private fun kana(ids: Collection<String>): List<Kana> = ids.map { SessionKana.all.getValue(it) }
}
