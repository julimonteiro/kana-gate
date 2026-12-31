package dev.jcmonteiro.kanagate.learn.session

import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.content.Word
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.QueueItem
import kotlin.random.Random

private const val OPTIONS = 4

class ExerciseFactory(private val random: Random) {
    /** [seen]: ids já apresentados, inclusive na lição atual. */
    fun create(item: QueueItem, seen: Set<String>): Exercise {
        val kind = requireNotNull(item.kind) { "apresentação não é exercício: ${item.ref}" }
        if (kind == ExerciseKind.WORD) {
            val word = SessionKana.word(item.ref)
            return Exercise(item, word.text, emptyList(), word.romaji, null, null, word)
        }
        val kana = SessionKana.all.getValue(item.ref)
        return when (val safe = SessionKana.unambiguous(kind, kana)) {
            ExerciseKind.KANA_TO_ROMAJI ->
                Exercise(item.copy(kind = safe), kana.char, options(item.ref, kana, seen) { it.romaji }, kana.romaji, null, kana, null)
            ExerciseKind.ROMAJI_TO_KANA ->
                Exercise(item.copy(kind = safe), kana.romaji, options(item.ref, kana, seen) { it.char }, kana.char, null, kana, null)
            ExerciseKind.LISTEN ->
                Exercise(item, "", options(item.ref, kana, seen) { it.char }, kana.char, SessionKana.speech(kana), kana, null)
            else -> Exercise(item, kana.char, emptyList(), kana.romaji, null, kana, null)
        }
    }

    /**
     * Parecidos no desenho, depois vizinhos, depois os demais; só do mesmo silabário e já vistos.
     * Faltando opções (primeiro lote), completa com o próprio lote. Nunca dois com o mesmo som.
     */
    private fun options(id: String, target: Kana, seen: Set<String>, label: (Kana) -> String): List<String> {
        val known = seen.mapNotNull { SessionKana.all[it] }.filter { it.script == target.script }
        val lot = SessionKana.lots.first { id in it }.map { SessionKana.all.getValue(it) }
        val candidates = KanaData.lookalikes(target).filter { it in known }.shuffled(random) +
            KanaData.confusables(target).filter { it in known }.shuffled(random) +
            known.shuffled(random) + lot.shuffled(random)
        val sounds = mutableSetOf(SessionKana.sound(target))
        val wrong = candidates.filter { sounds.add(SessionKana.sound(it)) }.take(OPTIONS - 1)
        return (wrong + target).shuffled(random).map(label)
    }
}

/**
 * Ids ("h:あ", "k:ア") sobre [KanaData]. Provisório: na integração, [all], [idOf] e [lots] viram `Lots`.
 */
internal object SessionKana {
    fun idOf(kana: Kana): String = (if (kana.script == Script.HIRAGANA) "h:" else "k:") + kana.char

    val all: Map<String, Kana> = (KanaData.hiragana + KanaData.katakana).associateBy(::idOf)

    /** Ordem da seção 4 do design. */
    val lots: List<List<String>> =
        lots("h:", "あいうえお かきくけこ さしすせそ たちつてと なにぬねの はひふへほ まみむめも やゆよ らりるれろ わをん") +
            lots("h:", "がぎぐげご ざじずぜぞ だぢづでど ばびぶべぼ ぱぴぷぺぽ") +
            lots("k:", "アイウエオ カキクケコ サスセ タチテト ナニヌネノ ハヒフヘホ マミムメモ ヤユヨ ラリルレロ ワヲシン ツソ") +
            lots("k:", "ガギグゲゴ ザジズゼゾ ダヂヅデド バビブベボ パピプペポ")

    private fun lots(prefix: String, rows: String) = rows.split(" ").map { row -> row.map { prefix + it } }

    /** Palavra de uma referência "w:ねこ". */
    fun word(ref: String): Word = KanaData.words.first { "w:" + it.text == ref }

    /** Ids dos kana da palavra (ー não é kana); nulo se houver っ ou ゃゅょ pequenos. */
    fun idsOf(word: Word): List<String>? {
        val ids = word.text.filter { it != 'ー' }.map { c -> if (c in 'ァ'..'ヺ') "k:$c" else "h:$c" }
        return ids.distinct().takeIf { list -> list.all { it in all } }
    }

    /** O romaji padrão já junta じ/ぢ e ず/づ; falta お/を. */
    fun sound(kana: Kana): String = if (kana.romaji == "wo") "o" else kana.romaji

    /** Em katakana, para a voz não ler は e へ como partículas. */
    fun speech(kana: Kana): String =
        if (kana.script == Script.HIRAGANA) (kana.char[0] + 0x60).toString() else kana.char

    /** Troca o exercício que teria duas respostas certas: ぢ/づ no reverso e, com を, ao ouvir. */
    fun unambiguous(kind: ExerciseKind, kana: Kana): ExerciseKind = when {
        kind != ExerciseKind.LISTEN && kind != ExerciseKind.ROMAJI_TO_KANA -> kind
        kana.char in "ぢづヂヅ" -> ExerciseKind.KANA_TO_ROMAJI
        kind == ExerciseKind.LISTEN && kana.romaji == "wo" -> ExerciseKind.ROMAJI_TO_KANA
        else -> kind
    }
}
