package com.note.fehrist.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.QuizRecords
import com.note.fehrist.ui.LocalStrings
import com.note.fehrist.ui.list.sectionLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    catalog: AccountCatalog?,
    language: AppLanguage,
    listDomain: AccountDomain,
    onOpenAccount: (String) -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val records by viewModel.records.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()

    // Every screen and every new question starts from the top.
    val screenKey = when (val s = state) {
        is QuizState.Setup -> "setup"
        is QuizState.Play -> "play${s.index}"
        is QuizState.Result -> "result"
    }
    LaunchedEffect(screenKey) { scroll.scrollTo(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.quizTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    if (state is QuizState.Play) {
                        TextButton(onClick = viewModel::quit, modifier = Modifier.testTag("quiz_quit")) { Text(strings.quizQuit) }
                    }
                },
            )
        },
    ) { padding ->
        val currentRecords = records
        if (catalog == null || currentRecords == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .wrapContentWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(scroll)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (val s = state) {
                is QuizState.Setup -> QuizSetup(
                    catalog = catalog,
                    language = language,
                    records = currentRecords,
                    listDomain = listDomain,
                    onStart = { viewModel.start(catalog, it, language) },
                )
                is QuizState.Play -> QuizQuestion(
                    catalog = catalog,
                    language = language,
                    progress = s.progress,
                    index = s.index,
                    onHint = viewModel::hint,
                    onAnswer = viewModel::answer,
                    onNext = viewModel::next,
                    onOpenAccount = onOpenAccount,
                )
                is QuizState.Result -> QuizResult(
                    catalog = catalog,
                    language = language,
                    result = s,
                    onAgain = { viewModel.start(catalog, s.progress.config, language) },
                    onRetryMistakes = { viewModel.start(catalog, s.progress.config, language, only = it) },
                    onSetup = viewModel::toSetup,
                    onOpenAccount = onOpenAccount,
                )
            }
        }
    }
}

// ---------- Setup ----------

@Composable
private fun QuizSetup(
    catalog: AccountCatalog,
    language: AppLanguage,
    records: QuizRecords,
    listDomain: AccountDomain,
    onStart: (QuizConfig) -> Unit,
) {
    val strings = LocalStrings.current
    val initial = records.last ?: QuizConfig(listDomain, null, QuizMode.MIXED, QuizLevel.EASY, Quiz.SIZES.first())
    var domainName by rememberSaveable { mutableStateOf(initial.domain.name) }
    var section by rememberSaveable { mutableStateOf(initial.section) }
    var modeName by rememberSaveable { mutableStateOf(initial.mode.name) }
    var levelName by rememberSaveable { mutableStateOf(initial.level.name) }
    var wantedSize by rememberSaveable { mutableStateOf(initial.size) }

    val domain = AccountDomain.valueOf(domainName)
    val mode = QuizMode.valueOf(modeName)
    val level = QuizLevel.valueOf(levelName)
    val domains = AccountDomain.entries.filter { it in catalog.domains }

    // Sections with too few accounts for four options are not offered.
    val sections = remember(catalog, domain, language) {
        catalog.sections(domain).filter {
            Quiz.pool(catalog, domain, it.account.key, language).size >= Quiz.OPTIONS_PER_QUESTION
        }
    }
    val effectiveSection = section.takeIf { key -> sections.any { it.account.key == key } }
    val pool = remember(catalog, domain, effectiveSection, language) { Quiz.pool(catalog, domain, effectiveSection, language) }
    val tooFew = pool.size < Quiz.OPTIONS_PER_QUESTION
    val sizes = Quiz.sizesFor(pool.size)
    val size = minOf(wantedSize, pool.size)
    val config = QuizConfig(domain, effectiveSection, mode, level, size)
    val best = records.best[config.key]
    // A sample question on a real account from the chosen part.
    val sample = pool.firstOrNull { it.depth > 0 && it.account.name[language].length < 40 } ?: pool.firstOrNull()

    Text(strings.quizIntro, style = MaterialTheme.typography.bodyLarge)

    Step(1, strings.quizStepWhat) {
        ChipRow(domains, selected = { it == domain }, label = { strings.domainShort(it) }) {
            domainName = it.name
            section = null
        }
        Text(
            strings.domainFull(domain),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ChipRow(
            listOf<AccountCatalog.Entry?>(null) + sections,
            selected = { it?.account?.key == effectiveSection },
            label = { it?.let { e -> sectionLabel(e.account.name[language]) } ?: strings.allSections },
        ) { section = it?.account?.key }
    }

    Step(2, strings.quizStepHow) {
        OptionCards(QuizMode.entries, selected = mode, onSelect = { modeName = it.name }) { m ->
            Text(strings.quizModeName(m), style = MaterialTheme.typography.titleSmall)
            Text(strings.quizModeHint(m), style = MaterialTheme.typography.bodySmall)
            if (sample != null && m != QuizMode.MIXED) {
                Text(
                    if (m == QuizMode.NAME) strings.quizAskName(sample.account.number)
                    else strings.quizAskNumber(sample.account.name[language]),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    Step(3, strings.quizStepLevel) {
        OptionCards(QuizLevel.entries, selected = level, onSelect = { levelName = it.name }) { l ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                LevelDots(l)
                Spacer(Modifier.width(8.dp))
                Text(strings.quizLevelName(l), style = MaterialTheme.typography.titleSmall)
            }
            Text(strings.quizLevelHint(l), style = MaterialTheme.typography.bodySmall)
        }
    }

    Step(4, strings.quizStepSize) {
        ChipRow(sizes, selected = { it == size }, label = { "$it · ${strings.quizMinutes(Quiz.minutesFor(it))}" }) {
            wantedSize = it
        }
    }

    Button(
        onClick = { onStart(config) },
        enabled = !tooFew,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("quiz_start"),
    ) {
        Text(strings.quizStart, style = MaterialTheme.typography.titleMedium)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
    val note = if (tooFew) strings.quizTooFew else best?.let { strings.quizBest(it.correct, it.total) }
    if (note != null) {
        Text(
            note,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Step(number: Int, title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("$number", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        content()
    }
}

@Composable
private fun <T> ChipRow(values: List<T>, selected: (T) -> Boolean, label: (T) -> String, onSelect: (T) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
        items(values) { item ->
            FilterChip(selected = selected(item), onClick = { onSelect(item) }, label = { Text(label(item), maxLines = 1) })
        }
    }
}

/** Radio buttons as cards: every option has an explanation. */
@Composable
private fun <T> OptionCards(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    content: @Composable (T) -> Unit,
) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    if (isSelected) 2.dp else 1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = isSelected, onClick = { onSelect(option) }, role = Role.RadioButton),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = isSelected, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { content(option) }
                }
            }
        }
    }
}

@Composable
private fun LevelDots(level: QuizLevel) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        QuizLevel.entries.forEach { l ->
            Box(
                Modifier.size(8.dp).background(
                    if (l.ordinal <= level.ordinal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    CircleShape,
                ),
            )
        }
    }
}

// ---------- Question ----------

private val RightColor = Color(0xFF2E7D32)

@Composable
private fun QuizQuestion(
    catalog: AccountCatalog,
    language: AppLanguage,
    progress: QuizProgress,
    index: Int,
    onHint: () -> Unit,
    onAnswer: (String) -> Unit,
    onNext: () -> Unit,
    onOpenAccount: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val question = progress.questions[index]
    val answer = progress.answers.getOrNull(index)
    val answered = answer != null
    val isRight = answer == question.key
    val isLast = index == progress.questions.lastIndex
    val correct = Quiz.countCorrect(progress.questions, progress.answers)
    val hidden = progress.hidden[index].orEmpty()
    val entry = catalog.find(question.key) ?: return
    val account = entry.account
    // Option labels follow the current language, so a language change mid-quiz translates them.
    val label = { key: String ->
        val a = catalog.find(key)?.account
        if (a == null) "" else if (question.kind == QuestionKind.NAME) a.name[language] else a.number
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(strings.quizProgress(index + 1, progress.questions.size), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.Check, contentDescription = null, tint = RightColor, modifier = Modifier.size(18.dp))
        Text("$correct", style = MaterialTheme.typography.labelLarge, color = RightColor)
        Spacer(Modifier.width(12.dp))
        Icon(Icons.Filled.Clear, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
        Text("${progress.answers.size - correct}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
    }

    // A segment per question: green — right, red — wrong.
    Row(Modifier.fillMaxWidth().height(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        progress.questions.forEachIndexed { i, q ->
            val color = when {
                i < progress.answers.size && progress.answers[i] == q.key -> RightColor
                i < progress.answers.size -> MaterialTheme.colorScheme.error
                i == index -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            Box(Modifier.weight(1f).fillMaxHeight().background(color, RoundedCornerShape(3.dp)))
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (question.kind == QuestionKind.NAME) strings.quizAskNameLead else strings.quizAskNumberLead,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            if (question.kind == QuestionKind.NAME) {
                Text(
                    account.number,
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Text(account.name[language], style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        question.options.forEachIndexed { i, key ->
            if (key in hidden) return@forEachIndexed
            OptionButton(
                number = i + 1,
                text = label(key),
                monospace = question.kind == QuestionKind.NUMBER,
                state = when {
                    !answered -> OptionState.Idle
                    key == question.key -> OptionState.Right
                    key == answer -> OptionState.Wrong
                    else -> OptionState.Dim
                },
                onClick = { onAnswer(key) },
            )
        }
    }

    if (!answered) {
        TextButton(
            onClick = onHint,
            enabled = hidden.isEmpty(),
            modifier = Modifier.fillMaxWidth().testTag("quiz_hint"),
        ) { Text(strings.quizHint, textAlign = TextAlign.Center) }
    } else {
        // The answer is explained right away: the quiz teaches, not only checks.
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isRight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (isRight) Icons.Filled.Check else Icons.Filled.Clear, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isRight) strings.quizCorrect else strings.quizWrong, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    (if (isRight) "" else strings.quizRightAnswer + ": ") + "${account.number} – ${account.name[language]}",
                    style = MaterialTheme.typography.bodyLarge,
                )
                entry.parent?.let { parent ->
                    Text(
                        "${strings.quizGroup}: ${parent.account.number} · ${parent.account.name[language]}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onOpenAccount(account.key) }) { Text(strings.quizOpenAccount) }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onNext, modifier = Modifier.testTag("quiz_next")) {
                        Text(if (isLast) strings.quizShowResult else strings.quizNext)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

private enum class OptionState { Idle, Right, Wrong, Dim }

@Composable
private fun OptionButton(number: Int, text: String, monospace: Boolean, state: OptionState, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val border = when (state) {
        OptionState.Right -> RightColor
        OptionState.Wrong -> colors.error
        else -> colors.outlineVariant
    }
    val container = when (state) {
        OptionState.Right -> colors.primaryContainer
        OptionState.Wrong -> colors.errorContainer
        else -> colors.surface
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        border = BorderStroke(if (state == OptionState.Right || state == OptionState.Wrong) 2.dp else 1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = state == OptionState.Idle, role = Role.Button, onClick = onClick)
            .testTag("quiz_option_$number"),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).background(colors.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("$number", style = MaterialTheme.typography.labelLarge) }
            Spacer(Modifier.width(12.dp))
            Text(
                text,
                style = if (monospace) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                fontFamily = if (monospace) FontFamily.Monospace else null,
                color = if (state == OptionState.Dim) colors.onSurfaceVariant else colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            when (state) {
                OptionState.Right -> Icon(Icons.Filled.Check, contentDescription = null, tint = RightColor)
                OptionState.Wrong -> Icon(Icons.Filled.Clear, contentDescription = null, tint = colors.error)
                else -> {}
            }
        }
    }
}

// ---------- Result ----------

private fun formatDuration(ms: Long): String {
    val seconds = Math.round(ms / 1000.0)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun QuizResult(
    catalog: AccountCatalog,
    language: AppLanguage,
    result: QuizState.Result,
    onAgain: () -> Unit,
    onRetryMistakes: (List<Question>) -> Unit,
    onSetup: () -> Unit,
    onOpenAccount: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val p = result.progress
    // After quitting early only the answered questions count.
    val answered = p.questions.take(p.answers.size)
    val correct = Quiz.countCorrect(answered, p.answers)
    val percent = if (answered.isEmpty()) 0 else Math.round(correct * 100f / answered.size)
    val praise = strings.quizPraise[when {
        percent >= 90 -> 0
        percent >= 70 -> 1
        percent >= 50 -> 2
        else -> 3
    }]
    val mistakes = answered.filterIndexed { i, q -> p.answers[i] != q.key }
    val hints = p.hidden.size

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { percent / 100f },
                modifier = Modifier.size(132.dp),
                strokeWidth = 10.dp,
                color = if (percent >= 50) RightColor else MaterialTheme.colorScheme.error,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text("$percent%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text(strings.quizScore(correct, answered.size), style = MaterialTheme.typography.titleLarge)
        Text(praise, style = MaterialTheme.typography.bodyLarge)
        Text(
            "${strings.quizTime} ${formatDuration(result.durationMs)}" + if (hints > 0) " · ${strings.quizHintsUsed(hints)}" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (result.newBest) {
            Text(strings.quizNewBest, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (mistakes.isNotEmpty()) {
            Button(onClick = { onRetryMistakes(mistakes) }, modifier = Modifier.fillMaxWidth().testTag("quiz_retry")) {
                Text("${strings.quizRetryMistakes} · ${mistakes.size}")
            }
            FilledTonalButton(onClick = onAgain, modifier = Modifier.fillMaxWidth()) { Text(strings.quizAgain) }
        } else {
            Button(onClick = onAgain, modifier = Modifier.fillMaxWidth().testTag("quiz_again")) { Text(strings.quizAgain) }
        }
        TextButton(onClick = onSetup, modifier = Modifier.fillMaxWidth()) { Text(strings.quizSettings) }
    }

    Text(strings.quizReview, style = MaterialTheme.typography.titleMedium)
    if (mistakes.isEmpty()) {
        Text(strings.quizNoMistakes, style = MaterialTheme.typography.bodyMedium, color = RightColor)
    }
    // Mistakes first, then the right answers.
    val review = answered.indices.sortedBy { if (p.answers[it] == answered[it].key) 1 else 0 }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        review.forEach { i ->
            val q = answered[i]
            val right = p.answers[i] == q.key
            val account = catalog.find(q.key)?.account ?: return@forEach
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAccount(account.key) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    if (right) Icons.Filled.Check else Icons.Filled.Clear,
                    contentDescription = null,
                    tint = if (right) RightColor else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${account.number} – ${account.name[language]}", style = MaterialTheme.typography.bodyMedium)
                    if (!right) {
                        val yours = catalog.find(p.answers[i])?.account
                        val yoursText = if (yours == null) "" else if (q.kind == QuestionKind.NAME) yours.name[language] else yours.number
                        Row {
                            Text("${strings.quizYourAnswer}: ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                yoursText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textDecoration = TextDecoration.LineThrough,
                            )
                        }
                    }
                    if (i in p.hidden) {
                        Text(strings.quizWithHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
