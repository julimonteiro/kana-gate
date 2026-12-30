package dev.jcmonteiro.kanagate.progress

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.data.MAX_SCORE
import dev.jcmonteiro.kanagate.data.ProgressStore

enum class Level { NEW, LEARNING, GOOD, MASTERED }

data class Cell(val kana: Kana, val score: Int, val level: Level)

/** Uma linha do quadro gojūon; [cells] tem sempre 5 posições (a i u e o), com null onde não existe kana. */
data class Row(val label: String, val cells: List<Cell?>)

data class Table(val rows: List<Row>)

data class Overview(val hiraganaMastered: Int, val katakanaMastered: Int, val perScriptTotal: Int) {
    val mastered: Int get() = hiraganaMastered + katakanaMastered
    val total: Int get() = perScriptTotal * 2
}

object ProgressTables {
    private val LAYOUT: List<Pair<String, String>> = listOf(
        "" to "あ い う え お", "k" to "か き く け こ", "s" to "さ し す せ そ", "t" to "た ち つ て と",
        "n" to "な に ぬ ね の", "h" to "は ひ ふ へ ほ", "m" to "ま み む め も", "y" to "や _ ゆ _ よ",
        "r" to "ら り る れ ろ", "w" to "わ _ _ _ を", "n" to "ん _ _ _ _",
        "g" to "が ぎ ぐ げ ご", "z" to "ざ じ ず ぜ ぞ", "d" to "だ ぢ づ で ど",
        "b" to "ば び ぶ べ ぼ", "p" to "ぱ ぴ ぷ ぺ ぽ",
    )

    fun levelOf(score: Int): Level = when {
        score >= MAX_SCORE -> Level.MASTERED
        score >= 3 -> Level.GOOD
        score >= 1 -> Level.LEARNING
        else -> Level.NEW
    }

    private fun prefix(script: Script) = if (script == Script.HIRAGANA) "h:" else "k:"

    fun build(script: Script, progress: ProgressStore): Table {
        val hira = KanaData.hiragana
        val list = if (script == Script.HIRAGANA) hira else KanaData.katakana
        val rows = LAYOUT.map { (label, chars) ->
            Row(
                label,
                chars.split(" ").map { c ->
                    if (c == "_") null
                    else {
                        val kana = list[hira.indexOfFirst { it.char == c }]
                        val score = progress.score(prefix(script) + kana.char)
                        Cell(kana, score, levelOf(score))
                    }
                },
            )
        }
        return Table(rows)
    }

    fun overview(progress: ProgressStore): Overview {
        fun mastered(script: Script, list: List<Kana>) =
            list.count { progress.score(prefix(script) + it.char) >= MAX_SCORE }
        return Overview(
            mastered(Script.HIRAGANA, KanaData.hiragana),
            mastered(Script.KATAKANA, KanaData.katakana),
            KanaData.hiragana.size,
        )
    }
}
