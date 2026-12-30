package dev.jcmonteiro.kanagate.quiz

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.KanaData

data class Explanation(val correct: String, val how: String, val whyNot: String, val tip: String?)

object Explainer {
    private val all: List<Kana> get() = KanaData.hiragana + KanaData.katakana

    private fun romajiOf(char: String): String? = all.firstOrNull { it.char == char }?.romaji
    private fun kanaWith(romaji: String, like: String): List<String> {
        val script = all.firstOrNull { it.char == like }?.script
        return all.filter { it.romaji == romaji && (script == null || it.script == script) }.map { it.char }.distinct()
    }

    fun explain(question: Question, chosen: Int): Explanation {
        val correct = question.options[question.correctIndex]
        val picked = question.options.getOrElse(chosen) { "" }
        return when (question.kind) {
            QuestionKind.KANA_TO_ROMAJI -> {
                val kanaForPicked = kanaWith(picked, question.prompt)
                Explanation(
                    correct = "${question.prompt} = $correct",
                    how = Texts.kanaReads(question.prompt, correct),
                    whyNot = if (kanaForPicked.isNotEmpty()) Texts.romajiIsKana(picked, kanaForPicked, question.prompt)
                    else Texts.generic(picked, correct),
                    tip = KanaData.tip(question.prompt),
                )
            }
            QuestionKind.ROMAJI_TO_KANA -> {
                val pickedRomaji = romajiOf(picked)
                Explanation(
                    correct = "${question.prompt} = $correct",
                    how = Texts.soundWrittenAs(question.prompt, correct),
                    whyNot = if (pickedRomaji != null) Texts.kanaIsRomaji(picked, pickedRomaji, question.prompt)
                    else Texts.generic(picked, correct),
                    tip = KanaData.tip(correct),
                )
            }
            QuestionKind.HIRA_TO_KATA -> {
                val pickedRomaji = romajiOf(picked)
                val hiraOfPicked = pickedRomaji?.let { r -> kanaWith(r, question.prompt) }.orEmpty()
                Explanation(
                    correct = "${question.prompt} = $correct",
                    how = Texts.hiraToKataHow(question.prompt, correct),
                    whyNot = if (pickedRomaji != null && hiraOfPicked.isNotEmpty())
                        Texts.kataIsOf(picked, pickedRomaji, hiraOfPicked, question.prompt)
                    else Texts.generic(picked, correct),
                    tip = KanaData.tip(correct),
                )
            }
            QuestionKind.WORD_READING -> Explanation(
                correct = correct,
                how = Texts.wordHow(question.prompt, wordParts(question.prompt)) + " " + Texts.wordJoined(correct),
                whyNot = Texts.wordNotReading(picked, question.prompt, correct),
                tip = null,
            )
        }
    }

    private fun wordParts(word: String): String {
        val parts = mutableListOf<String>()
        val chars = word.map { it.toString() }
        var i = 0
        while (i < chars.size) {
            val c = chars[i]
            val next = chars.getOrNull(i + 1)
            when {
                c == "っ" || c == "ッ" -> parts += "$c ${Texts.SMALL_TSU}"
                c == "ー" -> parts += "ー ${Texts.LONG_MARK}"
                next != null && next in listOf("ゃ", "ゅ", "ょ", "ャ", "ュ", "ョ") -> {
                    val base = romajiOf(c) ?: ""
                    val v = when (next) { "ゃ", "ャ" -> "a"; "ゅ", "ュ" -> "u"; else -> "o" }
                    val r = when (base) {
                        "shi" -> "sha"; "chi" -> "cha"; "ji" -> "ja"
                        else -> base.dropLast(1) + "y"
                    }.let { if (base in listOf("shi", "chi", "ji")) it.dropLast(1) + v else it + v }
                    parts += "$c$next=$r"
                    i++
                }
                else -> parts += "$c=${romajiOf(c) ?: "?"}"
            }
            i++
        }
        return parts.joinToString(", ")
    }
}
