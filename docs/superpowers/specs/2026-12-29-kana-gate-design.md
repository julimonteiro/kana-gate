# Kana Gate: quiz de kana antes de abrir apps escolhidos

Data: 2026-12-29. Estado: aguardando aprovação.

## Intenção e por quê

Julio quer estudar kana todos os dias e não estuda por vontade própria. A ideia é transformar
os momentos de distração em estudo: quando ele abre um app que escolheu (rede social,
vídeo, etc.), um quiz de kana aparece na frente, e o app só fica disponível depois de um
acerto. Nas palavras dele, "me ganha pela insistência".

## Objetivos

1. **Detectar a abertura de apps de uma lista** que o usuário escolhe, e cobrir o app com o
   quiz antes de ele poder ser usado.
2. **Só libera se acertar.** Errou: mostra a explicação e apresenta outro quiz, até acertar.
3. **Primeiro quiz do dia: uma palavra nova** (hiragana, katakana ou mistura). Mostra a
   palavra com leitura e significado e pergunta sobre ela. Os quizzes seguintes do dia
   treinam fixação, priorizando os kana em que ele mais erra.
4. **Todo erro tem explicação bonita**, com três partes: qual era a resposta certa; como ela
   se forma ou se lê; e por que a opção marcada não serve (o que ela realmente é, e a dica
   de confusão quando existir, como シ e ツ).
5. **Parece nativo do celular:** Material 3, segue tema claro/escuro e cores do sistema,
   fonte do sistema, componentes padrão do Android. O visual será ajustado olhando capturas
   do aparelho real (Motorola edge 70 fusion, Android 16, 1272x2772, tema escuro).
6. **Customizável, com padrões que funcionam sem configurar.**
7. **Atualizar sem perder progresso e sem transferir APK à mão.** Pontuação por kana,
   palavras já vistas e configurações sobrevivem a toda atualização. As atualizações chegam
   pelo Obtainium, que já está no celular, acompanhando os releases de um repositório no
   GitHub. (Requisito acrescentado pelo Julio depois da primeira aprovação.)

## Padrões e o que se pode customizar

| Opção | Padrão |
|---|---|
| Apps que disparam o quiz | lista vazia, escolhida entre os apps instalados |
| Tempo liberado depois de acertar | enquanto estiver no app, mais 5 minutos se voltar a ele |
| Alfabeto | mistura de hiragana e katakana |
| Botão **Pular** | **ligado** (abre o app sem responder) |
| Palavra nova no primeiro quiz do dia | ligada |
| Apps essenciais (Telefone, Configurações, launcher, emergência) | nunca disparam o quiz, não configurável |

## Não objetivos

- Sem WebView. Tudo em telas nativas.
- Não é o Kana diário inteiro: sem lições, trilha, áudios de mangá nem compartilhamento.
- Sem kanji, sem contas, sem sincronização, sem internet.
- Sem Play Store e sem atualizador dentro do app: quem atualiza é o Obtainium. Nos testes,
  o Mac instala pelo adb.
- Sem exportar/importar progresso na primeira versão. Desinstalar o app apaga o progresso;
  atualizar por cima não.

## Anti-objetivos (falha mesmo que "funcione")

- **Trancar o usuário fora do celular.** Por isso os essenciais são isentos, o Pular vem
  ligado por padrão, e, se o serviço travar ou for desligado, os apps abrem normalmente
  (falha aberta).
- O app de destino aparecer e ser usável antes do quiz cobrir.
- Coletar dados: o app lê apenas o nome do pacote em primeiro plano, guarda tudo no
  aparelho e não tem permissão de internet.

## Restrições

- Android 16 (SDK 36) no aparelho. SDK local do Mac tem plataforma android-34 e
  build-tools 34 e 35, então dá para compilar e instalar por `adb` e testar no celular.
- O Android não deixa um app interceptar a abertura de outro. O caminho é um **serviço de
  acessibilidade**, que o usuário liga uma vez em Configurações. Apps fora de loja podem
  exigir "Permitir configurações restritas" antes disso. Verificar no aparelho.
- Aparelho do Julio tem tela com bloqueio. Para capturas e testes via adb, a tela precisa
  estar destravada.

## Abordagens consideradas

- **A. App novo, nativo (Kotlin + Material 3).** Serviço de acessibilidade e quiz nativos,
  conteúdo do Kana portado para dados do app. Parece nativo e abre rápido. Custa reescrever
  a lógica. **Escolhida pelo Julio.**
- B. Casca nativa com o quiz do Kana em WebView. Reaproveita a lógica, mas o visual não é
  nativo e a WebView demora a abrir, deixando o app visível por um instante.
- C. Bloqueio dentro do Kana diário. Um APK só e atualização pronta, mas mistura propósitos
  e a tela do quiz continua em WebView.

## Decisões do Julio

- Opção A.
- Só uma lista de apps, não todos.
- Só abre se acertar, com novo quiz até acertar.
- Primeiro quiz do dia é palavra nova, os demais são de fixação.
- Explicação em todo erro.
- Parece nativo, com base em capturas do celular.
- Customizável com padrões. O Pular faz parte dos padrões.

## Calls minhas (conferir)

- **Pular:** botão sempre visível por padrão. Opções para desligá-lo e para limitar quantas
  vezes por dia, ambas desligadas por padrão. O Pular não conta como acerto nem erro.
- **Um quiz = uma pergunta** de múltipla escolha (4 opções). A sessão é uma sequência de
  quizzes, não uma prova longa.
- **Tipos de pergunta**, portados do Kana: kana para romaji, romaji para kana, hiragana para
  katakana e leitura de palavra. Escolhidos por fraqueza, usando a pontuação por kana do Kana.
- **"Primeiro do dia"** é o primeiro disparo depois da meia-noite no horário local. A palavra
  nova nunca repete uma já vista.
- **Idioma:** textos em português do Brasil, em arquivos de strings para traduzir depois.
- **Botão de ouvir** com a voz japonesa do sistema, se instalada. Se não houver, some.
- **Projeto novo** em `~/Downloads/kana-gate`, repositório próprio. Este documento está em
  `kana-apk` só por ser onde a conversa começou, e não foi commitado porque o repositório
  `kana` é público.
- **Pacote:** `dev.jcmonteiro.kanagate`, nome "Kana Gate". Trocar é barato.
- **Distribuição:** repositório no GitHub que compila um APK assinado e publica um release
  a cada push na `main`. O Obtainium acompanha esses releases. O Android só aceita
  atualizar por cima se o APK novo tiver a mesma assinatura e o mesmo pacote do instalado,
  então a chave é criada antes do primeiro APK que vai para o celular, e todo APK que vai
  para o aparelho (inclusive os de teste) é assinado com ela. Se a chave se perder ou
  mudar, atualizar exige desinstalar, e o progresso se perde. Criar o repositório
  (público ou privado) e guardar a chave como segredo exigem o seu OK na hora.

## Fica para quem constrói

- **Como cobrir o app:** abrir uma Activity pelo serviço, ou desenhar uma janela de overlay
  de acessibilidade. Testar no aparelho qual cobre mais rápido e sem piscar o app de destino.
- **Formato dos dados:** como guardar kana, palavras, dicas de confusão e pontuação.
- **Algoritmo de escolha** da pergunta e das opções erradas (devem ser confundíveis, não
  aleatórias).
- **Armazenamento** das configurações e do progresso.
- **Visual:** layout fino das telas, ícone e animações, guiados pelas capturas do celular.
- **Critérios de aceite no aparelho:** app de lista abre, quiz cobre; errar mostra a
  explicação e traz outro quiz; acertar libera; Pular funciona; app fora da lista e
  essenciais não são afetados; serviço desligado, tudo abre normal.
