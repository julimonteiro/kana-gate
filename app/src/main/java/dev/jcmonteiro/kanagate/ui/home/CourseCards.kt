package dev.jcmonteiro.kanagate.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.learn.CourseOverview
import dev.jcmonteiro.kanagate.learn.Mastery
import dev.jcmonteiro.kanagate.ui.learn.nextReviewText

/** A ação principal do app: o que há para estudar agora ou, em dia, quando volta. */
@Composable
fun StudyCard(overview: CourseOverview, onStudy: () -> Unit, onFree: () -> Unit) {
    val on = MaterialTheme.colorScheme.onPrimaryContainer
    val content = listOfNotNull(
        overview.reviews.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.study_reviews, it, it) },
        overview.fresh.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.study_new, it, it) },
    )
    val next = overview.nextDueAt
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                if (content.isNotEmpty()) content.joinToString(" + ") else stringResource(R.string.study_up_to_date),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = on,
            )
            if (content.isNotEmpty()) {
                Text(stringResource(R.string.study_duration), style = MaterialTheme.typography.bodyMedium, color = on)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onStudy, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.study_now), style = MaterialTheme.typography.titleMedium)
                }
            } else {
                if (next != null) {
                    Text(stringResource(R.string.study_next_review, nextReviewText(next)), style = MaterialTheme.typography.bodyMedium, color = on)
                }
                // Treino livre só repete kana já apresentados.
                if (overview.mastery.values.any { it != Mastery.NEW }) {
                    Spacer(Modifier.height(16.dp))
                    FilledTonalButton(onClick = onFree, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.study_free), style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        stringResource(R.string.study_free_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = on,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}
