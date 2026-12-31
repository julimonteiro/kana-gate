package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.QueueItem
import dev.jcmonteiro.kanagate.learn.Response
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class GraderTest {
    private val factory = ExerciseFactory(Random(1))
    private fun typed(ref: String, kind: ExerciseKind = ExerciseKind.TYPE_ROMAJI) =
        factory.create(QueueItem(ref, kind, AnswerMode.PRACTICE), emptySet())
    private fun grade(ref: String, text: String) = Grader.grade(typed(ref), Response.Typed(text))
    private fun word(text: String, answer: String) =
        Grader.grade(typed("w:$text", ExerciseKind.WORD), Response.Typed(answer))

    @Test fun acceptsVariants() {
        val accepted = mapOf(
            "h:し" to "shi si xi", "k:チ" to "chi ti tchi", "h:つ" to "tsu tu", "h:ふ" to "fu hu",
            "h:じ" to "ji zi", "h:ぢ" to "ji di", "h:づ" to "zu du dzu", "h:を" to "wo o",
            "h:ん" to "n nn", "k:カ" to "ka",
        )
        for ((id, answers) in accepted) for (a in answers.split(" ")) {
            assertEquals("$id $a", Grade.Right, grade(id, a))
        }
        assertEquals(Grade.Right, grade("h:し", " SHI "))
        assertEquals(Grade.Right, grade("h:し", "ｓｈｉ"))
    }

    @Test fun nonSyllableIsNotPenalized() {
        for (t in listOf("", "  ", "kq", "k", "123", "kaki", "?")) {
            assertEquals("'$t'", Grade.NotASyllable, grade("h:か", t))
        }
        assertEquals(Grade.NotASyllable, word("ねこ", "nkq"))
        assertEquals(Grade.NotASyllable, word("ねこ", ""))
    }

    @Test fun rejectsKanaItself() {
        assertEquals(Grade.NotASyllable, grade("h:か", "か"))
        assertEquals(Grade.NotASyllable, grade("h:か", "カ"))
        assertEquals(Grade.NotASyllable, word("ねこ", "ねこ"))
    }

    @Test fun mistakeFindsConfusedKana() {
        assertEquals(Grade.Wrong("h:め"), grade("h:ぬ", "me"))
        assertEquals(Grade.Wrong("k:ツ"), grade("k:シ", "tu"))
        assertEquals(Grade.Wrong("h:お"), grade("h:あ", "o"))
    }

    @Test fun syllableOfNoKanaIsPlainMistake() {
        assertEquals(Grade.Wrong(null), grade("h:し", "sha"))
        assertEquals(Grade.Wrong(null), grade("h:ら", "la"))
        // Mesmo som não é confusão entre letras.
        assertEquals(Grade.Wrong(null), grade("h:じ", "di"))
        assertEquals(Grade.Wrong(null), grade("h:お", "wo"))
    }

    @Test fun dontKnowIsWrongWithoutConfusion() =
        assertEquals(Grade.Wrong(null), Grader.grade(typed("h:ぬ"), Response.DontKnow))

    @Test fun choices() {
        val seen = setOf("h:ぬ", "h:め", "h:あ", "h:い")
        for (kind in listOf(ExerciseKind.KANA_TO_ROMAJI, ExerciseKind.ROMAJI_TO_KANA, ExerciseKind.LISTEN)) {
            val ex = factory.create(QueueItem("h:ぬ", kind, AnswerMode.PRACTICE), seen)
            val me = if (kind == ExerciseKind.KANA_TO_ROMAJI) "me" else "め"
            assertEquals(Grade.Right, Grader.grade(ex, Response.Choice(ex.options.indexOf(ex.correct))))
            assertEquals(Grade.Wrong("h:め"), Grader.grade(ex, Response.Choice(ex.options.indexOf(me))))
            assertEquals(Grade.NotASyllable, Grader.grade(ex, Response.Choice(9)))
        }
    }

    @Test fun words() {
        assertEquals(Grade.Right, word("ねこ", "neko"))
        assertEquals(Grade.Right, word("ほし", "hosi"))
        assertEquals(Grade.Right, word("パンや", "pannya"))
        assertEquals(Grade.Right, word("パンや", "panya"))
        for (a in listOf("koohii", "ko-hi-", "kōhī", "KOOHII")) assertEquals(a, Grade.Right, word("コーヒー", a))
        assertEquals(Grade.Wrong(null), word("ねこ", "meko"))
        assertEquals(Grade.Wrong(null), word("コーヒー", "kohi"))
        assertEquals(Grade.Wrong(null), word("さくら", "sakkura"))
    }

    @Test fun everyWordAndKanaAcceptsItsOwnStandardForm() {
        for (id in SessionKana.all.keys) {
            val ex = typed(id)
            assertEquals(id, Grade.Right, Grader.grade(ex, Response.Typed(ex.correct)))
        }
        for (w in dev.jcmonteiro.kanagate.content.KanaData.words) assertEquals(w.text, Grade.Right, word(w.text, w.romaji))
    }
}
