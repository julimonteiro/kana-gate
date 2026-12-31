package dev.jcmonteiro.kanagate.ui.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.pluralStringResource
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
    val perfect = summary.questions >= 5 && summary.firstTryRight == summary.questions
    val celebrate = summary.mastered.isNotEmpty() || summary.goalReached || perfect
    val haptics = rememberHaptics()
    LaunchedEffect(Unit) { if (celebrate) haptics.celebrate() }
    val rows = buildList<@Composable (CardPosition) -> Unit> {
        fun kana(title: Int, list: List<Kana>, hint: Int? = null, highlight: Boolean = false) {
            if (list.isNotEmpty()) add {
                KanaGroup(stringResource(title), list, hint?.let { id -> stringResource(id) }, it, highlight)
            }
        }
        kana(R.string.summary_mastered, summary.mastered, R.string.summary_mastered_hint, highlight = true)
        if (summary.goalTarget > 0 && summary.questions > 0) add { GoalCard(summary.goalDone, summary.goalTarget, position = it) }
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
                Box(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp).pop(Unit)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                when {
                                    summary.mastered.isNotEmpty() ->
                                        pluralStringResource(R.plurals.summary_headline_mastered, summary.mastered.size, summary.mastered.size)
                                    summary.goalReached -> stringResource(R.string.goal_reached)
                                    perfect -> stringResource(R.string.summary_headline_perfect)
                                    else -> stringResource(R.string.summary_headline_done)
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            stringResource(R.string.summary_score, summary.firstTryRight, summary.questions),
                            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(top = 8.dp).pop(Unit),
                        )
                    }
                    if (celebrate) {
                        val c = MaterialTheme.colorScheme
                        Burst(Unit, listOf(c.primary, c.tertiary, c.secondary), Modifier.matchParentSize())
                    }
                }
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
private fun KanaGroup(title: String, kana: List<Kana>, hint: String?, position: CardPosition, highlight: Boolean = false) =
    SettingCard(position, container = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer) {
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
