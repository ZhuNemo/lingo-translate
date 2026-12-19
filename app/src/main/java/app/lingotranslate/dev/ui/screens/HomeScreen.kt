package app.lingotranslate.dev.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.ExamTag
import app.lingotranslate.core.model.Language
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.components.EmptyState
import app.lingotranslate.dev.ui.components.IconBadge
import app.lingotranslate.dev.ui.components.LingoIconButton
import app.lingotranslate.dev.ui.components.PillTag
import app.lingotranslate.dev.ui.components.SpringCard
import app.lingotranslate.dev.ui.components.StatusBanner
import app.lingotranslate.dev.ui.components.WordTile
import app.lingotranslate.dev.ui.theme.ExpressiveShapes
import app.lingotranslate.dev.ui.viewmodel.AppViewModel
import app.lingotranslate.dev.ui.viewmodel.HomeEvent
import app.lingotranslate.dev.ui.viewmodel.HomeViewModel
import app.lingotranslate.dev.ui.viewmodel.TranslateViewModel
import app.lingotranslate.dev.util.TtsError
import app.lingotranslate.dev.util.examTagColors
import app.lingotranslate.dev.util.examTagLabel
import app.lingotranslate.dev.util.rememberIsOnline
import app.lingotranslate.dev.util.rememberTtsController
import java.time.LocalTime
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/** Home merges the translator, daily word and exam libraries. Settings lives in the top-right corner. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDictionary: (ExamTag?) -> Unit
) {
    val translateViewModel: TranslateViewModel = koinViewModel()
    val homeViewModel: HomeViewModel = koinViewModel()
    val appViewModel: AppViewModel = koinViewModel()
    val ui by homeViewModel.ui.collectAsStateWithLifecycle()
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val isOnline by rememberIsOnline()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val tts = rememberTtsController()

    val addedMessage = stringResource(R.string.home_added_word)
    val existsMessage = stringResource(R.string.home_word_exists)
    val samplesNoneMessage = stringResource(R.string.vocab_samples_none)
    val errorMessage = stringResource(R.string.error_generic)
    val ttsUnavailable = stringResource(R.string.translate_tts_unavailable)
    val ttsUnsupported = stringResource(R.string.translate_tts_language_unsupported)
    val ttsInitFailed = stringResource(R.string.translate_tts_init_failed)

    LaunchedEffect(homeViewModel) {
        homeViewModel.events.collect { event ->
            val message = when (event) {
                HomeEvent.Added -> addedMessage
                HomeEvent.Exists -> existsMessage
                is HomeEvent.SamplesAdded -> if (event.count > 0) {
                    context.getString(R.string.vocab_samples_added, event.count)
                } else samplesNoneMessage
                HomeEvent.Failed -> errorMessage
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val speak: (String, Language) -> Unit = { text, language ->
        tts.speak(text, language) { error ->
            val message = when (error) {
                TtsError.INIT_FAILED -> ttsInitFailed
                TtsError.UNSUPPORTED_LANGUAGE -> ttsUnsupported
                TtsError.UNAVAILABLE -> ttsUnavailable
            }
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
    }

    val greeting = stringResource(
        when (LocalTime.now().hour) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..17 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        }
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = ExpressiveShapes.cookie,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.home_brand_tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    LingoIconButton(
                        icon = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.home_settings),
                        onClick = onOpenSettings,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 1000.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GreetingCard(
                            greeting = greeting,
                            onStartTranslate = {
                                scope.launch { listState.animateScrollToItem(1) }
                            },
                            onOpenDictionary = { onOpenDictionary(null) }
                        )
                        if (!isOnline) {
                            StatusBanner(
                                message = stringResource(R.string.home_offline_banner),
                                icon = Icons.Filled.WifiOff,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                item {
                    TranslatorWorkspace(
                        viewModel = translateViewModel,
                        classroomMode = settings.classroomMode,
                        snackbarHostState = snackbarHostState,
                        onOpenHistory = onOpenHistory
                    )
                }

                item {
                    DailyWordSection(
                        word = ui.wordOfTheDay,
                        isAdded = ui.wordOfTheDay?.let { daily ->
                            ui.vocabulary.any { it.word.equals(daily.word, ignoreCase = true) }
                        } == true,
                        onSpeak = { daily -> speak(daily.word, Language.EN) },
                        onAdd = { daily -> homeViewModel.addWord(daily) }
                    )
                }

                item {
                    ExamLibrariesSection(dictionary = ui.dictionary, onOpenDictionary = onOpenDictionary)
                }
            }
        }
    }
}

/** Restored greeting card: gradient hero with greeting, tagline and quick actions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GreetingCard(
    greeting: String,
    onStartTranslate: () -> Unit,
    onOpenDictionary: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.card(mirror = false, radius = 32.dp))
            .background(Brush.linearGradient(listOf(colors.primary, colors.tertiary)))
    ) {
        // Decorative translucent circles, kept inside the clip of the expressive card shape.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 46.dp, y = (-52).dp)
                .size(168.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.11f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 26.dp, y = 38.dp)
                .size(110.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.09f))
        )
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimary.copy(alpha = 0.92f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "  ·  ${stringResource(R.string.home_greeting_subtitle)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onPrimary.copy(alpha = 0.78f)
                )
            }
            Text(
                text = stringResource(R.string.home_hero_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimary
            )
            Text(
                text = stringResource(R.string.home_hero_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimary.copy(alpha = 0.86f),
                modifier = Modifier.widthIn(max = 480.dp)
            )
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartTranslate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.onPrimary,
                        contentColor = colors.primary
                    )
                ) {
                    Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.home_start_translate), fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = onOpenDictionary,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.onPrimary.copy(alpha = 0.16f),
                        contentColor = colors.onPrimary
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.home_browse_dictionary))
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    subtitle: String? = null
) {
    Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = if (icon != null) 27.dp else 0.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyWordSection(
    word: DictionaryEntry?,
    isAdded: Boolean,
    onSpeak: (DictionaryEntry) -> Unit,
    onAdd: (DictionaryEntry) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(
            title = stringResource(R.string.home_word_of_day),
            icon = Icons.Filled.AutoAwesome
        )
        if (word == null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.card(radius = 28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Text(
                    text = stringResource(R.string.home_no_dictionary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
            return@Column
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.card(mirror = false, radius = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    WordTile(word = word.word, size = 54.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = word.word,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = word.phonetic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${word.partOfSpeech}  ${word.definitionZh}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    LingoIconButton(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.vocab_speak),
                        onClick = { onSpeak(word) },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ExpressiveShapes.card(mirror = true, radius = 18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(text = word.exampleEn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = word.exampleZh,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    word.examTags.take(3).forEach { key ->
                        val tag = ExamTag.fromKey(key)
                        if (tag != null) {
                            val (container, content) = examTagColors(tag)
                            PillTag(text = examTagLabel(tag), containerColor = container, contentColor = content)
                        }
                    }
                    if (word.band.isNotBlank()) {
                        PillTag(
                            text = word.band,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    FilledTonalButton(
                        onClick = { onAdd(word) },
                        enabled = !isAdded,
                        shape = androidx.compose.foundation.shape.CircleShape
                    ) {
                        Icon(
                            imageVector = if (isAdded) Icons.Filled.Check else Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (isAdded) R.string.home_added else R.string.home_add_word),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamLibrariesSection(
    dictionary: List<DictionaryEntry>,
    onOpenDictionary: (ExamTag?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(
            title = stringResource(R.string.home_exam_libraries),
            icon = Icons.Filled.School,
            subtitle = stringResource(R.string.home_exam_libraries_desc)
        )
        if (dictionary.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.card(mirror = true, radius = 26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                EmptyState(
                    icon = Icons.Filled.School,
                    title = stringResource(R.string.home_no_dictionary),
                    description = stringResource(R.string.home_exam_libraries_desc),
                    compact = true
                )
            }
            return@Column
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(ExamTag.entries, key = { it.key }) { tag ->
                val (container, content) = examTagColors(tag)
                val count = dictionary.count { entry -> entry.examTags.any { it.equals(tag.key, ignoreCase = true) } }
                val shape = when (tag.ordinal % 4) {
                    0 -> ExpressiveShapes.card(mirror = false, radius = 26.dp)
                    1 -> ExpressiveShapes.arch
                    2 -> ExpressiveShapes.card(mirror = true, radius = 26.dp)
                    else -> ExpressiveShapes.cookie7
                }
                SpringCard(
                    onClick = { onOpenDictionary(tag) },
                    modifier = Modifier.width(148.dp),
                    shape = shape,
                    containerColor = container,
                    contentColor = content
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconBadge(
                            icon = Icons.Filled.School,
                            containerColor = content.copy(alpha = 0.12f),
                            contentColor = content,
                            size = 38.dp,
                            iconSize = 20.dp,
                            shape = ExpressiveShapes.byHash(tag.key.hashCode())
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = examTagLabel(tag),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.home_exam_count, count),
                            style = MaterialTheme.typography.bodySmall,
                            color = content.copy(alpha = 0.8f),
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    }
}
