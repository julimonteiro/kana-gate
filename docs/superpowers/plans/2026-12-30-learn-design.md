# Kana: o app vira curso (design da experiência, v1)

Base: `research/2026-12-30-aprendizagem.md`. Os números são escolhas de engenharia, não medidas para kana.

## 1. Princípios e decisão sobre o Duolingo

**Promessa:** um kana só fica "Dominado" se você o leu **digitando, sem opções, em dias diferentes**. Múltipla escolha ensina, mas não prova (chute = 25%).

**Decisão: não copiar o Duolingo.** Kana é um conjunto fechado (142 itens no app) e o problema é memória: a repetição espaçada resolve melhor que uma trilha.

| Adotar | Rejeitar |
|---|---|
| Um botão principal, sem escolher o que estudar | Trilha de fases: esconde o que está vencendo |
| Sessão curta, uma pergunta por tela | Vidas: punem o erro, que é onde se aprende |
| Feedback imediato; o erro volta na mesma sessão | XP, ligas: medem uso, não domínio |
| Teste de nivelamento | Ofensiva e notificação de culpa |

## 2. Fluxo

**Primeira abertura:** "Você já lê algum kana?" → **Começar do zero** ou **Já sei alguns** (nivelamento).

**Depois:** cartão no topo com **Estudar agora** e o conteúdo da sessão ("12 revisões + 5 novos"). Sem nada vencido nem lote liberado: "Em dia. Próxima revisão: amanhã" e botão **Treino livre** (não altera caixas).

**Sessão (cerca de 5–10 min):**
1. Revisões vencidas, digitando.
2. Lote novo, se liberado: apresenta 2–3 kana (letra grande, som, mnemônico), pergunta, apresenta o resto, mistura tudo.
3. Contraste, se houver par confundido.
4. Consolidação: ouvir, reverso, palavras.
5. Resumo: acertos de primeira, quem subiu, quem volta logo, próxima revisão. Botões **Concluir** e, se houver conteúdo, **Mais uma**.

Cada resposta é salva na hora. Sair não perde nada; a próxima sessão é remontada.

**Nivelamento:** digitar cada kana, linha por linha: hiragana, dakuten, katakana. Para após 2 linhas seguidas com 2+ erros ou em "Parar aqui". Acertos vão para a caixa 3, vencendo espalhados em 1–3 dias; erros e não testados seguem novos. Pode ser refeito pela tela inicial e só avalia kana ainda novos.

**Pular:** na apresentação, **Já sei** pede para digitar na hora. Certo → caixa 2; errado → apresentação normal.

## 3. Exercícios

| # | Exercício | Quando | Move caixa? |
|---|---|---|---|
| 0 | Apresentação | Kana novo | Não |
| 1 | Reconhecer: kana → 4 romaji | Logo após apresentar | Não |
| 2 | Reverso: romaji → 4 kana | Após o 1; depois, na consolidação | Não |
| 3 | **Digitar o romaji** | Fecha o lote; toda revisão vencida | **Sim** |
| 4 | Ouvir → 4 kana | Caixa ≥2 e voz japonesa; até 3 por sessão | Não |
| 5 | Contraste: par confundido, digitando | Regra da seção 4 | Não |
| 6 | Palavra curta, digitando | Todos os kana da palavra na caixa ≥2; até 3 por sessão | Não |

- Terminar 1→2→3 coloca o kana novo na caixa 1.
- **Distratores:** no 1, kana do lote ou já vistos; no 2 e no 4, parecidos primeiro. Só usar kana já apresentados e nunca dois com o mesmo som.
- **Variantes aceitas:** si/shi, ti/tchi/chi, tu/tsu, hu/fu, xi/shi, zi/ji, di/ji (ぢ), du/dzu/zu (づ), o/wo (を), nn/n. O feedback mostra a forma padrão.
- **Entrada que não é sílaba** ("kq"): avisa e deixa tentar de novo, sem penalizar.
- を, ぢ e づ não aparecem em "ouvir"; ぢ e づ também não no reverso (som ambíguo).
- **Palavras:** as de `KanaData.words`, com ー permitido e sem ゃゅょ/っ pequenos. Mostrar o significado depois.
- **Ligar pares: fora.** Os últimos pares saem por eliminação e exige tela própria.

## 4. Agendamento

| Caixa | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|
| Volta em | 10 min | 1 d | 3 d | 7 d | 16 d | 35 d |

- **Acerto** digitando um item vencido: +1 caixa. **Erro:** caixas 1–3 → 1; 4–6 → desce 2. Só a primeira tentativa na sessão move caixa.
- **Reaparição:** o erro volta após 4 itens e de novo após 9, até 2 acertos seguidos; máximo de 4 reaparições por kana.
- **Níveis:** Novo (0), Aprendendo (1–2), Bom (3), **Dominado (≥4)**. Do zero, isso exige 3 acertos espaçados (10 min, 1 d, 3 d). Quem veio do nivelamento precisa do teste mais 1 acerto espaçado.
- **Atraso:** não derruba caixa; mais antigos primeiro.
- **Sessão:** alvo de 20 perguntas, teto de 30 sem contar reaparições. Até 20 vencidos; com lote novo, até 10.
- **Lote novo entra se:** ≤10 vencidos, ≥80% dos já apresentados na caixa ≥2, ≥70% de acerto nas últimas 20 digitações (ignorar com menos de 20) e até **10 novos/dia**.
- **Confusão:** erro cuja resposta é o som de outro kana do mesmo silabário grava (mostrado, respondido, data). Com ≥2 em 7 dias, em qualquer direção, entra um contraste: 2 de cada, em ordem sorteada. 4/4 limpa o par. Um bloco por sessão.

**Ordem dos lotes**
- Hiragana: あ, か, さ, た, な, は, ま, や, ら, わをん; depois が, ざ, だ, ば, ぱ ("mesma letra + dois tracinhos").
- Katakana, com ≥80% do hiragana (57 de 71) na caixa ≥3: ア, カ, サスセ, タチテト, ナ, ハ, マ, ヤ, ラ, **ワヲシン**, **ツソ**; depois dakuten.

**Onde as pesquisas divergem**

| Tema | Escolha | Motivo |
|---|---|---|
| 5 ou 6 caixas | 6 | O intervalo de 35 dias confirma retenção |
| Domínio | Digitar + caixa ≥4 | Une as duas; "90% nas últimas 5" é redundante, pois errar derruba a caixa |
| Abrir lote | Caixa ≥2, não ≥3 | ≥3 trava em 1 lote/dia; vencidos e teto já freiam |
| シツソン | No fim, em dois lotes | シ/ン sobem, ツ/ソ descem: ensina a regra do traço |
| Resposta >4 s | Ignorar | Mede digitação, não memória |

**Gate:** continua igual, com uma ligação: errar kana↔romaji de um kana já apresentado faz ele vencer agora. Acertar não sobe caixa. A pontuação antiga (0–5) segue só no gate; **o quadro passa a usar as caixas e recomeça do zero**, recuperável pelo nivelamento. Avisar isso na primeira abertura.

## 5. Feedback

**Acerto:** "Certo", forma padrão e som; avança sozinho em 0,8 s.

**Erro, três partes numa tela, com som:**
1. **O certo:** "ぬ = nu"
2. **O porquê:** "Você digitou me, que é o som de め."
3. **Lado a lado:** ぬ e め grandes, seus sons e a diferença: "ぬ termina em laço; め fica aberto."

Se a resposta não for som de nenhum kana, a parte 3 vira o mnemônico. Erro digitado: **digitar o certo uma vez** para continuar. Erro de escolha: **Continuar**.

O mnemônico aparece na apresentação e no erro; nas perguntas, não há dica.

| Vogal | Mnemônico |
|---|---|
| あ a | O laço de baixo parece um "a" manuscrito, com uma cruz em cima. |
| い i | Dois tracinhos lado a lado, como dois "i" sem pingo. |
| う u | Um "u" tombado, com um tracinho em cima. |
| え e | Um "z" com pingo, saindo correndo: "Ê, me espera!" |
| お o | Parece あ, mas com um pingo solto à direita: "Ó o pingo!" |

| Par | Diferença |
|---|---|
| あ/お | お tem o pingo solto no alto à direita; あ não. |
| ぬ/め | ぬ termina em laço (nu, de "nó"); め fica aberto (me é "olho" em japonês). |
| ね/れ/わ | ね termina em laço, o rabo do gato (neko); れ joga a ponta para fora; わ fecha para dentro. |
| る/ろ | る enrola a ponta; ろ fica solto. |
| さ/ち | ち parece um 5; さ é o 5 espelhado. |
| き/さ | き tem dois traços horizontais; さ, um. |
| は/ほ | は tem um traço horizontal à direita; ほ, dois. |
| い/り | い: o traço esquerdo é maior; り: o direito. |
| シ/ツ | シ: o traço longo sobe; ツ: desce. |
| ソ/ン | ソ: o traço longo desce; ン: sobe. |
| ク/ケ/タ | ク é vazio; タ tem um traço dentro; ケ tem um horizontal que passa para fora. |

Sem mnemônico: `KanaData.tip` ou nada. Textos em PT e EN, como hoje.

## 6. Telas

1. **Início** (`HomeActivity`): título + engrenagem; aviso do serviço; cartão **Estudar agora**; cartão de progresso ("34 de 142 dominados" e barras); quadro colorido por caixa; linha **Fazer teste de nivelamento**.
2. **Boas-vindas:** duas `SettingRow` agrupadas (FIRST/LAST) e o aviso do quadro.
3. **Sessão:** fechar, barra de progresso e conteúdo que troca entre apresentação, escolha, digitação e erro. Digitação: letra grande, campo focado, sem autocorreção, Enter confirma; nada pode ficar coberto pelo teclado.
4. **Nivelamento:** a tela de digitação, sem correção detalhada, com "Parar aqui".
5. **Resumo:** número grande e cartões "Subiram", "Voltam logo", "Próxima revisão".

**Visual:** reutilizar `SettingCard`, `SettingRow`, `SectionHeader`, `LargeTitle`, `BannerCard` e o estilo do gate; cores dinâmicas, claro/escuro, paisagem. Sem mascote, confete ou cor fixa. Certo/errado sempre com texto, não só cor. "Não posso ouvir agora" troca o áudio por reverso até o fim da sessão; sem voz japonesa, o exercício 4 some.

## 7. Fora da v1

Traçado e animação; ゃゅょ e っ; ligar pares; ditado digitado; velocidade; dificuldade adaptativa; ofensiva, metas, XP e notificações; detalhes ao tocar no quadro; escolha manual de lote; estatísticas; gate limitado aos kana já apresentados (**primeiro candidato à v2**).

**Três frentes paralelas:** (A) agendamento, estado e montagem da sessão; (B) conteúdo e feedback; (C) telas.

**Pronto quando:** nenhum kana chega a Dominado sem digitação espaçada; fechar o app no meio não perde respostas; tudo funciona offline e sem voz.
