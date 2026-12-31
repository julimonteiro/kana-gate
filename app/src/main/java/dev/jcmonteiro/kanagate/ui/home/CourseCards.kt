package dev.jcmonteiro.kanagate.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.learn.CourseOverview
import dev.jcmonteiro.kanagate.learn.Mastery
import dev.jcmonteiro.kanagate.ui.learn.nextReviewText

/** A ação principal do app: o que há para estudar agora ou, em dia, quando volta. */
@Composable
fun StudyCard(overview: CourseOverview, preview: List<Kana>, onStudy: () -> Unit, onFree: () -> Unit) {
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
                Text(stringResource(R.string.study_duration, studyMinutes(overview.reviews, overview.fresh)), style = MaterialTheme.typography.bodyMedium, color = on)
                if (preview.isNotEmpty()) KanaPreview(preview, isNew = overview.fresh > 0, color = on)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onStudy, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.study_now), style = MaterialTheme.typography.titleMedium)
                }
            } else {
                if (next != null) {
                    Text(stringResource(R.string.study_next_review, nextReviewText(next)), style = MaterialTheme.typography.bodyLarge, color = on)
                    Text(
                        stringResource(R.string.study_rest_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = on,
                        modifier = Modifier.padding(top = 4.dp),
                    )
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

/** Estimativa honesta para o tamanho da sessão: uns 15 s por revisão e 1 min por kana novo (lição e três perguntas). */
internal fun studyMinutes(reviews: Int, fresh: Int): Int = ((reviews * 15 + fresh * 60 + 59) / 60).coerceAtLeast(1)

/** Algumas letras da próxima sessão, sem o som: já é uma primeira tentativa de lembrar. */
@Composable
private fun KanaPreview(kana: List<Kana>, isNew: Boolean, color: Color) {
    Column(Modifier.padding(top = 16.dp).semantics(mergeDescendants = true) {}) {
        Text(
            stringResource(if (isNew) R.string.study_preview_new else R.string.study_preview),
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            kana.forEach {
                Text(it.char, style = MaterialTheme.typography.headlineLarge, color = color, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}
