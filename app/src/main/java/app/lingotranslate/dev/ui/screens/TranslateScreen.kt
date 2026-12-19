package app.lingotranslate.dev.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lingotranslate.core.model.DictionaryDetails
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.DictionarySenseGroup
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.TranslationHistoryItem
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.components.IconBadge
import app.lingotranslate.dev.ui.components.PillTag
import app.lingotranslate.dev.ui.components.StatusBanner
import app.lingotranslate.dev.ui.theme.ExpressiveShapes
import app.lingotranslate.dev.ui.theme.LingoMotion
import app.lingotranslate.dev.ui.viewmodel.TranslateEvent
import app.lingotranslate.dev.ui.viewmodel.TranslateUiState
import app.lingotranslate.dev.ui.viewmodel.TranslateViewModel
import app.lingotranslate.dev.util.Intents
import app.lingotranslate.dev.util.TtsError
import app.lingotranslate.dev.util.languageLabel
import app.lingotranslate.dev.util.rememberTtsController
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Translator workspace embedded in the merged Home screen.
 * Successful online results deliberately avoid prominent "from Baidu" source chips; only
 * offline-demo and fallback states show a notice.
 */
@Composable
fun TranslatorWorkspace(
    viewModel: TranslateViewModel,
    classroomMode: Boolean,
    snackbarHostState: SnackbarHostState,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val tts = rememberTtsController()

    val tooLongMessage = stringResource(R.string.input_too_long, TranslateViewModel.MAX_INPUT_LENGTH)
    val copiedMessage = stringResource(R.string.translate_copied)
    val copyFailedMessage = stringResource(R.string.translate_copy_failed)
    val shareTitle = stringResource(R.string.translate_share_title)
    val shareUnavailable = stringResource(R.string.share_unavailable)
    val clipboardEmpty = stringResource(R.string.clipboard_empty)
    val voicePermissionDenied = stringResource(R.string.translate_voice_permission_denied)
    val voiceUnavailable = stringResource(R.string.translate_voice_unavailable)
    val voicePrompt = stringResource(R.string.translate_voice_prompt)
    val appSettingsLabel = stringResource(R.string.action_app_settings)
    val addedVocab = stringResource(R.string.translate_saved_vocab)
    val duplicateVocab = stringResource(R.string.translate_duplicate_vocab)
    val needWord = stringResource(R.string.translate_vocab_need_word)
    val genericError = stringResource(R.string.error_generic)
    val ttsUnavailable = stringResource(R.string.translate_tts_unavailable)
    val ttsUnsupported = stringResource(R.string.translate_tts_language_unsupported)
    val ttsInitFailed = stringResource(R.string.translate_tts_init_failed)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                TranslateEvent.ADDED_VOCAB -> addedVocab
                TranslateEvent.DUPLICATE_VOCAB -> duplicateVocab
                TranslateEvent.NOT_A_WORD -> needWord
                TranslateEvent.FAILED -> genericError
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    // Clipboard suggestion is evaluated only when Home resumes; nothing is read in background.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, clipboard) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pasted = runCatching { clipboard.getText()?.text }.getOrNull()
                if (!pasted.isNullOrBlank()) viewModel.onClipboardAvailable(pasted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val recognized = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!recognized.isNullOrBlank()) viewModel.onInputChange(recognized)
            else scope.launch { snackbarHostState.showSnackbar(voiceUnavailable) }
        } else {
            scope.launch { snackbarHostState.showSnackbar(voiceUnavailable) }
        }
    }

    fun launchVoiceRecognizer() {
        val source = viewModel.ui.value.sourceLang
        val languageTag = when (source) {
            Language.AUTO -> Locale.getDefault().toLanguageTag()
            Language.ZH -> "zh-CN"
            Language.EN -> "en-US"
            Language.JA -> "ja-JP"
            Language.KO -> "ko-KR"
            Language.FR -> "fr-FR"
            Language.DE -> "de-DE"
            Language.ES -> "es-ES"
            Language.RU -> "ru-RU"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            scope.launch { snackbarHostState.showSnackbar(voiceUnavailable) }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            launchVoiceRecognizer()
        } else {
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = voicePermissionDenied,
                    actionLabel = appSettingsLabel,
                    withDismissAction = true
                )
                if (result == SnackbarResult.ActionPerformed) Intents.openAppSettings(context)
            }
        }
    }

    val onInputChange: (String) -> Unit = { value ->
        if (value.length > TranslateViewModel.MAX_INPUT_LENGTH) {
            scope.launch { snackbarHostState.showSnackbar(tooLongMessage) }
        }
        viewModel.onInputChange(value)
    }

    val onVoiceClick: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchVoiceRecognizer() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val onPasteClick: () -> Unit = {
        val pasted = runCatching { clipboard.getText()?.text }.getOrNull()
        if (pasted.isNullOrBlank()) {
            scope.launch { snackbarHostState.showSnackbar(clipboardEmpty) }
        } else {
            if (pasted.length > TranslateViewModel.MAX_INPUT_LENGTH) {
                scope.launch { snackbarHostState.showSnackbar(tooLongMessage) }
            }
            viewModel.onInputChange(pasted)
        }
    }

    val onCopyClick: () -> Unit = {
        val text = viewModel.ui.value.result?.translatedText.orEmpty()
        if (text.isNotBlank()) {
            runCatching { clipboard.setText(AnnotatedString(text)) }
                .onSuccess { scope.launch { snackbarHostState.showSnackbar(copiedMessage) } }
                .onFailure { scope.launch { snackbarHostState.showSnackbar(copyFailedMessage) } }
        }
    }

    val onShareClick: () -> Unit = {
        val current = viewModel.ui.value
        val result = current.result
        if (result != null) {
            val shareBody = context.getString(R.string.translate_share_text, current.input.trim(), result.translatedText)
            if (!Intents.shareText(context, shareBody, shareTitle)) {
                scope.launch { snackbarHostState.showSnackbar(shareUnavailable) }
            }
        }
    }

    val currentHistory: TranslationHistoryItem? = remember(history, state.input, state.result) {
        val result = state.result
        if (result == null) null else history.firstOrNull {
            it.sourceText == state.input.trim() && it.translatedText == result.translatedText
        }
    }

    val inputBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TranslateLanguageBar(
                state = state,
                onSourceSelected = viewModel::onSourceSelected,
                onTargetSelected = viewModel::onTargetSelected,
                onSwap = viewModel::swapLanguages
            )
            TranslateInputCard(
                state = state,
                classroomMode = classroomMode,
                onInputChange = onInputChange,
                onTranslate = viewModel::translate,
                onClear = viewModel::clearInput,
                onPaste = onPasteClick,
                onVoice = onVoiceClick,
                onApplyClipboard = viewModel::applyClipboardSuggestion,
                onDismissClipboard = viewModel::dismissClipboardSuggestion
            )
        }
    }
    val resultBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.error != null) {
                TranslateErrorCard(message = state.error.orEmpty(), onRetry = viewModel::retry)
            }
            TranslateResultArea(
                state = state,
                classroomMode = classroomMode,
                currentHistory = currentHistory,
                onCopy = onCopyClick,
                onShare = onShareClick,
                onSpeakSource = {
                    state.result?.let { speak(state.input.trim(), it.detectedSource) }
                },
                onSpeakResult = {
                    state.result?.let { speak(it.translatedText, it.targetLanguage) }
                },
                onToggleFavorite = { currentHistory?.let(viewModel::toggleHistoryFavorite) },
                onAddVocabulary = viewModel::addResultToVocabulary
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.translate_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onOpenHistory,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.home_history))
            }
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val twoPane = maxWidth >= 860.dp
            if (twoPane) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) { inputBlock() }
                    Box(modifier = Modifier.weight(1f)) { resultBlock() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    inputBlock()
                    resultBlock()
                }
            }
        }
    }
}

@Composable
private fun TranslateLanguageBar(
    state: TranslateUiState,
    onSourceSelected: (Language) -> Unit,
    onTargetSelected: (Language) -> Unit,
    onSwap: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LanguageSelector(
                label = stringResource(R.string.translate_source_lang),
                selected = state.sourceLang,
                options = Language.sourceLanguages,
                onSelect = onSourceSelected,
                modifier = Modifier.weight(1f)
            )
            FilledIconButton(
                onClick = onSwap,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = stringResource(R.string.translate_source_lang) + " / " +
                        stringResource(R.string.translate_target_lang)
                )
            }
            LanguageSelector(
                label = stringResource(R.string.translate_target_lang),
                selected = state.targetLang,
                options = Language.targetLanguages,
                onSelect = onTargetSelected,
                modifier = Modifier.weight(1f)
            )
        }
        if (state.sourceLang == Language.AUTO && state.detectedLang != null) {
            Row(modifier = Modifier.padding(start = 4.dp)) {
                PillTag(
                    text = stringResource(R.string.translate_detected, languageLabel(state.detectedLang)),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun LanguageSelector(
    label: String,
    selected: Language,
    options: List<Language>,
    onSelect: (Language) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = ExpressiveShapes.card(mirror = true, radius = 20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = languageLabel(selected),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 420.dp)
        ) {
            options.forEach { language ->
                DropdownMenuItem(
                    text = { Text(languageLabel(language)) },
                    onClick = {
                        expanded = false
                        onSelect(language)
                    },
                    leadingIcon = {
                        if (language == selected) Icon(Icons.Filled.Check, contentDescription = null)
                        else Spacer(Modifier.size(24.dp))
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranslateInputCard(
    state: TranslateUiState,
    classroomMode: Boolean,
    onInputChange: (String) -> Unit,
    onTranslate: () -> Unit,
    onClear: () -> Unit,
    onPaste: () -> Unit,
    onVoice: () -> Unit,
    onApplyClipboard: () -> Unit,
    onDismissClipboard: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card(mirror = false, radius = 30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 14.dp)) {
            TextField(
                value = state.input,
                onValueChange = onInputChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 128.dp, max = 250.dp),
                placeholder = {
                    Text(
                        text = stringResource(R.string.translate_input_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                },
                textStyle = if (classroomMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.translate_chars,
                        state.input.length,
                        TranslateViewModel.MAX_INPUT_LENGTH
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.input.length >= TranslateViewModel.MAX_INPUT_LENGTH) {
                        MaterialTheme.colorScheme.error
                    } else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp)
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onPaste,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.translate_paste))
                }
                IconButton(onClick = onVoice, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.translate_voice_input),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (state.input.isNotEmpty()) {
                    IconButton(onClick = onClear, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.translate_clear_input),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (state.clipboardSuggestion != null) {
                Spacer(Modifier.height(8.dp))
                val preview = state.clipboardSuggestion.replace(Regex("\\s+"), " ").take(36)
                StatusBanner(
                    message = stringResource(R.string.translate_clipboard_suggestion) + ": $preview",
                    icon = Icons.Filled.ContentPaste,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    actionText = stringResource(R.string.translate_clipboard_apply),
                    onAction = onApplyClipboard,
                    onDismiss = onDismissClipboard
                )
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onTranslate,
                enabled = state.input.isNotBlank() && !state.isTranslating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = CircleShape
            ) {
                if (state.isTranslating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.translate_translating), fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.translate_translate), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TranslateErrorCard(message: String, onRetry: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card(mirror = true, radius = 22.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ErrorOutline, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onRetry) {
                Text(
                    text = stringResource(R.string.action_retry),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranslateResultArea(
    state: TranslateUiState,
    classroomMode: Boolean,
    currentHistory: TranslationHistoryItem?,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSpeakSource: () -> Unit,
    onSpeakResult: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddVocabulary: () -> Unit
) {
    val result = state.result
    AnimatedContent(
        targetState = result,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = LingoMotion.spatial())) togetherWith
                (fadeOut(tween(120)) + scaleOut(targetScale = 0.98f))
        },
        contentKey = { it?.translatedText?.hashCode() ?: -1 },
        label = "resultCardTransition"
    ) { shown ->
        if (shown == null) {
            ResultPlaceholder(classroomMode = classroomMode)
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = LingoMotion.spatial()),
                shape = ExpressiveShapes.card(mirror = true, radius = 30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Only exceptional states (offline demo / fallback) carry a source-like notice.
                    if (shown.isDemo || currentHistory != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (shown.isDemo) {
                                PillTag(
                                    text = stringResource(R.string.translate_provider_demo),
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            if (currentHistory != null) {
                                FavoriteButton(isFavorite = currentHistory.isFavorite, onClick = onToggleFavorite)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    val fallbackReason = shown.fallbackReason
                    if (shown.isFallback && fallbackReason != null) {
                        StatusBanner(
                            message = fallbackReason,
                            icon = Icons.Filled.Info,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            iconTint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PillTag(
                                    text = stringResource(R.string.label_original),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = onSpeakSource, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = stringResource(R.string.translate_speak_source),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            SelectionContainer {
                                Text(
                                    text = state.input.trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PillTag(
                            text = stringResource(R.string.label_translation),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onSpeakResult, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.translate_speak_result),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    AnimatedContent(
                        targetState = shown.translatedText,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(100)) },
                        label = "translationText"
                    ) { translated ->
                        SelectionContainer {
                            Text(
                                text = translated,
                                style = if (classroomMode) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 2.dp)
                            )
                        }
                    }

                    val note = shown.note
                    if (shown.isDemo && !note.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    val details = shown.dictionaryDetails
                    val localEntry = shown.dictionaryEntry
                    if (details != null && details.hasContent) {
                        Spacer(Modifier.height(14.dp))
                        RichDictionaryPanel(details = details)
                    } else if (localEntry != null) {
                        Spacer(Modifier.height(14.dp))
                        LocalDictionaryPanel(entry = localEntry)
                    }

                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCopy,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.translate_copy), fontWeight = FontWeight.SemiBold)
                        }
                        FilledTonalButton(
                            onClick = onShare,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.translate_share))
                        }
                        FilledTonalButton(
                            onClick = onAddVocabulary,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.translate_add_vocab))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1.08f else 1f,
        animationSpec = LingoMotion.spatialFast(),
        label = "favoriteScale"
    )
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = stringResource(
                if (isFavorite) R.string.translate_unfavorite else R.string.translate_favorite
            ),
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        )
    }
}

@Composable
private fun ResultPlaceholder(classroomMode: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card(mirror = true, radius = 30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = if (classroomMode) 38.dp else 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.size(70.dp),
                shape = ExpressiveShapes.cookie,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(30.dp))
                }
            }
            Text(
                text = stringResource(R.string.translate_result_placeholder),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.translate_result_placeholder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RichDictionaryPanel(details: DictionaryDetails) {
    var expanded by remember(details) { mutableStateOf(false) }
    val totalSenses = details.groups.sumOf { it.definitions.size }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = LingoMotion.spatial()),
        shape = ExpressiveShapes.card(mirror = false, radius = 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    size = 42.dp,
                    iconSize = 21.dp,
                    shape = ExpressiveShapes.byHash(details.word.hashCode()),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.translate_dictionary_rich),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = details.word,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (details.phoneticUs.isNotBlank() || details.phoneticUk.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (details.phoneticUk.isNotBlank()) {
                                Text(
                                    text = if (details.phoneticUk.startsWith("拼音")) {
                                        details.phoneticUk
                                    } else {
                                        "${stringResource(R.string.translate_phonetic_uk)} ${formatPhonetic(details.phoneticUk)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (details.phoneticUs.isNotBlank()) {
                                Text(
                                    text = "${stringResource(R.string.translate_phonetic_us)} ${formatPhonetic(details.phoneticUs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (details.groups.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                details.groups.forEach { group ->
                    SenseGroupBlock(group = group, expanded = expanded)
                }
                if (totalSenses > 4) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (expanded) {
                                stringResource(R.string.translate_show_less_senses)
                            } else {
                                stringResource(R.string.translate_show_more_senses, totalSenses)
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (details.forms.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = stringResource(R.string.translate_word_forms),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        details.forms.forEach { form ->
                            PillTag(
                                text = "${form.name} ${form.value}",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (details.examples.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.translate_examples),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    details.examples.forEachIndexed { index, example ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = if (index % 2 == 0) {
                                ExpressiveShapes.card(mirror = false, radius = 16.dp)
                            } else {
                                ExpressiveShapes.card(mirror = true, radius = 16.dp)
                            },
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = example.english,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = example.chinese,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SenseGroupBlock(group: DictionarySenseGroup, expanded: Boolean) {
    val visible = if (expanded) group.definitions else group.definitions.take(4)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        PillTag(
            text = group.partOfSpeech.ifBlank { "释义" },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        visible.forEachIndexed { index, definition ->
            Row(modifier = Modifier.padding(start = 2.dp), verticalAlignment = Alignment.Top) {
                Text(
                    text = "${index + 1}.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(22.dp)
                )
                Text(
                    text = definition,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun formatPhonetic(raw: String): String {
    val value = raw.trim()
    if (value.isEmpty()) return value
    return if (value.startsWith("拼音") || (value.startsWith("/") && value.endsWith("/"))) value else "/$value/"
}

@Composable
private fun LocalDictionaryPanel(entry: DictionaryEntry) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card(mirror = false, radius = 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    size = 42.dp,
                    iconSize = 21.dp,
                    shape = ExpressiveShapes.byHash(entry.word.hashCode()),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.translate_dictionary_rich),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.word,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatPhonetic(entry.phonetic),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            PillTag(
                text = entry.partOfSpeech.ifBlank { "释义" },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(text = entry.definitionZh, style = MaterialTheme.typography.bodyMedium)
            if (entry.exampleEn.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.translate_examples),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = entry.exampleEn,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (entry.exampleZh.isNotBlank()) {
                            Text(
                                text = entry.exampleZh,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
