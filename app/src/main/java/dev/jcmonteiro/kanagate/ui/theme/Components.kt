package dev.jcmonteiro.kanagate.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Título grande e em negrito, como nas telas do sistema. */
@Composable
fun LargeTitle(text: String, top: Dp = 56.dp) {
    Text(
        text,
        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = top, bottom = 24.dp).semantics { heading() },
    )
}

/** Cabeçalho de seção: texto pequeno e cinza com uma linha que segue até a borda. */
@Composable
fun SectionHeader(text: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** Posição de um cartão num grupo: pontas bem arredondadas, miolo quase reto, como nas configurações do sistema. */
enum class CardPosition { ONLY, FIRST, MIDDLE, LAST }

private fun cardShape(position: CardPosition): RoundedCornerShape {
    val big = CornerSize(28.dp)
    val small = CornerSize(6.dp)
    return when (position) {
        CardPosition.ONLY -> RoundedCornerShape(big)
        CardPosition.FIRST -> RoundedCornerShape(big, big, small, small)
        CardPosition.MIDDLE -> RoundedCornerShape(small)
        CardPosition.LAST -> RoundedCornerShape(small, small, big, big)
    }
}

/** Cartão de grupo: fundo em "surface container", 2dp de espaço entre os vizinhos. */
@Composable
fun SettingCard(
    position: CardPosition = CardPosition.ONLY,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable () -> Unit,
) {
    val gap: Dp = 2.dp
    Surface(
        shape = cardShape(position),
        color = container,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp, end = 16.dp,
                top = if (position == CardPosition.FIRST || position == CardPosition.ONLY) 4.dp else gap / 2,
                bottom = if (position == CardPosition.LAST || position == CardPosition.ONLY) 4.dp else gap / 2,
            ),
        content = content,
    )
}

/** Item de lista dentro de um cartão: título, subtítulo opcional e algo à direita (uma seta, se só abre outra tela). */
@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    position: CardPosition = CardPosition.ONLY,
    action: Modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    trailing: (@Composable () -> Unit)? = if (onClick != null) { { RowArrow() } } else null,
) = SettingCard(position) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(action)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(16.dp))
            trailing()
        }
    }
}

@Composable
private fun RowArrow() {
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A linha inteira é a chave: um só alvo de toque e um só item para o leitor de tela. */
@Composable
fun SwitchRow(title: String, checked: Boolean, position: CardPosition = CardPosition.ONLY, onChange: (Boolean) -> Unit) {
    SettingRow(
        title,
        position = position,
        action = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                thumbContent = if (checked) {
                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(2.dp)) }
                } else {
                    { Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.padding(2.dp)) }
                },
            )
        },
    )
}

/** Aviso em cartão arredondado, no estilo "Finish setting up your device". */
@Composable
fun BannerCard(title: String, body: String, onClick: () -> Unit) {
    val on = MaterialTheme.colorScheme.onSecondaryContainer
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = on)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.8f))
        }
    }
}
