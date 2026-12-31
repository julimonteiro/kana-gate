package dev.jcmonteiro.kanagate.content

import java.text.Normalizer

/** Mnemônicos, pronúncia e diferenças entre kana parecidos. Só aparecem na apresentação e no erro. */
object Mnemonics {
    private class Text(val pt: String, val en: String) {
        fun of(lang: Lang) = if (lang == Lang.PT) pt else en
    }

    private const val DAKUTEN = '\u3099'
    private const val HANDAKUTEN = '\u309A'

    private val romaji: Map<String, String> =
        (KanaData.hiragana + KanaData.katakana).associate { it.char to it.romaji }

    /** Letra sem a marca, e a marca (ou nulo). が vira か + dakuten. */
    private fun split(char: String): Pair<String, Char?> {
        val d = Normalizer.normalize(char, Normalizer.Form.NFD)
        return if (d.length == 2) d.take(1) to d[1] else char to null
    }

    fun of(char: String, lang: Lang): String? {
        texts[char]?.let { return it.of(lang) }
        val (base, mark) = split(char)
        val from = romaji[base] ?: return null
        val to = romaji[char] ?: return null
        val pt = lang == Lang.PT
        return when (mark) {
            DAKUTEN -> if (pt) "$base com dois tracinhos: $from vira $to." else "$base with two small dashes: $from becomes $to."
            HANDAKUTEN -> if (pt) "$base com uma bolinha: $from vira $to." else "$base with a small circle: $from becomes $to."
            else -> null
        }
    }

    fun pronunciation(romaji: String, lang: Lang): String? = sounds[romaji]?.of(lang)

    /** Simétrica: a ordem de [a] e [b] não importa. */
    fun difference(a: String, b: String, lang: Lang): String? {
        if (a == b) return null
        (differences[a to b] ?: differences[b to a])?.let { return it.of(lang) }
        val (baseA, markA) = split(a)
        val (baseB, markB) = split(b)
        if (baseA == baseB) return markDifference(a to markA, b to markB, lang)
        if (markA == null || markA != markB) return null
        // ジ/ヅ: vale a regra de シ/ツ, citando as letras que estão na tela.
        return difference(baseA, baseB, lang)?.replace(baseA, a)?.replace(baseB, b)
    }

    private fun markDifference(x: Pair<String, Char?>, y: Pair<String, Char?>, lang: Lang): String {
        // Dakuten antes de handakuten; a letra sem marca por último.
        val (first, second) = listOf(x, y).sortedBy { it.second ?: Char.MAX_VALUE }
        val pt = lang == Lang.PT
        fun has(mark: Char?) = when {
            mark == DAKUTEN -> if (pt) "tem dois tracinhos" else "has two small dashes"
            mark == HANDAKUTEN -> if (pt) "tem uma bolinha" else "has a small circle"
            else -> if (pt) "não" else "doesn't"
        }
        return "${first.first} ${has(first.second)}; ${second.first} ${has(second.second)}."
    }

    // Em português, o r só serve de pista no meio da palavra (siri, maré): no começo ele soa como o h japonês.
    private val texts: Map<String, Text> = mapOf(
        "あ" to Text("O laço de baixo parece um \"a\" manuscrito, com uma cruz em cima.", "The loop at the bottom looks like a handwritten \"a\", with a cross on top."),
        "い" to Text("Dois tracinhos lado a lado, como dois \"i\" sem pingo.", "Two short strokes side by side, like two \"i\"s without dots."),
        "う" to Text("Um \"u\" tombado, com um tracinho em cima.", "A \"u\" tipped on its side, with a short stroke on top: \"Ooh!\""),
        "え" to Text("Um \"z\" com pingo, saindo correndo: \"Ê, me espera!\"", "A \"z\" with a dot, running off: \"Eh, wait for me!\""),
        "お" to Text("Parece あ, mas com um pingo solto à direita: \"Ó o pingo!\"", "Looks like あ, but with a loose dot on the right: \"Oh, a dot!\""),
        "か" to Text("Alguém chutando, com uma lasca voando à direita: caratê.", "Someone kicking, with a chip flying off to the right: karate."),
        "き" to Text("Dois traços num cabo curvo: um quibe no espeto.", "Two teeth on a curved shaft: a key."),
        "く" to Text("Um bico aberto: o cuco.", "An open beak: a cuckoo."),
        "け" to Text("Uma porta com maçaneta: \"Quem é?\"", "A keg with its tap on the right."),
        "こ" to Text("Duas cobras deitadas, uma sobre a outra.", "Two koi swimming, one above the other."),
        "さ" to Text("Um saci: um pé só e o braço aberto.", "A samurai on one foot, arm stretched out."),
        "し" to Text("Um anzol: \"Xi, fisgou!\"", "A fishing hook: she caught one!"),
        "す" to Text("Um canudo com uma volta no meio: suco.", "A straw with a loop in the middle, for drinking soup."),
        "せ" to Text("Uma boca com um dente, dizendo \"sei\".", "A mouth with one tooth, about to say something."),
        "そ" to Text("Um zigue-zague feito com uma linha \"só\".", "One zigzag line, as if you were sewing."),
        "た" to Text("Um \"t\" à esquerda e, à direita, dois tracinhos: ta.", "A \"t\" on the left and two short strokes on the right: ta."),
        "ち" to Text("Parece um 5: cinco espirros, \"atchim!\"", "Looks like a 5: five cheers!"),
        "つ" to Text("Uma onda grande: tsunami.", "One big wave: a tsunami."),
        "て" to Text("Um \"T\" (tê) com a perna curvada.", "A \"T\" with a curved leg: a bent tent pole."),
        "と" to Text("Um dedo do pé com uma farpa: \"Tô com dor!\"", "A toe with a splinter in it."),
        "な" to Text("Uma cruz em cima e um nó embaixo: \"na cruz tem um nó\".", "A cross on top and a knot below: a nasty knot."),
        "に" to Text("Um tronco à esquerda e dois galhos: lugar de ninho.", "A needle on the left, with thread on the right."),
        "ぬ" to Text("Termina em laço: nu, de \"nó\".", "Noodles that end in a loop."),
        "ね" to Text("Um gato (neko) com o rabo enrolado.", "A cat (neko) with a curled tail."),
        "の" to Text("Uma placa de proibido: \"No!\"", "A \"no\" sign: a circle with a slash."),
        "は" to Text("Um \"H\" com um laço na perna direita: \"Ha!\"", "An \"H\" with a loop on its right leg: \"Ha!\""),
        "ひ" to Text("Um sorriso largo: \"hi, hi, hi\".", "A wide grin: \"hee, hee\"."),
        "ふ" to Text("O monte Fuji soltando fumaça.", "Mount Fuji letting off smoke."),
        "へ" to Text("Uma colina baixa: \"He, moleza de subir!\"", "A low hill: \"Heh, easy to climb!\""),
        "ほ" to Text("Como は, com mais um traço em cima: o gorro do \"ho, ho, ho\".", "Like は with one more line on top: Santa's hat, \"ho, ho, ho\"."),
        "ま" to Text("Um mastro com duas velas e um laço embaixo: mar.", "A mast with two sails and a looped rope below."),
        "み" to Text("Parece um 21 emendado: a idade da minha irmã.", "Looks like a joined-up 21: \"Who is 21? Me!\""),
        "む" to Text("Uma vaca, com o focinho em laço e um chifre à direita: \"muu\".", "A cow with a looped nose and a horn on the right: \"moo\"."),
        "め" to Text("Um olho: me é \"olho\" em japonês.", "An eye: me means \"eye\" in Japanese."),
        "も" to Text("Um anzol com duas iscas: \"Morde!\"", "A hook with two worms, to catch more fish."),
        "や" to Text("Um iaque com seus chifres.", "A yak with its horns."),
        "ゆ" to Text("Um peixe dando meia-volta, em \"U\": \"Iuhu!\"", "A fish making a U-turn."),
        "よ" to Text("Um ioiô pendurado no dedo.", "A yo-yo hanging from a finger."),
        "ら" to Text("Alguém sentado, com um pingo de chapéu: \"Para!\"", "A rapper leaning back, with a small cap."),
        "り" to Text("Duas garras de siri; a da direita é mais comprida.", "Two reeds by the river; the right one is longer."),
        "る" to Text("Um peru: pescoço em zigue-zague e um laço no fim.", "A route that ends in a loop."),
        "れ" to Text("Alguém encostado na parede, com o pé para fora.", "Someone leaning on a post, one foot out: relaxed."),
        "ろ" to Text("Como る, mas sem laço: sem ele, o touro escapou.", "Like る, but without the loop: an open road."),
        "わ" to Text("Um poste e uma barriga redonda: \"Uau!\"", "A post and a round belly: \"Wow!\""),
        "を" to Text("Alguém pisando na água fria: \"Ô!\"", "Someone stepping into cold water: \"Whoa!\""),
        "ん" to Text("Um \"n\" manuscrito.", "A handwritten \"n\"."),

        "ア" to Text("Um pedaço de \"A\": a ponta de cima e uma perna só.", "Part of an \"A\": the top and just one leg."),
        "イ" to Text("Um \"i\" inclinado, apoiado numa perna.", "A leaning \"i\", propped on one leg."),
        "ウ" to Text("Como う, mas com cantos retos.", "Like う, but with square corners."),
        "エ" to Text("O piso e o teto de um elevador: エレベーター (erebeetaa).", "The floor and ceiling of an elevator: エレベーター (erebeetaa)."),
        "オ" to Text("Um cantor de ópera de braços abertos: \"Ó!\"", "An opera singer with arms wide: \"Oh!\""),
        "カ" to Text("Como か, sem a lasca da direita.", "Like か, without the chip on the right."),
        "キ" to Text("Como き, sem a curva de baixo.", "Like き, without the curve at the bottom."),
        "ク" to Text("Uma cuia tombada, vazia por dentro.", "A cook's hat, tipped to one side."),
        "ケ" to Text("Um \"K\" que tombou.", "A \"K\" that tipped over."),
        "コ" to Text("Um cofre aberto à esquerda.", "A box corner to corner, open on the left."),
        "サ" to Text("Uma sacola com duas alças.", "A saddle, with two legs hanging down."),
        "シ" to Text("Dois olhos e um sorriso que sobe: \"Xi, que feliz!\"", "Two eyes and a smile sweeping up: she is smiling."),
        "ス" to Text("Um super-herói correndo.", "A superhero running."),
        "セ" to Text("Como せ, sem o traço curto da direita.", "Like せ, without the short stroke on the right."),
        "ソ" to Text("Um tracinho \"só\" e um traço longo que desce.", "A short stitch and a long needle coming down: sewing."),
        "タ" to Text("ク com um traço dentro: \"Tá cheio\".", "ク with a stroke inside: \"Ta-da!\""),
        "チ" to Text("Alguém na torcida, de braços abertos: \"Tchi!\"", "A cheerleader with arms out: \"Chee!\""),
        "ツ" to Text("Duas gotas e uma onda que desce: tsunami.", "Two drops and a wave crashing down: a tsunami."),
        "テ" to Text("Um poste de telefone com dois fios.", "A telephone pole with two wires."),
        "ト" to Text("Um totem com um galho à direita.", "A totem pole with a branch on the right."),
        "ナ" to Text("Uma faca: ナイフ (naifu) é faca.", "A knife: ナイフ (naifu) means knife."),
        "ニ" to Text("Dois traços: ni é \"dois\" em japonês.", "Two strokes: ni means \"two\" in Japanese."),
        "ヌ" to Text("Dois hashis cruzados, pegando macarrão: ヌードル (nuudoru).", "Two crossed chopsticks picking up noodles: ヌードル (nuudoru)."),
        "ネ" to Text("Alguém de gravata: ネクタイ (nekutai).", "Someone wearing a necktie: ネクタイ (nekutai)."),
        "ノ" to Text("O risco da placa de proibido: \"No!\"", "The slash of a \"no\" sign."),
        "ハ" to Text("Dois traços se abrindo numa risada: \"ha, ha\".", "Two strokes opening into a laugh: \"ha, ha\"."),
        "ヒ" to Text("Alguém sentado, rindo: \"hi, hi\".", "Someone sitting and giggling: \"hee, hee\"."),
        "フ" to Text("Uma bandeira ao vento: \"fuuu\".", "A flag in the wind: \"fooo\"."),
        "ヘ" to Text("Igual ao hiragana へ.", "Same as hiragana へ."),
        "ホ" to Text("Uma árvore de Natal: \"ho, ho, ho\".", "A Christmas tree: \"ho, ho, ho\"."),
        "マ" to Text("A lâmina de um machado.", "A mama bird's beak, pointing down."),
        "ミ" to Text("Três mísseis voando juntos.", "Three missiles flying together."),
        "ム" to Text("Um braço dobrado, mostrando o músculo.", "A cow's nose seen from the side: \"moo\"."),
        "メ" to Text("Só o cruzamento de め: um X.", "Just the crossing from め: an X."),
        "モ" to Text("Como も, mas com cantos retos.", "Like も, but with square corners."),
        "ヤ" to Text("Como や, sem o pingo.", "Like や, without the dot."),
        "ユ" to Text("Um submarino com o periscópio: \"yu\".", "A U-boat with its periscope up."),
        "ヨ" to Text("Um \"E\" ao contrário: \"Yo!\"", "A backwards \"E\": \"Yo!\""),
        "ラ" to Text("Uma arara de perfil: a pena em cima e o bico curvo.", "A radio with its antenna on top: ラジオ (rajio)."),
        "リ" to Text("Como o hiragana り, mais reto.", "Like hiragana り, but straighter."),
        "ル" to Text("Duas pernas de canguru; a da direita vira para cima.", "Two routes; the right one turns up."),
        "レ" to Text("A maré: desce e sobe de novo.", "A line that drops and rebounds."),
        "ロ" to Text("Uma barra de ouro vista de frente.", "A robot's square head."),
        "ワ" to Text("Uma taça de vinho: ワイン (wain).", "A wine glass: ワイン (wain)."),
        "ヲ" to Text("Como フ, com mais um traço no meio. É raro: quase só aparece como partícula.", "Like フ, with one more stroke in the middle. Rare: almost only used as a particle."),
        "ン" to Text("Um tracinho e um traço longo que sobe, como quem pergunta: \"Hein?\"", "One short stroke and a long one sweeping up, like a questioning \"Nn?\""),
    )

    private val tapR = Text("Toque rápido da língua, como o r de \"caro\".", "A quick tap of the tongue, like the tt in American \"water\".")
    private val sounds: Map<String, Text> = mapOf(
        "shi" to Text("Como o \"xi\" de \"xícara\".", "Like \"she\", but shorter."),
        "chi" to Text("Como \"tchi\".", "Like the start of \"cheese\"."),
        "tsu" to Text("\"Ts\" junto, com um u bem fraco.", "\"Ts\" as in \"cats\", with a very weak u."),
        "fu" to Text("Um sopro entre f e h, sem morder o lábio.", "A puff between f and h, without biting your lip."),
        "n" to Text("Som nasal; antes de b, p e m soa como m.", "A nasal sound; before b, p and m it sounds like m."),
        "ra" to tapR, "ri" to tapR, "ru" to tapR, "re" to tapR, "ro" to tapR,
        "ji" to Text("Como \"dji\". じ e ぢ têm o mesmo som.", "Like the start of \"jeep\". じ and ぢ sound the same."),
        "zu" to Text("ず e づ têm o mesmo som.", "ず and づ sound the same."),
        "wo" to Text("Hoje soa igual a お: \"o\".", "Today it sounds the same as お: \"o\"."),
        "ha" to Text("H soprado, como o rr de \"carro\". Como partícula, は se lê wa.", "As in \"ha!\". As a particle, は is read wa."),
        "he" to Text("H soprado, como o rr de \"carro\". Como partícula, へ se lê e.", "As in \"help\". As a particle, へ is read e."),
        "hi" to Text("H soprado, nunca mudo.", "Like \"he\", but shorter."),
        "ho" to Text("H soprado, como o rr de \"carro\".", "As in \"hope\", but shorter."),
        "te" to Text("T seco, nunca \"tchi\".", "As in \"ten\"."),
        "de" to Text("D seco, nunca \"dji\".", "As in \"den\"."),
        "ge" to Text("Como \"gue\".", "Hard g, as in \"get\"."),
        "gi" to Text("Como \"gui\".", "Hard g, as in \"geese\"."),
    )

    private val differences: Map<Pair<String, String>, Text> = mapOf(
        ("あ" to "お") to Text("お tem o pingo solto no alto à direita; あ não.", "お has a loose dot at the top right; あ doesn't."),
        ("ぬ" to "め") to Text("ぬ termina em laço (nu, de \"nó\"); め fica aberto (me é \"olho\" em japonês).", "ぬ ends in a loop; め stays open (me means \"eye\" in Japanese)."),
        ("ね" to "れ") to Text("ね termina em laço, o rabo do gato (neko); れ joga a ponta para fora.", "ね ends in a loop, the cat's tail (neko); れ flicks its tip outward."),
        ("ね" to "わ") to Text("ね termina em laço, o rabo do gato (neko); わ fecha para dentro, sem laço.", "ね ends in a loop, the cat's tail (neko); わ curves inward, with no loop."),
        ("れ" to "わ") to Text("れ joga a ponta para fora; わ fecha para dentro.", "れ flicks its tip outward; わ curves inward."),
        ("る" to "ろ") to Text("る enrola a ponta; ろ fica solto.", "る curls its tip into a loop; ろ stays open."),
        ("さ" to "ち") to Text("ち parece um 5; さ é o 5 espelhado.", "ち looks like a 5; さ is a mirrored 5."),
        ("き" to "さ") to Text("き tem dois traços horizontais; さ, um.", "き has two horizontal strokes; さ has one."),
        ("は" to "ほ") to Text("は tem um traço horizontal à direita; ほ, dois.", "は has one horizontal stroke on the right; ほ has two."),
        ("い" to "り") to Text("い: o traço esquerdo é maior; り: o direito.", "い: the left stroke is longer; り: the right one is."),
        ("こ" to "に") to Text("に tem um traço vertical à esquerda; こ não.", "に has a vertical stroke on the left; こ doesn't."),
        ("ま" to "も") to Text("ま termina em laço; も termina em gancho aberto.", "ま ends in a loop; も ends in an open hook."),
        ("ら" to "ち") to Text("ら tem um pingo solto em cima; ち tem um traço que cruza.", "ら has a loose dot on top; ち has a stroke that crosses."),
        ("シ" to "ツ") to Text("シ: o traço longo sobe; ツ: desce.", "シ: the long stroke goes up; ツ: it goes down."),
        ("ソ" to "ン") to Text("ソ: o traço longo desce; ン: sobe.", "ソ: the long stroke goes down; ン: it goes up."),
        ("シ" to "ン") to Text("シ tem dois tracinhos; ン, um.", "シ has two short strokes; ン has one."),
        ("ツ" to "ソ") to Text("ツ tem dois tracinhos; ソ, um.", "ツ has two short strokes; ソ has one."),
        ("ク" to "ケ") to Text("ク é vazio; ケ tem um traço horizontal que passa para fora.", "ク is empty; ケ has a horizontal stroke that sticks out."),
        ("ク" to "タ") to Text("ク é vazio; タ tem um traço dentro.", "ク is empty; タ has a stroke inside."),
        ("ケ" to "タ") to Text("タ tem um traço dentro; ケ tem um horizontal que passa para fora.", "タ has a stroke inside; ケ has a horizontal one that sticks out."),
        ("ウ" to "ワ") to Text("ウ tem um tracinho em cima; ワ não.", "ウ has a short stroke on top; ワ doesn't."),
        ("コ" to "ユ") to Text("ユ tem a linha de baixo mais comprida, saindo para a direita; em コ ela para no canto.", "ユ has a longer bottom line that sticks out to the right; in コ it stops at the corner."),
        ("チ" to "テ") to Text("チ: o traço vertical cruza a linha; テ: ele sai de baixo dela.", "チ: the vertical stroke crosses the line; テ: it starts below it."),
        ("メ" to "ナ") to Text("メ é um X inclinado; ナ é uma cruz, com a linha horizontal reta.", "メ is a slanted X; ナ is a cross with a level horizontal line."),
        ("フ" to "ワ") to Text("ワ tem um traço à esquerda; フ não.", "ワ has a stroke on the left; フ doesn't."),
    )
}
