package app.lingotranslate.dev.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lingotranslate.core.model.AppLanguage
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderType
import app.lingotranslate.core.model.ThemeMode
import app.lingotranslate.dev.BuildConfig
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.components.ConfirmDialog
import app.lingotranslate.dev.ui.components.LingoBottomSheet
import app.lingotranslate.dev.ui.components.LingoIconButton
import app.lingotranslate.dev.ui.components.PillTag
import app.lingotranslate.dev.ui.components.SettingDivider
import app.lingotranslate.dev.ui.components.SettingRow
import app.lingotranslate.dev.ui.components.SettingSection
import app.lingotranslate.dev.ui.components.SettingSwitchRow
import app.lingotranslate.dev.ui.components.StatusBanner
import app.lingotranslate.dev.ui.theme.ExpressiveShapes
import app.lingotranslate.dev.ui.theme.LingoMotion
import app.lingotranslate.dev.ui.theme.SeedPalettes
import app.lingotranslate.dev.ui.viewmodel.SettingsEvent
import app.lingotranslate.dev.ui.viewmodel.SettingsViewModel
import app.lingotranslate.dev.util.languageLabel
import app.lingotranslate.dev.util.maskAppId
import app.lingotranslate.dev.util.paletteLabel
import app.lingotranslate.dev.util.providerTypeLabel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private enum class SettingsPage(val titleRes: Int) {
    ROOT(R.string.settings_title),
    APPEARANCE(R.string.settings_page_appearance),
    THEME(R.string.settings_row_theme),
    TEXT(R.string.settings_row_text),
    TRANSLATION(R.string.settings_page_translation),
    LANGUAGE(R.string.settings_row_language),
    SERVICE(R.string.settings_row_service),
    INPUT(R.string.settings_row_input),
    DATA(R.string.settings_page_data),
    WEBDAV(R.string.settings_row_webdav),
    ABOUT(R.string.settings_page_about),
    LICENSE(R.string.settings_about_license),
    PRIVACY(R.string.settings_about_privacy),
    CREDITS(R.string.settings_about_credits)
}

private enum class SettingsConfirm { CLEAR_HISTORY, CLEAR_VOCAB }

/** Hierarchy depth used to choose forward (push) vs backward (pop) transitions. */
private fun SettingsPage.depth(): Int = when (this) {
    SettingsPage.ROOT -> 0
    SettingsPage.APPEARANCE,
    SettingsPage.TRANSLATION,
    SettingsPage.DATA,
    SettingsPage.ABOUT -> 1
    else -> 2
}

private const val BAIDU_PLATFORM_URL = "https://fanyi-api.baidu.com/"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onClose: () -> Unit) {
    val viewModel: SettingsViewModel = koinViewModel()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cacheSize by viewModel.cacheSize.collectAsStateWithLifecycle()
    val webDavState by viewModel.webDavState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val stack = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf(SettingsPage.ROOT.name) }
    val page = SettingsPage.entries.firstOrNull { it.name == stack.lastOrNull() } ?: SettingsPage.ROOT

    var showApiSheet by rememberSaveable { mutableStateOf(false) }
    var showSourceLangDialog by rememberSaveable { mutableStateOf(false) }
    var showTargetLangDialog by rememberSaveable { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<SettingsConfirm?>(null) }

    fun navigate(target: SettingsPage) {
        if (stack.lastOrNull() != target.name) stack.add(target.name)
    }

    fun goBack() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex) else onClose()
    }

    BackHandler(onBack = ::goBack)

    val dynamicSupported = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    val genericError = stringResource(R.string.error_generic)
    val apiSummary = when {
        settings.hasStoredBaiduConfig -> context.getString(
            R.string.settings_api_configured,
            maskAppId(settings.baiduAppId)
        )
        settings.hasBuildBaiduConfig -> context.getString(
            R.string.settings_api_build_configured,
            maskAppId(settings.buildBaiduAppId)
        )
        else -> context.getString(R.string.settings_api_not_configured)
    }

    LaunchedEffect(page) {
        if (page == SettingsPage.DATA || page == SettingsPage.WEBDAV) viewModel.refreshCacheSize()
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                SettingsEvent.ApiSaved -> context.getString(R.string.settings_api_saved)
                SettingsEvent.ApiCleared -> context.getString(R.string.settings_api_cleared)
                SettingsEvent.ApiNeedAppId -> context.getString(R.string.settings_api_need_app_id)
                SettingsEvent.ApiNeedSecret -> context.getString(R.string.settings_api_need_secret)
                is SettingsEvent.CacheCleared -> context.getString(R.string.settings_cache_cleared, event.count)
                SettingsEvent.HistoryCleared -> context.getString(R.string.settings_history_cleared)
                SettingsEvent.VocabularyCleared -> context.getString(R.string.settings_vocab_cleared)
                is SettingsEvent.WebDavMessage -> event.message
                SettingsEvent.Failed -> genericError
            }
            snackbarHostState.showSnackbar(message)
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
                        text = stringResource(page.titleRes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    LingoIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        onClick = ::goBack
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
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (targetState.depth() > initialState.depth()) {
                        // Push: child slides in from the right, parent leaves to the left.
                        (fadeIn(tween(200)) + slideInHorizontally(
                            initialOffsetX = { it / 8 },
                            animationSpec = LingoMotion.spatial()
                        )) togetherWith (fadeOut(tween(120)) + slideOutHorizontally(
                            targetOffsetX = { -it / 12 },
                            animationSpec = LingoMotion.spatialFast()
                        ))
                    } else {
                        // Pop: parent returns from the left, child leaves to the right.
                        (fadeIn(tween(220)) + slideInHorizontally(
                            initialOffsetX = { -it / 10 },
                            animationSpec = LingoMotion.spatial()
                        )) togetherWith (fadeOut(tween(120)) + slideOutHorizontally(
                            targetOffsetX = { it / 8 },
                            animationSpec = LingoMotion.spatialFast()
                        ))
                    }
                },
                label = "settingsPageTransition"
            ) { current ->
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 6.dp, bottom = 36.dp)
                ) {
                    when (current) {
                        SettingsPage.ROOT -> SettingsRootPage(onNavigate = ::navigate)
                        SettingsPage.APPEARANCE -> AppearancePage(onNavigate = ::navigate)
                        SettingsPage.THEME -> ThemeSettingsPage(
                            settings = settings,
                            dynamicSupported = dynamicSupported,
                            onThemeMode = viewModel::setThemeMode,
                            onDynamicColor = viewModel::setDynamicColor,
                            onSeedColor = viewModel::setSeedColor,
                            onAmoled = viewModel::setAmoled
                        )
                        SettingsPage.TEXT -> TextSettingsPage(
                            settings = settings,
                            onClassroom = viewModel::setClassroom
                        )
                        SettingsPage.TRANSLATION -> TranslationSettingsPage(
                            settings = settings,
                            onNavigate = ::navigate
                        )
                        SettingsPage.LANGUAGE -> LanguageSettingsPage(
                            settings = settings,
                            onLanguage = viewModel::setAppLanguage,
                            onPickSource = { showSourceLangDialog = true },
                            onPickTarget = { showTargetLangDialog = true }
                        )
                        SettingsPage.SERVICE -> ServiceSettingsPage(
                            settings = settings,
                            apiSummary = apiSummary,
                            onProvider = viewModel::setProvider,
                            onOnlineDictionary = viewModel::setOnlineDictionary,
                            onOpenApi = { showApiSheet = true }
                        )
                        SettingsPage.INPUT -> InputSettingsPage(
                            settings = settings,
                            onClipboard = viewModel::setClipboardAutoRead
                        )
                        SettingsPage.DATA -> DataSettingsPage(
                            cacheSize = cacheSize,
                            onOpenWebDav = { navigate(SettingsPage.WEBDAV) },
                            onClearCache = viewModel::clearCache,
                            onClearHistory = { confirm = SettingsConfirm.CLEAR_HISTORY },
                            onClearVocabulary = { confirm = SettingsConfirm.CLEAR_VOCAB }
                        )
                        SettingsPage.WEBDAV -> WebDavSettingsPage(
                            settings = settings,
                            syncState = webDavState,
                            viewModel = viewModel
                        )
                        SettingsPage.ABOUT -> AboutSettingsPage(onNavigate = ::navigate)
                        SettingsPage.LICENSE, SettingsPage.PRIVACY, SettingsPage.CREDITS -> InfoPage(current)
                    }
                }
            }
        }
    }

    if (showApiSheet) {
        ApiConfigSheet(
            settings = settings,
            onDismiss = { showApiSheet = false },
            onSave = { appId, secret ->
                viewModel.saveBaiduConfig(appId, secret)
                showApiSheet = false
            },
            onClear = {
                viewModel.clearBaiduConfig()
                showApiSheet = false
            },
            onOpenPlatform = { runCatching { uriHandler.openUri(BAIDU_PLATFORM_URL) } }
        )
    }

    if (showSourceLangDialog) {
        LanguagePickDialog(
            title = stringResource(R.string.settings_language_source),
            options = Language.sourceLanguages,
            selected = settings.defaultSourceLanguage,
            onSelect = viewModel::setDefaultSourceLanguage,
            onDismiss = { showSourceLangDialog = false }
        )
    }

    if (showTargetLangDialog) {
        LanguagePickDialog(
            title = stringResource(R.string.settings_language_target),
            options = Language.targetLanguages,
            selected = settings.defaultTargetLanguage,
            onSelect = viewModel::setDefaultTargetLanguage,
            onDismiss = { showTargetLangDialog = false }
        )
    }

    confirm?.let { action ->
        val isHistory = action == SettingsConfirm.CLEAR_HISTORY
        ConfirmDialog(
            title = stringResource(
                if (isHistory) R.string.settings_clear_history else R.string.settings_clear_vocab
            ),
            message = stringResource(
                if (isHistory) R.string.settings_clear_history_confirm else R.string.settings_clear_vocab_confirm
            ),
            confirmText = stringResource(R.string.action_clear),
            dismissText = stringResource(R.string.action_cancel),
            destructive = true,
            icon = Icons.Filled.DeleteOutline,
            onConfirm = {
                if (isHistory) viewModel.clearHistory() else viewModel.clearVocabulary()
            },
            onDismiss = { confirm = null }
        )
    }
}

@Composable
private fun SettingsRootPage(onNavigate: (SettingsPage) -> Unit) {
    SettingSection(title = stringResource(R.string.settings_root_subtitle)) {
        SettingRow(
            title = stringResource(R.string.settings_page_appearance),
            subtitle = stringResource(R.string.settings_page_appearance_desc),
            leadingIcon = Icons.Filled.Palette,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.APPEARANCE) }
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_page_translation),
            subtitle = stringResource(R.string.settings_page_translation_desc),
            leadingIcon = Icons.Filled.Translate,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.TRANSLATION) }
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_page_data),
            subtitle = stringResource(R.string.settings_page_data_desc),
            leadingIcon = Icons.Filled.CloudQueue,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.DATA) }
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_page_about),
            subtitle = stringResource(R.string.settings_page_about_desc),
            leadingIcon = Icons.Filled.Info,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.ABOUT) }
        )
    }
}

@Composable
private fun AppearancePage(onNavigate: (SettingsPage) -> Unit) {
    SettingSection(title = stringResource(R.string.settings_page_appearance)) {
        SettingRow(
            title = stringResource(R.string.settings_row_theme),
            subtitle = stringResource(R.string.settings_row_theme_desc),
            leadingIcon = Icons.Filled.Palette,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.THEME) }
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_row_text),
            subtitle = stringResource(R.string.settings_row_text_desc),
            leadingIcon = Icons.Filled.FormatSize,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.TEXT) }
        )
    }
}

@Composable
private fun ThemeSettingsPage(
    settings: AppSettings,
    dynamicSupported: Boolean,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onSeedColor: (Long) -> Unit,
    onAmoled: (Boolean) -> Unit
) {
    SettingSection(title = stringResource(R.string.settings_theme_mode)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PageHeader(icon = Icons.Filled.Palette, title = stringResource(R.string.settings_theme_mode))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { onThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                        label = {
                            Text(
                                text = stringResource(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> R.string.settings_theme_system
                                        ThemeMode.LIGHT -> R.string.settings_theme_light
                                        ThemeMode.DARK -> R.string.settings_theme_dark
                                    }
                                ),
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }
    }

    SettingSection(title = stringResource(R.string.settings_row_theme)) {
        SettingSwitchRow(
            title = stringResource(R.string.settings_dynamic_color),
            subtitle = stringResource(
                if (dynamicSupported) R.string.settings_dynamic_color_desc
                else R.string.settings_dynamic_color_unsupported
            ),
            checked = settings.dynamicColor && dynamicSupported,
            onCheckedChange = onDynamicColor,
            leadingIcon = Icons.Filled.BrightnessAuto,
            enabled = dynamicSupported
        )
        SettingDivider()
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PageHeader(icon = Icons.Filled.Palette, title = stringResource(R.string.settings_seed_color))
            SeedPalettePicker(
                selectedArgb = settings.seedColorArgb,
                dynamicActive = settings.dynamicColor && dynamicSupported,
                onSelect = onSeedColor
            )
        }
        SettingDivider()
        SettingSwitchRow(
            title = stringResource(R.string.settings_amoled),
            subtitle = stringResource(
                if (settings.themeMode == ThemeMode.LIGHT) {
                    R.string.settings_amoled_desc_light
                } else {
                    R.string.settings_amoled_desc
                }
            ),
            checked = settings.amoledBlack,
            onCheckedChange = onAmoled,
            leadingIcon = Icons.Filled.BrightnessAuto
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeedPalettePicker(
    selectedArgb: Long,
    dynamicActive: Boolean,
    onSelect: (Long) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SeedPalettes.forEach { palette ->
            val selected = palette.argb == selectedArgb && !dynamicActive
            Surface(
                onClick = { onSelect(palette.argb) },
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(palette.argb))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = paletteLabel(palette.id),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun TextSettingsPage(settings: AppSettings, onClassroom: (Boolean) -> Unit) {
    SettingSection(title = stringResource(R.string.settings_row_text)) {
        SettingSwitchRow(
            title = stringResource(R.string.settings_classroom),
            subtitle = stringResource(R.string.settings_classroom_desc),
            checked = settings.classroomMode,
            onCheckedChange = onClassroom,
            leadingIcon = Icons.Filled.Translate
        )
        SettingDivider()
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.settings_text_preview_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.card(mirror = false, radius = 24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.settings_text_preview_body),
                        style = if (settings.classroomMode) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_text_system_font),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TranslationSettingsPage(settings: AppSettings, onNavigate: (SettingsPage) -> Unit) {
    SettingSection(title = stringResource(R.string.settings_page_translation)) {
        SettingRow(
            title = stringResource(R.string.settings_row_language),
            subtitle = stringResource(R.string.settings_row_language_desc),
            leadingIcon = Icons.Filled.Language,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.LANGUAGE) }
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_row_service),
            subtitle = providerTypeLabel(settings.providerType),
            leadingIcon = Icons.Filled.CloudQueue,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.SERVICE) }
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_row_input),
            subtitle = stringResource(R.string.settings_row_input_desc),
            leadingIcon = Icons.Filled.ContentPaste,
            trailingContent = { Chevron() },
            onClick = { onNavigate(SettingsPage.INPUT) }
        )
    }
}

@Composable
private fun LanguageSettingsPage(
    settings: AppSettings,
    onLanguage: (AppLanguage) -> Unit,
    onPickSource: () -> Unit,
    onPickTarget: () -> Unit
) {
    SettingSection(title = stringResource(R.string.settings_language_ui_title)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PageHeader(icon = Icons.Filled.Language, title = stringResource(R.string.settings_language_ui_title))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AppLanguage.entries.forEachIndexed { index, language ->
                    SegmentedButton(
                        selected = settings.appLanguage == language,
                        onClick = { onLanguage(language) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = AppLanguage.entries.size),
                        label = {
                            Text(
                                text = stringResource(
                                    when (language) {
                                        AppLanguage.SYSTEM -> R.string.settings_lang_system
                                        AppLanguage.ZH_CN -> R.string.settings_lang_zh
                                        AppLanguage.EN -> R.string.settings_lang_en
                                    }
                                ),
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }
    }
    SettingSection(title = stringResource(R.string.settings_row_language)) {
        SettingRow(
            title = stringResource(R.string.settings_language_source),
            subtitle = languageLabel(settings.defaultSourceLanguage),
            leadingIcon = Icons.Filled.Translate,
            trailingContent = { Chevron() },
            onClick = onPickSource
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_language_target),
            subtitle = languageLabel(settings.defaultTargetLanguage),
            leadingIcon = Icons.Filled.Language,
            trailingContent = { Chevron() },
            onClick = onPickTarget
        )
    }
}

@Composable
private fun ServiceSettingsPage(
    settings: AppSettings,
    apiSummary: String,
    onProvider: (ProviderType) -> Unit,
    onOnlineDictionary: (Boolean) -> Unit,
    onOpenApi: () -> Unit
) {
    SettingSection(title = stringResource(R.string.settings_row_service)) {
        ProviderType.entries.forEachIndexed { index, type ->
            ProviderOptionRow(
                type = type,
                selected = settings.providerType == type,
                onClick = { onProvider(type) }
            )
            if (index != ProviderType.entries.lastIndex) SettingDivider()
        }
    }
    SettingSection(title = stringResource(R.string.settings_api_row_title)) {
        SettingRow(
            title = stringResource(R.string.settings_api_row_title),
            subtitle = apiSummary,
            leadingIcon = Icons.Filled.Api,
            trailingContent = { Chevron() },
            onClick = onOpenApi
        )
        SettingDivider()
        SettingSwitchRow(
            title = stringResource(R.string.settings_online_dictionary),
            subtitle = stringResource(R.string.settings_online_dictionary_desc),
            checked = settings.onlineDictionaryEnabled,
            onCheckedChange = onOnlineDictionary,
            leadingIcon = Icons.AutoMirrored.Filled.MenuBook
        )
    }
    Text(
        text = stringResource(R.string.settings_service_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
    )
}

@Composable
private fun ProviderOptionRow(type: ProviderType, selected: Boolean, onClick: () -> Unit) {
    val description = stringResource(
        when (type) {
            ProviderType.AUTO -> R.string.settings_provider_auto_desc
            ProviderType.BAIDU -> R.string.settings_provider_baidu_desc
            ProviderType.OFFLINE -> R.string.settings_provider_offline_desc
        }
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = providerTypeLabel(type),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InputSettingsPage(settings: AppSettings, onClipboard: (Boolean) -> Unit) {
    SettingSection(title = stringResource(R.string.settings_row_input)) {
        SettingSwitchRow(
            title = stringResource(R.string.settings_input_clipboard_title),
            subtitle = stringResource(R.string.settings_input_clipboard_desc),
            checked = settings.clipboardAutoRead,
            onCheckedChange = onClipboard,
            leadingIcon = Icons.Filled.ContentPaste
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_input_voice_title),
            subtitle = stringResource(R.string.settings_input_voice_desc),
            leadingIcon = Icons.Filled.Mic
        )
    }
}

@Composable
private fun DataSettingsPage(
    cacheSize: Int,
    onOpenWebDav: () -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    onClearVocabulary: () -> Unit
) {
    SettingSection(title = stringResource(R.string.settings_page_data)) {
        SettingRow(
            title = stringResource(R.string.settings_row_webdav),
            subtitle = stringResource(R.string.settings_row_webdav_desc),
            leadingIcon = Icons.Filled.CloudQueue,
            trailingContent = { Chevron() },
            onClick = onOpenWebDav
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_row_cache),
            subtitle = stringResource(R.string.settings_row_cache_desc, cacheSize),
            leadingIcon = Icons.Filled.CleaningServices,
            trailingContent = { Chevron() },
            onClick = onClearCache
        )
    }
    SettingSection(title = stringResource(R.string.settings_danger_zone)) {
        SettingRow(
            title = stringResource(R.string.settings_row_clear_history),
            subtitle = stringResource(R.string.settings_row_clear_history_desc),
            leadingIcon = Icons.Filled.History,
            leadingContentColor = MaterialTheme.colorScheme.error,
            titleColor = MaterialTheme.colorScheme.error,
            trailingContent = { Chevron() },
            onClick = onClearHistory
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_row_clear_vocab),
            subtitle = stringResource(R.string.settings_row_clear_vocab_desc),
            leadingIcon = Icons.Filled.DeleteOutline,
            leadingContentColor = MaterialTheme.colorScheme.error,
            titleColor = MaterialTheme.colorScheme.error,
            trailingContent = { Chevron() },
            onClick = onClearVocabulary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutSettingsPage(onNavigate: (SettingsPage) -> Unit) {
    Column {
        SettingSection(title = stringResource(R.string.settings_page_about)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.size(68.dp),
                    shape = ExpressiveShapes.cookie,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(34.dp))
                    }
                }
                Text(
                    text = stringResource(R.string.settings_about_app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.home_brand_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillTag(
                        text = "${stringResource(R.string.settings_about_version_label)} ${BuildConfig.VERSION_NAME}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = BuildConfig.APPLICATION_ID,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SettingDivider()
            SettingRow(
                title = stringResource(R.string.settings_about_license),
                leadingIcon = Icons.Filled.Info,
                trailingContent = { Chevron() },
                onClick = { onNavigate(SettingsPage.LICENSE) }
            )
            SettingDivider()
            SettingRow(
                title = stringResource(R.string.settings_about_privacy),
                leadingIcon = Icons.Filled.Lock,
                trailingContent = { Chevron() },
                onClick = { onNavigate(SettingsPage.PRIVACY) }
            )
            SettingDivider()
            SettingRow(
                title = stringResource(R.string.settings_about_credits),
                leadingIcon = Icons.Filled.AutoAwesome,
                trailingContent = { Chevron() },
                onClick = { onNavigate(SettingsPage.CREDITS) }
            )
        }
        Text(
            text = "LingoTranslate · MIT · v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 8.dp)
        )
    }
}

@Composable
private fun InfoPage(page: SettingsPage) {
    val titleRes = when (page) {
        SettingsPage.LICENSE -> R.string.settings_about_license
        SettingsPage.PRIVACY -> R.string.settings_about_privacy
        else -> R.string.settings_about_credits
    }
    val bodyRes = when (page) {
        SettingsPage.LICENSE -> R.string.settings_sheet_license_body
        SettingsPage.PRIVACY -> R.string.settings_sheet_privacy_body
        else -> R.string.settings_sheet_credits_body
    }
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.card(mirror = false, radius = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .padding(start = 6.dp, end = 4.dp)
                            .size(28.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = stringResource(bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PageHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .padding(start = 6.dp, end = 4.dp)
                .size(24.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Chevron() {
    Icon(
        imageVector = Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ApiConfigSheet(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onClear: () -> Unit,
    onOpenPlatform: () -> Unit
) {
    var appId by remember { mutableStateOf(settings.baiduAppId) }
    var secret by remember { mutableStateOf("") }
    var secretVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    val hasStoredSecret = settings.baiduSecretKey.isNotBlank()
    val appIdRequired = stringResource(R.string.settings_api_need_app_id)
    val secretRequired = stringResource(R.string.settings_api_need_secret)

    LingoBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_api_sheet_title)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.settings_api_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (settings.hasBuildBaiduConfig) {
                StatusBanner(
                    message = stringResource(R.string.settings_api_build_hint),
                    icon = Icons.Filled.Info,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            OutlinedTextField(
                value = appId,
                onValueChange = { appId = it; localError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_api_app_id)) },
                placeholder = { Text(stringResource(R.string.settings_api_app_id_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            OutlinedTextField(
                value = secret,
                onValueChange = { secret = it; localError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_api_secret)) },
                placeholder = {
                    Text(
                        stringResource(
                            if (hasStoredSecret) R.string.settings_api_secret_keep
                            else R.string.settings_api_secret_hint
                        )
                    )
                },
                singleLine = true,
                visualTransformation = if (secretVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { secretVisible = !secretVisible }) {
                        Icon(
                            imageVector = if (secretVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = stringResource(R.string.settings_api_masked)
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp)
            )
            if (localError != null) {
                Text(
                    text = localError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            TextButton(onClick = onOpenPlatform) {
                Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.settings_api_open_platform))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onClear,
                    enabled = settings.hasStoredBaiduConfig,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.settings_api_clear), maxLines = 1)
                }
                Button(
                    onClick = {
                        val id = appId.trim()
                        val key = secret.trim()
                        localError = when {
                            id.isEmpty() -> appIdRequired
                            key.isEmpty() && !hasStoredSecret -> secretRequired
                            else -> null
                        }
                        if (id.isNotEmpty() && (key.isNotEmpty() || hasStoredSecret)) {
                            onSave(id, key)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.settings_api_save), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LanguagePickDialog(
    title: String,
    options: List<Language>,
    selected: Language,
    onSelect: (Language) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                options.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ExpressiveShapes.card(mirror = true, radius = 16.dp))
                            .clickable {
                                onSelect(language)
                                onDismiss()
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = language == selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(text = languageLabel(language), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
