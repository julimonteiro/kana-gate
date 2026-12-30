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

    fun explain(question: Question, chosen: Int, texts: Texts = TextsEn): Explanation {
        val correct = question.options[question.correctIndex]
        val picked = question.options.getOrElse(chosen) { "" }
        return when (question.kind) {
            QuestionKind.KANA_TO_ROMAJI -> {
                val kanaForPicked = kanaWith(picked, question.prompt)
                Explanation(
                    correct = "${question.prompt} = $correct",
                    how = texts.kanaReads(question.prompt, correct),
                    whyNot = if (kanaForPicked.isNotEmpty()) texts.romajiIsKana(picked, kanaForPicked, question.prompt)
                    else texts.generic(picked, correct),
                    tip = KanaData.tip(question.prompt, texts.lang),
                )
            }
            QuestionKind.ROMAJI_TO_KANA -> {
                val pickedRomaji = romajiOf(picked)
                Explanation(
                    correct = "${question.prompt} = $correct",
                    how = texts.soundWrittenAs(question.prompt, correct),
                    whyNot = if (pickedRomaji != null) texts.kanaIsRomaji(picked, pickedRomaji, question.prompt)
                    else texts.generic(picked, correct),
                    tip = KanaData.tip(correct, texts.lang),
                )
            }
            QuestionKind.HIRA_TO_KATA -> {
                val pickedRomaji = romajiOf(picked)
                val hiraOfPicked = pickedRomaji?.let { r -> kanaWith(r, question.prompt) }.orEmpty()
                Explanation(
                    correct = "${question.prompt} = $correct",
                    how = texts.hiraToKataHow(question.prompt, correct),
                    whyNot = if (pickedRomaji != null && hiraOfPicked.isNotEmpty())
                        texts.kataIsOf(picked, pickedRomaji, hiraOfPicked, question.prompt)
                    else texts.generic(picked, correct),
                    tip = KanaData.tip(correct, texts.lang),
                )
            }
            QuestionKind.WORD_READING -> Explanation(
                correct = correct,
                how = texts.wordHow(question.prompt, wordParts(question.prompt, texts)) + " " + texts.wordJoined(correct),
                whyNot = texts.wordNotReading(picked, question.prompt, correct),
                tip = null,
            )
        }
    }

    private fun wordParts(word: String, texts: Texts): String {
        val parts = mutableListOf<String>()
        val chars = word.map { it.toString() }
        var i = 0
        while (i < chars.size) {
            val c = chars[i]
            val next = chars.getOrNull(i + 1)
            when {
                c == "っ" || c == "ッ" -> parts += "$c ${texts.smallTsu}"
                c == "ー" -> parts += "ー ${texts.longMark}"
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
