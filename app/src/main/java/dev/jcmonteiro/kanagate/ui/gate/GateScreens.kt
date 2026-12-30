package dev.jcmonteiro.kanagate.ui.gate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Word
import dev.jcmonteiro.kanagate.gate.GateSession
import dev.jcmonteiro.kanagate.gate.GateState
import dev.jcmonteiro.kanagate.quiz.Explanation
import dev.jcmonteiro.kanagate.quiz.Question
import dev.jcmonteiro.kanagate.quiz.QuestionKind
import dev.jcmonteiro.kanagate.ui.theme.KanaGateTheme

/** Tela do quiz. [speak] é nulo quando o aparelho não tem voz japonesa. */
@Composable
fun GateApp(session: GateSession, speak: ((String) -> Unit)? = null) {
    KanaGateTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            val state by session.state.collectAsState()
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.gate_before_open),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (session.canSkip) {
                        TextButton(onClick = { session.skip() }) { Text(stringResource(R.string.gate_skip)) }
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    when (val s = state) {
                        is GateState.Intro -> IntroCard(s.word, speak) { session.startQuestion() }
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
fun IntroCard(word: Word, speak: ((String) -> Unit)?, onStart: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.gate_word_of_day), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(word.text, style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center)
        Text(word.romaji, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.gate_meaning) + " " + word.meaning(dev.jcmonteiro.kanagate.content.Lang.EN),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (speak != null) {
            TextButton(onClick = { speak(word.text) }) { Text(stringResource(R.string.gate_listen)) }
        }
        Spacer(Modifier.height(32.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.gate_start))
        }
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
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Text(question.prompt, style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            question.options.forEachIndexed { i, option ->
                FilledTonalButton(
                    onClick = { onPick(i) },
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                ) { Text(option, style = MaterialTheme.typography.titleLarge) }
            }
        }
    }
}

@Composable
fun ExplanationCard(explanation: Explanation, onNext: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.gate_wrong_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.error)
        ExplanationBlock(stringResource(R.string.gate_right), explanation.correct, MaterialTheme.colorScheme.primaryContainer)
        ExplanationBlock(stringResource(R.string.gate_how), explanation.how, MaterialTheme.colorScheme.secondaryContainer)
        ExplanationBlock(stringResource(R.string.gate_why_not), explanation.whyNot, MaterialTheme.colorScheme.errorContainer)
        explanation.tip?.let { ExplanationBlock(stringResource(R.string.gate_tip), it, MaterialTheme.colorScheme.tertiaryContainer) }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.gate_next_quiz))
        }
    }
}

@Composable
private fun ExplanationBlock(title: String, body: String, container: androidx.compose.ui.graphics.Color) {
    Card(colors = CardDefaults.cardColors(containerColor = container), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
