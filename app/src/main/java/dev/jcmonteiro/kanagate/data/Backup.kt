package dev.jcmonteiro.kanagate.data

import org.json.JSONException
import org.json.JSONObject

class BackupException(message: String) : Exception(message)

/**
 * Arquivo de backup: um JSON com tudo que o app grava (progresso de kana, Kumon, meta diária, configurações).
 * Serve para trocar de celular. A leitura valida tudo antes de qualquer coisa ser substituída.
 */
object Backup {
    const val FORMAT = 1
    private const val APP = "kana-gate"

    fun export(data: Map<String, String>, day: String): String {
        val d = JSONObject()
        data.toSortedMap().forEach { (k, v) -> d.put(k, v) }
        return JSONObject().put("app", APP).put("format", FORMAT).put("exportedOn", day).put("data", d).toString(2)
    }

    fun parse(text: String): Map<String, String> {
        val root = try { JSONObject(text) } catch (e: JSONException) { throw BackupException("not a backup file") }
        if (root.optString("app") != APP) throw BackupException("not from Kana Gate")
        if (root.optInt("format", 0) !in 1..FORMAT) throw BackupException("unsupported format")
        val d = root.optJSONObject("data") ?: throw BackupException("no data")
        val out = LinkedHashMap<String, String>()
        for (k in d.keys()) out[k] = d.opt(k) as? String ?: throw BackupException("bad value for $k")
        return out
    }
}
