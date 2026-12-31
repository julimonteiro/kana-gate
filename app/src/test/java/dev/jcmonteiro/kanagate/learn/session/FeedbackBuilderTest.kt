package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.learn.AnswerMode
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.QueueItem
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackBuilderTest {
    private val pt = FeedbackBuilder(Lang.PT)
    private val en = FeedbackBuilder(Lang.EN)
    private fun ex(ref: String, kind: ExerciseKind = ExerciseKind.TYPE_ROMAJI): Exercise =
        ExerciseFactory(Random(1)).create(QueueItem(ref, kind, AnswerMode.PRACTICE), SessionKana.all.keys)

    @Test fun confusionShowsThreeParts() {
        val f = pt.feedback(ex("h:ぬ"), Grade.Wrong("h:め"), "me")
        assertEquals("ぬ = nu", f.correct)
        assertEquals("Você digitou me, que é o som de め.", f.why)
        assertEquals("ぬ" to "め", f.contrast!!.a.char to f.contrast!!.b.char)
        assertTrue(f.contrast!!.difference!!.startsWith("ぬ termina em laço"))
        assertNull(f.tip)
        assertEquals("ヌ", f.speech)
        assertEquals("You typed me, which is the sound of め.", en.feedback(ex("h:ぬ"), Grade.Wrong("h:め"), "me").why)
    }

    @Test fun choiceMistakesSayChosen() {
        assertEquals("Você escolheu me, que é o som de め.",
            pt.feedback(ex("h:ぬ", ExerciseKind.KANA_TO_ROMAJI), Grade.Wrong("h:め"), null).why)
        assertEquals("Você escolheu め, que se lê me.",
            pt.feedback(ex("h:ぬ", ExerciseKind.ROMAJI_TO_KANA), Grade.Wrong("h:め"), null).why)
        assertEquals("You chose め, which is read me.",
            en.feedback(ex("h:ぬ", ExerciseKind.LISTEN), Grade.Wrong("h:め"), null).why)
    }

    @Test fun plainMistakeShowsMnemonic() {
        val f = pt.feedback(ex("h:し"), Grade.Wrong(null), "sha")
        assertEquals("Você digitou sha, que não é o som de し.", f.why)
        assertNull(f.contrast)
        assertNotNull(f.tip)
        assertNotNull(pt.feedback(ex("h:あ"), Grade.Wrong("h:も"), "mo").tip) // par sem diferença escrita
    }

    @Test fun dontKnowDoesNotAccuse() {
        val f = pt.feedback(ex("h:し"), Grade.Wrong(null), null)
        assertNull(f.why)
        assertNotNull(f.tip)
    }

    @Test fun rightIsShort() {
        val f = pt.feedback(ex("h:し"), Grade.Right, "si")
        assertTrue(f.ok)
        assertEquals("し = shi", f.correct)
        assertNull(f.why); assertNull(f.contrast); assertNull(f.tip)
    }

    @Test fun wordsShowMeaningAndParts() {
        val right = pt.feedback(ex("w:ねこ", ExerciseKind.WORD), Grade.Right, "neko")
        assertEquals(listOf("ねこ = neko", "gato", "ねこ"), listOf(right.correct, right.meaning, right.speech))
        val wrong = en.feedback(ex("w:ねこ", ExerciseKind.WORD), Grade.Wrong(null), "reko")
        assertEquals("cat", wrong.meaning)
        assertTrue(wrong.why!!, wrong.why!!.contains("ね=ne, こ=ko"))
    }

    @Test fun teachCard() {
        val card = pt.teach(SessionKana.all.getValue("h:し"))
        assertEquals("シ", card.speech)
        assertTrue(card.mnemonic!!.contains("anzol"))
        assertTrue(card.pronunciation!!.contains("xícara"))
        for (k in SessionKana.all.values) for (b in listOf(pt, en)) assertNotNull(k.char, b.teach(k).mnemonic)
    }
}
