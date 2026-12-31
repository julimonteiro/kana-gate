package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.content.Mnemonics
import dev.jcmonteiro.kanagate.content.Word
import dev.jcmonteiro.kanagate.learn.Contrast
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.StudyFeedback
import dev.jcmonteiro.kanagate.learn.TeachCard
import dev.jcmonteiro.kanagate.quiz.Explainer
import dev.jcmonteiro.kanagate.quiz.Question
import dev.jcmonteiro.kanagate.quiz.QuestionKind
import dev.jcmonteiro.kanagate.quiz.Texts

class FeedbackBuilder(private val lang: Lang) {
    private val pt = lang == Lang.PT

    fun teach(kana: Kana) =
        TeachCard(kana, SessionKana.speech(kana), mnemonic(kana), Mnemonics.pronunciation(kana.romaji, lang))

    /** [typed]: o que a pessoa digitou; nulo em escolha e em "Não sei". */
    fun feedback(exercise: Exercise, grade: Grade, typed: String?): StudyFeedback {
        val ok = grade == Grade.Right
        exercise.word?.let { word ->
            return StudyFeedback(
                ok, "${word.text} = ${word.romaji}", word.text,
                why = if (ok) null else reading(word), contrast = null, tip = null, meaning = word.meaning(lang),
            )
        }
        val kana = exercise.kana!!
        val other = (grade as? Grade.Wrong)?.answeredId?.let { SessionKana.all[it] }
        val contrast = other?.let { Contrast(kana, it, Mnemonics.difference(kana.char, it.char, lang)) }
        return StudyFeedback(
            ok, "${kana.char} = ${kana.romaji}", SessionKana.speech(kana),
            why = if (ok) null else why(exercise.item.kind!!, kana, other, typed?.trim()),
            contrast = contrast,
            tip = if (ok || contrast?.difference != null) null else mnemonic(kana),
            meaning = null,
        )
    }

    private fun mnemonic(kana: Kana) = Mnemonics.of(kana.char, lang) ?: KanaData.tip(kana.char, lang)

    private fun why(kind: ExerciseKind, kana: Kana, other: Kana?, typed: String?): String? = when {
        other == null && typed.isNullOrEmpty() -> null
        other == null ->
            if (pt) "Você digitou $typed, que não é o som de ${kana.char}." else "You typed $typed, which is not the sound of ${kana.char}."
        kind.typed -> {
            val text = typed ?: other.romaji
            if (pt) "Você digitou $text, que é o som de ${other.char}." else "You typed $text, which is the sound of ${other.char}."
        }
        kind == ExerciseKind.KANA_TO_ROMAJI ->
            if (pt) "Você escolheu ${other.romaji}, que é o som de ${other.char}." else "You chose ${other.romaji}, which is the sound of ${other.char}."
        else ->
            if (pt) "Você escolheu ${other.char}, que se lê ${other.romaji}." else "You chose ${other.char}, which is read ${other.romaji}."
    }

    /** "ねこ: ね=ne, こ=ko. Juntando tudo: neko.", como no gate. */
    private fun reading(word: Word): String {
        val question = Question(QuestionKind.WORD_READING, "w:" + word.text, word.text, listOf(word.romaji), 0)
        return Explainer.explain(question, 0, Texts.of(lang)).how
    }
}
