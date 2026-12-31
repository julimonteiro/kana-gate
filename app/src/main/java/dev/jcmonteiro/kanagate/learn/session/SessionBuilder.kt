package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.LearnConfig
import dev.jcmonteiro.kanagate.learn.LearnState
import dev.jcmonteiro.kanagate.learn.QueueItem
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.learn.StudyPlan
import kotlin.random.Random

/** Alvo de perguntas (seção 4 do design); o teto é [LearnConfig.maxQuestions]. */
private const val TARGET = 20
private const val FREE_TYPED = 8
internal const val CONTRAST_SIZE = 4

class SessionBuilder(private val config: LearnConfig, private val random: Random) {
    /** Vazia quando não há o que estudar. O nivelamento monta a própria fila em [PlacementSession]. */
    fun build(plan: StudyPlan, state: LearnState, type: SessionType, canListen: Boolean): List<QueueItem> =
        when (type) {
            SessionType.COURSE -> course(plan, state, canListen)
            SessionType.FREE -> free(plan, state, canListen)
            SessionType.PLACEMENT -> emptyList()
        }

    private fun course(plan: StudyPlan, state: LearnState, canListen: Boolean): List<QueueItem> {
        val maxDue = if (plan.fresh.isEmpty()) config.maxDue else config.maxDueWithNewLot
        val due = plan.due.filter { it in state.kana }.take(maxDue)
            .map { QueueItem(it, ExerciseKind.TYPE_ROMAJI, AnswerMode.REVIEW) }
        val fresh = plan.fresh.filter { it !in state.kana }.take((config.maxQuestions - due.size) / 3)
        val main = due + lesson(fresh)
        val contrast = contrast(plan, state, config.maxQuestions - main.count { it.kind != null })
        val questions = (main + contrast).count { it.kind != null }
        if (questions == 0) return emptyList()

        val extras = config.maxQuestions - questions
        val words = words(state, extras)
        val listening = listening(state, canListen, extras - words.size)
        val reverse = reverse(state, listening, TARGET - questions - words.size - listening.size)
        return main + contrast + apart(listening + reverse) + words
    }

    private fun free(plan: StudyPlan, state: LearnState, canListen: Boolean): List<QueueItem> {
        val contrast = contrast(plan, state, TARGET)
        val words = words(state, TARGET)
        val listening = listening(state, canListen, TARGET)
        val typed = state.kana.keys.shuffled(random).take(FREE_TYPED).map { practice(it, ExerciseKind.TYPE_ROMAJI) }
        val used = contrast.size + words.size + listening.size + typed.size
        return apart(typed + listening + reverse(state, listening, TARGET - used)) + contrast + words
    }

    /** Apresenta 2 ou 3, pergunta, apresenta o resto e mistura tudo; cada kana segue 1, 2, 3. */
    private fun lesson(ids: List<String>): List<QueueItem> {
        if (ids.isEmpty()) return emptyList()
        val groups = if (ids.size <= 3) listOf(ids) else ids.chunked((ids.size + 1) / 2)
        val taught = groups.flatMap { group ->
            group.map { practice(it, null) } + group.shuffled(random).map { practice(it, ExerciseKind.KANA_TO_ROMAJI) }
        }
        val reversible = ids.filter { canAsk(it, ExerciseKind.ROMAJI_TO_KANA) }
        return taught + reversible.shuffled(random).map { practice(it, ExerciseKind.ROMAJI_TO_KANA) } +
            ids.shuffled(random).map { practice(it, ExerciseKind.TYPE_ROMAJI) }
    }

    private fun contrast(plan: StudyPlan, state: LearnState, room: Int): List<QueueItem> {
        val (a, b) = plan.confusion ?: return emptyList()
        if (a !in state.kana || b !in state.kana || room < CONTRAST_SIZE) return emptyList()
        return listOf(a, a, b, b).shuffled(random).map {
            QueueItem(it, ExerciseKind.CONTRAST, AnswerMode.PRACTICE, pairId = if (it == a) b else a)
        }
    }

    private fun words(state: LearnState, room: Int): List<QueueItem> =
        KanaData.words.filter { w -> SessionKana.idsOf(w)?.all { firm(state, it) } ?: false }
            .shuffled(random).take(minOf(config.maxWords, room).coerceAtLeast(0))
            .map { practice("w:" + it.text, ExerciseKind.WORD) }

    private fun listening(state: LearnState, canListen: Boolean, room: Int): List<QueueItem> {
        if (!canListen) return emptyList()
        return state.kana.keys.filter { firm(state, it) && canAsk(it, ExerciseKind.LISTEN) }
            .shuffled(random).take(minOf(config.maxListening, room).coerceAtLeast(0))
            .map { practice(it, ExerciseKind.LISTEN) }
    }

    /** Os mais fracos primeiro. */
    private fun reverse(state: LearnState, listening: List<QueueItem>, room: Int): List<QueueItem> {
        val heard = listening.map { it.ref }.toSet()
        return state.kana.values.filter { it.id !in heard && canAsk(it.id, ExerciseKind.ROMAJI_TO_KANA) }
            .shuffled(random).sortedBy { it.box }.take(room.coerceAtLeast(0))
            .map { practice(it.id, ExerciseKind.ROMAJI_TO_KANA) }
    }

    private fun firm(state: LearnState, id: String) = (state.kana[id]?.box ?: 0) >= 2

    private fun canAsk(id: String, kind: ExerciseKind) =
        SessionKana.all[id]?.let { SessionKana.unambiguous(kind, it) == kind } ?: false

    private fun practice(ref: String, kind: ExerciseKind?) = QueueItem(ref, kind, AnswerMode.PRACTICE)

    /** Mistura sem repetir o mesmo kana em seguida, quando dá. */
    private fun apart(items: List<QueueItem>): List<QueueItem> {
        val rest = items.shuffled(random).toMutableList()
        val out = mutableListOf<QueueItem>()
        while (rest.isNotEmpty()) {
            // Quem ainda aparece mais vezes sai antes, para não sobrar repetido no fim.
            val left = rest.groupingBy { it.ref }.eachCount()
            val options = rest.filter { it.ref != out.lastOrNull()?.ref }.ifEmpty { rest }
            val most = options.maxOf { left.getValue(it.ref) }
            val next = if (rest.size <= 2 * most) options.first { left.getValue(it.ref) == most } else options.first()
            rest.remove(next)
            out += next
        }
        return out
    }
}
