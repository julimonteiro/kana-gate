package dev.jcmonteiro.kanagate.ui.learn

import android.content.res.Configuration
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.content.Kana
import dev.jcmonteiro.kanagate.learn.Contrast
import dev.jcmonteiro.kanagate.learn.CourseOverview
import dev.jcmonteiro.kanagate.learn.Exercise
import dev.jcmonteiro.kanagate.learn.ExerciseKind
import dev.jcmonteiro.kanagate.learn.Response
import dev.jcmonteiro.kanagate.learn.Step
import dev.jcmonteiro.kanagate.learn.StudyController
import dev.jcmonteiro.kanagate.learn.StudyFeedback
import dev.jcmonteiro.kanagate.learn.StudyState
import dev.jcmonteiro.kanagate.learn.TeachCard
import kotlinx.coroutines.delay

private const val RIGHT_ANSWER_MS = 800L

/** A sessão inteira, da primeira pergunta ao resumo. [progress] é lido no fim, já com as respostas gravadas. [speak] é nulo quando não há voz japonesa offline. */
@Composable
fun StudyApp(controller: StudyController, speak: ((String) -> Unit)?, progress: () -> CourseOverview, onAgain: () -> Unit, onClose: () -> Unit) {
    val state by controller.state.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var text by rememberSaveable { mutableStateOf("") }
    var shownAt by rememberSaveable { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var interrupted by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE) interrupted = true }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    /** Age só se [from] ainda é o estado atual: na transição, a tela que sai continua recebendo toques. */
    fun act(from: StudyState, block: () -> Unit) {
        if (controller.state.value !== from) return
        block()
        val now = controller.state.value
        if (now === from) return
        // No acerto, o que foi digitado continua visível até a próxima pergunta.
        if (!(now is StudyState.Feedback && now.feedback.ok)) text = ""
        shownAt = SystemClock.elapsedRealtime()
        interrupted = !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
    }

    fun answer(from: StudyState, response: Response): Boolean {
        var accepted = true
        val elapsed = if (interrupted) null else SystemClock.elapsedRealtime() - shownAt
        act(from) { accepted = controller.answer(response, elapsed) }
        return accepted
    }

    val haptics = rememberHaptics()
    LaunchedEffect(state) {
        when (val s = state) {
            is StudyState.Teaching -> speak?.invoke(s.card.speech)
            is StudyState.Asking -> if (s.exercise.item.kind == ExerciseKind.LISTEN) {
                val speech = s.exercise.speech
                if (speak == null || speech == null) act(s) { controller.cannotListen() } else speak(speech)
            }
            is StudyState.Feedback -> {
                if (!s.feedback.ok) haptics.wrong() else if (s.feedback.justMastered) haptics.celebrate() else haptics.right()
                s.feedback.speech?.let { speak?.invoke(it) }
                if (s.feedback.ok) {
                    delay(RIGHT_ANSWER_MS)
                    act(s) { controller.next() }
                }
            }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar(state, onClose) { act(state) { controller.stop() } }
        AnimatedContent(
            targetState = state,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            // A tela antiga some antes de a nova entrar: sobrepostas, as duas ficariam ilegíveis.
            transitionSpec = { fadeIn(tween(210, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
            contentKey = ::screenKey,
            label = "study",
        ) { s ->
            // Pergunta e acerto passam pela mesma chamada: em ramos separados, o Compose recriaria o campo e o foco se perderia.
            val asking = s as? StudyState.Asking
            val right = (s as? StudyState.Feedback)?.takeIf { it.feedback.ok }
            val exercise = asking?.exercise ?: right?.exercise
            if (exercise != null) {
                Question(
                    exercise, right?.feedback, speak, text,
                    onText = { if (asking != null) text = it },
                    onAnswer = { asking == null || answer(asking, it) },
                    onCannotListen = { if (asking != null) act(asking) { controller.cannotListen() } },
                )
            } else when (s) {
                StudyState.Loading -> StudyLoading()
                is StudyState.Teaching -> TeachScreen(
                    s.card, speak,
                    onNext = { act(s) { controller.next() } },
                    onKnow = { act(s) { controller.alreadyKnow() } },
                )
                is StudyState.Asking -> Unit
                is StudyState.Feedback -> WrongScreen(
                    s, speak, text, { text = it },
                    onRetype = {
                        controller.state.value !== s || controller.retype(text.trim()).also { ok ->
                            // retype() pode trocar o estado ou esperar o next().
                            if (ok) (controller.state.value as? StudyState.Feedback)?.let { f -> act(f) { controller.next() } }
                        }
                    },
                    onNext = { act(s) { controller.next() } },
                )
                is StudyState.Done -> SummaryScreen(s.summary, remember(s) { progress() }, onAgain, onClose)
            }
        }
    }
}

@Composable
private fun Question(
    exercise: Exercise,
    right: StudyFeedback?,
    speak: ((String) -> Unit)?,
    text: String,
    onText: (String) -> Unit,
    onAnswer: (Response) -> Boolean,
    onCannotListen: () -> Unit,
) {
    if (exercise.item.kind?.typed == true) {
        TypingScreen(
            exercise, right, text, onText,
            onSubmit = { onAnswer(Response.Typed(text.trim())) },
            onDontKnow = { onAnswer(Response.DontKnow) },
        )
    } else {
        ChoiceScreen(exercise, right, speak, onPick = { onAnswer(Response.Choice(it)) }, onCannotListen = onCannotListen)
    }
}

/**
 * Mesma chave = mesma tela, sem transição. A digitação usa uma chave só, do começo da pergunta ao acerto e à
 * pergunta seguinte: assim o campo não perde o foco e o teclado não fecha e abre a cada resposta.
 */
private fun screenKey(s: StudyState): String = when (s) {
    StudyState.Loading -> "loading"
    is StudyState.Teaching -> "teach " + s.card.kana.char
    is StudyState.Asking -> questionKey(s.exercise)
    is StudyState.Feedback -> if (s.feedback.ok) questionKey(s.exercise) else "wrong"
    is StudyState.Done -> "done"
}

private fun questionKey(e: Exercise): String = if (e.item.kind?.typed == true) "typing" else "choice ${e.item.kind} ${e.item.ref}"

@Composable
fun StudyLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun TopBar(state: StudyState, onClose: () -> Unit, onStop: () -> Unit) {
    val step: Step? = when (state) {
        is StudyState.Teaching -> state.step
        is StudyState.Asking -> state.step
        is StudyState.Feedback -> state.step
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 8.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close)) }
        if (step != null) {
            val progress by animateFloatAsState(
                if (step.total <= 0) 0f else (step.done.toFloat() / step.total).coerceIn(0f, 1f), label = "progress",
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp).height(8.dp),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
        if (state is StudyState.Asking && state.canStop) {
            TextButton(onClick = onStop) { Text(stringResource(R.string.study_stop)) }
        }
    }
}

// ---- Estrutura das telas

@Composable
internal fun isLandscape(): Boolean = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

@Composable
internal fun StudyBlock(container: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = container, modifier = modifier.fillMaxWidth(), content = content)
}

@Composable
internal fun MainButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 56.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

/** Texto que rola + ações sempre à vista: embaixo em retrato, ao lado em paisagem. */
@Composable
internal fun ContentWithActions(content: @Composable () -> Unit, actions: @Composable () -> Unit) {
    if (isLandscape()) {
        Row(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { content() }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { actions() }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) { content() }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth()) { actions() }
        }
    }
}

/**
 * Pergunta + respostas. A pergunta ocupa o que sobra; se sobrar pouco (teclado aberto, fonte grande), a tela rola.
 * A árvore é a mesma nos dois casos, para o campo não perder o foco quando o teclado abre.
 */
@Composable
internal fun PromptWithControls(prompt: @Composable () -> Unit, controls: @Composable () -> Unit) {
    if (isLandscape()) {
        Row(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight()) { prompt() }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { controls() }
        }
    } else {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            val available = constraints.maxHeight
            Layout(
                content = {
                    Box { prompt() }
                    Column(Modifier.padding(top = 16.dp)) { controls() }
                },
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) { (promptItem, controlsItem), c ->
                val width = c.maxWidth
                val below = controlsItem.measure(Constraints(minWidth = width, maxWidth = width))
                val above = promptItem.measure(Constraints.fixed(width, maxOf(MIN_PROMPT.roundToPx(), available - below.height)))
                layout(width, above.height + below.height) {
                    above.place(0, 0)
                    below.place(0, above.height)
                }
            }
        }
    }
}

private val MIN_PROMPT = 160.dp

/** Letra grande que cabe no espaço, seja qual for a fonte do sistema (o tamanho já é muito maior que o do texto). */
@Composable
internal fun FittedText(text: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val size: Dp = minOf(maxHeight / 1.3f, maxWidth * 0.9f / text.length.coerceAtLeast(1), 128.dp).coerceAtLeast(16.dp)
        val sp = with(LocalDensity.current) { size.toSp() }
        Text(text, fontSize = sp, lineHeight = sp * 1.2f, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

// ---- Apresentação

@Composable
private fun TeachScreen(card: TeachCard, speak: ((String) -> Unit)?, onNext: () -> Unit, onKnow: () -> Unit) {
    ContentWithActions(
        content = {
            StudyBlock(MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.study_new_kana), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    FittedText(card.kana.char, Modifier.fillMaxWidth().height(if (isLandscape()) 112.dp else 176.dp))
                    Text(card.kana.romaji, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold))
                    card.pronunciation?.let {
                        Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    if (speak != null) {
                        Spacer(Modifier.height(12.dp))
                        ListenButton { speak(card.speech) }
                    }
                }
            }
            card.mnemonic?.let {
                Spacer(Modifier.height(8.dp))
                TipBlock(it)
            }
        },
        actions = {
            MainButton(stringResource(R.string.study_got_it), Modifier.fillMaxWidth(), onClick = onNext)
            TextButton(onClick = onKnow, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.study_already_know)) }
        },
    )
}

@Composable
private fun ListenButton(onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.gate_listen))
    }
}

@Composable
private fun TipBlock(text: String) {
    StudyBlock(MaterialTheme.colorScheme.tertiaryContainer) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(R.string.gate_tip), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.height(4.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
    }
}

// ---- Perguntas. `right` não nulo: a resposta foi certa e a tela só mostra isso até avançar.

@Composable
private fun PromptCard(exercise: Exercise, right: StudyFeedback?, speak: ((String) -> Unit)?) {
    val label = when (exercise.item.kind) {
        ExerciseKind.ROMAJI_TO_KANA -> R.string.gate_q_romaji_to_kana
        ExerciseKind.LISTEN -> R.string.study_q_listen
        ExerciseKind.CONTRAST -> R.string.study_q_contrast
        ExerciseKind.WORD -> R.string.gate_q_word_reading
        else -> R.string.gate_q_kana_to_romaji
    }
    val container by animateColorAsState(
        if (right != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        tween(220), label = "prompt",
    )
    Box(Modifier.fillMaxHeight()) {
    StudyBlock(container, Modifier.fillMaxHeight().pop(right, enabled = right != null)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (right == null) stringResource(label)
                else listOfNotNull(stringResource(R.string.study_right, right.correct), right.meaning).joinToString(" · "),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (right != null) FontWeight.Bold else FontWeight.Medium),
                color = if (right != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (right?.justMastered == true) {
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.study_mastered),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            val speech = exercise.speech
            if (exercise.item.kind == ExerciseKind.LISTEN) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FilledTonalIconButton(onClick = { if (speech != null) speak?.invoke(speech) }, modifier = Modifier.size(88.dp)) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.study_play_again), modifier = Modifier.size(48.dp))
                    }
                }
            } else {
                FittedText(exercise.prompt, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
    if (right?.justMastered == true) {
        val c = MaterialTheme.colorScheme
        Burst(right, listOf(c.primary, c.tertiary, c.secondary), Modifier.matchParentSize())
    }
    }
}

@Composable
private fun ChoiceScreen(
    exercise: Exercise,
    right: StudyFeedback?,
    speak: ((String) -> Unit)?,
    onPick: (Int) -> Unit,
    onCannotListen: () -> Unit,
) {
    PromptWithControls(
        prompt = { PromptCard(exercise, right, speak) },
        controls = {
            val tile = if (isLandscape()) 64.dp else 88.dp
            exercise.options.withIndex().chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (i, option) ->
                        OptionTile(option, right != null && option == exercise.correct, Modifier.weight(1f).heightIn(min = tile)) { onPick(i) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (exercise.item.kind == ExerciseKind.LISTEN) {
                TextButton(onClick = onCannotListen, enabled = right == null, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.study_cannot_listen), textAlign = TextAlign.Center)
                }
            }
        },
    )
}

@Composable
internal fun OptionTile(text: String, picked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color by animateColorAsState(
        if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        tween(180), label = "tile",
    )
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = color,
        contentColor = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.pop(picked, enabled = picked).semantics { role = Role.Button },
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (picked) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun TypingScreen(
    exercise: Exercise,
    right: StudyFeedback?,
    text: String,
    onText: (String) -> Unit,
    onSubmit: () -> Boolean,
    onDontKnow: () -> Unit,
) {
    var invalid by remember { mutableStateOf(false) }
    val submit = { if (text.isNotBlank()) invalid = !onSubmit() }
    PromptWithControls(
        prompt = { PromptCard(exercise, right, null) },
        controls = {
            RomajiField(
                text, stringResource(R.string.study_type_label),
                error = if (invalid) stringResource(R.string.study_not_syllable) else null,
                onText = { invalid = false; onText(it) }, onSubmit = submit,
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { invalid = false; onDontKnow() }, enabled = right == null,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.study_dont_know), textAlign = TextAlign.Center) }
                MainButton(stringResource(R.string.study_check), Modifier.weight(1f), enabled = right == null && text.isNotBlank(), onClick = submit)
            }
        },
    )
}

/** Campo já focado, sem autocorreção nem maiúscula; Enter confirma sem fechar o teclado. */
@Composable
internal fun RomajiField(text: String, label: String, error: String?, onText: (String) -> Unit, onSubmit: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value = text,
        onValueChange = onText,
        label = { Text(label) },
        isError = error != null,
        supportingText = if (error != null) { { Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } } else null,
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
    )
}

// ---- Erro: o certo, o porquê e a comparação

@Composable
private fun WrongScreen(
    state: StudyState.Feedback,
    speak: ((String) -> Unit)?,
    text: String,
    onText: (String) -> Unit,
    onRetype: () -> Boolean,
    onNext: () -> Unit,
) {
    val feedback = state.feedback
    ContentWithActions(
        content = {
            Text(
                stringResource(R.string.gate_wrong_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 12.dp).shake(state).semantics { liveRegion = LiveRegionMode.Polite },
            )
            StudyBlock(MaterialTheme.colorScheme.primaryContainer) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.gate_right), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            feedback.correct,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        feedback.meaning?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer) }
                    }
                    val speech = feedback.speech
                    if (speak != null && speech != null) {
                        FilledTonalIconButton(onClick = { speak(speech) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.study_play_again))
                        }
                    }
                }
            }
            feedback.why?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)) }
            feedback.contrast?.let {
                Spacer(Modifier.height(8.dp))
                ContrastBlock(it)
            }
            feedback.tip?.let {
                Spacer(Modifier.height(8.dp))
                TipBlock(it)
            }
        },
        actions = {
            if (state.mustRetype) {
                var invalid by remember { mutableStateOf(false) }
                val submit = { if (text.isNotBlank()) invalid = !onRetype() }
                RomajiField(
                    text, stringResource(R.string.study_retype_label, state.exercise.correct),
                    error = if (invalid) stringResource(R.string.study_retype_wrong, state.exercise.correct) else null,
                    onText = { invalid = false; onText(it) }, onSubmit = submit,
                )
                Spacer(Modifier.height(12.dp))
                MainButton(stringResource(R.string.study_continue), Modifier.fillMaxWidth(), enabled = text.isNotBlank(), onClick = submit)
            } else {
                MainButton(stringResource(R.string.study_continue), Modifier.fillMaxWidth(), onClick = onNext)
            }
        },
    )
}

@Composable
private fun ContrastBlock(contrast: Contrast) {
    StudyBlock(MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContrastKana(contrast.a, right = true, Modifier.weight(1f))
                ContrastKana(contrast.b, right = false, Modifier.weight(1f))
            }
            contrast.difference?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp)) }
        }
    }
}

@Composable
private fun ContrastKana(kana: Kana, right: Boolean, modifier: Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (right) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (right) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        // Letra e som na mesma linha: com o teclado aberto, a comparação inteira cabe na tela.
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FittedText(kana.char, Modifier.weight(1f).height(72.dp))
            Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(kana.romaji, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text(stringResource(if (right) R.string.contrast_right else R.string.contrast_yours), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
