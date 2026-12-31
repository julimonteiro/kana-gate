package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.data.ScriptMode
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/** Maior espalhamento de "Dominado" importado: passa do intervalo da caixa 3, e a regra do relógio precisa saber. */
internal const val LEGACY_SPREAD_DAYS = 6
private const val DAY_MS = 24 * 60 * 60 * 1000L
private const val RECENT_TYPED = 20
private const val CONFUSION_TIMES = 10
private const val CONFUSION_MIN = 2
private const val PLACEMENT_BOX = 3

/** Dia de estudo: vira em [LearnConfig.dayStartHour], não à meia-noite. */
internal fun LearnConfig.studyDay(clock: Clock): LocalDate =
    Instant.ofEpochMilli(clock.millis()).atZone(clock.zone).minusHours(dayStartHour.toLong()).toLocalDate()

/** Começo do dia de estudo daqui a [days]; 0 = agora. */
internal fun LearnConfig.dueInDays(clock: Clock, days: Int): Long =
    if (days <= 0) clock.millis()
    else studyDay(clock).plusDays(days.toLong()).atTime(dayStartHour, 0).atZone(clock.zone).toInstant().toEpochMilli()

/** Regras da repetição espaçada. Funções puras sobre [LearnState]. */
class Scheduler(private val clock: Clock, private val config: LearnConfig = LearnConfig()) {
    private val order: Map<String, Int> = Lots.all.flatMap { it.kanaIds }.withIndex().associate { it.value to it.index }

    fun introduce(state: LearnState, id: String, source: IntroSource): LearnState {
        if (id in state.kana || Lots.kana(id) == null) return state
        val now = clock.millis()
        val (box, due) = when (source) {
            IntroSource.LESSON -> 1 to dueAfter(1)
            IntroSource.ALREADY_KNOWN -> 2 to dueAfter(2)
            IntroSource.PLACEMENT ->
                PLACEMENT_BOX to config.dueInDays(clock, 1 + order.getValue(id) % config.dayIntervals[PLACEMENT_BOX - 1])
        }
        val added = state.copy(kana = state.kana + (id to KanaState(id, box, due, introducedAt = now, lastSeenAt = now)))
        // O nivelamento mede o que já se sabe: não gasta o limite de novos do dia.
        return if (source == IntroSource.PLACEMENT) added
        else added.copy(newDay = today(), newCount = newToday(state) + 1)
    }

    fun apply(state: LearnState, answer: Answer): LearnState {
        val k = state.kana[answer.kanaId] ?: return state
        val now = clock.millis()
        if (answer.mode == AnswerMode.GATE) {
            if (answer.ok) return state
            return state.copy(
                kana = state.kana + (k.id to k.copy(dueAt = minOf(k.dueAt, now))),
                confusions = confusionsAfter(state, answer),
            )
        }
        val review = answer.mode == AnswerMode.REVIEW && answer.kind == ExerciseKind.TYPE_ROMAJI
        val old = k.byKind[answer.kind] ?: KindStats()
        val stats = if (answer.ok) old.copy(right = old.right + 1) else old.copy(wrong = old.wrong + 1)
        var next = k.copy(
            lastSeenAt = now,
            byKind = k.byKind + (answer.kind to stats),
            avgMs = if (answer.kind == ExerciseKind.TYPE_ROMAJI) average(k.avgMs, answer.elapsedMs) else k.avgMs,
        )
        if (review && (!answer.ok || isDue(k))) {
            val box = when {
                answer.ok -> minOf(config.dayIntervals.size, k.box + 1)
                k.box >= 4 -> k.box - 2
                else -> 1
            }
            next = next.copy(box = box, dueAt = dueAfter(box), legacyMastered = false)
        }
        return state.copy(
            kana = state.kana + (k.id to next),
            confusions = confusionsAfter(state, answer),
            recentTyped = if (review) (state.recentTyped + answer.ok).takeLast(RECENT_TYPED) else state.recentTyped,
        )
    }

    /** Um vencimento mais distante do que a caixa permite só acontece se o relógio voltou: conta como vencido. */
    fun isDue(k: KanaState): Boolean {
        val now = clock.millis()
        val days = config.dayIntervals[k.box - 1].let { if (k.legacyMastered) maxOf(it, LEGACY_SPREAD_DAYS) else it }
        return k.dueAt <= now || k.dueAt > now + (days + 1) * DAY_MS
    }

    fun plan(state: LearnState, mode: ScriptMode): StudyPlan {
        val lots = Lots.forMode(mode)
        val inMode = lots.flatMap { it.kanaIds }.mapNotNull { state.kana[it] }
        val (due, waiting) = inMode.partition(::isDue)
        return StudyPlan(
            due = due.sortedBy { it.dueAt }.map { it.id },
            fresh = fresh(state, mode, lots, inMode, due.size),
            confusion = worstPair(state, inMode.map { it.id }.toSet()),
            // Com revisões já vencidas a próxima é agora; senão, a mais próxima que ainda espera.
            nextDueAt = if (due.isNotEmpty()) clock.millis() else waiting.minOfOrNull { it.dueAt },
        )
    }

    fun overview(state: LearnState, mode: ScriptMode): CourseOverview {
        val plan = plan(state, mode)
        val mastery = Lots.all.flatMap { it.kanaIds }.associateWith { mastery(state.kana[it]) }
        fun mastered(lots: List<Lot>) = lots.sumOf { lot -> lot.kanaIds.count { mastery[it] == Mastery.MASTERED } }
        val hiragana = Lots.forMode(ScriptMode.HIRAGANA)
        val hiraganaMastered = mastered(hiragana)
        val katakanaMastered = mastered(Lots.forMode(ScriptMode.KATAKANA))
        return CourseOverview(
            mastered = hiraganaMastered + katakanaMastered,
            hiraganaMastered = hiraganaMastered,
            katakanaMastered = katakanaMastered,
            perScript = hiragana.sumOf { it.kanaIds.size },
            reviews = minOf(plan.due.size, if (plan.fresh.isEmpty()) config.maxDue else config.maxDueWithNewLot),
            fresh = plan.fresh.size,
            nextDueAt = plan.nextDueAt,
            onboarded = state.onboarded,
            // Antes das boas-vindas, qualquer kana presente veio da migração.
            hasLegacy = state.kana.values.any { it.legacyMastered } || (!state.onboarded && state.kana.isNotEmpty()),
            mastery = mastery,
        )
    }

    fun mastery(k: KanaState?): Mastery = when {
        k == null -> Mastery.NEW
        k.legacyMastered || k.box >= config.masteredBox -> Mastery.MASTERED
        k.box == config.masteredBox - 1 -> Mastery.GOOD
        else -> Mastery.LEARNING
    }

    private fun today() = config.studyDay(clock).toString()
    private fun newToday(state: LearnState) = if (state.newDay == today()) state.newCount else 0

    private fun dueAfter(box: Int): Long {
        val days = config.dayIntervals[box - 1]
        return if (days == 0) clock.millis() + config.relearnMinutes * 60_000 else config.dueInDays(clock, days)
    }

    /** Média móvel: a resposta nova pesa 1/4. */
    private fun average(old: Long?, ms: Long?): Long? = when {
        ms == null || ms <= 0 -> old
        old == null -> ms
        else -> (old * 3 + ms) / 4
    }

    private fun fresh(state: LearnState, mode: ScriptMode, lots: List<Lot>, inMode: List<KanaState>, due: Int): List<String> {
        val lot = lots.firstOrNull { l -> l.kanaIds.any { it !in state.kana } } ?: return emptyList()
        val typed = state.recentTyped
        val blocked = due > config.maxDueForNewLot ||
            inMode.count { it.box >= 2 } < config.newLotRatio * inMode.size ||
            (typed.size >= RECENT_TYPED && typed.count { it } < config.newLotAccuracy * typed.size) ||
            (mode == ScriptMode.MIX && lot !in Lots.forMode(ScriptMode.HIRAGANA) && !hiraganaReady(state))
        if (blocked) return emptyList()
        return lot.kanaIds.filter { it !in state.kana }.take(maxOf(0, config.maxNewPerDay - newToday(state)))
    }

    private fun hiraganaReady(state: LearnState): Boolean {
        val ids = Lots.forMode(ScriptMode.HIRAGANA).flatMap { it.kanaIds }
        return ids.count { (state.kana[it]?.box ?: 0) >= 3 } >= config.katakanaRatio * ids.size
    }

    /** Só confusão de verdade: outro kana, do mesmo silabário e com outro som. */
    private fun confusionsAfter(state: LearnState, answer: Answer): List<Confusion> {
        val shown = Lots.kana(answer.kanaId)
        val answered = answer.answeredId?.let(Lots::kana)
        if (answer.ok || shown == null || answered == null ||
            shown.script != answered.script || shown.romaji == answered.romaji
        ) return state.confusions
        val (same, others) = state.confusions.partition { it.shownId == answer.kanaId && it.answeredId == answer.answeredId }
        val times = (same.flatMap { it.times } + clock.millis()).takeLast(CONFUSION_TIMES)
        return others + Confusion(answer.kanaId, answer.answeredId, times)
    }

    private fun worstPair(state: LearnState, allowed: Set<String>): Pair<String, String>? {
        val since = clock.millis() - config.confusionWindowDays * DAY_MS
        val counts = mutableMapOf<Pair<String, String>, Int>()
        for (c in state.confusions) {
            if (c.shownId !in allowed || c.answeredId !in allowed) continue
            val (a, b) = listOf(c.shownId, c.answeredId).sortedBy { order.getValue(it) }
            counts.merge(a to b, c.times.count { it >= since }, Int::plus)
        }
        return counts.filterValues { it >= CONFUSION_MIN }.maxByOrNull { it.value }?.key
    }
}
