package dev.jcmonteiro.kanagate.ui.gate

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Lang
import dev.jcmonteiro.kanagate.content.Word
import dev.jcmonteiro.kanagate.gate.GateSession
import dev.jcmonteiro.kanagate.gate.GateState
import dev.jcmonteiro.kanagate.quiz.Explanation
import dev.jcmonteiro.kanagate.quiz.Question
import dev.jcmonteiro.kanagate.quiz.QuestionKind
import dev.jcmonteiro.kanagate.ui.theme.KanaGateTheme

/** Tela do quiz. [speak] é nulo quando o aparelho não tem voz japonesa; [appLabel] é o app que será aberto. */
@Composable
fun GateApp(session: GateSession, lang: Lang, appLabel: String?, speak: ((String) -> Unit)? = null) {
    KanaGateTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val state by session.state.collectAsState()
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (appLabel != null) stringResource(R.string.gate_for_app, appLabel)
                        else stringResource(R.string.gate_before_open),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (session.canSkip) {
                        TextButton(onClick = { session.skip() }) { Text(stringResource(R.string.gate_skip)) }
                    }
                }
                Crossfade(targetState = state, modifier = Modifier.weight(1f).fillMaxWidth(), label = "gate") { s ->
                    when (s) {
                        is GateState.Intro -> IntroCard(s.word, lang, speak) { session.startQuestion() }
                        is GateState.Asking -> QuestionCard(s.question) { session.answer(it) }
                        is GateState.Wrong -> ExplanationCard(s.explanation) { session.continueAfterWrong() }
                        GateState.Idle, GateState.Passed -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun BigCard(container: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = container, modifier = modifier.fillMaxWidth()) { content() }
}

@Composable
private fun BottomButton(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text(text, style = MaterialTheme.typography.titleMedium) }
}

@Composable
fun IntroCard(word: Word, lang: Lang, speak: ((String) -> Unit)?, onStart: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
        BigCard(MaterialTheme.colorScheme.surfaceContainer, Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    stringResource(R.string.gate_word_of_day),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(20.dp))
                Text(word.text, fontSize = 60.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(word.romaji, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.gate_meaning) + " " + word.meaning(lang),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                if (speak != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { speak(word.text) }) { Text(stringResource(R.string.gate_listen)) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        BottomButton(stringResource(R.string.gate_start), onStart)
    }
}

@Composable
fun QuestionCard(question: Question, onPick: (Int) -> Unit) {
    val label = when (question.kind) {
        QuestionKind.KANA_TO_ROMAJI -> R.string.gate_q_kana_to_romaji
        QuestionKind.ROMAJI_TO_KANA -> R.string.gate_q_romaji_to_kana
        QuestionKind.HIRA_TO_KATA -> R.string.gate_q_hira_to_kata
        QuestionKind.WORD_READING -> R.string.gate_q_word_reading
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
        BigCard(MaterialTheme.colorScheme.surfaceContainer, Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(label), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Text(
                    question.prompt,
                    fontSize = if (question.prompt.length <= 2) 112.sp else 60.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        val indexed = question.options.withIndex().toList()
        if (question.options.all { it.length <= 6 }) {
            indexed.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (i, text) -> OptionTile(text, 88.dp, Modifier.weight(1f)) { onPick(i) } }
                }
            }
        } else {
            indexed.forEach { (i, text) ->
                OptionTile(text, 64.dp, Modifier.fillMaxWidth().padding(bottom = 12.dp)) { onPick(i) }
            }
        }
    }
}

@Composable
private fun OptionTile(text: String, height: Dp, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.height(height),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
fun ExplanationCard(explanation: Explanation, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.gate_wrong_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
            )
            BigCard(MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.padding(20.dp)) {
                    Text(stringResource(R.string.gate_right), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(explanation.correct, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            ExplanationBlock(stringResource(R.string.gate_how), explanation.how)
            ExplanationBlock(stringResource(R.string.gate_why_not), explanation.whyNot)
            explanation.tip?.let { tip ->
                Spacer(Modifier.height(8.dp))
                BigCard(MaterialTheme.colorScheme.tertiaryContainer) {
                    Column(Modifier.padding(20.dp)) {
                        Text(stringResource(R.string.gate_tip), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(Modifier.height(4.dp))
                        Text(tip, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        BottomButton(stringResource(R.string.gate_next_quiz), onNext)
    }
}

@Composable
private fun ExplanationBlock(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.weight(1f).padding(start = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge)
    }
}
