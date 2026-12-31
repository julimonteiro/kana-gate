package dev.jcmonteiro.kanagate.ui.learn

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.ui.theme.CardPosition
import dev.jcmonteiro.kanagate.ui.theme.SettingCard
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/** O dia de estudo vira às 4h, como no agendador. */
private fun studyToday(): LocalDate = LocalDateTime.now().minusHours(4).toLocalDate()

/**
 * Meta diária: barra de progresso e, se [week] vier, os últimos 7 dias. Só conta o que foi feito:
 * dia vazio é apenas um círculo vazio, sem perda nem culpa.
 */
@Composable
fun GoalCard(done: Int, target: Int, week: List<Int>? = null, position: CardPosition = CardPosition.ONLY) {
    val reached = done >= target
    val fraction by animateFloatAsState(minOf(1f, done / target.toFloat()), tween(600), label = "goal")
    val colors = MaterialTheme.colorScheme
    SettingCard(position, container = if (reached) colors.primaryContainer else colors.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.goal_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f),
                )
                if (reached) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.primary)
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(10.dp),
                trackColor = if (reached) colors.surface.copy(alpha = 0.5f) else colors.surfaceContainerHighest,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Text(
                if (reached) stringResource(R.string.goal_reached)
                else stringResource(R.string.goal_progress, done, target) + " · " + stringResource(R.string.goal_to_go, target - done),
                style = MaterialTheme.typography.bodyMedium,
                color = if (reached) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (week != null) WeekDots(week)
        }
    }
}

@Composable
private fun WeekDots(week: List<Int>) {
    val today = studyToday()
    val description = stringResource(R.string.goal_week_desc)
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp).semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        week.forEachIndexed { i, count ->
            val day = today.minusDays((6 - i).toLong())
            val isToday = i == 6
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = if (isToday) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.size(28.dp),
                ) {
                    if (count > 0) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text(
                    day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
