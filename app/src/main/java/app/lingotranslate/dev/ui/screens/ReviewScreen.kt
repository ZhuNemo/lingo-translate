package app.lingotranslate.dev.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lingotranslate.core.model.ExamTag
import app.lingotranslate.core.model.ReviewRating
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.components.EmptyState
import app.lingotranslate.dev.ui.components.PageLoading
import app.lingotranslate.dev.ui.components.PillTag
import app.lingotranslate.dev.ui.components.WordTile
import app.lingotranslate.dev.ui.viewmodel.ReviewMode
import app.lingotranslate.dev.ui.viewmodel.ReviewUiState
import app.lingotranslate.dev.ui.viewmodel.ReviewViewModel
import app.lingotranslate.dev.util.examTagColors
import app.lingotranslate.dev.util.examTagLabel
import app.lingotranslate.dev.util.masteryLabel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(onGoVocabulary: () -> Unit) {
    val viewModel: ReviewViewModel = koinViewModel()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.onScreenEntered()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.review_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReviewMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = ui.mode == mode,
                            onClick = { viewModel.setMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ReviewMode.entries.size),
                            label = {
                                Text(
                                    text = reviewModeLabel(mode),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                when {
                    ui.isLoading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        PageLoading(message = stringResource(R.string.label_loading))
                    }

                    ui.mode == ReviewMode.QUIZ && !ui.quizAvailable -> ReviewEmptyContent(
                        icon = Icons.Filled.Quiz,
                        title = stringResource(R.string.review_quiz_need_more_title),
                        description = stringResource(R.string.review_quiz_need_more_desc),
                        actionText = stringResource(R.string.review_add_samples),
                        onAction = viewModel::addSampleWords,
                        secondaryActionText = stringResource(R.string.review_go_vocabulary),
                        onSecondaryAction = onGoVocabulary
                    )

                    ui.finished && ui.totalQuestions == 0 && ui.mode == ReviewMode.WRONG -> ReviewEmptyContent(
                        icon = Icons.Filled.CheckCircle,
                        title = stringResource(R.string.review_empty_wrong_title),
                        description = stringResource(R.string.review_empty_wrong_desc),
                        actionText = stringResource(R.string.review_add_samples),
                        onAction = viewModel::addSampleWords,
                        secondaryActionText = stringResource(R.string.review_go_vocabulary),
                        onSecondaryAction = onGoVocabulary
                    )

                    ui.finished && ui.totalQuestions == 0 -> ReviewEmptyContent(
                        icon = Icons.Filled.Style,
                        title = stringResource(R.string.review_empty_title),
                        description = stringResource(R.string.review_empty_desc),
                        actionText = stringResource(R.string.review_add_samples),
                        onAction = viewModel::addSampleWords,
                        secondaryActionText = stringResource(R.string.review_go_vocabulary),
                        onSecondaryAction = onGoVocabulary
                    )

                    ui.finished -> ReviewCompletion(
                        state = ui,
                        onRestart = viewModel::restart,
                        onGoVocabulary = onGoVocabulary
                    )

                    ui.mode == ReviewMode.QUIZ -> ReviewQuiz(
                        state = ui,
                        onSelectOption = viewModel::selectOption,
                        onNext = viewModel::nextQuestion
                    )

                    else -> ReviewFlashcard(
                        state = ui,
                        onReveal = viewModel::revealAnswer,
                        onRate = viewModel::rate
                    )
                }
            }
        }
    }
}

@Composable
private fun reviewModeLabel(mode: ReviewMode): String = stringResource(
    when (mode) {
        ReviewMode.FLASHCARD -> R.string.review_mode_cards
        ReviewMode.QUIZ -> R.string.review_mode_quiz
        ReviewMode.WRONG -> R.string.review_mode_wrong
    }
)

@Composable
private fun ReviewEmptyContent(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionText: String,
    onAction: () -> Unit,
    secondaryActionText: String,
    onSecondaryAction: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        EmptyState(
            icon = icon,
            title = title,
            description = description,
            actionText = actionText,
            onAction = onAction,
            secondaryActionText = secondaryActionText,
            onSecondaryAction = onSecondaryAction
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewFlashcard(
    state: ReviewUiState,
    onReveal: () -> Unit,
    onRate: (ReviewRating) -> Unit
) {
    val entry = state.current ?: return
    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.review_progress, state.index + 1, state.totalQuestions),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (entry.wrongCount > 0) {
                PillTag(
                    text = "${stringResource(R.string.review_wrong_badge)} ×${entry.wrongCount}",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (state.index + if (state.revealed) 1 else 0) / state.totalQuestions.coerceAtLeast(1).toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        Spacer(Modifier.height(12.dp))

        if (!state.revealed) {
            Surface(
                onClick = onReveal,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    WordTile(word = entry.word, size = 64.dp)
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (entry.phonetic.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = entry.phonetic,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (entry.examTags.isNotEmpty() || entry.tags.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            entry.examTags.forEach { key ->
                                val tag = ExamTag.fromKey(key)
                                if (tag != null) {
                                    val (container, content) = examTagColors(tag)
                                    PillTag(text = examTagLabel(tag), containerColor = container, contentColor = content)
                                }
                            }
                            entry.tags.forEach { tag ->
                                PillTag(
                                    text = tag,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = stringResource(R.string.review_tap_to_reveal),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onReveal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.review_show_answer), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (entry.phonetic.isNotBlank() || entry.partOfSpeech.isNotBlank()) {
                        Text(
                            text = listOf(entry.phonetic, entry.partOfSpeech).filter { it.isNotBlank() }.joinToString("  "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.review_answer_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = entry.meaning,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (entry.example.isNotBlank() || entry.exampleTranslation.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.review_example_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (entry.example.isNotBlank()) {
                                    Text(text = entry.example, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (entry.exampleTranslation.isNotBlank()) {
                                    Text(
                                        text = entry.exampleTranslation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "${stringResource(R.string.vocab_mastery)}：${masteryLabel(entry.mastery)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.review_rating_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onRate(ReviewRating.AGAIN) },
                    enabled = !state.busy,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(
                        text = stringResource(R.string.review_rating_again),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = { onRate(ReviewRating.HARD) },
                    enabled = !state.busy,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Text(
                        text = stringResource(R.string.review_rating_hard),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { onRate(ReviewRating.GOOD) },
                    enabled = !state.busy,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.review_rating_good),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewQuiz(
    state: ReviewUiState,
    onSelectOption: (Int) -> Unit,
    onNext: () -> Unit
) {
    val entry = state.current ?: return
    val optionLabels = listOf("A", "B", "C", "D")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.review_quiz_question, state.index + 1),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.review_progress, state.index + 1, state.totalQuestions),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { (state.index + if (state.answered) 1 else 0) / state.totalQuestions.coerceAtLeast(1).toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillTag(
                    text = stringResource(R.string.review_quiz_prompt),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = entry.word,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold
                )
                if (entry.phonetic.isNotBlank() || entry.partOfSpeech.isNotBlank()) {
                    Text(
                        text = listOf(entry.phonetic, entry.partOfSpeech).filter { it.isNotBlank() }.joinToString("  "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (entry.examTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        entry.examTags.forEach { key ->
                            val tag = ExamTag.fromKey(key)
                            if (tag != null) {
                                val (container, content) = examTagColors(tag)
                                PillTag(text = examTagLabel(tag), containerColor = container, contentColor = content)
                            }
                        }
                    }
                }
            }
        }

        state.options.forEachIndexed { index, option ->
            val isCorrectOption = index == state.correctIndex
            val isSelected = state.selectedIndex == index
            val containerColor: Color
            val contentColor: Color
            val borderColor: Color
            when {
                state.answered && isCorrectOption -> {
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    borderColor = MaterialTheme.colorScheme.primary
                }
                state.answered && isSelected -> {
                    containerColor = MaterialTheme.colorScheme.errorContainer
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                    borderColor = MaterialTheme.colorScheme.error
                }
                else -> {
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    contentColor = MaterialTheme.colorScheme.onSurface
                    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .then(
                        if (!state.answered) Modifier.clickable { onSelectOption(index) } else Modifier
                    ),
                shape = RoundedCornerShape(20.dp),
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(1.5.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = contentColor.copy(alpha = 0.10f),
                        contentColor = contentColor,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = optionLabels.getOrElse(index) { (index + 1).toString() },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.answered && isCorrectOption) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    } else if (state.answered && isSelected) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        if (state.answered) {
            val correct = state.selectedIndex == state.correctIndex
            val correctAnswer = state.options.getOrNull(state.correctIndex).orEmpty()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = if (correct) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                contentColor = if (correct) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
            ) {
                Text(
                    text = if (correct) {
                        stringResource(R.string.review_quiz_correct)
                    } else {
                        stringResource(R.string.review_quiz_wrong, correctAnswer)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    text = stringResource(
                        if (state.index + 1 >= state.totalQuestions) R.string.action_done else R.string.review_next_question
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ReviewCompletion(
    state: ReviewUiState,
    onRestart: () -> Unit,
    onGoVocabulary: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(84.dp),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(42.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.review_finished_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.review_finished_desc, state.correctCount, state.wrongCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompletionStat(
                value = state.totalQuestions.toString(),
                label = stringResource(R.string.review_stat_total),
                modifier = Modifier.weight(1f)
            )
            CompletionStat(
                value = state.correctCount.toString(),
                label = stringResource(R.string.review_stat_correct),
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
            CompletionStat(
                value = state.wrongCount.toString(),
                label = stringResource(R.string.review_stat_wrong),
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onRestart,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.review_restart), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        FilledTonalButton(
            onClick = onGoVocabulary,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(stringResource(R.string.review_go_vocabulary))
        }
    }
}

@Composable
private fun CompletionStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
