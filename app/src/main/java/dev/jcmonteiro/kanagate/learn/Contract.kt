package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.Word
import dev.jcmonteiro.kanagate.data.ScriptMode
import kotlinx.coroutines.flow.StateFlow

data class LearnConfig(
    val dayIntervals: List<Int> = listOf(0, 1, 3, 7, 16, 35), // índice = caixa - 1; 0 = relearnMinutes
    val relearnMinutes: Long = 10,
    val dayStartHour: Int = 4,
    val masteredBox: Int = 4,
    val maxNewPerDay: Int = 10,
    val maxDueForNewLot: Int = 10,
    val newLotRatio: Double = 0.8,        // dos apresentados na caixa >= 2
    val newLotAccuracy: Double = 0.7,     // últimas 20 digitações
    val katakanaRatio: Double = 0.8,      // do hiragana na caixa >= 3
    val confusionWindowDays: Long = 7,
    val maxDue: Int = 20,
    val maxDueWithNewLot: Int = 10,
    val maxQuestions: Int = 30,           // sem contar reaparições
    val maxListening: Int = 3,
    val maxWords: Int = 3,
    val retryGaps: List<Int> = listOf(4, 9),
    val maxRetries: Int = 4,
)

enum class ExerciseKind(val typed: Boolean) {
    KANA_TO_ROMAJI(false), ROMAJI_TO_KANA(false), LISTEN(false),
    TYPE_ROMAJI(true), CONTRAST(true), WORD(true)
}
enum class AnswerMode { REVIEW, PRACTICE, GATE }
enum class IntroSource { LESSON, ALREADY_KNOWN, PLACEMENT }
enum class Mastery { NEW, LEARNING, GOOD, MASTERED }

data class KindStats(val right: Int = 0, val wrong: Int = 0)
data class KanaState(
    val id: String,
    val box: Int,                         // 1..6
    val dueAt: Long,                      // epoch ms
    val introducedAt: Long,
    val lastSeenAt: Long,
    val byKind: Map<ExerciseKind, KindStats> = emptyMap(),
    val avgMs: Long? = null,
    val legacyMastered: Boolean = false,
)
/** [times]: até 10 instantes mais recentes. */
data class Confusion(val shownId: String, val answeredId: String, val times: List<Long>)
data class LearnState(
    val kana: Map<String, KanaState> = emptyMap(), // só kana já apresentados
    val confusions: List<Confusion> = emptyList(),
    val recentTyped: List<Boolean> = emptyList(),  // últimas 20 de REVIEW
    val newDay: String = "",
    val newCount: Int = 0,
    val onboarded: Boolean = false,
)
data class Lot(val id: String, val kanaIds: List<String>)

/** [answeredId]: kana com que confundiu. [elapsedMs] nulo: tempo não confiável. */
data class Answer(
    val kanaId: String, val kind: ExerciseKind, val mode: AnswerMode, val ok: Boolean,
    val answeredId: String? = null, val elapsedMs: Long? = null,
)
data class StudyPlan(
    val due: List<String>,                // todos, mais atrasado primeiro
    val fresh: List<String>,              // vazio quando nenhum lote pode entrar
    val confusion: Pair<String, String>?, // o par mais errado na janela
    val nextDueAt: Long?,
)
data class CourseOverview(
    val mastered: Int, val hiraganaMastered: Int, val katakanaMastered: Int, val perScript: Int,
    val reviews: Int, val fresh: Int,     // já com os cortes da próxima sessão
    val nextDueAt: Long?, val onboarded: Boolean, val hasLegacy: Boolean,
    val mastery: Map<String, Mastery>,
)

/** Pista A produz; B e C consomem. Main thread; grava a cada chamada. */
interface LearnRepository {
    fun state(): LearnState
    fun plan(mode: ScriptMode): StudyPlan
    fun overview(mode: ScriptMode): CourseOverview
    fun introduce(id: String, source: IntroSource) // sem efeito se já apresentado
    fun record(answer: Answer): KanaState?         // nulo se o kana não foi apresentado
    fun clearConfusion(a: String, b: String)
    fun setOnboarded()
}

/** [kind] nulo = apresentação. [ref]: id do kana, ou "w:"+texto em WORD. */
data class QueueItem(
    val ref: String, val kind: ExerciseKind?, val mode: AnswerMode, val pairId: String? = null,
)
data class Exercise(
    val item: QueueItem,
    val prompt: String,                   // vazio em LISTEN
    val options: List<String>,            // vazio quando kind.typed
    val correct: String,
    val speech: String?,
    val kana: Kana?, val word: Word?,     // exatamente um não nulo
)
sealed interface Response {
    data class Choice(val index: Int) : Response
    data class Typed(val text: String) : Response
    data object DontKnow : Response
}
data class Contrast(val a: Kana, val b: Kana, val difference: String?)
data class TeachCard(val kana: Kana, val speech: String, val mnemonic: String?, val pronunciation: String?)
data class StudyFeedback(
    val ok: Boolean, val correct: String, val speech: String?,
    val why: String?, val contrast: Contrast?, val tip: String?, val meaning: String?,
    /** Este acerto levou o kana à caixa de dominado pela primeira vez. */
    val justMastered: Boolean = false,
)
data class StudySummary(
    val firstTryRight: Int, val questions: Int, val promoted: List<Kana>,
    val comingBack: List<Kana>, val introduced: List<Kana>, val nextDueAt: Long?, val canContinue: Boolean,
    /** Kana que passaram a dominados nesta sessão. */
    val mastered: List<Kana> = emptyList(),
    /** Meta diária (0 = desligada), perguntas feitas hoje e se esta sessão foi a que a bateu. */
    val goalTarget: Int = 0, val goalDone: Int = 0, val goalReached: Boolean = false,
)
data class Step(val done: Int, val total: Int)
sealed interface StudyState {
    data object Loading : StudyState
    data class Teaching(val card: TeachCard, val step: Step) : StudyState
    data class Asking(val exercise: Exercise, val step: Step, val canStop: Boolean = false) : StudyState
    /** ok: a UI chama next() após 0,8 s. [mustRetype]: next() só vale após retype() aceito. */
    data class Feedback(val exercise: Exercise, val feedback: StudyFeedback, val mustRetype: Boolean, val step: Step) : StudyState
    data class Done(val summary: StudySummary) : StudyState
}

enum class SessionType { COURSE, FREE, PLACEMENT }

/** Pista B produz; C consome. Chamadas fora do estado esperado são ignoradas. */
interface StudyController {
    val state: StateFlow<StudyState>
    fun begin()
    /** false = entrada não é sílaba: avisar e deixar tentar de novo. */
    fun answer(response: Response, elapsedMs: Long?): Boolean
    fun retype(text: String): Boolean
    fun next()
    fun alreadyKnow()                     // em Teaching
    fun cannotListen()                    // troca LISTEN por reverso até o fim
    fun stop()                            // "Parar aqui" do nivelamento
}
