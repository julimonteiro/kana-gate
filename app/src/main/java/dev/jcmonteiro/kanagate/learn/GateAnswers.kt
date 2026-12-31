package dev.jcmonteiro.kanagate.learn

import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.quiz.Question
import dev.jcmonteiro.kanagate.quiz.QuestionKind

/** Traduz a resposta do gate para o curso. Só kana↔romaji; o resto não diz nada sobre um kana isolado. */
object GateAnswers {
    fun toAnswer(question: Question, chosen: Int, ok: Boolean): Answer? {
        val kind = when (question.kind) {
            QuestionKind.KANA_TO_ROMAJI -> ExerciseKind.KANA_TO_ROMAJI
            QuestionKind.ROMAJI_TO_KANA -> ExerciseKind.ROMAJI_TO_KANA
            QuestionKind.HIRA_TO_KATA, QuestionKind.WORD_READING -> return null
        }
        val shown = Lots.kana(question.itemId) ?: return null
        val option = question.options.getOrNull(chosen)
        val pool = if (shown.script == Script.HIRAGANA) KanaData.hiragana else KanaData.katakana
        val answered = if (ok) null else pool.firstOrNull {
            option == if (kind == ExerciseKind.KANA_TO_ROMAJI) it.romaji else it.char
        }
        return Answer(question.itemId, kind, AnswerMode.GATE, ok, answered?.let(Lots::idOf))
    }
}
