package dev.jcmonteiro.kanagate.kumon

import dev.jcmonteiro.kanagate.data.KeyValueStore
import dev.jcmonteiro.kanagate.learn.LearnConfig
import dev.jcmonteiro.kanagate.learn.dueInDays
import java.time.Clock
import org.json.JSONArray
import org.json.JSONObject

data class KumonWordState(val box: Int, val dueAt: Long, val seenAt: Long)

data class KumonOverview(
    val total: Int, val seen: Int, val mastered: Int, val due: Int, val fresh: Int,
    /** Primeira unidade que ainda tem palavra nova; nulo quando acabou. */
    val nextUnit: KumonUnit?,
)

/**
 * Caixas de repetição espaçada por palavra (mesmos intervalos do curso de kana). Persiste na chave "kumon".
 * Dados ilegíveis começam do zero em vez de travar a tela.
 */
class KumonProgress(
    private val kv: KeyValueStore,
    private val clock: Clock,
    private val config: LearnConfig = LearnConfig(),
    private val deck: List<KumonUnit> = KumonDeck.units,
) {
    private val order: List<String> = deck.flatMap { u -> u.words.map { it.text } }

    private class Data(val words: MutableMap<String, KumonWordState>, var seeded: Boolean)

    private fun load(): Data = try {
        val o = JSONObject(kv.get(KEY) ?: "{}")
        val m = mutableMapOf<String, KumonWordState>()
        o.optJSONObject("w")?.let { w ->
            w.keys().forEach { k ->
                val a = w.getJSONArray(k)
                m[k] = KumonWordState(a.getInt(0), a.getLong(1), a.getLong(2))
            }
        }
        Data(m, o.optBoolean("seeded", false))
    } catch (e: Exception) {
        Data(mutableMapOf(), false)
    }

    private fun save(d: Data) {
        val w = JSONObject()
        d.words.forEach { (k, v) -> w.put(k, JSONArray().put(v.box).put(v.dueAt).put(v.seenAt)) }
        kv.put(KEY, JSONObject().put("seeded", d.seeded).put("w", w).toString())
    }

    private fun dueAfter(box: Int): Long =
        if (box <= 1) clock.millis() + config.relearnMinutes * 60_000
        else config.dueInDays(clock, config.dayIntervals[box - 1])

    fun states(): Map<String, KumonWordState> = load().words

    fun due(): List<String> {
        val now = clock.millis()
        return load().words.filter { it.value.dueAt <= now }.entries
            .sortedWith(compareBy({ it.value.dueAt }, { order.indexOf(it.key) })).map { it.key }
    }

    /** Palavras ainda não apresentadas, na ordem das folhas. Vazio enquanto há revisões demais. */
    fun fresh(max: Int): List<String> {
        if (due().size > config.maxDueForNewLot) return emptyList()
        val seen = load().words.keys
        return order.filter { it !in seen }.take(max)
    }

    fun introduce(id: String) {
        val d = load()
        if (id in d.words || id !in order) return
        d.words[id] = KumonWordState(1, dueAfter(1), clock.millis())
        save(d)
    }

    /** Uma vez só: o que ele já estudou nas folhas entra como "já visto" (caixa 2), não como dominado. */
    fun seedKnown() {
        val d = load()
        if (d.seeded) return
        val now = clock.millis()
        deck.filter { it.fromKumon }.flatMap { it.words }.forEach {
            d.words.putIfAbsent(it.text, KumonWordState(2, dueAfter(2), now))
        }
        d.seeded = true
        save(d)
    }

    fun seeded(): Boolean = load().seeded

    fun record(id: String, ok: Boolean): KumonWordState {
        val d = load()
        val now = clock.millis()
        val old = d.words[id] ?: KumonWordState(1, dueAfter(1), now)
        val box = when {
            ok -> minOf(config.dayIntervals.size, old.box + 1)
            old.box >= config.masteredBox -> old.box - 2
            else -> 1
        }
        val next = KumonWordState(box, dueAfter(box), now)
        d.words[id] = next
        save(d)
        return next
    }

    fun overview(): KumonOverview {
        val d = load()
        val unseen = order.filter { it !in d.words }
        return KumonOverview(
            total = order.size,
            seen = d.words.size,
            mastered = d.words.values.count { it.box >= config.masteredBox },
            due = due().size,
            fresh = fresh(KumonSession.MAX_NEW).size,
            nextUnit = unseen.firstOrNull()?.let { id -> deck.first { u -> u.words.any { it.text == id } } },
        )
    }

    private companion object {
        const val KEY = "kumon"
    }
}
