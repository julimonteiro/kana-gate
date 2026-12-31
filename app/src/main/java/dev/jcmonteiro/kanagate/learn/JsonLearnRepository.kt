package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.data.KeyValueStore
import dev.jcmonteiro.kanagate.data.MAX_SCORE
import dev.jcmonteiro.kanagate.data.ProgressStore
import dev.jcmonteiro.kanagate.data.ScriptMode
import java.time.Clock
import org.json.JSONArray
import org.json.JSONObject

private const val K_LEARN = "learn"
private const val K_CORRUPT = "learn.corrupt"
private const val VERSION = 1

private inline fun <T> orNull(block: () -> T): T? = try { block() } catch (e: Exception) { null }

/** Lê sempre do [kv], para o gate e o curso nunca trabalharem sobre cópias diferentes. */
class JsonLearnRepository(
    private val kv: KeyValueStore,
    private val progress: ProgressStore,
    private val clock: Clock,
    private val config: LearnConfig = LearnConfig(),
) : LearnRepository {
    private val scheduler = Scheduler(clock, config)

    @Synchronized
    override fun state(): LearnState {
        val text = kv.get(K_LEARN)
        if (text != null) {
            orNull { decode(JSONObject(text)) }?.let { return it }
            kv.put(K_CORRUPT, text)
        }
        return LearnMigration.fromScores(progress::score, clock, config).also(::save)
    }

    @Synchronized
    override fun plan(mode: ScriptMode): StudyPlan = scheduler.plan(state(), mode)

    @Synchronized
    override fun overview(mode: ScriptMode): CourseOverview = scheduler.overview(state(), mode)

    @Synchronized
    override fun introduce(id: String, source: IntroSource) = update { scheduler.introduce(it, id, source) }

    @Synchronized
    override fun record(answer: Answer): KanaState? {
        update { scheduler.apply(it, answer) }
        val k = state().kana[answer.kanaId] ?: return null
        if (answer.mode == AnswerMode.REVIEW && answer.kind == ExerciseKind.TYPE_ROMAJI) mirrorScore(k, answer.ok)
        return k
    }

    @Synchronized
    override fun clearConfusion(a: String, b: String) = update { s ->
        s.copy(confusions = s.confusions.filterNot { setOf(it.shownId, it.answeredId) == setOf(a, b) })
    }

    @Synchronized
    override fun setOnboarded() = update { it.copy(onboarded = true) }

    private fun update(change: (LearnState) -> LearnState) {
        val old = state()
        val new = change(old)
        if (new != old) save(new)
    }

    private fun mirrorScore(k: KanaState, ok: Boolean) {
        val old = progress.score(k.id)
        val new = if (ok) maxOf(old, minOf(MAX_SCORE, k.box)) else minOf(old, k.box)
        if (new != old) progress.setScore(k.id, new)
    }

    private fun save(s: LearnState) = kv.put(K_LEARN, encode(s).toString())

    private fun encode(s: LearnState): JSONObject {
        val kana = JSONObject()
        for (k in s.kana.values) {
            val kinds = JSONObject()
            k.byKind.forEach { (kind, n) -> kinds.put(kind.name, JSONArray(listOf(n.right, n.wrong))) }
            val o = JSONObject().put("box", k.box).put("due", k.dueAt)
                .put("introduced", k.introducedAt).put("seen", k.lastSeenAt).put("kinds", kinds)
            k.avgMs?.let { o.put("ms", it) }
            if (k.legacyMastered) o.put("legacy", true)
            kana.put(k.id, o)
        }
        val confusions = JSONArray()
        for (c in s.confusions) {
            confusions.put(JSONObject().put("shown", c.shownId).put("answered", c.answeredId).put("times", JSONArray(c.times)))
        }
        return JSONObject().put("v", VERSION).put("kana", kana).put("confusions", confusions)
            .put("typed", JSONArray(s.recentTyped)).put("newDay", s.newDay).put("newCount", s.newCount)
            .put("onboarded", s.onboarded)
    }

    /** Falha só se o documento não tiver o mapa de kana; entradas ruins são descartadas uma a uma. */
    private fun decode(o: JSONObject): LearnState {
        val kana = o.getJSONObject("kana")
        return LearnState(
            kana = kana.keys().asSequence().mapNotNull { id -> orNull { decodeKana(id, kana.getJSONObject(id)) } }
                .associateBy { it.id },
            confusions = o.optJSONArray("confusions").items { a, i ->
                val c = a.getJSONObject(i)
                Confusion(c.getString("shown"), c.getString("answered"), c.getJSONArray("times").items { t, j -> t.getLong(j) })
            },
            recentTyped = o.optJSONArray("typed").items { a, i -> a.getBoolean(i) },
            newDay = o.optString("newDay", ""),
            newCount = o.optInt("newCount", 0),
            onboarded = o.optBoolean("onboarded", false),
        )
    }

    private fun decodeKana(id: String, o: JSONObject): KanaState {
        requireNotNull(Lots.kana(id))
        val kinds = o.optJSONObject("kinds") ?: JSONObject()
        return KanaState(
            id = id,
            box = o.getInt("box").also { require(it in 1..config.dayIntervals.size) },
            dueAt = o.getLong("due"),
            introducedAt = o.optLong("introduced", 0),
            lastSeenAt = o.optLong("seen", 0),
            byKind = ExerciseKind.entries.mapNotNull { kind ->
                orNull { kinds.getJSONArray(kind.name).let { kind to KindStats(it.getInt(0), it.getInt(1)) } }
            }.toMap(),
            avgMs = orNull { o.getLong("ms") },
            legacyMastered = o.optBoolean("legacy", false),
        )
    }

    private fun <T : Any> JSONArray?.items(read: (JSONArray, Int) -> T): List<T> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { i -> orNull { read(this, i) } }
}
