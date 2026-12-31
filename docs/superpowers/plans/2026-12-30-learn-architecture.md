# Kana Gate: arquitetura do modo de estudo

Base: código em `b998cfa` e `2026-12-30-learn-design.md` ("o design"). O design manda na didática, nos textos e nas telas; este documento manda em tipos, persistência e divisão de trabalho.

**Duas diferenças em relação ao design**

1. **O quadro não recomeça do zero.** O design zera; o requisito é não perder progresso. Aqui os scores antigos são importados. Quem estava em 5 continua "Dominado", marcado "a confirmar", até a primeira digitação vencida: acerto confirma, erro derruba. O aviso das boas-vindas muda para "Seu progresso foi mantido; vamos confirmar digitando".
2. **Botão "Não sei" na digitação.** Sem ele, quem não lembra teria de inventar uma sílaba. Conta como erro, sem gravar confusão.

## 1. Modelo de dados e migração

- IDs atuais mantidos: `h:あ`, `k:ア` (71 + 71). Palavras `w:…` ficam só em `scores`.
- **`scores`, `seen`, `settings`, `skips` e `lastGateDay` não mudam de formato.** A chave global `schema` continua 1. O curso usa uma chave nova, `learn`, com `"v":1` interno.
- Lotes liberados são **calculados**, não gravados: evita estado contraditório.

**Regras de `Scheduler.apply`**

| Situação | Efeito |
|---|---|
| Fim da lição (1→2→3) | caixa 1, vence em 10 min |
| "Já sei" certo | caixa 2 |
| Nivelamento certo | caixa 3, vence em 1–3 dias (espalhado) |
| Acerto `REVIEW` vencido | +1 caixa |
| Acerto não vencido, ou `PRACTICE` | só estatística |
| Erro `REVIEW` | caixas 1–3 → 1; 4–6 → −2; remarca pelo intervalo da caixa nova |
| Erro `PRACTICE` | só estatística e confusão |
| `GATE`, kana já apresentado | erro: vence já, caixa igual; acerto: nada |
| Kana não apresentado | ignorado; o gate nunca "apresenta" |

Só `TYPE_ROMAJI` pode ser `REVIEW`. Intervalos em dias vencem às 04:00 locais. **Dominado** = caixa ≥4 ou `legacyMastered`. O tempo de resposta é gravado, mas não altera nada.

**Curso → gate:** em `REVIEW`, acerto grava `score = max(score, min(5, caixa))`; erro grava `min(score, caixa)`. **Gate → curso:** `QuizEngine.answer` mantém +1/−2 e chama `onAnswered`.

**Migração** (`LearnMigration`, quando `learn` não existe)

| Score | Caixa | Vence |
|---|---|---|
| 0 | não apresentado | – |
| 1, 2 | 1, 2 | já |
| 3, 4 | 3 | espalhado em 0–3 dias |
| 5 | 3 + `legacyMastered` | espalhado em 0–6 dias |

Espalhar pelo índice do kana, sem sorteio. Migrar não consome o limite de novos do dia. Nada em `scores` é apagado ou regravado. `learn` ilegível: copiar o texto para `learn.corrupt` e refazer a partir de `scores`. Entrada ruim isolada: descartar só ela. `v` futuro: ler os campos conhecidos.

## 2. Contrato (passo 0, commitado antes das pistas)

`learn/Contract.kt`, copiado literalmente. Depois disso, só o coordenador o altera.

```kotlin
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
)
data class StudySummary(
    val firstTryRight: Int, val questions: Int, val promoted: List<Kana>,
    val comingBack: List<Kana>, val introduced: List<Kana>, val nextDueAt: Long?, val canContinue: Boolean,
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
```

## 3. Pistas e arquivos

O design sugere a montagem da sessão em A; ela fica em B, para equilibrar o trabalho.

### A: domínio, agendador, persistência
Novos em `learn/`: `Lots.kt`, `Scheduler.kt`, `LearnMigration.kt`, `JsonLearnRepository.kt`, `LearnRuntime.kt`, `GateAnswers.kt`. Altera `quiz/QuizEngine.kt` e `gate/GateRuntime.kt`.

```kotlin
object Lots {
    val all: List<Lot>                       // ordem da seção 4 do design (シン e ツソ no fim)
    fun forMode(mode: ScriptMode): List<Lot>
    fun kana(id: String): Kana?
    fun idOf(kana: Kana): String
}
class Scheduler(private val clock: Clock, private val config: LearnConfig = LearnConfig()) {
    fun introduce(state: LearnState, id: String, source: IntroSource): LearnState
    fun apply(state: LearnState, answer: Answer): LearnState
    fun isDue(k: KanaState): Boolean
    fun plan(state: LearnState, mode: ScriptMode): StudyPlan
    fun overview(state: LearnState, mode: ScriptMode): CourseOverview
    fun mastery(k: KanaState?): Mastery
}
object LearnMigration {
    fun fromScores(score: (String) -> Int, clock: Clock, config: LearnConfig = LearnConfig()): LearnState
}
class JsonLearnRepository(
    kv: KeyValueStore, progress: ProgressStore, clock: Clock, config: LearnConfig = LearnConfig(),
) : LearnRepository
object LearnRuntime {                        // instância única por processo
    val clock: Clock
    val repository: LearnRepository
    fun init(context: Context)               // idempotente; GateRuntime.init e Activities chamam
}
object GateAnswers { fun toAnswer(question: Question, chosen: Int, ok: Boolean): Answer? }
// QuizEngine ganha um último parâmetro opcional:
//   onAnswered: ((Question, Int, Boolean) -> Unit)? = null
```

- Próximo lote = o primeiro com kana não apresentado; `fresh` traz só os que faltam, respeitando o teto diário.
- `ScriptMode.KATAKANA` começa direto no katakana; `MIX` exige 80% do hiragana.
- `GateAnswers` cobre só kana↔romaji; o resto devolve null. O callback roda em `runCatching`: falha do curso nunca impede o gate de liberar.

### B: sessões, exercícios, correção, conteúdo
Novos em `learn/session/`: `SessionBuilder.kt`, `ExerciseFactory.kt`, `Grader.kt`, `FeedbackBuilder.kt`, `StudySession.kt`, `PlacementSession.kt`; em `content/`: `Mnemonics.kt`. Pode alterar `content/KanaData.kt` (pares visuais).

```kotlin
class SessionBuilder(private val config: LearnConfig, private val random: Random) {
    fun build(plan: StudyPlan, state: LearnState, type: SessionType, canListen: Boolean): List<QueueItem>
}
class ExerciseFactory(private val random: Random) {
    /** [seen]: ids já apresentados, inclusive na lição atual. */
    fun create(item: QueueItem, seen: Set<String>): Exercise
}
sealed interface Grade {
    data object Right : Grade
    data class Wrong(val answeredId: String?) : Grade
    data object NotASyllable : Grade
}
object Grader { fun grade(exercise: Exercise, response: Response): Grade }
class FeedbackBuilder(private val lang: Lang) {
    fun teach(kana: Kana): TeachCard
    fun feedback(exercise: Exercise, grade: Grade, typed: String?): StudyFeedback
}
object Mnemonics {
    fun of(char: String, lang: Lang): String?
    fun pronunciation(romaji: String, lang: Lang): String?
    fun difference(a: String, b: String, lang: Lang): String? // simétrica
}
class StudySession(
    repository: LearnRepository, type: SessionType /* COURSE ou FREE */, mode: ScriptMode, lang: Lang,
    canListen: Boolean, random: Random = Random.Default, config: LearnConfig = LearnConfig(),
) : StudyController
class PlacementSession(
    repository: LearnRepository, mode: ScriptMode, lang: Lang,
) : StudyController
```

- `introduce(LESSON)` ocorre quando o kana acerta a digitação da lição; sair antes o deixa como novo.
- Primeira tentativa de vencido é `REVIEW`; reaparições, contraste, palavras, lição e treino livre são `PRACTICE`. Contraste 4/4 chama `clearConfusion`.
- **Faltam opções:** com menos de 4 kana já vistos (o primeiro lote), completar com kana do mesmo lote. Nunca dois com o mesmo som.
- `speech` do kana isolado usa katakana (ハ, ヘ), para a voz não ler como partícula. Digitar o próprio kana não vale como resposta.
- `record` vem antes de emitir `Feedback`.

### C: interface
Novos em `ui/learn/`: `LearnActivity.kt` (extra `type`), `StudyViewModel.kt`, `StudyScreens.kt`, `SummaryScreen.kt`, `Speaker.kt`; em `ui/home/`: `CourseCards.kt`, `WelcomeCard.kt`. Altera `HomeActivity`, `SettingsActivity` (estatística passa a usar `overview`), os dois `strings.xml` e o Manifest.

```kotlin
class StudyViewModel(app: Application) : AndroidViewModel(app) {
    fun controller(type: SessionType, canListen: Boolean): StudyController // cria uma vez
}
@Composable fun StudyApp(controller: StudyController, speak: ((String) -> Unit)?, onAgain: () -> Unit, onClose: () -> Unit)
class Speaker(context: Context, onResult: (speak: ((String) -> Unit)?) -> Unit) { fun shutdown() }
@Composable fun StudyCard(overview: CourseOverview, onStudy: () -> Unit, onFree: () -> Unit)
@Composable fun WelcomeCard(hasLegacy: Boolean, onZero: () -> Unit, onPlacement: () -> Unit)
```

- Navegação por Activity, sem biblioteca nova; `viewModels()` já vem com `activity-compose`. A Home relê `overview` em `ON_RESUME`.
- Esperar `Speaker` responder (até 1 s) antes de criar a sessão; sem resposta, `canListen = false`.
- Manifest: `.ui.learn.LearnActivity` (`exported=false`, `adjustResize`) e, em `<queries>`, `android.intent.action.TTS_SERVICE`, hoje ausente e pedido pela documentação do Android 11+.
- Tempo por `SystemClock.elapsedRealtime()`; se a tela pausou durante a pergunta, enviar null.

**Áudio: sim na v1, como apoio.** O gate já usa `TextToSpeech`. O app segue sem INTERNET, mas o motor de voz é outro app e pode usar rede: `Speaker` só habilita com voz `ja` sem `isNetworkConnectionRequired` e sem `KEY_FEATURE_NOT_INSTALLED`. Sem voz, o botão e o exercício de ouvir somem.

## 4. Integração

1. **Passo 0 (coordenador):** commit de `Contract.kt`, compilando. Uma branch/worktree por pista.
2. **Paralelo:** B usa um `FakeLearnRepository` em `app/src/test` e mapeia ids num helper privado sobre `KanaData`. C usa `FakeStudyController` e um `CourseOverview` de exemplo dentro de `ui/learn/`; a troca acontece só em `StudyViewModel` e `HomeActivity`.
3. **Merge A → B → C.** Depois do B, trocar o helper por `Lots`; no C, ligar o real e apagar os fakes.
4. **Donos exclusivos:** C edita `strings.xml`, Manifest e `HomeActivity`; A edita `GateRuntime` e `QuizEngine`; B edita `KanaData`. Textos de feedback e mnemônicos ficam em Kotlin (B), como em `Texts`. Ninguém altera `JsonStores` nem `ProgressStore`.
5. Testes, `assembleDebug`, revisão visual. **Push na `main` publica release:** só depois de instalar por cima da versão atual com progresso real e conferir o quadro.

## 5. Testes (JUnit4, TDD, `Clock` e `Random` fixos)

**A**
- `LearnMigrationTest`: `scoreFiveStaysMastered`, `emptyScoresIntroduceNothing`, `dueDatesAreSpread`, `migrationDoesNotUseDailyLimit`
- `JsonLearnRepositoryTest`: `oldKeysAreNeverRewrittenByMigration`, `loadIsIdempotent`, `corruptLearnIsKeptAndRebuilt`, `badEntryDropsOnlyItself`, `futureVersionLoads`, `courseMirrorsScore`
- `SchedulerTest`: `dueHitMovesUp`, `earlyHitDoesNotMove`, `practiceNeverMovesBox`, `missFromFourDropsTwo`, `legacyMissLosesMastered`, `newLotConditions`, `dailyNewLimit`, `katakanaNeedsHiragana`, `clockMovedBackDoesNotFreeze`, `dayStartsAtFour`
- `LotsTest`: `coversAll142Once`
- `GateLearnSyncTest`: `gateMissMakesDueKeepsBox`, `gateNeverIntroduces`, `callbackFailureStillPasses`. `QuizEngineTest` e `StoresTest` passam sem edição.

**B**
- `GraderTest`: `acceptsVariants`, `nonSyllableIsNotPenalized`, `rejectsKanaItself`, `mistakeFindsConfusedKana`
- `ExerciseFactoryTest`: `optionsDistinctAndNoHomophones`, `onlySeenKana`, `firstLotHasFourOptions`, `noAmbiguousListening`
- `SessionBuilderTest`: `dueBeforeNew`, `respectsCaps`, `wordsNeedAllKanaInBoxTwo`
- `StudySessionTest`: `missReturnsAfterFourAndNine`, `retypeRequired`, `lessonIntroducesAfterTyping`, `alreadyKnowPaths`, `alwaysTerminates`
- `PlacementSessionTest`: `stopsAfterTwoBadRows`, `stopKeepsResults`
- `MnemonicsTest`: `designPairsHaveDifferenceInBothLanguages`

**C**
- JVM: `StringsParityTest` (mesmas chaves e `%` em en/pt) e texto da próxima revisão.
- Manual: claro/escuro, paisagem, fonte 200%, teclado aberto, TalkBack, sem voz japonesa, rotação em cada estado.

Comando: `./gradlew testDebugUnitTest assembleDebug`.

## 6. Riscos

| Risco | Mitigação |
|---|---|
| Migração perde progresso | Chaves antigas intactas, `legacyMastered`, cópia do JSON corrompido, teste com prefs reais |
| Avalanche de revisões | Vencimentos espalhados e corte por sessão |
| Relógio ou fuso mudou | `dueAt` além de agora + intervalo da caixa + 1 dia conta como vencido |
| Rotação | `ViewModel` guarda a sessão; texto em `rememberSaveable` |
| Processo morto na sessão | Cada resposta já está gravada; a sessão é remontada, sem snapshot. `apply()` é assíncrono: no pior caso perde-se a última resposta |
| Gate e curso gravando juntos | Instância única em `LearnRuntime`, `@Synchronized`, leitura sempre do `kv` |
| JSON regravado a cada resposta | No máximo 142 kana e históricos limitados; medir no aparelho antes de otimizar |
