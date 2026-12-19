package app.lingotranslate.dev.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.repository.LearningRepository
import app.lingotranslate.core.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Activity-scoped state holder for theme, locale-related settings and one-time dictionary seeding. */
class AppViewModel(
    settingsRepository: SettingsRepository,
    private val learningRepository: LearningRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { learningRepository.ensureSeeded() }
        }
    }
}
