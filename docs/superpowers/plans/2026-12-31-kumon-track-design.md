# Trilho Kumon — design curto

**Pedido do usuário (2026-12-31):** levar em conta o método do Kumon e o que ele já viu (folhas 2A 1–65 e 3A 191–200)
para reforçar o aprendizado; incluir também as próximas linhas de katakana.
Fonte do conteúdo: `docs/superpowers/research/2026-12-31-kumon-video.md`.

## Decisões (minhas, sujeitas a correção)
- **Trilho separado** (`kumon/`), com estado próprio (chave `kumon`), sem mexer no curso de kana existente.
  Motivo: o curso trabalha com sílabas soltas; o Kumon trabalha com PALAVRAS e frases. Misturar quebraria o contrato.
- **Vocabulário em unidades** na ordem das folhas (U1–U7 = o que ele viu, `fromKumon = true`).
  U8–U11 (linhas タ/ナ/ハ/マ/ヤ/ラ/ワ) são **composição minha**, não conteúdo do Kumon (`fromKumon = false`);
  a tela diz isso. Quando ele ver as folhas reais, basta ajustar `KumonDeck`.
- **Semente:** na primeira abertura, as palavras vistas (U1–U7) entram como "já vistas" (caixa 2, revisão amanhã),
  não como dominadas.
- **Exercícios** (espelham as folhas): FIND (figura/significado → escolher a palavra em katakana),
  READ (katakana → digitar a leitura, aceita romaji; o Kumon pede hiragana), SENTENCE (frase com lacuna e tradução → escolher a palavra).
  Palavra nova: cartão de apresentação antes da primeira pergunta.
- **Agendador:** mesmas caixas e intervalos do curso (`LearnConfig`), dia que vira às 04:00. Erro: caixa 1 (ou -2 se ≥4) e reaparece 1 vez na sessão.
- **Meta diária:** cada primeira tentativa conta na mesma meta.
- Não faz: escrita à mão, áudio das palavras, hiragana das folhas 3A (já coberto pelo curso de kana).
