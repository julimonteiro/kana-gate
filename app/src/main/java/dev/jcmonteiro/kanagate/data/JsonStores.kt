package dev.jcmonteiro.kanagate.data

import org.json.JSONArray
import org.json.JSONObject

private const val SCHEMA = 1
private const val K_SCHEMA = "schema"
private const val K_SETTINGS = "settings"
private const val K_SCORES = "scores"
private const val K_SEEN = "seen"
private const val K_LAST_DAY = "lastGateDay"
private const val K_SKIPS = "skips"

private inline fun <T> safe(default: T, block: () -> T): T = try { block() } catch (e: Exception) { default }

class JsonSettingsStore(private val kv: KeyValueStore) : SettingsStore {
    override fun load(): Settings {
        val d = Settings()
        val o = safe<JSONObject?>(null) { kv.get(K_SETTINGS)?.let { JSONObject(it) } } ?: return d
        return Settings(
            apps = safe(d.apps) {
                val a = o.getJSONArray("apps")
                (0 until a.length()).map { a.getString(it) }.toSet()
            },
            graceSeconds = safe(d.graceSeconds) { o.getInt("graceSeconds").also { require(it >= 0) } },
            scriptMode = safe(d.scriptMode) { ScriptMode.valueOf(o.getString("scriptMode")) },
            skipEnabled = safe(d.skipEnabled) { o.getBoolean("skipEnabled") },
            skipDailyLimit = safe(d.skipDailyLimit) { o.getInt("skipDailyLimit").also { require(it >= 0) } },
            newWordFirst = safe(d.newWordFirst) { o.getBoolean("newWordFirst") },
        )
    }

    override fun save(settings: Settings) {
        val o = JSONObject()
            .put(K_SCHEMA, SCHEMA)
            .put("apps", JSONArray(settings.apps.toList()))
            .put("graceSeconds", settings.graceSeconds)
            .put("scriptMode", settings.scriptMode.name)
            .put("skipEnabled", settings.skipEnabled)
            .put("skipDailyLimit", settings.skipDailyLimit)
            .put("newWordFirst", settings.newWordFirst)
        kv.put(K_SETTINGS, o.toString())
        kv.put(K_SCHEMA, SCHEMA.toString())
    }
}

class JsonProgressStore(private val kv: KeyValueStore) : ProgressStore {
    private fun obj(key: String): JSONObject =
        safe(JSONObject()) { kv.get(key)?.let { JSONObject(it) } ?: JSONObject() }

    private fun writeObj(key: String, o: JSONObject) {
        kv.put(key, o.toString())
        kv.put(K_SCHEMA, SCHEMA.toString())
    }

    private fun readInt(o: JSONObject, k: String): Int = safe(0) { o.getInt(k) }

    override fun score(id: String) = readInt(obj(K_SCORES), id).coerceIn(0, MAX_SCORE)

    override fun setScore(id: String, value: Int) {
        writeObj(K_SCORES, obj(K_SCORES).put(id, value.coerceIn(0, MAX_SCORE)))
    }

    override fun seenWords(): Set<String> = safe(emptySet()) {
        val a = JSONArray(kv.get(K_SEEN) ?: return@safe emptySet())
        (0 until a.length()).map { a.getString(it) }.toCollection(linkedSetOf())
    }

    override fun markWordSeen(text: String) {
        val all = seenWords() + text
        kv.put(K_SEEN, JSONArray(all.toList()).toString())
        kv.put(K_SCHEMA, SCHEMA.toString())
    }

    override fun lastGateDay(): String? = kv.get(K_LAST_DAY)

    override fun setLastGateDay(day: String) {
        kv.put(K_LAST_DAY, day)
        kv.put(K_SCHEMA, SCHEMA.toString())
    }

    override fun skipsOn(day: String) = readInt(obj(K_SKIPS), day)

    override fun addSkip(day: String) {
        writeObj(K_SKIPS, obj(K_SKIPS).put(day, skipsOn(day) + 1))
    }

    override fun stats(): Stats {
        val o = obj(K_SCORES)
        val mastered = o.keys().asSequence().count { readInt(o, it) >= MAX_SCORE }
        return Stats(mastered = mastered, seenWords = seenWords().size)
    }
}
