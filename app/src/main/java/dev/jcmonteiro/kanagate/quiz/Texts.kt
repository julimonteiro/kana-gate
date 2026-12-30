package dev.jcmonteiro.kanagate.quiz

/** Frases das explicações (pt-BR). Ficam em Kotlin por serem usadas na JVM sem recursos. */
object Texts {
    fun kanaReads(kana: String, romaji: String) = "$kana lê-se $romaji."
    fun soundWrittenAs(romaji: String, kana: String) = "O som $romaji escreve-se $kana."
    fun hiraToKataHow(hira: String, kata: String) = "$hira em katakana escreve-se $kata."
    fun wordHow(word: String, parts: String) = "$word: $parts."
    fun wordJoined(romaji: String) = "Juntando tudo: $romaji."

    fun romajiIsKana(romaji: String, kana: List<String>, other: String) =
        "$romaji é o som de ${kana.joinToString(" ou ")}, não de $other."
    fun kanaIsRomaji(kana: String, romaji: String, other: String) =
        "$kana lê-se $romaji, não $other."
    fun kataIsOf(kata: String, romaji: String, hira: List<String>, other: String) =
        "$kata é o katakana de $romaji (${hira.joinToString(" ou ")}), não de $other."
    fun wordNotReading(chosen: String, word: String, correct: String) =
        "$chosen não é a leitura de $word; ele se lê $correct."
    fun generic(chosen: String, correct: String) = "$chosen não serve; o certo é $correct."

    const val SMALL_TSU = "dobra a consoante seguinte"
    const val LONG_MARK = "alonga a vogal anterior"
}
