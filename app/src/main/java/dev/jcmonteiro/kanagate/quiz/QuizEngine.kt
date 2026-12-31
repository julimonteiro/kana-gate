package dev.jcmonteiro.kanagate.quiz

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.content.Word
import dev.jcmonteiro.kanagate.content.WordScript
import dev.jcmonteiro.kanagate.data.MAX_SCORE
import dev.jcmonteiro.kanagate.data.ProgressStore
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.data.Settings
import java.time.Clock
import java.time.LocalDate
import kotlin.random.Random

enum class QuestionKind { KANA_TO_ROMAJI, ROMAJI_TO_KANA, HIRA_TO_KATA, WORD_READING }

data class Question(
    val kind: QuestionKind,
    val itemId: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
)

data class Round(val intro: Word?, val question: Question)

class QuizEngine(
    private val progress: ProgressStore,
    private val clock: Clock,
    private val random: Random = Random.Default,
    /** Avisa o curso (pergunta, opção escolhida, acertou). Uma falha aqui nunca muda o resultado do gate. */
    private val onAnswered: ((Question, Int, Boolean) -> Unit)? = null,
) {
    fun nextRound(settings: Settings): Round {
        val today = LocalDate.now(clock).toString()
        if (settings.newWordFirst && progress.lastGateDay() != today) {
            val seen = progress.seenWords()
            val candidates = KanaData.words.filter { it.text !in seen && fits(it, settings.scriptMode) }
            if (candidates.isNotEmpty()) {
                val word = candidates.random(random)
                progress.setLastGateDay(today)
                progress.markWordSeen(word.text)
                return Round(word, wordQuestion(word, settings.scriptMode))
            }
        }
        return Round(null, drillQuestion(settings.scriptMode))
    }

    fun answer(question: Question, chosen: Int): Boolean {
        val ok = chosen == question.correctIndex
        val s = progress.score(question.itemId)
        progress.setScore(question.itemId, if (ok) minOf(MAX_SCORE, s + 1) else maxOf(0, s - 2))
        runCatching { onAnswered?.invoke(question, chosen, ok) }
        return ok
    }

    private fun fits(w: Word, mode: ScriptMode) = when (mode) {
        ScriptMode.MIX -> true
        ScriptMode.HIRAGANA -> w.script == WordScript.HIRAGANA
        ScriptMode.KATAKANA -> w.script == WordScript.KATAKANA
    }

    private fun wordQuestion(word: Word, mode: ScriptMode): Question {
        val pool = KanaData.words.filter { fits(it, mode) && it.romaji != word.romaji }
            .ifEmpty { KanaData.words.filter { it.romaji != word.romaji } }
        val wrong = pool.map { it.romaji }.distinct().shuffled(random).take(3)
        return build(QuestionKind.WORD_READING, "w:" + word.text, word.text, word.romaji, wrong)
    }

    private fun id(k: Kana) = (if (k.script == Script.HIRAGANA) "h:" else "k:") + k.char

    private fun drillQuestion(mode: ScriptMode): Question {
        val pool = when (mode) {
            ScriptMode.HIRAGANA -> KanaData.hiragana
            ScriptMode.KATAKANA -> KanaData.katakana
            ScriptMode.MIX -> KanaData.hiragana + KanaData.katakana
        }
        val weights = pool.map { 1 + (MAX_SCORE - progress.score(id(it))) }
        var r = random.nextInt(weights.sum())
        var idx = 0
        while (r >= weights[idx]) { r -= weights[idx]; idx++ }
        val kana = pool[idx]

        val kind = when {
            mode == ScriptMode.MIX && kana.script == Script.HIRAGANA && random.nextInt(100) < 30 ->
                QuestionKind.HIRA_TO_KATA
            random.nextBoolean() -> QuestionKind.KANA_TO_ROMAJI
            else -> QuestionKind.ROMAJI_TO_KANA
        }
        val sameScript = if (kana.script == Script.HIRAGANA) KanaData.hiragana else KanaData.katakana
        return when (kind) {
            QuestionKind.KANA_TO_ROMAJI -> {
                val wrong = wrongKana(kana, sameScript).map { it.romaji }
                build(kind, id(kana), kana.char, kana.romaji, wrong.filter { it != kana.romaji }.distinct())
            }
            QuestionKind.ROMAJI_TO_KANA -> {
                val wrong = wrongKana(kana, sameScript).map { it.char }
                build(kind, id(kana), kana.romaji, kana.char, wrong)
            }
            else -> {
                val kata = KanaData.katakana[KanaData.hiragana.indexOf(kana)]
                val wrong = wrongKana(kata, KanaData.katakana).map { it.char }
                build(kind, id(kana), kana.char, kata.char, wrong)
            }
        }
    }

    // Erradas confundíveis primeiro, depois aleatórias; nunca com o mesmo romaji da certa.
    private fun wrongKana(target: Kana, pool: List<Kana>): List<Kana> {
        val first = KanaData.confusables(target).shuffled(random)
        val rest = pool.shuffled(random)
        val seenRomaji = mutableSetOf(target.romaji)
        return (first + rest).filter { it.romaji != target.romaji && seenRomaji.add(it.romaji) }
    }

    private fun build(kind: QuestionKind, itemId: String, prompt: String, correct: String, wrong: List<String>): Question {
        val opts = (wrong.filter { it != correct }.distinct().take(3) + correct).shuffled(random)
        check(opts.size == 4) { "poucas opções para $prompt" }
        return Question(kind, itemId, prompt, opts, opts.indexOf(correct))
    }
}
