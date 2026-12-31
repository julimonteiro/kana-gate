package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.data.KeyValueStore
import java.time.Clock
import java.time.LocalDate
import org.json.JSONObject

/**
 * Perguntas respondidas por dia de estudo (vira às 04:00, como o agendador). Só conta; não pune:
 * dias sem estudo apenas aparecem vazios, e nada some nem cai por causa deles.
 */
class DailyGoal(
    private val kv: KeyValueStore,
    private val clock: Clock,
    private val config: LearnConfig = LearnConfig(),
) {
    private fun day(): LocalDate = config.studyDay(clock)

    private fun load(): Pair<MutableMap<String, Int>, String> = try {
        val o = JSONObject(kv.get(KEY) ?: "{}")
        val days = mutableMapOf<String, Int>()
        o.optJSONObject("days")?.let { d -> d.keys().forEach { k -> days[k] = d.getInt(k) } }
        days to o.optString("celebrated", "")
    } catch (e: Exception) {
        mutableMapOf<String, Int>() to ""
    }

    private fun save(days: Map<String, Int>, celebrated: String) {
        val keep = day().minusDays(KEEP_DAYS - 1L)
        val trimmed = days.filterKeys { runCatching { LocalDate.parse(it) >= keep }.getOrDefault(false) }
        kv.put(KEY, JSONObject().put("days", JSONObject(trimmed)).put("celebrated", celebrated).toString())
    }

    fun today(): Int = load().first[day().toString()] ?: 0

    /** Soma [n] perguntas a hoje e devolve o total do dia. */
    fun add(n: Int = 1): Int {
        val (days, celebrated) = load()
        val key = day().toString()
        val total = (days[key] ?: 0) + n
        days[key] = total
        save(days, celebrated)
        return total
    }

    /** Os últimos 7 dias de estudo, do mais antigo até hoje. */
    fun week(): List<Int> {
        val days = load().first
        return (6 downTo 0).map { days[day().minusDays(it.toLong()).toString()] ?: 0 }
    }

    fun celebrated(): Boolean = load().second == day().toString()

    fun markCelebrated() {
        val (days, _) = load()
        save(days, day().toString())
    }

    private companion object {
        const val KEY = "dailyGoal"
        const val KEEP_DAYS = 14
    }
}
