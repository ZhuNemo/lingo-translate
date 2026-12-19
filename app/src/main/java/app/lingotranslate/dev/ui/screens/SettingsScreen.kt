package app.lingotranslate.dev.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import app.lingotranslate.dev.ui.components.IconBadge
import app.lingotranslate.dev.ui.components.LingoBottomSheet
import app.lingotranslate.dev.ui.components.PillTag
import app.lingotranslate.dev.ui.components.SettingDivider
import app.lingotranslate.dev.ui.components.SettingRow
import app.lingotranslate.dev.ui.components.SettingSection
import app.lingotranslate.dev.ui.components.SettingSwitchRow
import app.lingotranslate.dev.ui.components.StatusBanner
import app.lingotranslate.dev.ui.theme.SeedPalettes
import app.lingotranslate.dev.ui.viewmodel.SettingsEvent
import app.lingotranslate.dev.ui.viewmodel.SettingsViewModel
import app.lingotranslate.dev.util.languageLabel
import app.lingotranslate.dev.util.maskAppId
import app.lingotranslate.dev.util.paletteLabel
import app.lingotranslate.dev.util.providerTypeLabel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private enum class InfoSheet { LICENSE, PRIVACY, CREDITS }
private enum class SettingsConfirm { CLEAR_HISTORY, CLEAR_VOCAB }

private const val BAIDU_PLATFORM_URL = "https://fanyi-api.baidu.com/"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val viewModel: SettingsViewModel = koinViewModel()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cacheSize by viewModel.cacheSize.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showProviderSheet by rememberSaveable { mutableStateOf(false) }
    var showApiSheet by rememberSaveable { mutableStateOf(false) }
    var showSourceLangDialog by rememberSaveable { mutableStateOf(false) }
    var showTargetLangDialog by rememberSaveable { mutableStateOf(false) }
    var infoSheet by remember { mutableStateOf<InfoSheet?>(null) }
    var confirm by remember { mutableStateOf<SettingsConfirm?>(null) }

    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val genericError = stringResource(R.string.error_generic)

    LaunchedEffect(Unit) { viewModel.refreshCacheSize() }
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
                        text = stringResource(R.string.settings_title),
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    AppearanceSection(
                        settings = settings,
                        dynamicSupported = dynamicSupported,
                        onThemeMode = viewModel::setThemeMode,
                        onDynamicColor = viewModel::setDynamicColor,
                        onSeedColor = viewModel::setSeedColor,
                        onAmoled = viewModel::setAmoled,
                        onClassroom = viewModel::setClassroom
                    )
                }
                item {
                    TranslationSection(
                        settings = settings,
                        onLanguage = viewModel::setAppLanguage,
                        onPickSource = { showSourceLangDialog = true },
                        onPickTarget = { showTargetLangDialog = true },
                        onOpenProvider = { showProviderSheet = true },
                        onOpenApi = { showApiSheet = true },
                        onClipboard = viewModel::setClipboardAutoRead
                    )
                }
                item {
                    DataSection(
                        cacheSize = cacheSize,
                        onClearCache = viewModel::clearCache,
                        onClearHistory = { confirm = SettingsConfirm.CLEAR_HISTORY },
                        onClearVocabulary = { confirm = SettingsConfirm.CLEAR_VOCAB }
                    )
                }
                item {
                    AboutSection(
                        onOpenInfo = { infoSheet = it }
                    )
                }
            }
        }
    }

    if (showProviderSheet) {
        ProviderSheet(
            selected = settings.providerType,
            onSelect = {
                viewModel.setProvider(it)
                showProviderSheet = false
            },
            onDismiss = { showProviderSheet = false }
        )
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
            title = stringResource(R.string.settings_default_source),
            options = Language.sourceLanguages,
            selected = settings.defaultSourceLanguage,
            onSelect = viewModel::setDefaultSourceLanguage,
            onDismiss = { showSourceLangDialog = false }
        )
    }

    if (showTargetLangDialog) {
        LanguagePickDialog(
            title = stringResource(R.string.settings_default_target),
            options = Language.targetLanguages,
            selected = settings.defaultTargetLanguage,
            onSelect = viewModel::setDefaultTargetLanguage,
            onDismiss = { showTargetLangDialog = false }
        )
    }

    infoSheet?.let { sheet ->
        val titleRes = when (sheet) {
            InfoSheet.LICENSE -> R.string.settings_sheet_license_title
            InfoSheet.PRIVACY -> R.string.settings_sheet_privacy_title
            InfoSheet.CREDITS -> R.string.settings_sheet_credits_title
        }
        val bodyRes = when (sheet) {
            InfoSheet.LICENSE -> R.string.settings_sheet_license_body
            InfoSheet.PRIVACY -> R.string.settings_sheet_privacy_body
            InfoSheet.CREDITS -> R.string.settings_sheet_credits_body
        }
        LingoBottomSheet(
            onDismissRequest = { infoSheet = null },
            title = stringResource(titleRes)
        ) {
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    confirm?.let { action ->
        val messageRes = when (action) {
            SettingsConfirm.CLEAR_HISTORY -> R.string.settings_clear_history_confirm
            SettingsConfirm.CLEAR_VOCAB -> R.string.settings_clear_vocab_confirm
        }
        ConfirmDialog(
            title = stringResource(
                when (action) {
                    SettingsConfirm.CLEAR_HISTORY -> R.string.settings_clear_history
                    SettingsConfirm.CLEAR_VOCAB -> R.string.settings_clear_vocab
                }
            ),
            message = stringResource(messageRes),
            confirmText = stringResource(R.string.action_clear),
            dismissText = stringResource(R.string.action_cancel),
            destructive = true,
            icon = Icons.Filled.DeleteOutline,
            onConfirm = {
                when (action) {
                    SettingsConfirm.CLEAR_HISTORY -> viewModel.clearHistory()
                    SettingsConfirm.CLEAR_VOCAB -> viewModel.clearVocabulary()
                }
            },
            onDismiss = { confirm = null }
        )
    }
}

@Composable
private fun AppearanceSection(
    settings: AppSettings,
    dynamicSupported: Boolean,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onSeedColor: (Long) -> Unit,
    onAmoled: (Boolean) -> Unit,
    onClassroom: (Boolean) -> Unit
) {
    SettingSection(title = stringResource(R.string.settings_group_appearance)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTileHeader(
                icon = Icons.Filled.Palette,
                title = stringResource(R.string.settings_theme_mode)
            )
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
        SettingDivider()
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
            SectionTileHeader(
                icon = Icons.Filled.Palette,
                title = stringResource(R.string.settings_seed_color)
            )
            SeedPalettePicker(
                selectedArgb = settings.seedColorArgb,
                dynamicActive = settings.dynamicColor && dynamicSupported,
                onSelect = onSeedColor
            )
        }
        SettingDivider()
        SettingSwitchRow(
            title = stringResource(R.string.settings_amoled),
            subtitle = stringResource(R.string.settings_amoled_desc),
            checked = settings.amoledBlack,
            onCheckedChange = onAmoled,
            leadingIcon = Icons.Filled.BrightnessAuto
        )
        SettingDivider()
        SettingSwitchRow(
            title = stringResource(R.string.settings_classroom),
            subtitle = stringResource(R.string.settings_classroom_desc),
            checked = settings.classroomMode,
            onCheckedChange = onClassroom,
            leadingIcon = Icons.Filled.Translate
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
private fun SectionTileHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon = icon, size = 36.dp, iconSize = 19.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

@Composable
private fun TranslationSection(
    settings: AppSettings,
    onLanguage: (AppLanguage) -> Unit,
    onPickSource: () -> Unit,
    onPickTarget: () -> Unit,
    onOpenProvider: () -> Unit,
    onOpenApi: () -> Unit,
    onClipboard: (Boolean) -> Unit
) {
    val context = LocalContext.current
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

    SettingSection(title = stringResource(R.string.settings_group_translate)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTileHeader(
                icon = Icons.Filled.Language,
                title = stringResource(R.string.settings_ui_language)
            )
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
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_default_source),
            subtitle = languageLabel(settings.defaultSourceLanguage),
            leadingIcon = Icons.Filled.Language,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = onPickSource
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_default_target),
            subtitle = languageLabel(settings.defaultTargetLanguage),
            leadingIcon = Icons.Filled.Translate,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = onPickTarget
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_provider),
            subtitle = providerTypeLabel(settings.providerType),
            leadingIcon = Icons.Filled.CloudQueue,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = onOpenProvider
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_api_config),
            subtitle = apiSummary,
            leadingIcon = Icons.Filled.Api,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = onOpenApi
        )
        SettingDivider()
        SettingSwitchRow(
            title = stringResource(R.string.settings_clipboard),
            subtitle = stringResource(R.string.settings_clipboard_desc),
            checked = settings.clipboardAutoRead,
            onCheckedChange = onClipboard,
            leadingIcon = Icons.Filled.ContentPaste
        )
    }
}

@Composable
private fun DataSection(
    cacheSize: Int,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    onClearVocabulary: () -> Unit
) {
    SettingSection(title = stringResource(R.string.settings_group_data)) {
        SettingRow(
            title = stringResource(R.string.settings_clear_cache),
            subtitle = stringResource(R.string.settings_clear_cache_desc, cacheSize),
            leadingIcon = Icons.Filled.CleaningServices,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = onClearCache
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_clear_history),
            subtitle = stringResource(R.string.settings_clear_history_desc),
            leadingIcon = Icons.Filled.History,
            leadingContainerColor = MaterialTheme.colorScheme.errorContainer,
            leadingContentColor = MaterialTheme.colorScheme.onErrorContainer,
            titleColor = MaterialTheme.colorScheme.error,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = onClearHistory
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_clear_vocab),
            subtitle = stringResource(R.string.settings_clear_vocab_desc),
            leadingIcon = Icons.Filled.DeleteOutline,
            leadingContainerColor = MaterialTheme.colorScheme.errorContainer,
            leadingContentColor = MaterialTheme.colorScheme.onErrorContainer,
            titleColor = MaterialTheme.colorScheme.error,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = onClearVocabulary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutSection(onOpenInfo: (InfoSheet) -> Unit) {
    SettingSection(title = stringResource(R.string.settings_group_about)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.size(66.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(34.dp))
                }
            }
            Text(
                text = stringResource(R.string.app_name),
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
                    text = stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                PillTag(
                    text = stringResource(
                        if (BuildConfig.IS_RELEASE_SIGNED) R.string.settings_signing_release
                        else R.string.settings_signing_debug
                    ),
                    containerColor = if (BuildConfig.IS_RELEASE_SIGNED) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = if (BuildConfig.IS_RELEASE_SIGNED) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    }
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
            title = stringResource(R.string.settings_license),
            leadingIcon = Icons.Filled.Info,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = { onOpenInfo(InfoSheet.LICENSE) }
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_privacy),
            leadingIcon = Icons.Filled.Lock,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = { onOpenInfo(InfoSheet.PRIVACY) }
        )
        SettingDivider()
        SettingRow(
            title = stringResource(R.string.settings_credits),
            leadingIcon = Icons.Filled.AutoAwesome,
            trailingContent = {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            onClick = { onOpenInfo(InfoSheet.CREDITS) }
        )
    }
}

@Composable
private fun ProviderSheet(
    selected: ProviderType,
    onSelect: (ProviderType) -> Unit,
    onDismiss: () -> Unit
) {
    LingoBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_provider)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ProviderType.entries.forEach { type ->
                val title = providerTypeLabel(type)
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
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(type) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    RadioButton(selected = selected == type, onClick = null)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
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
        }
    }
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
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelect(language)
                                onDismiss()
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = language == selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = languageLabel(language),
                            style = MaterialTheme.typography.bodyLarge
                        )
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
