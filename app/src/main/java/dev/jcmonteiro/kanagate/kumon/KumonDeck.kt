package dev.jcmonteiro.kanagate.kumon

enum class KumonLang { PT, EN }

/** [text] é o id. [romaji] com vogal longa dobrada (コーヒー = koohii), como o Grader espera. */
data class KumonWord(val text: String, val romaji: String, val pt: String, val en: String, val emoji: String) {
    fun meaning(lang: KumonLang) = if (lang == KumonLang.PT) pt else en
}

/** [fromKumon]: conteúdo lido das folhas do usuário. Falso = sequência proposta pelo app. */
data class KumonUnit(
    val id: String, val titlePt: String, val titleEn: String, val sheets: String,
    val fromKumon: Boolean, val words: List<KumonWord>,
) {
    fun title(lang: KumonLang) = if (lang == KumonLang.PT) titlePt else titleEn
}

/** Frase com uma lacuna (＿). [pt]/[en] são a tradução, que torna a resposta única. */
data class KumonSentence(val jp: String, val answer: String, val pt: String, val en: String) {
    fun meaning(lang: KumonLang) = if (lang == KumonLang.PT) pt else en
}

/** Palavras na ordem das folhas do Kumon (2A 1–65), seguidas das próximas linhas de katakana. */
object KumonDeck {
    private fun w(t: String, r: String, pt: String, en: String, e: String) = KumonWord(t, r, pt, en, e)

    val units: List<KumonUnit> = listOf(
        KumonUnit("u1", "Comida e bebida", "Food and drinks", "2A 1–10", true, listOf(
            w("パン", "pan", "pão", "bread", "🍞"), w("チーズ", "chiizu", "queijo", "cheese", "🧀"),
            w("ジュース", "juusu", "suco", "juice", "🧃"), w("コーヒー", "koohii", "café", "coffee", "☕"),
            w("ジャム", "jamu", "geleia", "jam", "🍓"), w("バター", "bataa", "manteiga", "butter", "🧈"),
            w("ハム", "hamu", "presunto", "ham", "🥓"), w("ステーキ", "suteeki", "bife", "steak", "🥩"),
            w("サラダ", "sarada", "salada", "salad", "🥗"), w("トマト", "tomato", "tomate", "tomato", "🍅"),
            w("サンドイッチ", "sandoicchi", "sanduíche", "sandwich", "🥪"),
            w("マヨネーズ", "mayoneezu", "maionese", "mayonnaise", "🫙"),
        )),
        KumonUnit("u2", "Doces e pratos", "Sweets and dishes", "2A 11–16", true, listOf(
            w("ケーキ", "keeki", "bolo", "cake", "🍰"), w("チョコレート", "chokoreeto", "chocolate", "chocolate", "🍫"),
            w("アイスクリーム", "aisukuriimu", "sorvete", "ice cream", "🍦"), w("ピザ", "piza", "pizza", "pizza", "🍕"),
            w("カレーライス", "kareeraisu", "arroz com curry", "curry rice", "🍛"),
            w("パスタ", "pasuta", "macarronada", "pasta", "🍝"),
        )),
        KumonUnit("u3", "Escritório e música", "Office and music", "2A 17–20", true, listOf(
            w("カレンダー", "karendaa", "calendário", "calendar", "📅"), w("ノート", "nooto", "caderno", "notebook", "📓"),
            w("ビデオ", "bideo", "videocassete", "video recorder", "📼"),
            w("コンピューター", "konpyuutaa", "computador", "computer", "🖥️"),
            w("ピアノ", "piano", "piano", "piano", "🎹"), w("バイオリン", "baiorin", "violino", "violin", "🎻"),
        )),
        KumonUnit("u4", "Mesa e casa", "Table and home", "2A 21–31", true, listOf(
            w("ナイフ", "naifu", "faca", "knife", "🔪"), w("フォーク", "fooku", "garfo", "fork", "🍴"),
            w("コップ", "koppu", "copo", "glass", "🥛"), w("タオル", "taoru", "toalha", "towel", "🧖"),
            w("カーテン", "kaaten", "cortinas", "curtains", "🪟"), w("ベッド", "beddo", "cama", "bed", "🛏️"),
            w("ソファー", "sofaa", "sofá", "sofa", "🛋️"), w("テレビ", "terebi", "televisão", "television", "📺"),
            w("エアコン", "eakon", "ar-condicionado", "air conditioner", "❄️"),
            w("カメラ", "kamera", "máquina fotográfica", "camera", "📷"),
            w("テーブル", "teeburu", "mesa", "table", "🪑"), w("ラジオ", "rajio", "rádio", "radio", "📻"),
        )),
        KumonUnit("u5", "Roupas e esportes", "Clothes and sports", "2A 31–41", true, listOf(
            w("ズボン", "zubon", "calça", "trousers", "👖"), w("スカート", "sukaato", "saia", "skirt", "👗"),
            w("ハンカチ", "hankachi", "lenço", "handkerchief", "🤧"), w("ネクタイ", "nekutai", "gravata", "necktie", "👔"),
            w("コート", "kooto", "casaco", "coat", "🧥"), w("セーター", "seetaa", "suéter", "sweater", "🧶"),
            w("スケート", "sukeeto", "patinação no gelo", "ice skating", "⛸️"), w("スキー", "sukii", "esqui", "skiing", "⛷️"),
            w("サッカー", "sakkaa", "futebol", "soccer", "⚽"), w("テニス", "tenisu", "tênis", "tennis", "🎾"),
            w("プール", "puuru", "piscina", "pool", "🏊"), w("ゴルフ", "gorufu", "golfe", "golf", "⛳"),
        )),
        KumonUnit("u6", "Cidade e animais", "City and animals", "2A 41–50", true, listOf(
            w("デパート", "depaato", "loja de departamentos", "department store", "🏬"),
            w("バス", "basu", "ônibus", "bus", "🚌"), w("タクシー", "takushii", "táxi", "taxi", "🚕"),
            w("ホテル", "hoteru", "hotel", "hotel", "🏨"), w("エレベーター", "erebeetaa", "elevador", "elevator", "🛗"),
            w("エスカレーター", "esukareetaa", "escada rolante", "escalator", "↗️"),
            w("ライオン", "raion", "leão", "lion", "🦁"), w("パンダ", "panda", "panda", "panda", "🐼"),
            w("コアラ", "koara", "coala", "koala", "🐨"), w("カンガルー", "kangaruu", "canguru", "kangaroo", "🦘"),
            w("メロン", "meron", "melão", "melon", "🍈"), w("バナナ", "banana", "banana", "banana", "🍌"),
        )),
        KumonUnit("u7", "Revisão e letras", "Review and letters", "2A 51–65", true, listOf(
            w("トイレ", "toire", "banheiro", "toilet", "🚻"), w("ブラウス", "burausu", "blusa", "blouse", "👚"),
            w("ハンバーグ", "hanbaagu", "hambúrguer", "hamburger steak", "🍔"), w("ギター", "gitaa", "violão", "guitar", "🎸"),
            w("ゲーム", "geemu", "videogame", "video game", "🎮"), w("プレゼント", "purezento", "presente", "present", "🎁"),
            w("リゾート", "rizooto", "resort", "resort", "🏖️"), w("ガラス", "garasu", "vidro", "glass (material)", "🪞"),
            w("シーソー", "shiisoo", "gangorra", "seesaw", "🎠"),
        )),
        KumonUnit("u8", "Linhas タ e ダ", "Rows ta and da", "próximas", false, listOf(
            w("テント", "tento", "tenda", "tent", "⛺"), w("チケット", "chiketto", "ingresso", "ticket", "🎫"),
            w("スーツ", "suutsu", "terno", "suit", "🤵"), w("ツアー", "tsuaa", "passeio turístico", "tour", "🧳"),
            w("ダンス", "dansu", "dança", "dance", "💃"), w("ドア", "doa", "porta", "door", "🚪"),
            w("ドライブ", "doraibu", "passeio de carro", "drive", "🚗"), w("テープ", "teepu", "fita", "tape", "📼"),
        )),
        KumonUnit("u9", "Linhas ナ, ハ, パ e バ", "Rows na, ha, pa and ba", "próximas", false, listOf(
            w("ニュース", "nyuusu", "notícia", "news", "📰"), w("ネット", "netto", "internet", "internet", "🌐"),
            w("ヒーター", "hiitaa", "aquecedor", "heater", "♨️"), w("ヘルメット", "herumetto", "capacete", "helmet", "⛑️"),
            w("ハート", "haato", "coração", "heart", "❤️"), w("パーティー", "paatii", "festa", "party", "🎉"),
            w("ペン", "pen", "caneta", "pen", "🖊️"), w("ポスト", "posuto", "caixa de correio", "mailbox", "📮"),
            w("ボール", "booru", "bola", "ball", "🏀"), w("ビール", "biiru", "cerveja", "beer", "🍺"),
        )),
        KumonUnit("u10", "Linhas マ e ヤ", "Rows ma and ya", "próximas", false, listOf(
            w("マイク", "maiku", "microfone", "microphone", "🎤"), w("メール", "meeru", "e-mail", "email", "✉️"),
            w("ミルク", "miruku", "leite", "milk", "🍼"), w("マスク", "masuku", "máscara", "mask", "😷"),
            w("メニュー", "menyuu", "cardápio", "menu", "📋"), w("モデル", "moderu", "modelo", "model", "🧍"),
            w("ユニフォーム", "yunifoomu", "uniforme", "uniform", "🎽"), w("ヨット", "yotto", "iate", "sailboat", "⛵"),
            w("ヨーグルト", "yooguruto", "iogurte", "yogurt", "🥣"), w("タイヤ", "taiya", "pneu", "tire", "🛞"),
        )),
        KumonUnit("u11", "Linhas ラ, ワ e ン", "Rows ra, wa and n", "próximas", false, listOf(
            w("レストラン", "resutoran", "restaurante", "restaurant", "🍽️"), w("リモコン", "rimokon", "controle remoto", "remote control", "🎛️"),
            w("ルール", "ruuru", "regra", "rule", "📏"), w("レモン", "remon", "limão", "lemon", "🍋"),
            w("ロボット", "robotto", "robô", "robot", "🤖"), w("ラーメン", "raamen", "lámen", "ramen", "🍜"),
            w("リボン", "ribon", "fita de enfeite", "ribbon", "🎀"), w("ワイン", "wain", "vinho", "wine", "🍷"),
            w("ワンピース", "wanpiisu", "vestido", "dress", "👗"), w("パソコン", "pasokon", "computador pessoal", "personal computer", "💻"),
            w("ペンギン", "pengin", "pinguim", "penguin", "🐧"),
        )),
    )

    private fun s(jp: String, a: String, pt: String, en: String) = KumonSentence(jp, a, pt, en)

    /** Frases no estilo das folhas ("＿を たべます"). Cada uma tem uma só resposta, dada pela tradução. */
    val sentences: List<KumonSentence> = listOf(
        s("＿を たべます。", "パン", "Como pão.", "I eat bread."),
        s("＿を きります。", "トマト", "Corto o tomate.", "I cut the tomato."),
        s("＿を つくります。", "サラダ", "Preparo a salada.", "I make a salad."),
        s("＿を きります。", "ケーキ", "Corto o bolo.", "I cut the cake."),
        s("＿を つくります。", "カレーライス", "Preparo arroz com curry.", "I make curry rice."),
        s("＿は おいしいです。", "パスタ", "A macarronada é gostosa.", "The pasta is delicious."),
        s("＿が あります。", "カレンダー", "Há um calendário.", "There is a calendar."),
        s("＿と ふえが あります。", "ピアノ", "Há um piano e uma flauta.", "There is a piano and a flute."),
        s("＿で たべます。", "フォーク", "Como com o garfo.", "I eat with a fork."),
        s("＿が あります。", "ベッド", "Há uma cama.", "There is a bed."),
        s("＿に すわります。", "ソファー", "Sento no sofá.", "I sit on the sofa."),
        s("＿を みます。", "テレビ", "Assisto à televisão.", "I watch television."),
        s("＿が あります。", "カメラ", "Há uma máquina fotográfica.", "There is a camera."),
        s("おとうとが ＿を はきます。", "ズボン", "Meu irmão mais novo veste a calça.", "My little brother puts on trousers."),
        s("あねが ＿を します。", "テニス", "Minha irmã mais velha joga tênis.", "My big sister plays tennis."),
        s("いもうとが ＿で およぎます。", "プール", "Minha irmã mais nova nada na piscina.", "My little sister swims in the pool."),
        s("＿に のります。", "バス", "Pego o ônibus.", "I take the bus."),
        s("＿に のります。", "エレベーター", "Pego o elevador.", "I take the elevator."),
        s("＿が います。", "ライオン", "Há um leão.", "There is a lion."),
        s("＿も います。", "カンガルー", "Também há um canguru.", "There is a kangaroo too."),
        s("あにが ＿を ひきます。", "ギター", "Meu irmão mais velho toca violão.", "My big brother plays the guitar."),
        s("あねが ＿を ききます。", "ラジオ", "Minha irmã mais velha ouve o rádio.", "My big sister listens to the radio."),
        s("おとうとが ＿を します。", "ゲーム", "Meu irmão mais novo joga videogame.", "My little brother plays a video game."),
        s("おとうとが ＿に はいります。", "トイレ", "Meu irmão mais novo entra no banheiro.", "My little brother goes into the restroom."),
        s("ははが ＿を きます。", "ブラウス", "Minha mãe veste a blusa.", "My mother puts on a blouse."),
        s("たんじょうびの ＿を かいます。", "プレゼント", "Compro o presente de aniversário.", "I buy a birthday present."),
    )
}
