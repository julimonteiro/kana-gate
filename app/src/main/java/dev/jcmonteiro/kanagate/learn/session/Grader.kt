package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.Response
import java.text.Normalizer
import java.util.Locale

sealed interface Grade {
    data object Right : Grade
    data class Wrong(val answeredId: String?) : Grade
    data object NotASyllable : Grade
}

object Grader {
    fun grade(exercise: Exercise, response: Response): Grade = when (response) {
        Response.DontKnow -> Grade.Wrong(null)
        is Response.Choice -> choice(exercise, response.index)
        is Response.Typed -> when {
            !exercise.item.kind!!.typed -> Grade.NotASyllable
            exercise.kana != null -> syllable(exercise.kana, clean(response.text))
            else -> word(exercise.correct, clean(response.text))
        }
    }

    /** Palavra digitada em romaji contra o romaji correto (trilho Kumon). */
    fun gradeWord(correct: String, typed: String): Grade = word(correct, clean(typed))

    private fun choice(exercise: Exercise, index: Int): Grade {
        val picked = exercise.options.getOrNull(index) ?: return Grade.NotASyllable
        if (picked == exercise.correct) return Grade.Right
        val byRomaji = exercise.item.kind == ExerciseKind.KANA_TO_ROMAJI
        return Grade.Wrong(findOther(exercise.kana!!) { picked == if (byRomaji) it.romaji else it.char })
    }

    private fun syllable(target: Kana, typed: String): Grade = when {
        typed in accepted(target) -> Grade.Right
        !SYLLABLE.matches(typed) -> Grade.NotASyllable
        else -> Grade.Wrong(findOther(target) { typed in accepted(it) })
    }

    /** Outro kana do mesmo silabário e de outro som: じ no lugar de ぢ não é confusão de letra. */
    private fun findOther(target: Kana, matches: (Kana) -> Boolean): String? =
        SessionKana.all.entries.firstOrNull { (_, k) ->
            k.script == target.script && SessionKana.sound(k) != SessionKana.sound(target) && matches(k)
        }?.key

    private fun word(correct: String, typed: String): Grade {
        val tokens = tokens(typed) ?: return Grade.NotASyllable
        return if (tokens == tokens(correct)) Grade.Right else Grade.Wrong(null)
    }

    private fun accepted(kana: Kana): Set<String> = when (kana.char) {
        "ぢ", "ヂ" -> setOf("ji", "di")
        "づ", "ヅ" -> setOf("zu", "du", "dzu")
        else -> variants[kana.romaji].orEmpty() + kana.romaji
    }

    private val variants = mapOf(
        "shi" to setOf("si", "xi"), "chi" to setOf("ti", "tchi"), "tsu" to setOf("tu"), "fu" to setOf("hu"),
        "ji" to setOf("zi"), "wo" to setOf("o"), "n" to setOf("nn"),
    )

    private val SYLLABLE = Regex(
        "nn?|([bcdfghjklmnpqrstvwxyz]|[kgnhmrbp]y|[sct]h|[stcdjz]y|ts|dz|tch)?[aeiou]",
    )

    /** Teclado japonês manda letras largas; ō vira "oo". */
    private fun clean(text: String): String {
        val plain = Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
        return buildString {
            for (c in Normalizer.normalize(plain, Normalizer.Form.NFD)) when {
                c == '\u0304' || c == '\u0302' || c == '-' || c == 'ー' -> lastOrNull()?.let(::append)
                c.isWhitespace() || c == '\'' || c == '’' -> Unit
                else -> append(c)
            }
        }
    }

    /** Cada pedaço digitável e sua forma padrão. */
    private val pieces: Map<String, String> = buildMap {
        for (k in SessionKana.all.values) for (r in accepted(k)) putIfAbsent(r, k.romaji)
        put("o", "o")
    }

    /** Sílabas na forma padrão; consoante dobrada vira "っ". Nulo se sobrar algo que não é sílaba. */
    private fun tokens(text: String): List<String>? {
        val out = mutableListOf<String>()
        var i = 0
        while (i < text.length) {
            val rest = text.substring(i)
            if (rest.startsWith("n")) {
                val vowel = rest.getOrNull(1)?.let { it in "aeiou" } ?: false
                if (!vowel) {
                    // "nn" é um ん só, a menos que o segundo n comece outra sílaba (konna).
                    val double = rest.startsWith("nn") && (rest.getOrNull(2)?.let { it in "aeiou" } != true)
                    out += "n"
                    i += if (double) 2 else 1
                    continue
                }
            }
            val piece = (4 downTo 1).firstNotNullOfOrNull { n -> rest.take(n).takeIf { it.length == n && it in pieces } }
            when {
                piece != null -> { out += pieces.getValue(piece); i += piece.length }
                rest.length > 1 && rest[0] == rest[1] && rest[0].isLetter() -> { out += "っ"; i++ }
                else -> {
                    val other = (3 downTo 1).firstNotNullOfOrNull { n -> rest.take(n).takeIf { it.length == n && SYLLABLE.matches(it) } }
                        ?: return null
                    out += other
                    i += other.length
                }
            }
        }
        return out.takeIf { it.isNotEmpty() }
    }
}
