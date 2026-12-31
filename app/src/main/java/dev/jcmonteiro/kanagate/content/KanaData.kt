package dev.jcmonteiro.kanagate.content

enum class Script { HIRAGANA, KATAKANA }
enum class WordScript { HIRAGANA, KATAKANA, MIX }

data class Kana(val char: String, val romaji: String, val script: Script)

data class Word(val text: String, val romaji: String, val meaningPt: String, val meaningEn: String) {
    fun meaning(lang: Lang): String = if (lang == Lang.PT) meaningPt else meaningEn

    val script: WordScript
        get() {
            val hasKata = text.any { it in '\u30A1'..'\u30FA' }
            val hasHira = text.any { it in '\u3041'..'\u3096' }
            return when {
                hasKata && hasHira -> WordScript.MIX
                hasKata -> WordScript.KATAKANA
                else -> WordScript.HIRAGANA
            }
        }
}

object KanaData {
    private fun g(s: String, r: String): List<Pair<String, String>> {
        val a = s.split(" ")
        val b = r.split(" ")
        return a.indices.filter { a[it] != "_" }.map { a[it] to b[it] }
    }

    private val base: List<Pair<String, String>> =
        g("あ い う え お", "a i u e o") + g("か き く け こ", "ka ki ku ke ko") +
            g("さ し す せ そ", "sa shi su se so") + g("た ち つ て と", "ta chi tsu te to") +
            g("な に ぬ ね の", "na ni nu ne no") + g("は ひ ふ へ ほ", "ha hi fu he ho") +
            g("ま み む め も", "ma mi mu me mo") + g("や _ ゆ _ よ", "ya _ yu _ yo") +
            g("ら り る れ ろ", "ra ri ru re ro") + g("わ _ _ _ を", "wa _ _ _ wo") +
            g("ん _ _ _ _", "n _ _ _ _")

    private val dak: List<Pair<String, String>> =
        g("が ぎ ぐ げ ご", "ga gi gu ge go") + g("ざ じ ず ぜ ぞ", "za ji zu ze zo") +
            g("だ ぢ づ で ど", "da ji zu de do") + g("ば び ぶ べ ぼ", "ba bi bu be bo") +
            g("ぱ ぴ ぷ ぺ ぽ", "pa pi pu pe po")

    private fun toKata(s: String): String =
        s.map { c -> if (c in '\u3041'..'\u3096') (c.code + 0x60).toChar() else c }.joinToString("")

    val hiragana: List<Kana> = (base + dak).map { Kana(it.first, it.second, Script.HIRAGANA) }
    val katakana: List<Kana> = (base + dak).map { Kana(toKata(it.first), it.second, Script.KATAKANA) }

    private val enMeanings = mapOf(
        "さくら" to "cherry blossom", "ねこ" to "cat", "いぬ" to "dog", "やま" to "mountain",
        "みず" to "water", "そら" to "sky", "はな" to "flower", "ともだち" to "friend",
        "ありがとう" to "thank you", "おかね" to "money", "でんしゃ" to "train",
        "しごと" to "work", "うみ" to "sea", "よる" to "night", "たまご" to "egg",
        "ごはん" to "rice; meal", "くるま" to "car", "あめ" to "rain", "ほし" to "star",
        "きもち" to "feeling",
        "アイス" to "ice cream", "ナイフ" to "knife", "テニス" to "tennis", "ホテル" to "hotel",
        "トマト" to "tomato", "カメラ" to "camera", "メモ" to "note", "アニメ" to "anime",
        "ネクタイ" to "necktie", "サラダ" to "salad", "メロン" to "melon", "レモン" to "lemon",
        "ミルク" to "milk", "マンガ" to "manga", "ハム" to "ham", "ペン" to "pen",
        "パン" to "bread", "テレビ" to "television", "バス" to "bus", "ラジオ" to "radio",
        "スマホ" to "smartphone", "パソコン" to "computer", "エアコン" to "air conditioner",
        "オムライス" to "omelette rice", "コーヒー" to "coffee", "ゲーム" to "video game",
        "ケーキ" to "cake", "タクシー" to "taxi", "ノート" to "notebook", "カレー" to "curry",
        "チーズ" to "cheese", "ロボット" to "robot", "ドラム" to "drums", "ベース" to "bass",
        "パンや" to "bakery",
    )

    val words: List<Word> = listOf(
        "さくら,sakura,cerejeira", "ねこ,neko,gato", "いぬ,inu,cachorro", "やま,yama,montanha",
        "みず,mizu,água", "そら,sora,céu", "はな,hana,flor", "ともだち,tomodachi,amigo",
        "ありがとう,arigatou,obrigado", "おかね,okane,dinheiro", "でんしゃ,densha,trem",
        "しごと,shigoto,trabalho", "うみ,umi,mar", "よる,yoru,noite", "たまご,tamago,ovo",
        "ごはん,gohan,arroz; refeição", "くるま,kuruma,carro", "あめ,ame,chuva", "ほし,hoshi,estrela",
        "きもち,kimochi,sentimento",
        "アイス,aisu,sorvete", "ナイフ,naifu,faca", "テニス,tenisu,tênis", "ホテル,hoteru,hotel",
        "トマト,tomato,tomate", "カメラ,kamera,câmera", "メモ,memo,anotação", "アニメ,anime,anime",
        "ネクタイ,nekutai,gravata", "サラダ,sarada,salada", "メロン,meron,melão", "レモン,remon,limão",
        "ミルク,miruku,leite", "マンガ,manga,mangá", "ハム,hamu,presunto", "ペン,pen,caneta",
        "パン,pan,pão", "テレビ,terebi,televisão", "バス,basu,ônibus", "ラジオ,rajio,rádio",
        "スマホ,sumaho,celular", "パソコン,pasokon,computador", "エアコン,eakon,ar-condicionado",
        "オムライス,omuraisu,omurice", "コーヒー,koohii,café", "ゲーム,geemu,videogame",
        "ケーキ,keeki,bolo", "タクシー,takushii,táxi", "ノート,nooto,caderno", "カレー,karee,curry",
        "チーズ,chiizu,queijo", "ロボット,robotto,robô", "ドラム,doramu,bateria", "ベース,beesu,baixo",
        "パンや,panya,padaria",
    ).map { val p = it.split(","); Word(p[0], p[1], p[2], enMeanings.getValue(p[0])) }

    private val tipsPt = mapOf(
        "シ" to "Os dois tracinhos ficam quase deitados e o último traço sobe de baixo. Não confunde com ツ.",
        "ツ" to "Os dois tracinhos ficam em pé e o último traço desce de cima. Não confunde com シ.",
        "ソ" to "O traço longo desce de cima. Não confunde com ン.",
        "ン" to "O traço longo sobe de baixo. Não confunde com ソ.",
        "カ" to "Igual ao kanji 力, força.",
        "ニ" to "Igual ao kanji 二, dois.",
        "エ" to "Igual ao kanji 工.",
        "ハ" to "Quase igual ao kanji 八, oito.",
        "ロ" to "Quase igual ao kanji 口, boca.",
        "ヲ" to "Quase só aparece como partícula, e mesmo assim é raro.",
        "ク" to "Não confunde com ケ e タ.",
    )

    private val tipsEn = mapOf(
        "シ" to "The two short strokes lie almost flat and the last stroke sweeps up from below. Don't mix it up with ツ.",
        "ツ" to "The two short strokes stand upright and the last stroke sweeps down from the top. Don't mix it up with シ.",
        "ソ" to "The long stroke comes down from the top. Don't mix it up with ン.",
        "ン" to "The long stroke sweeps up from below. Don't mix it up with ソ.",
        "カ" to "Same shape as the kanji 力, \"power\".",
        "ニ" to "Same as the kanji 二, \"two\".",
        "エ" to "Same as the kanji 工.",
        "ハ" to "Almost the same as the kanji 八, \"eight\".",
        "ロ" to "Almost the same as the kanji 口, \"mouth\".",
        "ヲ" to "Almost only used as a particle, and even then it is rare.",
        "ク" to "Don't mix it up with ケ and タ.",
    )

    fun tip(char: String, lang: Lang = Lang.EN): String? =
        (if (lang == Lang.PT) tipsPt else tipsEn)[char]

    // Pares visualmente parecidos (hiragana; o katakana é derivado).
    private val visualHira = listOf(
        "ぬ" to "め", "わ" to "れ", "れ" to "ね", "ね" to "わ", "は" to "ほ", "る" to "ろ",
        "さ" to "ち", "い" to "り", "こ" to "に", "き" to "さ", "ま" to "も", "ら" to "ち",
        "あ" to "お",
    )
    private val visualKata = listOf(
        "シ" to "ツ", "ソ" to "ン", "ク" to "ケ", "ク" to "タ", "ウ" to "ワ", "コ" to "ユ",
        "チ" to "テ", "メ" to "ナ", "フ" to "ワ", "ケ" to "タ", "シ" to "ン", "ツ" to "ソ",
    )

    private val visual: Map<String, List<String>> by lazy {
        val m = mutableMapOf<String, MutableList<String>>()
        for ((a, b) in visualHira + visualKata) {
            m.getOrPut(a) { mutableListOf() }.add(b)
            m.getOrPut(b) { mutableListOf() }.add(a)
        }
        m
    }

    private fun poolOf(k: Kana) = if (k.script == Script.HIRAGANA) hiragana else katakana

    /** Só os parecidos no desenho, sem os vizinhos de linha e coluna. */
    fun lookalikes(k: Kana): List<Kana> =
        visual[k.char].orEmpty().mapNotNull { c -> poolOf(k).firstOrNull { it.char == c } }

    fun confusables(k: Kana): List<Kana> {
        val all = poolOf(k)
        val out = linkedSetOf<Kana>()
        out += lookalikes(k)
        // vizinhos de mesma linha (consoante) e mesma coluna (vogal)
        val cons = k.romaji.dropLast(if (k.romaji.length > 1 && k.romaji.last() in "aiueo") 1 else 0)
        val vowel = k.romaji.last()
        all.filter { it != k && it.romaji != k.romaji && it.romaji.length > 1 && cons.isNotEmpty() && it.romaji.startsWith(cons) }.forEach(out::add)
        all.filter { it != k && it.romaji != k.romaji && it.romaji.last() == vowel }.forEach(out::add)
        out.remove(k)
        return out.toList()
    }
}
