package dev.jcmonteiro.kanagate.ui.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.learn.CourseOverview
import dev.jcmonteiro.kanagate.learn.StudySummary
import dev.jcmonteiro.kanagate.ui.theme.CardPosition
import dev.jcmonteiro.kanagate.ui.theme.SettingCard
import dev.jcmonteiro.kanagate.ui.theme.SettingRow

/** Fim da sessão: acertos de primeira, o que mudou de verdade, o total até aqui e quando voltar. */
@Composable
fun SummaryScreen(summary: StudySummary, overview: CourseOverview, onAgain: () -> Unit, onClose: () -> Unit) {
    val rows = buildList<@Composable (CardPosition) -> Unit> {
        fun kana(title: Int, list: List<Kana>, hint: Int? = null) {
            if (list.isNotEmpty()) add { KanaGroup(stringResource(title), list, hint?.let { id -> stringResource(id) }, it) }
        }
        kana(R.string.summary_introduced, summary.introduced)
        kana(R.string.summary_promoted, summary.promoted)
        kana(R.string.summary_coming_back, summary.comingBack, R.string.summary_mistakes_hint)
        add {
            SettingRow(
                stringResource(R.string.summary_total),
                subtitle = stringResource(R.string.summary_total_value, overview.mastered, overview.perScript * 2),
                position = it,
            )
        }
        summary.nextDueAt?.let { next -> add { SettingRow(stringResource(R.string.summary_next), subtitle = nextReviewText(next), position = it) } }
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
            rows.forEachIndexed { i, row ->
                row(
                    when {
                        rows.size == 1 -> CardPosition.ONLY
                        i == 0 -> CardPosition.FIRST
                        i == rows.lastIndex -> CardPosition.LAST
                        else -> CardPosition.MIDDLE
                    },
                )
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

/** Os kana em tamanho de leitura, cada um com o som embaixo: o resumo também é uma última olhada. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KanaGroup(title: String, kana: List<Kana>, hint: String?, position: CardPosition) = SettingCard(position) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            kana.forEach {
                Column(Modifier.widthIn(min = 44.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(it.char, style = MaterialTheme.typography.headlineMedium)
                    Text(it.romaji, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
