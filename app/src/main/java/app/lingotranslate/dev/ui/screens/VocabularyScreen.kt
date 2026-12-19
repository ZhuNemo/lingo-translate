package app.lingotranslate.dev.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lingotranslate.core.model.ExamTag
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.components.ConfirmDialog
import app.lingotranslate.dev.ui.components.EmptyState
import app.lingotranslate.dev.ui.components.LingoBottomSheet
import app.lingotranslate.dev.ui.components.LingoIconButton
import app.lingotranslate.dev.ui.components.MasteryIndicator
import app.lingotranslate.dev.ui.components.PillTag
import app.lingotranslate.dev.ui.components.WordTile
import app.lingotranslate.dev.ui.viewmodel.VocabEvent
import app.lingotranslate.dev.ui.viewmodel.VocabFilter
import app.lingotranslate.dev.ui.viewmodel.VocabularyViewModel
import app.lingotranslate.dev.util.TtsError
import app.lingotranslate.dev.util.examTagColors
import app.lingotranslate.dev.util.examTagLabel
import app.lingotranslate.dev.util.masteryLabel
import app.lingotranslate.dev.util.rememberTtsController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(onOpenDictionary: () -> Unit) {
    val viewModel: VocabularyViewModel = koinViewModel()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val tts = rememberTtsController()

    var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<VocabularyEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<VocabularyEntry?>(null) }

    val selectedEntry = detailId?.let { id -> ui.all.firstOrNull { it.id == id } }

    val wordAdded = stringResource(R.string.vocab_word_added)
    val wordExists = stringResource(R.string.vocab_word_exists)
    val wordUpdated = stringResource(R.string.vocab_word_updated)
    val wordDeleted = stringResource(R.string.vocab_word_deleted)
    val samplesNone = stringResource(R.string.vocab_samples_none)
    val genericError = stringResource(R.string.error_generic)
    val exportFailed = stringResource(R.string.vocab_export_failed)
    val exportEmpty = stringResource(R.string.vocab_export_empty)
    val ttsUnavailable = stringResource(R.string.translate_tts_unavailable)
    val ttsUnsupported = stringResource(R.string.translate_tts_language_unsupported)
    val ttsInitFailed = stringResource(R.string.translate_tts_init_failed)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                VocabEvent.Added -> wordAdded
                VocabEvent.Exists -> wordExists
                VocabEvent.Updated -> wordUpdated
                VocabEvent.Deleted -> wordDeleted
                is VocabEvent.SamplesAdded -> if (event.count > 0) {
                    context.getString(R.string.vocab_samples_added, event.count)
                } else samplesNone
                VocabEvent.Failed -> genericError
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val count = viewModel.ui.value.all.size
            val csv = viewModel.buildCsv()
            val success = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open output stream")
            }.isSuccess
            val message = if (success) context.getString(R.string.vocab_export_success, count) else exportFailed
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
    }

    val launchExport: () -> Unit = {
        if (viewModel.ui.value.all.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar(exportEmpty) }
        } else {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
            exportLauncher.launch("lingo-vocabulary-$stamp.csv")
        }
    }

    val speakWord: (VocabularyEntry) -> Unit = { entry ->
        tts.speak(entry.word, Language.EN) { error ->
            val message = when (error) {
                TtsError.INIT_FAILED -> ttsInitFailed
                TtsError.UNSUPPORTED_LANGUAGE -> ttsUnsupported
                TtsError.UNAVAILABLE -> ttsUnavailable
            }
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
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
                        text = stringResource(R.string.vocab_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    LingoIconButton(
                        icon = Icons.Filled.FileDownload,
                        contentDescription = stringResource(R.string.cd_vocab_export),
                        onClick = launchExport,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_vocab_add))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    OutlinedTextField(
                        value = ui.query,
                        onValueChange = viewModel::setQuery,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.vocab_search_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (ui.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setQuery("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(26.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VocabFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = ui.filter == filter,
                                onClick = { viewModel.setFilter(filter) },
                                label = { Text(filterLabel(filter)) }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when {
                        ui.all.isEmpty() -> item {
                            EmptyState(
                                icon = Icons.Filled.Style,
                                title = stringResource(R.string.vocab_empty_title),
                                description = stringResource(R.string.vocab_empty_desc),
                                actionText = stringResource(R.string.vocab_add_samples),
                                onAction = viewModel::addSampleWords,
                                secondaryActionText = stringResource(R.string.vocab_go_dictionary),
                                onSecondaryAction = onOpenDictionary,
                                modifier = Modifier.padding(top = 20.dp)
                            )
                        }
                        ui.filtered.isEmpty() -> item {
                            EmptyState(
                                icon = Icons.Filled.Search,
                                title = stringResource(R.string.vocab_no_results_title),
                                description = stringResource(R.string.vocab_no_results_desc),
                                actionText = stringResource(R.string.vocab_clear_filters),
                                onAction = viewModel::clearFilters,
                                compact = true
                            )
                        }
                        else -> items(ui.filtered, key = { it.id }) { entry ->
                            VocabularyCard(
                                entry = entry,
                                onClick = { detailId = entry.id },
                                onToggleFavorite = { viewModel.toggleFavorite(entry) },
                                onSpeak = { speakWord(entry) }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        LingoBottomSheet(
            onDismissRequest = { detailId = null },
            title = stringResource(R.string.vocab_detail_title)
        ) {
            WordDetailContent(
                entry = entry,
                onSpeak = { speakWord(entry) },
                onToggleFavorite = { viewModel.toggleFavorite(entry) },
                onMarkMastered = { viewModel.markMastered(entry) },
                onEdit = {
                    detailId = null
                    editingEntry = entry
                },
                onDelete = { deleteTarget = entry }
            )
        }
    }

    if (showAddSheet) {
        WordEditSheet(
            initial = null,
            onDismiss = { showAddSheet = false },
            onSave = { entry ->
                viewModel.addWord(entry)
                showAddSheet = false
            }
        )
    }

    editingEntry?.let { entry ->
        WordEditSheet(
            initial = entry,
            onDismiss = { editingEntry = null },
            onSave = { updated ->
                viewModel.updateWord(updated)
                editingEntry = null
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.vocab_delete_title),
            message = stringResource(R.string.vocab_delete_desc),
            confirmText = stringResource(R.string.action_delete),
            dismissText = stringResource(R.string.action_cancel),
            destructive = true,
            icon = Icons.Filled.DeleteOutline,
            onConfirm = {
                if (detailId == target.id) detailId = null
                viewModel.deleteWord(target.id)
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun filterLabel(filter: VocabFilter): String = stringResource(
    when (filter) {
        VocabFilter.ALL -> R.string.vocab_filter_all
        VocabFilter.LEARNING -> R.string.vocab_filter_learning
        VocabFilter.MASTERED -> R.string.vocab_filter_mastered
        VocabFilter.FAVORITE -> R.string.vocab_filter_favorite
        VocabFilter.WRONG -> R.string.vocab_filter_wrong
    }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VocabularyCard(
    entry: VocabularyEntry,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSpeak: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)) {
            WordTile(word = entry.word, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.phonetic.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = entry.phonetic,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = if (entry.partOfSpeech.isBlank()) entry.meaning else "${entry.partOfSpeech}  ${entry.meaning}",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.examTags.isNotEmpty() || entry.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    MasteryIndicator(mastery = entry.mastery)
                    Text(
                        text = masteryLabel(entry.mastery),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.wrongCount > 0) {
                        Text(
                            text = "· ${stringResource(R.string.review_wrong_badge)} ${entry.wrongCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (entry.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.cd_vocab_favorite),
                        tint = if (entry.isFavorite) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.vocab_speak),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordDetailContent(
    entry: VocabularyEntry,
    onSpeak: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMarkMastered: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WordTile(word = entry.word, size = 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (entry.phonetic.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = entry.phonetic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (entry.partOfSpeech.isNotBlank()) {
                    Text(
                        text = entry.partOfSpeech,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onSpeak) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = stringResource(R.string.vocab_speak),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (entry.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(R.string.cd_vocab_favorite),
                    tint = if (entry.isFavorite) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.review_answer_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(text = entry.meaning, style = MaterialTheme.typography.titleMedium)
            }
        }

        if (entry.example.isNotBlank() || entry.exampleTranslation.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

        if (entry.examTags.isNotEmpty() || entry.tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.vocab_mastery),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(10.dp))
                    MasteryIndicator(mastery = entry.mastery)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = masteryLabel(entry.mastery),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(
                        R.string.vocab_review_stats,
                        entry.reviewCount,
                        entry.correctCount,
                        entry.wrongCount
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.mastery < 3) {
                    OutlinedButton(onClick = onMarkMastered) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.vocab_mark_mastered))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_edit))
            }
            Button(
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_delete))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordEditSheet(
    initial: VocabularyEntry?,
    onDismiss: () -> Unit,
    onSave: (VocabularyEntry) -> Unit
) {
    val key = initial?.id ?: 0L
    var word by remember(key) { mutableStateOf(initial?.word.orEmpty()) }
    var phonetic by remember(key) { mutableStateOf(initial?.phonetic.orEmpty()) }
    var partOfSpeech by remember(key) { mutableStateOf(initial?.partOfSpeech.orEmpty()) }
    var meaning by remember(key) { mutableStateOf(initial?.meaning.orEmpty()) }
    var example by remember(key) { mutableStateOf(initial?.example.orEmpty()) }
    var exampleTranslation by remember(key) { mutableStateOf(initial?.exampleTranslation.orEmpty()) }
    var tagsInput by remember(key) { mutableStateOf(initial?.tags?.joinToString(", ").orEmpty()) }
    var selectedExamTags by remember(key) { mutableStateOf(initial?.examTags?.toSet().orEmpty()) }
    val wordRequired = stringResource(R.string.vocab_required_word)
    val meaningRequired = stringResource(R.string.vocab_required_meaning)
    var validationMessage by remember(key) { mutableStateOf<String?>(null) }

    LingoBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(if (initial == null) R.string.vocab_add_title else R.string.vocab_edit_title)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = word,
                onValueChange = { word = it; validationMessage = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.vocab_field_word)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                isError = validationMessage == wordRequired
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phonetic,
                    onValueChange = { phonetic = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.vocab_field_phonetic)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = partOfSpeech,
                    onValueChange = { partOfSpeech = it },
                    modifier = Modifier.width(112.dp),
                    label = { Text(stringResource(R.string.vocab_field_pos)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }
            OutlinedTextField(
                value = meaning,
                onValueChange = { meaning = it; validationMessage = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.vocab_field_meaning)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                isError = validationMessage == meaningRequired
            )
            OutlinedTextField(
                value = example,
                onValueChange = { example = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.vocab_field_example)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp)
            )
            OutlinedTextField(
                value = exampleTranslation,
                onValueChange = { exampleTranslation = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.vocab_field_example_translation)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp)
            )
            OutlinedTextField(
                value = tagsInput,
                onValueChange = { tagsInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.vocab_field_tags)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            Text(
                text = stringResource(R.string.vocab_field_exam_tags),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ExamTag.entries.forEach { tag ->
                    FilterChip(
                        selected = tag.key in selectedExamTags,
                        onClick = {
                            selectedExamTags = if (tag.key in selectedExamTags) {
                                selectedExamTags - tag.key
                            } else selectedExamTags + tag.key
                        },
                        label = { Text(examTagLabel(tag)) }
                    )
                }
            }
            if (validationMessage != null) {
                Text(
                    text = validationMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val trimmedWord = word.trim()
                        val trimmedMeaning = meaning.trim()
                        validationMessage = when {
                            trimmedWord.isEmpty() -> wordRequired
                            trimmedMeaning.isEmpty() -> meaningRequired
                            else -> null
                        }
                        if (trimmedWord.isNotEmpty() && trimmedMeaning.isNotEmpty()) {
                            val tags = tagsInput.split(Regex("[,，\\s]+"))
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .distinct()
                            val examTags = ExamTag.entries.filter { it.key in selectedExamTags }.map { it.key }
                            val base = initial ?: VocabularyEntry(word = trimmedWord, meaning = trimmedMeaning)
                            onSave(
                                base.copy(
                                    word = trimmedWord,
                                    phonetic = phonetic.trim(),
                                    partOfSpeech = partOfSpeech.trim(),
                                    meaning = trimmedMeaning,
                                    example = example.trim(),
                                    exampleTranslation = exampleTranslation.trim(),
                                    tags = tags,
                                    examTags = examTags
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
