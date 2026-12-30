package dev.jcmonteiro.kanagate.ui.home

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.data.JsonProgressStore
import dev.jcmonteiro.kanagate.data.SharedPreferencesKeyValueStore
import dev.jcmonteiro.kanagate.progress.Cell
import dev.jcmonteiro.kanagate.progress.Level
import dev.jcmonteiro.kanagate.progress.ProgressTables
import dev.jcmonteiro.kanagate.ui.settings.SettingsActivity
import dev.jcmonteiro.kanagate.ui.theme.BannerCard
import dev.jcmonteiro.kanagate.ui.theme.CardPosition
import dev.jcmonteiro.kanagate.ui.theme.SettingCard
import dev.jcmonteiro.kanagate.ui.theme.KanaGateTheme
import dev.jcmonteiro.kanagate.ui.theme.SectionHeader

/** Tela inicial: o quadro de kana com o progresso de cada letra. A engrenagem abre as configurações. */
class HomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val progress = JsonProgressStore(SharedPreferencesKeyValueStore(this))
        setContent {
            KanaGateTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeScreen(progress) { startActivity(Intent(this, SettingsActivity::class.java)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(progress: JsonProgressStore, onSettings: () -> Unit) {
    val context = LocalContext.current
    var version by remember { mutableStateOf(0) }
    var serviceOn by remember { mutableStateOf(isServiceEnabled(context)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                version++
                serviceOn = isServiceEnabled(context)
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    var script by remember { mutableStateOf(Script.HIRAGANA) }
    val overview = remember(version) { ProgressTables.overview(progress) }
    val table = remember(version, script) { ProgressTables.build(script, progress) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 40.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(R.string.home_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
            }
        }

        if (!serviceOn) {
            BannerCard(
                stringResource(R.string.service_banner_title),
                stringResource(R.string.service_banner_body),
                onClick = { context.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS)) },
            )
        }

        SettingCard(CardPosition.ONLY) { Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                stringResource(R.string.home_mastered, overview.mastered, overview.total),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(12.dp))
            ScriptBar(stringResource(R.string.script_hiragana), overview.hiraganaMastered, overview.perScriptTotal)
            Spacer(Modifier.height(8.dp))
            ScriptBar(stringResource(R.string.script_katakana), overview.katakanaMastered, overview.perScriptTotal)
        } }

        SectionHeader(stringResource(R.string.home_chart))
        SettingCard(CardPosition.ONLY) { Column(Modifier.padding(horizontal = 12.dp, vertical = 16.dp)) {
            val scripts = listOf(Script.HIRAGANA, Script.KATAKANA)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                scripts.forEachIndexed { i, s ->
                    SegmentedButton(
                        selected = script == s,
                        onClick = { script = s },
                        shape = SegmentedButtonDefaults.itemShape(i, scripts.size),
                    ) { Text(stringResource(if (s == Script.HIRAGANA) R.string.script_hiragana else R.string.script_katakana)) }
                }
            }
            Spacer(Modifier.height(16.dp))
            table.rows.forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(20.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    row.cells.forEach { cell ->
                        Box(Modifier.weight(1f).padding(horizontal = 3.dp)) { if (cell != null) KanaTile(cell) else Spacer(Modifier.aspectRatio(0.9f)) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Legend()
        } }
    }
}

@Composable
private fun ScriptBar(label: String, value: Int, total: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(88.dp))
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else value.toFloat() / total },
            modifier = Modifier.weight(1f).height(8.dp),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Text("$value/$total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun levelColors(level: Level): Pair<Color, Color> = with(MaterialTheme.colorScheme) {
    when (level) {
        Level.NEW -> surfaceContainerHigh to onSurfaceVariant
        Level.LEARNING -> tertiaryContainer to onTertiaryContainer
        Level.GOOD -> secondaryContainer to onSecondaryContainer
        Level.MASTERED -> primary to onPrimary
    }
}

@Composable
private fun KanaTile(cell: Cell) {
    val (bg, fg) = levelColors(cell.level)
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), color = bg, modifier = Modifier.fillMaxWidth().aspectRatio(0.9f)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(cell.kana.char, color = fg, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            Text(cell.kana.romaji, color = fg.copy(alpha = 0.75f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun Legend() {
    val items = listOf(
        Level.NEW to R.string.level_new, Level.LEARNING to R.string.level_learning,
        Level.GOOD to R.string.level_good, Level.MASTERED to R.string.level_mastered,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        items.forEach { (level, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = MaterialTheme.shapes.extraSmall, color = levelColors(level).first, modifier = Modifier.size(14.dp)) {}
                Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

private fun isServiceEnabled(context: Context): Boolean = dev.jcmonteiro.kanagate.service.ServiceList.contains(
    AndroidSettings.Secure.getString(context.contentResolver, AndroidSettings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
    context.packageName,
)
