package dev.jcmonteiro.kanagate.ui.kumon

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.jcmonteiro.kanagate.R
import dev.jcmonteiro.kanagate.kumon.KumonKind
import dev.jcmonteiro.kanagate.kumon.KumonQuestion
import dev.jcmonteiro.kanagate.kumon.KumonSession
import dev.jcmonteiro.kanagate.kumon.KumonState
import dev.jcmonteiro.kanagate.kumon.KumonSummary
import dev.jcmonteiro.kanagate.kumon.KumonWord
import dev.jcmonteiro.kanagate.kumon.Morae
import dev.jcmonteiro.kanagate.ui.learn.Burst
import dev.jcmonteiro.kanagate.ui.learn.ContentWithActions
import dev.jcmonteiro.kanagate.ui.learn.FittedText
import dev.jcmonteiro.kanagate.ui.learn.MainButton
import dev.jcmonteiro.kanagate.ui.learn.OptionTile
import dev.jcmonteiro.kanagate.ui.learn.PromptWithControls
import dev.jcmonteiro.kanagate.ui.learn.RomajiField
import dev.jcmonteiro.kanagate.ui.learn.Sfx
import dev.jcmonteiro.kanagate.ui.learn.StudyBlock
import dev.jcmonteiro.kanagate.ui.learn.pop
import dev.jcmonteiro.kanagate.ui.learn.rememberHaptics
import dev.jcmonteiro.kanagate.ui.learn.shake
import kotlinx.coroutines.delay

private const val RIGHT_MS = 800L

@Composable
fun KumonApp(session: KumonSession, speak: ((String) -> Unit)?, onAgain: () -> Unit, onClose: () -> Unit) {
    val state by session.state.collectAsState()
    var text by rememberSaveable { mutableStateOf("") }
    val haptics = rememberHaptics()

    LaunchedEffect(state) {
        when (val s = state) {
            is KumonState.Teach -> speak?.invoke(s.word.text)
            is KumonState.Ask -> text = ""
            is KumonState.Feedback -> {
                if (!s.ok) haptics.wrong() else if (s.justMastered) haptics.celebrate() else haptics.right()
                Sfx.play(if (!s.ok) Sfx.Sound.WRONG else if (s.justMastered) Sfx.Sound.CELEBRATE else Sfx.Sound.RIGHT)
                // A voz só diz a palavra depois da resposta: antes, entregaria o que a pergunta pede.
                speak?.invoke(s.question.word.text)
                if (s.ok) {
                    delay(RIGHT_MS)
                    if (session.state.value === s) session.next()
                }
            }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar(state, onClose)
        AnimatedContent(
            targetState = state,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = { fadeIn(tween(210, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
            contentKey = ::screenKey,
            label = "kumon",
        ) { s ->
            val ask = s as? KumonState.Ask
            val right = (s as? KumonState.Feedback)?.takeIf { it.ok }
            val q = ask?.question ?: right?.question
            if (q != null) {
                QuestionScreen(
                    q, right, text,
                    onText = { if (ask != null) text = it },
                    onChoice = { if (ask != null) session.answerChoice(it) },
                    onTyped = { ask == null || session.answerTyped(text.trim()) },
                    onDontKnow = { if (ask != null) session.dontKnow() },
                )
            } else when (s) {
                KumonState.Loading -> Box(Modifier.fillMaxSize())
                is KumonState.Teach -> TeachScreen(s.word, speak) { session.next() }
                is KumonState.Feedback -> WrongScreen(s) { session.next() }
                is KumonState.Done -> SummaryScreen(s.summary, onAgain, onClose)
                is KumonState.Ask -> Unit
            }
        }
    }
}

private fun screenKey(s: KumonState): String = when (s) {
    KumonState.Loading -> "loading"
    is KumonState.Teach -> "teach ${s.word.text}"
    is KumonState.Ask -> "q ${s.question.word.text} ${s.question.kind}"
    is KumonState.Feedback -> if (s.ok) "q ${s.question.word.text} ${s.question.kind}" else "wrong"
    is KumonState.Done -> "done"
}

@Composable
private fun TopBar(state: KumonState, onClose: () -> Unit) {
    val step = when (state) {
        is KumonState.Teach -> state.step
        is KumonState.Ask -> state.step
        is KumonState.Feedback -> state.step
        else -> null
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.kumon_close)) }
        if (step != null && step.total > 0) {
            LinearProgressIndicator(
                progress = { step.done / step.total.toFloat() },
                modifier = Modifier.weight(1f).padding(end = 16.dp).height(8.dp),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

/** Cores que se alternam por sílaba; o traço longo (ー) mantém a cor da sílaba que ele prolonga. */
@Composable
private fun moraColors() = MaterialTheme.colorScheme.let { listOf(it.primary, it.tertiary, it.secondary) }

@Composable
private fun MoraRow(word: KumonWord, big: Boolean) {
    val colors = moraColors()
    val morae = remember(word.text) { Morae.split(word.text) }
    var idx = -1
    Row(horizontalArrangement = Arrangement.spacedBy(if (big) 10.dp else 6.dp), verticalAlignment = Alignment.Top) {
        morae.forEach { m ->
            if (m.kana != "ー") idx++
            val c = colors[idx.coerceAtLeast(0) % colors.size]
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(m.kana, fontSize = if (big) 44.sp else 34.sp, color = c, fontWeight = FontWeight.Medium)
                Text(m.romaji, fontSize = if (big) 22.sp else 18.sp, color = c, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WordBody(word: KumonWord, big: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(word.emoji, fontSize = if (big) 72.sp else 40.sp)
        Spacer(Modifier.height(8.dp))
        MoraRow(word, big)
        if ('ー' in word.text) Text(stringResource(R.string.kumon_tip_long), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
        if ('ッ' in word.text) Text(stringResource(R.string.kumon_tip_small_tsu), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun TeachScreen(word: KumonWord, speak: ((String) -> Unit)?, onNext: () -> Unit) {
    val meaning = wordMeaning(word)
    ContentWithActions(
        content = {
            Text(
                stringResource(R.string.kumon_teach_title),
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            )
            StudyBlock(MaterialTheme.colorScheme.surfaceContainer, Modifier.pop(word.text)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    WordBody(word, big = true)
                    Spacer(Modifier.height(12.dp))
                    Text(meaning, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    if (speak != null) TextButton(onClick = { speak(word.text) }) { Text(stringResource(R.string.gate_listen)) }
                }
            }
        },
        actions = { MainButton(stringResource(R.string.kumon_got_it), Modifier.fillMaxWidth(), onClick = onNext) },
    )
}

@Composable
private fun wordMeaning(word: KumonWord): String =
    if (stringResource(R.string.content_lang) == "pt") word.pt else word.en

@Composable
private fun QuestionScreen(
    q: KumonQuestion,
    right: KumonState.Feedback?,
    text: String,
    onText: (String) -> Unit,
    onChoice: (Int) -> Unit,
    onTyped: () -> Boolean,
    onDontKnow: () -> Unit,
) {
    PromptWithControls(
        prompt = { PromptCard(q, right) },
        controls = {
            if (q.kind == KumonKind.READ) {
                var invalid by androidx.compose.runtime.remember { mutableStateOf(false) }
                val submit = { if (text.isNotBlank()) invalid = !onTyped() }
                RomajiField(
                    text, stringResource(R.string.kumon_type_hint),
                    error = if (invalid) stringResource(R.string.study_not_syllable) else null,
                    onText = { invalid = false; onText(it) }, onSubmit = submit,
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { invalid = false; onDontKnow() }, enabled = right == null, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.study_dont_know), textAlign = TextAlign.Center)
                    }
                    MainButton(stringResource(R.string.study_check), Modifier.weight(1f), enabled = right == null && text.isNotBlank(), onClick = submit)
                }
            } else {
                q.options.withIndex().chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { (i, option) ->
                            OptionTile(option, right != null && option == q.correct, Modifier.weight(1f).heightIn(min = 72.dp)) { onChoice(i) }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                TextButton(onClick = onDontKnow, enabled = right == null, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.study_dont_know), textAlign = TextAlign.Center)
                }
            }
        },
    )
}

@Composable
private fun PromptCard(q: KumonQuestion, right: KumonState.Feedback?) {
    val label = when (q.kind) {
        KumonKind.FIND -> R.string.kumon_q_find
        KumonKind.READ -> R.string.kumon_q_read
        KumonKind.SENTENCE -> R.string.kumon_q_sentence
    }
    val container by animateColorAsState(
        if (right != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        tween(220), label = "prompt",
    )
    Box(Modifier.fillMaxHeight()) {
        StudyBlock(container, Modifier.fillMaxHeight().pop(right, enabled = right != null)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (right == null) stringResource(label) else stringResource(R.string.kumon_right),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (right != null) FontWeight.Bold else FontWeight.Medium),
                    color = if (right != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                if (right?.justMastered == true) {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(stringResource(R.string.study_mastered), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    when (q.kind) {
                        KumonKind.FIND -> {
                            val (emoji, meaning) = q.prompt.split("  ", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
                            Text(emoji, fontSize = 72.sp)
                            Text(meaning, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        }
                        KumonKind.READ -> {
                            FittedText(q.word.text, Modifier.weight(1f).fillMaxWidth())
                            Text(q.word.emoji + "  " + wordMeaning(q.word), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                        KumonKind.SENTENCE -> {
                            val s = q.sentence
                            Text(
                                if (right != null) s!!.jp.replace("＿", q.word.text) else s!!.jp,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Medium), textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                if (stringResource(R.string.content_lang) == "pt") s.pt else s.en,
                                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                            )
                        }
                    }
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
private fun WrongScreen(s: KumonState.Feedback, onNext: () -> Unit) {
    val q = s.question
    ContentWithActions(
        content = {
            Text(
                stringResource(R.string.kumon_wrong),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp).shake(s).semantics { liveRegion = LiveRegionMode.Polite },
            )
            StudyBlock(MaterialTheme.colorScheme.errorContainer) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    WordBody(q.word, big = false)
                    Spacer(Modifier.height(12.dp))
                    Text(wordMeaning(q.word), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                }
            }
        },
        actions = { MainButton(stringResource(R.string.study_continue), Modifier.fillMaxWidth(), onClick = onNext) },
    )
}

@Composable
private fun SummaryScreen(summary: KumonSummary, onAgain: () -> Unit, onClose: () -> Unit) {
    val perfect = summary.questions >= 5 && summary.firstTryRight == summary.questions
    val celebrate = summary.mastered.isNotEmpty() || perfect
    val haptics = rememberHaptics()
    LaunchedEffect(Unit) { if (celebrate) { haptics.celebrate(); Sfx.play(Sfx.Sound.CELEBRATE) } }
    ContentWithActions(
        content = {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(top = 16.dp)) {
                    Text(stringResource(R.string.kumon_headline), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
                    if (summary.questions > 0) {
                        Text(
                            stringResource(R.string.kumon_score, summary.firstTryRight, summary.questions),
                            style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp).pop(Unit),
                        )
                    }
                }
                if (celebrate) {
                    val c = MaterialTheme.colorScheme
                    Burst(Unit, listOf(c.primary, c.tertiary, c.secondary), Modifier.matchParentSize())
                }
            }
            WordGroup(R.string.kumon_mastered_words, summary.mastered, highlight = true)
            WordGroup(R.string.kumon_new_words, summary.introduced)
            WordGroup(R.string.kumon_coming_back, summary.comingBack.distinct())
        },
        actions = {
            MainButton(stringResource(R.string.kumon_again), Modifier.fillMaxWidth(), onClick = onAgain)
            TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.kumon_close)) }
        },
    )
}

@Composable
private fun WordGroup(title: Int, words: List<KumonWord>, highlight: Boolean = false) {
    if (words.isEmpty()) return
    Spacer(Modifier.height(16.dp))
    StudyBlock(if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            words.forEach {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(it.emoji, fontSize = 22.sp, modifier = Modifier.size(32.dp))
                    Text(it.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(end = 12.dp))
                    Text(wordMeaning(it), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
