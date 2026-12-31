package dev.jcmonteiro.kanagate.data

import android.content.Context

interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun all(): Map<String, String>

    /** Troca tudo de uma vez: o que não está em [data] é apagado. */
    fun replaceAll(data: Map<String, String>)
}

class MapKeyValueStore : KeyValueStore {
    private val map = mutableMapOf<String, String>()
    override fun get(key: String): String? = map[key]
    override fun put(key: String, value: String) { map[key] = value }
    override fun all(): Map<String, String> = map.toMap()
    override fun replaceAll(data: Map<String, String>) { map.clear(); map.putAll(data) }
}

class SharedPreferencesKeyValueStore(context: Context) : KeyValueStore {
    private val prefs = context.applicationContext.getSharedPreferences("kanagate", Context.MODE_PRIVATE)
    override fun get(key: String): String? = prefs.getString(key, null)
    override fun put(key: String, value: String) { prefs.edit().putString(key, value).apply() }
    override fun all(): Map<String, String> = prefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
    override fun replaceAll(data: Map<String, String>) {
        prefs.edit().clear().apply { data.forEach { (k, v) -> putString(k, v) } }.commit()
    }
}
