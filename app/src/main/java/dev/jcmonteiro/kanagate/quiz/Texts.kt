package dev.jcmonteiro.kanagate.quiz

import dev.jcmonteiro.kanagate.content.Lang

/** Frases das explicações. Ficam em Kotlin por serem usadas na JVM sem recursos do Android. */
interface Texts {
    val lang: Lang
    val smallTsu: String
    val longMark: String
    fun kanaReads(kana: String, romaji: String): String
    fun soundWrittenAs(romaji: String, kana: String): String
    fun hiraToKataHow(hira: String, kata: String): String
    fun wordHow(word: String, parts: String): String
    fun wordJoined(romaji: String): String
    fun romajiIsKana(romaji: String, kana: List<String>, other: String): String
    fun kanaIsRomaji(kana: String, romaji: String, other: String): String
    fun kataIsOf(kata: String, romaji: String, hira: List<String>, other: String): String
    fun wordNotReading(chosen: String, word: String, correct: String): String
    fun generic(chosen: String, correct: String): String

    companion object {
        fun of(lang: Lang): Texts = if (lang == Lang.PT) TextsPt else TextsEn
    }
}

object TextsPt : Texts {
    override val lang = Lang.PT
    override val smallTsu = "dobra a consoante seguinte"
    override val longMark = "alonga a vogal anterior"
    override fun kanaReads(kana: String, romaji: String) = "$kana lê-se $romaji."
    override fun soundWrittenAs(romaji: String, kana: String) = "O som $romaji escreve-se $kana."
    override fun hiraToKataHow(hira: String, kata: String) = "$hira em katakana escreve-se $kata."
    override fun wordHow(word: String, parts: String) = "$word: $parts."
    override fun wordJoined(romaji: String) = "Juntando tudo: $romaji."
    override fun romajiIsKana(romaji: String, kana: List<String>, other: String) =
        "$romaji é o som de ${kana.joinToString(" ou ")}, não de $other."
    override fun kanaIsRomaji(kana: String, romaji: String, other: String) =
        "$kana lê-se $romaji, não $other."
    override fun kataIsOf(kata: String, romaji: String, hira: List<String>, other: String) =
        "$kata é o katakana de $romaji (${hira.joinToString(" ou ")}), não de $other."
    override fun wordNotReading(chosen: String, word: String, correct: String) =
        "$chosen não é a leitura de $word; ele se lê $correct."
    override fun generic(chosen: String, correct: String) = "$chosen não serve; o certo é $correct."
}

object TextsEn : Texts {
    override val lang = Lang.EN
    override val smallTsu = "doubles the next consonant"
    override val longMark = "lengthens the previous vowel"
    override fun kanaReads(kana: String, romaji: String) = "$kana is read $romaji."
    override fun soundWrittenAs(romaji: String, kana: String) = "The sound $romaji is written $kana."
    override fun hiraToKataHow(hira: String, kata: String) = "$hira in katakana is written $kata."
    override fun wordHow(word: String, parts: String) = "$word: $parts."
    override fun wordJoined(romaji: String) = "Put together: $romaji."
    override fun romajiIsKana(romaji: String, kana: List<String>, other: String) =
        "$romaji is the sound of ${kana.joinToString(" or ")}, not $other."
    override fun kanaIsRomaji(kana: String, romaji: String, other: String) =
        "$kana is read $romaji, not $other."
    override fun kataIsOf(kata: String, romaji: String, hira: List<String>, other: String) =
        "$kata is the katakana for $romaji (${hira.joinToString(" or ")}), not $other."
    override fun wordNotReading(chosen: String, word: String, correct: String) =
        "$chosen is not how $word is read; it is read $correct."
    override fun generic(chosen: String, correct: String) = "$chosen doesn't fit; the right answer is $correct."
}
