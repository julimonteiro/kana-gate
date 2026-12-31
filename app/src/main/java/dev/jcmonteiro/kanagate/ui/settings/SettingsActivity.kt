package dev.jcmonteiro.kanagate.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.roundToInt
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.data.JsonProgressStore
import dev.jcmonteiro.kanagate.data.JsonSettingsStore
import dev.jcmonteiro.kanagate.data.Backup
import dev.jcmonteiro.kanagate.data.ScriptMode
import dev.jcmonteiro.kanagate.data.Settings
import dev.jcmonteiro.kanagate.data.SharedPreferencesKeyValueStore
import dev.jcmonteiro.kanagate.gate.Essentials
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.ui.learn.learnRepository
import dev.jcmonteiro.kanagate.ui.theme.BannerCard
import dev.jcmonteiro.kanagate.ui.theme.KanaGateTheme
import dev.jcmonteiro.kanagate.ui.theme.CardPosition
import dev.jcmonteiro.kanagate.ui.theme.SettingCard
import dev.jcmonteiro.kanagate.ui.theme.LargeTitle
import dev.jcmonteiro.kanagate.ui.theme.SectionHeader
import dev.jcmonteiro.kanagate.ui.theme.SettingRow
import dev.jcmonteiro.kanagate.ui.theme.SwitchRow

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val kv = SharedPreferencesKeyValueStore(this)
        val settingsStore = JsonSettingsStore(kv)
        val progressStore = JsonProgressStore(kv)
        val course = learnRepository(this)
        setContent {
            KanaGateTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SettingsScreen(settingsStore, progressStore, course)
                }
            }
        }
    }
}

private fun isServiceEnabled(context: Context): Boolean = dev.jcmonteiro.kanagate.service.ServiceList.contains(
    AndroidSettings.Secure.getString(context.contentResolver, AndroidSettings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
    context.packageName,
)

private fun loadLaunchable(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0).map {
        AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    settingsStore: JsonSettingsStore,
    progressStore: JsonProgressStore,
    course: LearnRepository,
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(settingsStore.load()) }
    val backupKv = remember { SharedPreferencesKeyValueStore(context) }
    var pendingImport by remember { mutableStateOf<Map<String, String>?>(null) }
    fun toast(res: Int) = android.widget.Toast.makeText(context, res, android.widget.Toast.LENGTH_LONG).show()
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri, "wt")!!.use {
                    it.write(Backup.export(backupKv.all(), java.time.LocalDate.now().toString()).toByteArray())
                }
            }.isSuccess
            toast(if (ok) R.string.backup_exported else R.string.backup_failed)
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val data = runCatching {
                Backup.parse(context.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) })
            }.getOrNull()
            if (data == null) toast(R.string.backup_invalid) else pendingImport = data
        }
    }
    fun update(new: Settings) {
        settings = new
        settingsStore.save(new)
    }

    var serviceOn by remember { mutableStateOf(isServiceEnabled(context)) }
    var seenWords by remember { mutableStateOf(progressStore.stats().seenWords) }
    var mastered by remember { mutableStateOf(course.overview(settings.scriptMode).mastered) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                serviceOn = isServiceEnabled(context)
                seenWords = progressStore.stats().seenWords
                mastered = course.overview(settings.scriptMode).mastered
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    val openAccessibility = { context.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS)) }

    var showPicker by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        androidx.compose.material3.IconButton(
            onClick = { (context as? android.app.Activity)?.finish() },
            modifier = Modifier.padding(start = 8.dp, top = 8.dp),
        ) {
            androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back),
            )
        }
        LargeTitle(stringResource(R.string.settings_title), top = 8.dp)

        if (serviceOn) {
            SettingRow(
                stringResource(R.string.service_on),
                subtitle = stringResource(R.string.service_hint),
                onClick = openAccessibility,
            )
        } else {
            BannerCard(
                stringResource(R.string.service_banner_title),
                stringResource(R.string.service_banner_body),
                onClick = openAccessibility,
            )
        }

        SectionHeader(stringResource(R.string.section_apps))
        SettingRow(
            stringResource(R.string.apps_title),
            subtitle = (if (settings.skipApps.isEmpty()) stringResource(R.string.apps_none)
            else androidx.compose.ui.res.pluralStringResource(R.plurals.apps_count, settings.skipApps.size, settings.skipApps.size)) + "\n" + stringResource(R.string.apps_hint),
            onClick = { showPicker = true },
        )

        SectionHeader(stringResource(R.string.section_quiz))
        SettingCard(CardPosition.FIRST) { Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(stringResource(R.string.script_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
            Spacer(Modifier.height(8.dp))
            val modes = ScriptMode.values()
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                modes.forEachIndexed { i, mode ->
                    SegmentedButton(
                        selected = settings.scriptMode == mode,
                        onClick = { update(settings.copy(scriptMode = mode)) },
                        shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                        colors = SegmentedButtonDefaults.colors(inactiveContainerColor = androidx.compose.ui.graphics.Color.Transparent),
                    ) {
                        Text(
                            stringResource(
                                when (mode) {
                                    ScriptMode.HIRAGANA -> R.string.script_hiragana
                                    ScriptMode.KATAKANA -> R.string.script_katakana
                                    ScriptMode.MIX -> R.string.script_mix
                                },
                            ),
                        )
                    }
                }
            }
        } }
        SliderRow(
            title = stringResource(R.string.grace_title, formatGrace(settings.graceSeconds)),
            subtitle = stringResource(R.string.grace_hint),
            value = nearestGraceIndex(settings.graceSeconds).toFloat(),
            range = 0f..(GRACE_CHOICES.size - 1).toFloat(),
            steps = GRACE_CHOICES.size - 2,
            onChange = { update(settings.copy(graceSeconds = GRACE_CHOICES[it.roundToInt().coerceIn(0, GRACE_CHOICES.size - 1)])) },
        )
        SettingCard(CardPosition.MIDDLE) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Text(
                    stringResource(R.string.goal_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                )
                Text(stringResource(R.string.goal_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    GOAL_CHOICES.forEachIndexed { i, value ->
                        SegmentedButton(
                            selected = settings.dailyGoal == value,
                            onClick = { update(settings.copy(dailyGoal = value)) },
                            shape = SegmentedButtonDefaults.itemShape(i, GOAL_CHOICES.size),
                        ) { Text(if (value == 0) stringResource(R.string.goal_off) else value.toString()) }
                    }
                }
            }
        }
        SwitchRow(stringResource(R.string.new_word_title), settings.newWordFirst, CardPosition.LAST) {
            update(settings.copy(newWordFirst = it))
        }

        SectionHeader(stringResource(R.string.section_progress))
        SettingRow(stringResource(R.string.stats_line, mastered, seenWords), position = CardPosition.FIRST)
        SettingRow(
            stringResource(R.string.backup_export), subtitle = stringResource(R.string.backup_export_hint),
            onClick = { exportLauncher.launch("kana-gate-" + java.time.LocalDate.now() + ".json") }, position = CardPosition.MIDDLE,
        )
        SettingRow(
            stringResource(R.string.backup_import), subtitle = stringResource(R.string.backup_import_hint),
            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, position = CardPosition.LAST,
        )
    }

    pendingImport?.let { data ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.backup_confirm_title)) },
            text = { Text(stringResource(R.string.backup_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    backupKv.replaceAll(data)
                    pendingImport = null
                    toast(R.string.backup_imported)
                    (context as? ComponentActivity)?.finish()
                }) { Text(stringResource(R.string.backup_confirm_ok)) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.backup_cancel)) } },
        )
    }

    if (showPicker) {
        AppPickerDialog(
            selected = settings.skipApps,
            onToggle = { pkg ->
                update(
                    settings.copy(
                        skipApps = if (pkg in settings.skipApps) settings.skipApps - pkg else settings.skipApps + pkg,
                    ),
                )
            },
            onClose = { showPicker = false },
        )
    }
}

/** Meta diária de perguntas; 0 desliga. */
private val GOAL_CHOICES = listOf(0, 10, 20, 40)

/** Opções da carência, em segundos: voltar ao app depois disso mostra o quiz de novo. */
private val GRACE_CHOICES = listOf(0, 5, 10, 15, 30, 60, 120, 300, 600)

private fun nearestGraceIndex(seconds: Int): Int =
    GRACE_CHOICES.indices.minByOrNull { kotlin.math.abs(GRACE_CHOICES[it] - seconds) } ?: 1

private fun formatGrace(seconds: Int): String = if (seconds < 60) "$seconds s" else "${seconds / 60} min"

@Composable
private fun SliderRow(
    title: String,
    subtitle: String?,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    SettingCard(CardPosition.MIDDLE) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps)
        }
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
