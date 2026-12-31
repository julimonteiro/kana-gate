package dev.jcmonteiro.kanagate.ui.learn

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.learn.StudySummary
import dev.jcmonteiro.kanagate.ui.theme.CardPosition
import dev.jcmonteiro.kanagate.ui.theme.SettingRow

/** Fim da sessão: acertos de primeira, o que mudou e quando voltar. */
@Composable
fun SummaryScreen(summary: StudySummary, onAgain: () -> Unit, onClose: () -> Unit) {
    // Espaço que não quebra: a letra e o som ficam sempre na mesma linha.
    val rows = buildList {
        fun kana(title: Int, list: List<Kana>) { if (list.isNotEmpty()) add(title to list.joinToString(" · ") { "${it.char}\u00A0${it.romaji}" }) }
        kana(R.string.summary_promoted, summary.promoted)
        kana(R.string.summary_introduced, summary.introduced)
        kana(R.string.summary_coming_back, summary.comingBack)
        summary.nextDueAt?.let { add(R.string.summary_next to nextReviewText(it)) }
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            if (summary.questions > 0) {
                Text(
                    stringResource(R.string.summary_score, summary.firstTryRight, summary.questions),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp),
                )
            }
            Text(
                stringResource(if (summary.questions > 0) R.string.summary_first_try else R.string.summary_empty),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            )
            rows.forEachIndexed { i, (title, body) ->
                val position = when {
                    rows.size == 1 -> CardPosition.ONLY
                    i == 0 -> CardPosition.FIRST
                    i == rows.lastIndex -> CardPosition.LAST
                    else -> CardPosition.MIDDLE
                }
                SettingRow(stringResource(title), subtitle = body, position = position)
            }
        }
        Column(Modifier.padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 16.dp)) {
            MainButton(stringResource(R.string.summary_finish), Modifier.fillMaxWidth(), onClick = onClose)
            if (summary.canContinue) {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = onAgain, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.summary_again), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
