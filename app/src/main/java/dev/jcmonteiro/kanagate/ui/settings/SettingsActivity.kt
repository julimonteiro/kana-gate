package dev.jcmonteiro.kanagate.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.data.JsonProgressStore
import dev.jcmonteiro.kanagate.data.JsonSettingsStore
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.data.SharedPreferencesKeyValueStore
import dev.jcmonteiro.kanagate.gate.Essentials

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val kv = SharedPreferencesKeyValueStore(this)
        val settingsStore = JsonSettingsStore(kv)
        val progressStore = JsonProgressStore(kv)
        setContent {
            val dark = isSystemInDarkTheme()
            val colors = when {
                Build.VERSION.SDK_INT >= 31 ->
                    if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
                dark -> darkColorScheme()
                else -> lightColorScheme()
            }
            MaterialTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize()) {
                    SettingsScreen(settingsStore, progressStore)
                }
            }
        }
    }
}

private fun isServiceEnabled(context: Context): Boolean {
    val enabled = AndroidSettings.Secure.getString(
        context.contentResolver, AndroidSettings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false
    return enabled.split(':').any {
        ComponentName.unflattenFromString(it)?.packageName == context.packageName
    }
}

private fun loadLaunchable(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0).map {
        AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString())
    }
}

@Composable
private fun SettingsScreen(
    settingsStore: JsonSettingsStore,
    progressStore: JsonProgressStore,
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(settingsStore.load()) }
    fun update(new: dev.jcmonteiro.kanagate.data.Settings) {
        settings = new
        settingsStore.save(new)
    }

    var serviceOn by remember { mutableStateOf(isServiceEnabled(context)) }
    var stats by remember { mutableStateOf(progressStore.stats()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                serviceOn = isServiceEnabled(context)
                stats = progressStore.stats()
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    var showPicker by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineLarge)

        Card(
            Modifier
                .fillMaxWidth()
                .clickable {
                    context.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS))
                },
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    stringResource(if (serviceOn) R.string.service_on else R.string.service_off),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(R.string.service_hint), style = MaterialTheme.typography.bodyMedium)
            }
        }

        Card(Modifier.fillMaxWidth().clickable { showPicker = true }) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.apps_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (settings.apps.isEmpty()) stringResource(R.string.apps_none)
                    else stringResource(R.string.apps_count, settings.apps.size),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Column {
            Text(
                stringResource(R.string.grace_title, settings.graceMinutes),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(stringResource(R.string.grace_hint), style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = settings.graceMinutes.toFloat(),
                onValueChange = { update(settings.copy(graceMinutes = it.toInt())) },
                valueRange = 0f..60f,
            )
        }

        Column {
            Text(stringResource(R.string.script_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScriptMode.values().forEach { mode ->
                    FilterChip(
                        selected = settings.scriptMode == mode,
                        onClick = { update(settings.copy(scriptMode = mode)) },
                        label = {
                            Text(
                                stringResource(
                                    when (mode) {
                                        ScriptMode.HIRAGANA -> R.string.script_hiragana
                                        ScriptMode.KATAKANA -> R.string.script_katakana
                                        ScriptMode.MIX -> R.string.script_mix
                                    },
                                ),
                            )
                        },
                    )
                }
            }
        }

        SwitchRow(stringResource(R.string.skip_title), settings.skipEnabled) {
            update(settings.copy(skipEnabled = it))
        }
        if (settings.skipEnabled) {
            Column {
                Text(
                    stringResource(
                        R.string.skip_limit_title,
                        if (settings.skipDailyLimit == 0) stringResource(R.string.skip_limit_none)
                        else settings.skipDailyLimit.toString(),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Slider(
                    value = settings.skipDailyLimit.toFloat(),
                    onValueChange = { update(settings.copy(skipDailyLimit = it.toInt())) },
                    valueRange = 0f..20f,
                    steps = 19,
                )
            }
        }

        SwitchRow(stringResource(R.string.new_word_title), settings.newWordFirst) {
            update(settings.copy(newWordFirst = it))
        }

        Text(
            stringResource(R.string.stats_line, stats.mastered, stats.seenWords),
            style = MaterialTheme.typography.bodyLarge,
        )
    }

    if (showPicker) {
        AppPickerDialog(
            selected = settings.apps,
            onToggle = { pkg ->
                update(
                    settings.copy(
                        apps = if (pkg in settings.apps) settings.apps - pkg else settings.apps + pkg,
                    ),
                )
            },
            onClose = { showPicker = false },
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AppPickerDialog(selected: Set<String>, onToggle: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val (_, never) = Essentials.resolve(context.packageManager, context.packageName)
        apps = filterPickable(loadLaunchable(context), never, context.packageName)
    }
    val shown = apps.filter { it.label.contains(query, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
        title = { Text(stringResource(R.string.apps_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.apps_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(shown, key = { it.pkg }) { app ->
                        val icon = remember(app.pkg) {
                            runCatching {
                                context.packageManager.getApplicationIcon(app.pkg).toBitmap(96, 96).asImageBitmap()
                            }.getOrNull()
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(app.pkg) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (icon != null) {
                                Image(icon, contentDescription = null, modifier = Modifier.size(36.dp))
                            } else {
                                Spacer(Modifier.size(36.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, Modifier.weight(1f))
                            Checkbox(checked = app.pkg in selected, onCheckedChange = { onToggle(app.pkg) })
                        }
                    }
                }
            }
        },
    )
}
