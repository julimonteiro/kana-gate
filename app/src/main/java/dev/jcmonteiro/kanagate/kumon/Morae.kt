package dev.jcmonteiro.kanagate.kumon

/** Um tempo da palavra: o katakana e como ele soa em romaji. */
data class Mora(val kana: String, val romaji: String)

/** Divide uma palavra em katakana em moras, para mostrar lado a lado (ko·o·hi·i) e colorir. */
object Morae {
    private val base: Map<Char, String> = run {
        val rows = "ア a イ i ウ u エ e オ o カ ka キ ki ク ku ケ ke コ ko ガ ga ギ gi グ gu ゲ ge ゴ go " +
            "サ sa シ shi ス su セ se ソ so ザ za ジ ji ズ zu ゼ ze ゾ zo タ ta チ chi ツ tsu テ te ト to " +
            "ダ da ヂ ji ヅ zu デ de ド do ナ na ニ ni ヌ nu ネ ne ノ no ハ ha ヒ hi フ fu ヘ he ホ ho " +
            "バ ba ビ bi ブ bu ベ be ボ bo パ pa ピ pi プ pu ペ pe ポ po マ ma ミ mi ム mu メ me モ mo " +
            "ヤ ya ユ yu ヨ yo ラ ra リ ri ル ru レ re ロ ro ワ wa ヲ o ン n"
        rows.split(" ").chunked(2).associate { it[0][0] to it[1] }
    }

    private const val SMALL_Y = "ャュョ"
    private const val SMALL_V = "ァィゥェォ"
    private val yVowel = mapOf('ャ' to 'a', 'ュ' to 'u', 'ョ' to 'o')
    private val vowel = mapOf('ァ' to 'a', 'ィ' to 'i', 'ゥ' to 'u', 'ェ' to 'e', 'ォ' to 'o')

    fun split(text: String): List<Mora> {
        // 1) agrupa: kana + pequeno que o acompanha
        val units = mutableListOf<String>()
        for (c in text) {
            if ((c in SMALL_Y || c in SMALL_V) && units.isNotEmpty()) units[units.lastIndex] = units.last() + c else units += c.toString()
        }
        // 2) romaji de cada unidade; ッ depende da próxima, então vai de trás para frente
        val romaji = arrayOfNulls<String>(units.size)
        for (i in units.indices.reversed()) {
            val u = units[i]
            romaji[i] = when {
                u == "ッ" -> romaji.getOrNull(i + 1)?.take(1) ?: "t"
                u == "ー" -> "" // preenchido na passada seguinte, depende da unidade anterior
                else -> unit(u)
            }
        }
        for (i in units.indices) if (units[i] == "ー") {
            romaji[i] = romaji.getOrNull(i - 1)?.lastOrNull()?.takeIf { it in "aeiou" }?.toString() ?: ""
        }
        return units.indices.map { Mora(units[it], romaji[it].orEmpty()) }
    }

    private fun unit(u: String): String {
        val head = base[u[0]] ?: return u
        if (u.length == 1) return head
        val tail = u[1]
        val stem = head.dropLast(1) // "shi"→"sh", "ki"→"k", "fu"→"f"
        return when {
            tail in SMALL_Y -> {
                val v = yVowel.getValue(tail)
                if (head in setOf("shi", "chi", "ji")) stem + v else stem + "y" + v
            }
            u[0] == 'ウ' -> "w" + vowel.getValue(tail)
            else -> stem + vowel.getValue(tail)
        }
    }
}
