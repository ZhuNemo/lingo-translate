package app.lingotranslate.dev.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.repository.LearningRepository
import app.lingotranslate.core.repository.SettingsRepository
import app.lingotranslate.core.repository.WebDavConfig
import app.lingotranslate.core.repository.WebDavSyncRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Activity-scoped state holder for theme, locale-related settings, seeding and startup sync. */
class AppViewModel(
    private val settingsRepository: SettingsRepository,
    private val learningRepository: LearningRepository,
    private val webDavSyncRepository: WebDavSyncRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { learningRepository.ensureSeeded() }
            // Optional WebDAV sync at startup. Any failure only records a status; local data is untouched.
            val current = runCatching { settingsRepository.current() }.getOrNull()
            if (current != null && current.webDavAutoSync && current.hasWebDavConfig) {
                runCatching {
                    val result = webDavSyncRepository.sync(
                        WebDavConfig(current.webDavUrl, current.webDavUsername, current.webDavPassword)
                    )
                    val summary = "新增 ${result.added} · 更新 ${result.updated} · 移除 ${result.removed} · 共 ${result.total} 词"
                    settingsRepository.update {
                        it.copy(webDavLastSyncAt = result.syncedAt, webDavLastStatus = summary)
                    }
                }.onFailure { error ->
                    runCatching {
                        settingsRepository.update {
                            it.copy(webDavLastStatus = "自动同步失败：${error.message ?: "未知错误"}")
                        }
                    }
                }
            }
        }
    }
}
