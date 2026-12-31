package dev.jcmonteiro.kanagate.ui.learn

// TROCAR NA INTEGRAÇÃO: apagar este arquivo inteiro depois de ligar LearnRuntime, StudySession e PlacementSession.

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.learn.Answer
import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.Contrast
import dev.jcmonteiro.kanagate.learn.CourseOverview
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.IntroSource
import dev.jcmonteiro.kanagate.learn.KanaState
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.learn.LearnState
import dev.jcmonteiro.kanagate.learn.Mastery
import dev.jcmonteiro.kanagate.learn.QueueItem
import dev.jcmonteiro.kanagate.learn.Response
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.learn.Step
import dev.jcmonteiro.kanagate.learn.StudyController
import dev.jcmonteiro.kanagate.learn.StudyFeedback
import dev.jcmonteiro.kanagate.learn.StudyPlan
import dev.jcmonteiro.kanagate.learn.StudyState
import dev.jcmonteiro.kanagate.learn.StudySummary
import dev.jcmonteiro.kanagate.learn.TeachCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private fun hira(char: String): Kana = KanaData.hiragana.first { it.char == char }

/** TROCAR NA INTEGRAÇÃO: dados de exemplo no lugar de LearnRuntime.repository. */
internal object FakeLearnRepository : LearnRepository {
    private var onboarded = false

    override fun state() = LearnState(onboarded = onboarded)
    override fun plan(mode: ScriptMode) = StudyPlan(emptyList(), emptyList(), null, null)
    override fun overview(mode: ScriptMode): CourseOverview {
        val mastery = KanaData.hiragana.mapIndexed { i, k ->
            "h:" + k.char to when {
                i < 10 -> Mastery.MASTERED
                i < 15 -> Mastery.GOOD
                i < 20 -> Mastery.LEARNING
                else -> Mastery.NEW
            }
        }.toMap()
        return CourseOverview(
            mastered = 10, hiraganaMastered = 10, katakanaMastered = 0, perScript = KanaData.hiragana.size,
            reviews = 12, fresh = 5, nextDueAt = System.currentTimeMillis() + 3 * 3_600_000L,
            onboarded = onboarded, hasLegacy = true, mastery = mastery,
        )
    }
    override fun introduce(id: String, source: IntroSource) = Unit
    override fun record(answer: Answer): KanaState? = null
    override fun clearConfusion(a: String, b: String) = Unit
    override fun setOnboarded() { onboarded = true }
}

/** TROCAR NA INTEGRAÇÃO: roteiro fixo que passa por todos os estados e exercícios do contrato. */
internal class FakeStudyController(private val type: SessionType, canListen: Boolean) : StudyController {
    private var listening = canListen
    private val me = hira("め")
    private val nu = hira("ぬ")

    private val queue: List<QueueItem> = if (type == SessionType.PLACEMENT) {
        KanaData.hiragana.take(10).map { QueueItem("h:" + it.char, ExerciseKind.TYPE_ROMAJI, AnswerMode.REVIEW) }
    } else {
        listOf(
            QueueItem("h:ぬ", null, AnswerMode.PRACTICE),
            QueueItem("h:め", null, AnswerMode.PRACTICE),
            QueueItem("h:ぬ", ExerciseKind.KANA_TO_ROMAJI, AnswerMode.PRACTICE),
            QueueItem("h:ぬ", ExerciseKind.ROMAJI_TO_KANA, AnswerMode.PRACTICE),
            QueueItem("h:ぬ", ExerciseKind.TYPE_ROMAJI, AnswerMode.PRACTICE),
            QueueItem("h:め", ExerciseKind.LISTEN, AnswerMode.PRACTICE),
            QueueItem("h:め", ExerciseKind.CONTRAST, AnswerMode.PRACTICE, "h:ぬ"),
            QueueItem("w:ねこ", ExerciseKind.WORD, AnswerMode.PRACTICE),
        )
    }
    private var index = 0
    private var right = 0
    private var retyped = false

    private val flow = MutableStateFlow<StudyState>(StudyState.Loading)
    override val state: StateFlow<StudyState> = flow

    override fun begin() { if (flow.value == StudyState.Loading) show() }

    override fun answer(response: Response, elapsedMs: Long?): Boolean {
        val asking = flow.value as? StudyState.Asking ?: return true
        val ex = asking.exercise
        val given = when (response) {
            is Response.Choice -> ex.options.getOrNull(response.index)
            is Response.Typed -> response.text.trim().lowercase()
            Response.DontKnow -> null
        }
        if (response is Response.Typed && given.orEmpty().none { it in "aeioun" }) return false
        val ok = given == ex.correct
        if (ok) right++
        if (type == SessionType.PLACEMENT) { advance(); return true }
        retyped = false
        val shown = ex.kana?.char ?: ex.word!!.text
        val romaji = ex.kana?.romaji ?: ex.word!!.romaji
        val feedback = StudyFeedback(
            ok = ok, correct = "$shown = $romaji", speech = ex.speech,
            why = if (ok || given == null) null else "$given?",
            contrast = if (ok || ex.kana == null) null else Contrast(nu, me, "ぬ → nu · め → me"),
            tip = null, meaning = ex.word?.meaningEn,
        )
        flow.value = StudyState.Feedback(ex, feedback, mustRetype = !ok && ex.item.kind!!.typed, step = Step(index + 1, queue.size))
        return true
    }

    override fun retype(text: String): Boolean {
        val s = flow.value as? StudyState.Feedback ?: return false
        retyped = text.trim().lowercase() == s.exercise.correct
        return retyped
    }

    override fun next() {
        when (val s = flow.value) {
            is StudyState.Teaching -> advance()
            is StudyState.Feedback -> if (!s.mustRetype || retyped) advance()
            else -> Unit
        }
    }

    override fun alreadyKnow() {
        val s = flow.value as? StudyState.Teaching ?: return
        flow.value = StudyState.Asking(exercise(QueueItem("h:" + s.card.kana.char, ExerciseKind.TYPE_ROMAJI, AnswerMode.PRACTICE)), s.step)
    }

    override fun cannotListen() {
        listening = false
        if ((flow.value as? StudyState.Asking)?.exercise?.item?.kind == ExerciseKind.LISTEN) show()
    }

    override fun stop() { if (type == SessionType.PLACEMENT && flow.value is StudyState.Asking) finish() }

    private fun advance() { index++; show() }

    private fun show() {
        val item = queue.getOrNull(index) ?: return finish()
        val step = Step(index, queue.size)
        flow.value = if (item.kind == null) {
            val kana = hira(item.ref.drop(2))
            StudyState.Teaching(TeachCard(kana, kana.char, "Mnemonic", null), step)
        } else {
            StudyState.Asking(exercise(item), step, canStop = type == SessionType.PLACEMENT)
        }
    }

    private fun exercise(raw: QueueItem): Exercise {
        val item = if (raw.kind == ExerciseKind.LISTEN && !listening) raw.copy(kind = ExerciseKind.ROMAJI_TO_KANA) else raw
        if (item.kind == ExerciseKind.WORD) {
            val word = KanaData.words.first { it.text == item.ref.drop(2) }
            return Exercise(item, word.text, emptyList(), word.romaji, word.text, null, word)
        }
        val kana = hira(item.ref.drop(2))
        val others = listOf(nu, me, hira("ね"), hira("わ"))
        return when (item.kind) {
            ExerciseKind.KANA_TO_ROMAJI -> Exercise(item, kana.char, others.map { it.romaji }, kana.romaji, kana.char, kana, null)
            ExerciseKind.ROMAJI_TO_KANA -> Exercise(item, kana.romaji, others.map { it.char }, kana.char, kana.char, kana, null)
            ExerciseKind.LISTEN -> Exercise(item, "", others.map { it.char }, kana.char, kana.char, kana, null)
            else -> Exercise(item, kana.char, emptyList(), kana.romaji, kana.char, kana, null)
        }
    }

    private fun finish() {
        flow.value = StudyState.Done(
            StudySummary(
                right, queue.count { it.kind != null }, promoted = listOf(nu), comingBack = listOf(me), introduced = listOf(nu, me),
                nextDueAt = System.currentTimeMillis() + 10 * 60_000L, canContinue = type != SessionType.PLACEMENT,
            ),
        )
    }
}
