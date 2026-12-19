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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
    data object Failed : SettingsEvent
}

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val translationRepository: TranslationRepository,
    private val learningRepository: LearningRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val cacheSize = MutableStateFlow(translationRepository.cacheSize())

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun refreshCacheSize() {
        cacheSize.value = translationRepository.cacheSize()
    }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }

    fun setDynamicColor(enabled: Boolean) = update { it.copy(dynamicColor = enabled) }

    /** Choosing a seed palette disables dynamic color so the selection is visible immediately. */
    fun setSeedColor(argb: Long) = update { it.copy(seedColorArgb = argb, dynamicColor = false) }

    fun setAmoled(enabled: Boolean) = update { it.copy(amoledBlack = enabled) }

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
