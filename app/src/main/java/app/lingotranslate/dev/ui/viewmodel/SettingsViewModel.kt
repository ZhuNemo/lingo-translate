package app.lingotranslate.dev.ui.viewmodel

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.lingotranslate.core.model.AppLanguage
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderType
import app.lingotranslate.core.model.ThemeMode
import app.lingotranslate.core.repository.LearningRepository
import app.lingotranslate.core.repository.SettingsRepository
import app.lingotranslate.core.repository.TranslationRepository
import app.lingotranslate.core.repository.WebDavConfig
import app.lingotranslate.core.repository.WebDavSyncRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SettingsEvent {
    data object ApiSaved : SettingsEvent
    data object ApiCleared : SettingsEvent
    data object ApiNeedAppId : SettingsEvent
    data object ApiNeedSecret : SettingsEvent
    data class CacheCleared(val count: Int) : SettingsEvent
    data object HistoryCleared : SettingsEvent
    data object VocabularyCleared : SettingsEvent
    data class WebDavMessage(val message: String, val isError: Boolean = false) : SettingsEvent
    data object Failed : SettingsEvent
}

data class WebDavUiState(
    val isTesting: Boolean = false,
    val isSyncing: Boolean = false,
    val lastMessage: String? = null,
    val lastMessageIsError: Boolean = false
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val translationRepository: TranslationRepository,
    private val learningRepository: LearningRepository,
    private val webDavSyncRepository: WebDavSyncRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val cacheSize = MutableStateFlow(translationRepository.cacheSize())

    private val _webDavState = MutableStateFlow(WebDavUiState())
    val webDavState: StateFlow<WebDavUiState> = _webDavState.asStateFlow()

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun refreshCacheSize() {
        cacheSize.value = translationRepository.cacheSize()
    }

    /**
     * Pure black is a dark-mode-only feature. Selecting the light theme clears it so the two
     * settings can never contradict each other.
     */
    fun setThemeMode(mode: ThemeMode) = update { settings ->
        settings.copy(
            themeMode = mode,
            amoledBlack = if (mode == ThemeMode.LIGHT) false else settings.amoledBlack
        )
    }

    fun setDynamicColor(enabled: Boolean) = update { it.copy(dynamicColor = enabled) }

    /** Choosing a seed palette disables dynamic color so the selection is visible immediately. */
    fun setSeedColor(argb: Long) = update { it.copy(seedColorArgb = argb, dynamicColor = false) }

    /** Enabling pure black forces dark mode; disabling it keeps the current dark/system choice. */
    fun setAmoled(enabled: Boolean) = update { settings ->
        settings.copy(
            amoledBlack = enabled,
            themeMode = if (enabled) ThemeMode.DARK else settings.themeMode
        )
    }

    fun setClassroom(enabled: Boolean) = update { it.copy(classroomMode = enabled) }

    fun setDefaultSourceLanguage(language: Language) = update { settings ->
        if (language.isConcrete && settings.defaultTargetLanguage == language) {
            settings.copy(
                defaultSourceLanguage = language,
                defaultTargetLanguage = if (language == Language.ZH) Language.EN else Language.ZH
            )
        } else {
            settings.copy(defaultSourceLanguage = language)
        }
    }

    fun setDefaultTargetLanguage(language: Language) = update { settings ->
        if (!language.isConcrete) settings
        else if (settings.defaultSourceLanguage == language) {
            settings.copy(defaultSourceLanguage = Language.AUTO, defaultTargetLanguage = language)
        } else {
            settings.copy(defaultTargetLanguage = language)
        }
    }

    fun setProvider(type: ProviderType) = update { it.copy(providerType = type) }

    fun setClipboardAutoRead(enabled: Boolean) = update { it.copy(clipboardAutoRead = enabled) }

    fun setOnlineDictionary(enabled: Boolean) = update { it.copy(onlineDictionaryEnabled = enabled) }

    fun setWebDavAutoSync(enabled: Boolean) = update { it.copy(webDavAutoSync = enabled) }

    /** Persists WebDAV config. A blank password keeps the previously stored password. */
    fun saveWebDavConfig(url: String, username: String, password: String, autoSync: Boolean) {
        viewModelScope.launch {
            val trimmedUrl = url.trim()
            if (trimmedUrl.isEmpty()) {
                _events.send(SettingsEvent.WebDavMessage("请填写 WebDAV 地址。", isError = true))
                return@launch
            }
            val effectivePassword = password.ifBlank { settings.value.webDavPassword }
            runCatching {
                settingsRepository.update {
                    it.copy(
                        webDavUrl = trimmedUrl,
                        webDavUsername = username.trim(),
                        webDavPassword = effectivePassword,
                        webDavAutoSync = autoSync
                    )
                }
            }.onSuccess {
                _events.send(SettingsEvent.WebDavMessage("WebDAV 配置已保存。"))
            }.onFailure {
                _events.send(SettingsEvent.WebDavMessage("保存失败，请重试。", isError = true))
            }
        }
    }

    fun testWebDav(url: String, username: String, password: String) {
        if (_webDavState.value.isTesting || _webDavState.value.isSyncing) return
        val trimmedUrl = url.trim()
        if (trimmedUrl.isEmpty()) {
            viewModelScope.launch { _events.send(SettingsEvent.WebDavMessage("请填写 WebDAV 地址。", isError = true)) }
            return
        }
        persistWebDavFields(trimmedUrl, username, password)
        _webDavState.value = WebDavUiState(isTesting = true)
        viewModelScope.launch {
            runCatching {
                webDavSyncRepository.testConnection(
                    WebDavConfig(trimmedUrl, username.trim(), resolvePassword(password))
                )
            }.onSuccess {
                _webDavState.value = WebDavUiState(lastMessage = "连接成功，WebDAV 目录可访问。")
                _events.send(SettingsEvent.WebDavMessage("连接成功，WebDAV 目录可访问。"))
            }.onFailure { error ->
                val message = error.message ?: "连接失败，请检查配置。"
                _webDavState.value = WebDavUiState(lastMessage = message, lastMessageIsError = true)
                _events.send(SettingsEvent.WebDavMessage(message, isError = true))
            }
        }
    }

    fun syncWebDav(url: String, username: String, password: String) {
        if (_webDavState.value.isTesting || _webDavState.value.isSyncing) return
        val trimmedUrl = url.trim()
        if (trimmedUrl.isEmpty()) {
            viewModelScope.launch { _events.send(SettingsEvent.WebDavMessage("请填写 WebDAV 地址。", isError = true)) }
            return
        }
        val effectivePassword = resolvePassword(password)
        persistWebDavFields(trimmedUrl, username, effectivePassword)
        _webDavState.value = WebDavUiState(isSyncing = true)
        viewModelScope.launch {
            runCatching {
                webDavSyncRepository.sync(WebDavConfig(trimmedUrl, username.trim(), effectivePassword))
            }.onSuccess { result ->
                val summary = "新增 ${result.added} · 更新 ${result.updated} · 移除 ${result.removed} · 共 ${result.total} 词"
                runCatching {
                    settingsRepository.update {
                        it.copy(
                            webDavUrl = trimmedUrl,
                            webDavUsername = username.trim(),
                            webDavPassword = effectivePassword,
                            webDavLastSyncAt = result.syncedAt,
                            webDavLastStatus = summary
                        )
                    }
                }
                val message = "同步完成：$summary"
                _webDavState.value = WebDavUiState(lastMessage = message)
                _events.send(SettingsEvent.WebDavMessage(message))
            }.onFailure { error ->
                val message = error.message ?: "同步失败，请检查配置后重试。"
                runCatching {
                    settingsRepository.update { it.copy(webDavLastStatus = "同步失败：$message") }
                }
                _webDavState.value = WebDavUiState(lastMessage = message, lastMessageIsError = true)
                _events.send(SettingsEvent.WebDavMessage(message, isError = true))
            }
        }
    }

    fun clearWebDavConfig() {
        viewModelScope.launch {
            runCatching {
                settingsRepository.update {
                    it.copy(
                        webDavUrl = "",
                        webDavUsername = "",
                        webDavPassword = "",
                        webDavLastSyncAt = 0L,
                        webDavLastStatus = ""
                    )
                }
            }.onSuccess {
                _webDavState.value = WebDavUiState()
                _events.send(SettingsEvent.WebDavMessage("已清除 WebDAV 配置，本地生词本不受影响。"))
            }.onFailure {
                _events.send(SettingsEvent.WebDavMessage("清除失败，请重试。", isError = true))
            }
        }
    }

    private fun persistWebDavFields(url: String, username: String, password: String) {
        viewModelScope.launch {
            runCatching {
                settingsRepository.update {
                    it.copy(
                        webDavUrl = url,
                        webDavUsername = username.trim(),
                        webDavPassword = resolvePassword(password)
                    )
                }
            }
        }
    }

    private fun resolvePassword(input: String): String =
        input.ifBlank { settings.value.webDavPassword }

    fun saveBaiduConfig(appId: String, secretKey: String) {
        viewModelScope.launch {
            val current = settings.value
            val id = appId.trim()
            val secret = secretKey.trim().ifBlank { current.baiduSecretKey }
            if (id.isBlank()) {
                _events.send(SettingsEvent.ApiNeedAppId)
                return@launch
            }
            if (secret.isBlank()) {
                _events.send(SettingsEvent.ApiNeedSecret)
                return@launch
            }
            runCatching {
                settingsRepository.update { it.copy(baiduAppId = id, baiduSecretKey = secret) }
                translationRepository.clearCache()
            }.onSuccess {
                refreshCacheSize()
                _events.send(SettingsEvent.ApiSaved)
            }.onFailure {
                _events.send(SettingsEvent.Failed)
            }
        }
    }

    fun clearBaiduConfig() {
        viewModelScope.launch {
            runCatching {
                settingsRepository.update { it.copy(baiduAppId = "", baiduSecretKey = "") }
                translationRepository.clearCache()
            }.onSuccess {
                refreshCacheSize()
                _events.send(SettingsEvent.ApiCleared)
            }.onFailure {
                _events.send(SettingsEvent.Failed)
            }
        }
    }

    fun clearCache() {
        val removed = translationRepository.clearCache()
        cacheSize.value = translationRepository.cacheSize()
        viewModelScope.launch { _events.send(SettingsEvent.CacheCleared(removed)) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            runCatching { translationRepository.clearHistory() }
                .onSuccess { _events.send(SettingsEvent.HistoryCleared) }
                .onFailure { _events.send(SettingsEvent.Failed) }
        }
    }

    fun clearVocabulary() {
        viewModelScope.launch {
            runCatching { learningRepository.clearVocabulary() }
                .onSuccess { _events.send(SettingsEvent.VocabularyCleared) }
                .onFailure { _events.send(SettingsEvent.Failed) }
        }
    }

    /** Persists the selection and asks AppCompat to apply the locale (recreates the Activity). */
    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            runCatching {
                settingsRepository.update { it.copy(appLanguage = language) }
                val locales = when (language) {
                    AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                    AppLanguage.ZH_CN -> LocaleListCompat.forLanguageTags("zh-CN")
                    AppLanguage.EN -> LocaleListCompat.forLanguageTags("en")
                }
                AppCompatDelegate.setApplicationLocales(locales)
            }.onFailure { _events.send(SettingsEvent.Failed) }
        }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            runCatching { settingsRepository.update(transform) }
                .onFailure { _events.send(SettingsEvent.Failed) }
        }
    }
}
