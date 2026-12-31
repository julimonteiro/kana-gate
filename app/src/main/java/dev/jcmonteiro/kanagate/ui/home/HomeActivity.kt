package dev.jcmonteiro.kanagate.ui.home

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.content.KanaData
import dev.jcmonteiro.kanagate.content.Script
import dev.jcmonteiro.kanagate.data.JsonProgressStore
import dev.jcmonteiro.kanagate.data.JsonSettingsStore
import dev.jcmonteiro.kanagate.data.SettingsStore
import dev.jcmonteiro.kanagate.data.SharedPreferencesKeyValueStore
import dev.jcmonteiro.kanagate.learn.CourseOverview
import dev.jcmonteiro.kanagate.learn.LearnRepository
import dev.jcmonteiro.kanagate.learn.Lots
import dev.jcmonteiro.kanagate.learn.Mastery
import dev.jcmonteiro.kanagate.learn.SessionType
import dev.jcmonteiro.kanagate.progress.Cell
import dev.jcmonteiro.kanagate.progress.Level
import dev.jcmonteiro.kanagate.progress.ProgressTables
import dev.jcmonteiro.kanagate.ui.learn.LearnActivity
import dev.jcmonteiro.kanagate.learn.LearnRuntime
import dev.jcmonteiro.kanagate.kumon.KumonLang
import dev.jcmonteiro.kanagate.kumon.KumonRuntime
import dev.jcmonteiro.kanagate.ui.kumon.KumonActivity
import dev.jcmonteiro.kanagate.ui.learn.GoalCard
import dev.jcmonteiro.kanagate.ui.learn.learnRepository
import dev.jcmonteiro.kanagate.ui.settings.SettingsActivity
import dev.jcmonteiro.kanagate.ui.theme.BannerCard
import dev.jcmonteiro.kanagate.ui.theme.CardPosition
import dev.jcmonteiro.kanagate.ui.theme.SettingCard
import dev.jcmonteiro.kanagate.ui.theme.SettingRow
import dev.jcmonteiro.kanagate.ui.theme.KanaGateTheme
import dev.jcmonteiro.kanagate.ui.theme.SectionHeader

/** Tela inicial: o que estudar agora e o quadro de kana com o domínio de cada letra. A engrenagem abre as configurações. */
class HomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val kv = SharedPreferencesKeyValueStore(this)
        val progress = JsonProgressStore(kv)
        val settings = JsonSettingsStore(kv)
        val course = learnRepository(this)
        setContent {
            KanaGateTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeScreen(progress, settings, course) { startActivity(Intent(this, SettingsActivity::class.java)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(progress: JsonProgressStore, settings: SettingsStore, course: LearnRepository, onSettings: () -> Unit) {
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
    val overview = remember(version) { course.overview(settings.load().scriptMode) }
    val preview = remember(version) {
        // O que é novo desperta mais curiosidade; sem novidade, as revisões mais atrasadas.
        val plan = course.plan(settings.load().scriptMode)
        plan.fresh.ifEmpty { plan.due }.take(PREVIEW_SIZE).mapNotNull(Lots::kana)
    }
    val table = remember(version, script) { ProgressTables.build(script, progress) }
    val study = { type: SessionType -> context.startActivity(LearnActivity.intent(context, type)) }
    val start = { type: SessionType ->
        course.setOnboarded()
        study(type)
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 40.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(R.string.home_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f).semantics { heading() },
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

        val kumon = KumonRuntime.progress(context)
        val kumonOverview = remember(version) { kumon.overview() }
        val kumonSeeded = remember(version) { kumon.seeded() }
        val kumonLang = if (stringResource(R.string.content_lang) == "pt") KumonLang.PT else KumonLang.EN
        KumonCard(kumonOverview, kumonLang, kumonSeeded, onStudy = { context.startActivity(KumonActivity.intent(context)) })

        if (overview.onboarded) {
            StudyCard(overview, preview, onStudy = { study(SessionType.COURSE) }, onFree = { study(SessionType.FREE) })
            val goalTarget = remember(version) { settings.load().dailyGoal }
            if (goalTarget > 0) {
                val goal = remember(version) { LearnRuntime.dailyGoal }
                GoalCard(remember(version) { goal.today() }, goalTarget, remember(version) { goal.week() })
            }
        } else {
            WelcomeCard(overview.hasLegacy, onZero = { start(SessionType.COURSE) }, onPlacement = { start(SessionType.PLACEMENT) })
        }

        SettingCard(CardPosition.ONLY) { Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                stringResource(R.string.home_mastered, overview.mastered, overview.perScript * 2),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                stringResource(R.string.home_mastered_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(16.dp))
            ScriptBar(stringResource(R.string.script_hiragana), "h:", overview)
            Spacer(Modifier.height(8.dp))
            ScriptBar(stringResource(R.string.script_katakana), "k:", overview)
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
                        colors = SegmentedButtonDefaults.colors(inactiveContainerColor = Color.Transparent),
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
                        Box(Modifier.weight(1f).padding(horizontal = 3.dp)) { if (cell != null) KanaTile(cell, levelOf(cell, overview.mastery)) else Spacer(Modifier.aspectRatio(0.9f)) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Legend()
        } }

        // O nivelamento só avalia kana ainda novos.
        if (overview.onboarded && allIds.any { (overview.mastery[it] ?: Mastery.NEW) == Mastery.NEW }) {
            Spacer(Modifier.height(16.dp))
            SettingRow(
                stringResource(R.string.home_placement),
                subtitle = stringResource(R.string.welcome_placement_hint),
                onClick = { study(SessionType.PLACEMENT) },
            )
        }
    }
}

private const val PREVIEW_SIZE = 5

private fun idOf(kana: Kana): String = (if (kana.script == Script.HIRAGANA) "h:" else "k:") + kana.char

private val allIds: List<String> = (KanaData.hiragana + KanaData.katakana).map(::idOf)

/** O quadro mostra a caixa do curso, não a pontuação do quiz de abertura. */
private fun levelOf(cell: Cell, mastery: Map<String, Mastery>): Level = when (mastery[idOf(cell.kana)] ?: Mastery.NEW) {
    Mastery.NEW -> Level.NEW
    Mastery.LEARNING -> Level.LEARNING
    Mastery.GOOD -> Level.GOOD
    Mastery.MASTERED -> Level.MASTERED
}

/** Barra nas mesmas cores do quadro: mostra também o que está a caminho, não só o que já foi dominado. */
@Composable
private fun ScriptBar(label: String, prefix: String, overview: CourseOverview) {
    val total = overview.perScript
    val count = overview.mastery.filterKeys { it.startsWith(prefix) }.values.groupingBy { it }.eachCount()
    val mastered = count[Mastery.MASTERED] ?: 0
    val good = count[Mastery.GOOD] ?: 0
    val learning = count[Mastery.LEARNING] ?: 0
    val state = stringResource(R.string.home_bar_state, mastered, good, learning, total)
    Row(Modifier.clearAndSetSemantics { contentDescription = "$label: $state" }, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.widthIn(min = 88.dp).padding(end = 8.dp))
        Surface(shape = CircleShape, color = levelColors(Level.NEW).first, modifier = Modifier.weight(1f).height(10.dp)) {
            Row(Modifier.fillMaxSize()) {
                listOf(Level.MASTERED to mastered, Level.GOOD to good, Level.LEARNING to learning).forEach { (level, n) ->
                    if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(levelColors(level).first))
                }
                val rest = total - mastered - good - learning
                if (rest > 0) Spacer(Modifier.weight(rest.toFloat()))
            }
        }
        Text("$mastered/$total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 48.dp).padding(start = 12.dp))
    }
}

/**
 * Uma escala só, do fundo até a cor principal: quanto mais dominado, mais forte. Os pares "container" do papel de
 * parede não têm ordem de intensidade (aqui, "Aprendendo" saía mais viva que "Dominado").
 */
@Composable
private fun levelColors(level: Level): Pair<Color, Color> = with(MaterialTheme.colorScheme) {
    val fill = when (level) {
        Level.NEW -> 0f
        Level.LEARNING -> 0.25f
        Level.GOOD -> 0.6f
        Level.MASTERED -> 1f
    }
    val bg = lerp(surfaceContainerHighest, primary, fill)
    val fg = when (level) {
        Level.NEW -> onSurfaceVariant
        Level.LEARNING -> onSurface
        Level.GOOD -> if (bg.luminance() > 0.18f) Color.Black else Color.White
        Level.MASTERED -> onPrimary
    }
    bg to fg
}

private fun levelName(level: Level): Int = when (level) {
    Level.NEW -> R.string.level_new
    Level.LEARNING -> R.string.level_learning
    Level.GOOD -> R.string.level_good
    Level.MASTERED -> R.string.level_mastered
}

@Composable
private fun KanaTile(cell: Cell, level: Level) {
    val (bg, fg) = levelColors(level)
    val state = stringResource(levelName(level))
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), color = bg, modifier = Modifier.fillMaxWidth().aspectRatio(0.9f).semantics(mergeDescendants = true) { stateDescription = state }) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(cell.kana.char, color = fg, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            Text(cell.kana.romaji, color = fg, fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Level.entries.forEach { level ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = MaterialTheme.shapes.extraSmall, color = levelColors(level).first, modifier = Modifier.size(14.dp)) {}
                Text(stringResource(levelName(level)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

private fun isServiceEnabled(context: Context): Boolean = dev.jcmonteiro.kanagate.service.ServiceList.contains(
    AndroidSettings.Secure.getString(context.contentResolver, AndroidSettings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
    context.packageName,
)
