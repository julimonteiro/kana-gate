package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.data.ScriptMode

/** Ordem em que os kana são apresentados. シ/ン e ツ/ソ ficam no fim para ensinar a regra do traço. */
object Lots {
    private val hiragana = lots(
        "h", "あいうえお", "かきくけこ", "さしすせそ", "たちつてと", "なにぬねの", "はひふへほ", "まみむめも",
        "やゆよ", "らりるれろ", "わをん", "がぎぐげご", "ざじずぜぞ", "だぢづでど", "ばびぶべぼ", "ぱぴぷぺぽ",
    )
    private val katakana = lots(
        "k", "アイウエオ", "カキクケコ", "サスセ", "タチテト", "ナニヌネノ", "ハヒフヘホ", "マミムメモ",
        "ヤユヨ", "ラリルレロ", "ワヲシン", "ツソ", "ガギグゲゴ", "ザジズゼゾ", "ダヂヅデド", "バビブベボ", "パピプペポ",
    )
    private val byId: Map<String, Kana> = (KanaData.hiragana + KanaData.katakana).associateBy(::idOf)

    val all: List<Lot> = hiragana + katakana

    fun forMode(mode: ScriptMode): List<Lot> = when (mode) {
        ScriptMode.HIRAGANA -> hiragana
        ScriptMode.KATAKANA -> katakana
        ScriptMode.MIX -> all
    }

    fun kana(id: String): Kana? = byId[id]

    fun idOf(kana: Kana): String = (if (kana.script == Script.HIRAGANA) "h:" else "k:") + kana.char

    private fun lots(prefix: String, vararg rows: String): List<Lot> =
        rows.mapIndexed { i, row -> Lot("$prefix${i + 1}", row.map { "$prefix:$it" }) }
}
