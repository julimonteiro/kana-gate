package dev.jcmonteiro.kanagate.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.ui.theme.CardPosition
import dev.jcmonteiro.kanagate.ui.theme.SettingRow

/** Primeira abertura do curso. Quem já tinha pontos ([hasLegacy]) não "começa do zero": continua. */
@Composable
fun WelcomeCard(hasLegacy: Boolean, onZero: () -> Unit, onPlacement: () -> Unit) {
    Column {
        Text(
            stringResource(R.string.welcome_question),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = if (hasLegacy) 12.dp else 4.dp),
        )
        if (!hasLegacy) {
            Text(
                stringResource(R.string.welcome_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            )
        }
        SettingRow(
            stringResource(if (hasLegacy) R.string.welcome_resume else R.string.welcome_zero),
            subtitle = stringResource(if (hasLegacy) R.string.welcome_resume_hint else R.string.welcome_zero_hint),
            onClick = onZero,
            position = CardPosition.FIRST,
        )
        SettingRow(
            stringResource(R.string.welcome_placement),
            subtitle = stringResource(R.string.welcome_placement_hint),
            onClick = onPlacement,
            position = CardPosition.LAST,
        )
        if (hasLegacy) {
            Text(
                stringResource(R.string.welcome_legacy),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            )
        }
    }
}
