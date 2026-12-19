package app.lingotranslate.dev.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderUsed
import app.lingotranslate.core.model.TranslationHistoryItem
import app.lingotranslate.core.model.TranslationOutcome
import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.core.provider.TranslationException
import app.lingotranslate.core.repository.LearningRepository
import app.lingotranslate.core.repository.SettingsRepository
import app.lingotranslate.core.repository.TranslationRepository
import app.lingotranslate.core.util.LanguageDetector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TranslateEvent { ADDED_VOCAB, DUPLICATE_VOCAB, NOT_A_WORD, FAILED }

data class TranslateUiState(
    val input: String = "",
    val sourceLang: Language = Language.AUTO,
    val targetLang: Language = Language.ZH,
    val detectedLang: Language? = null,
    val isTranslating: Boolean = false,
    val result: TranslationOutcome? = null,
    val error: String? = null,
    val clipboardSuggestion: String? = null
)

class TranslateViewModel(
    private val translationRepository: TranslationRepository,
    private val learningRepository: LearningRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    companion object {
        const val MAX_INPUT_LENGTH = 5000
    }

    private val detector = LanguageDetector()
    private val _ui = MutableStateFlow(TranslateUiState())
    val ui: StateFlow<TranslateUiState> = _ui.asStateFlow()

    val history: StateFlow<List<TranslationHistoryItem>> = translationRepository.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = Channel<TranslateEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var latestSettings = AppSettings()
    private var defaultsApplied = false

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { newSettings ->
                val oldSettings = latestSettings
                latestSettings = newSettings
                val state = _ui.value
                if (!defaultsApplied) {
                    defaultsApplied = true
                    _ui.update {
                        it.copy(
                            sourceLang = newSettings.defaultSourceLanguage,
                            targetLang = newSettings.defaultTargetLanguage
                        )
                    }
                } else if (
                    state.input.isBlank() && state.result == null &&
                    state.sourceLang == oldSettings.defaultSourceLanguage &&
                    state.targetLang == oldSettings.defaultTargetLanguage
                ) {
                    _ui.update {
                        it.copy(
                            sourceLang = newSettings.defaultSourceLanguage,
                            targetLang = newSettings.defaultTargetLanguage
                        )
                    }
                }
            }
        }
    }

    fun onInputChange(value: String) {
        val text = if (value.length > MAX_INPUT_LENGTH) value.take(MAX_INPUT_LENGTH) else value
        val detected = if (text.isBlank()) null else detector.detect(text)
        _ui.update {
            it.copy(
                input = text,
                detectedLang = detected,
                error = null,
                clipboardSuggestion = if (it.clipboardSuggestion == text) null else it.clipboardSuggestion
            )
        }
    }

    fun onSourceSelected(language: Language) {
        _ui.update { state ->
            if (language == Language.AUTO) {
                state.copy(sourceLang = Language.AUTO, error = null)
            } else if (state.targetLang == language) {
                val previousSource = state.sourceLang
                val newTarget = if (previousSource.isConcrete && previousSource != language) {
                    previousSource
                } else if (language == Language.ZH) Language.EN else Language.ZH
                state.copy(sourceLang = language, targetLang = newTarget, error = null)
            } else {
                state.copy(sourceLang = language, error = null)
            }
        }
    }

    fun onTargetSelected(language: Language) {
        if (language == Language.AUTO) return
        _ui.update { state ->
            if (state.sourceLang == language) {
                state.copy(sourceLang = state.targetLang, targetLang = language, error = null)
            } else {
                state.copy(targetLang = language, error = null)
            }
        }
    }

    fun swapLanguages() {
        val state = _ui.value
        val effectiveSource = if (state.sourceLang == Language.AUTO) {
            state.detectedLang ?: if (state.targetLang == Language.ZH) Language.EN else Language.ZH
        } else state.sourceLang
        val newSource = state.targetLang
        val newTarget = effectiveSource.takeIf { it != newSource }
            ?: if (newSource == Language.ZH) Language.EN else Language.ZH
        val newInput = (state.result?.translatedText ?: state.input).take(MAX_INPUT_LENGTH)
        _ui.update {
            it.copy(
                sourceLang = newSource,
                targetLang = newTarget,
                input = newInput,
                detectedLang = if (newInput.isBlank()) null else detector.detect(newInput),
                result = null,
                error = null,
                clipboardSuggestion = null
            )
        }
    }

    fun translate() {
        val state = _ui.value
        val text = state.input.trim()
        if (text.isEmpty() || state.isTranslating) return
        var target = state.targetLang
        if (state.sourceLang == Language.AUTO) {
            val detected = state.detectedLang ?: detector.detect(text)
            if (detected == target) {
                // Auto mode: typing Chinese while the default target is Chinese should translate to English,
                // instead of failing with "source and target are the same".
                target = if (target == Language.ZH) Language.EN else Language.ZH
                _ui.update { it.copy(targetLang = target, detectedLang = detected) }
            }
        }
        _ui.update { it.copy(isTranslating = true, error = null) }
        viewModelScope.launch {
            try {
                val outcome = translationRepository.translate(
                    text = text,
                    source = state.sourceLang,
                    target = target,
                    preferred = latestSettings.providerType,
                    enrichOnline = latestSettings.onlineDictionaryEnabled
                )
                _ui.update {
                    it.copy(
                        isTranslating = false,
                        result = outcome,
                        error = null,
                        detectedLang = outcome.detectedSource
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: TranslationException) {
                _ui.update { it.copy(isTranslating = false, error = e.message ?: "翻译失败，请稍后重试") }
            } catch (e: Exception) {
                _ui.update { it.copy(isTranslating = false, error = "翻译失败，请稍后重试") }
            }
        }
    }

    fun retry() = translate()

    fun clearInput() {
        _ui.update {
            it.copy(input = "", detectedLang = null, result = null, error = null, clipboardSuggestion = null)
        }
    }

    fun onClipboardAvailable(text: String) {
        val trimmed = text.trim()
        val state = _ui.value
        if (!latestSettings.clipboardAutoRead) return
        if (trimmed.isEmpty() || trimmed.length > MAX_INPUT_LENGTH) return
        if (state.input.isNotBlank() || state.result != null) return
        if (trimmed == state.clipboardSuggestion) return
        _ui.update { it.copy(clipboardSuggestion = trimmed) }
    }

    fun applyClipboardSuggestion() {
        val suggestion = _ui.value.clipboardSuggestion ?: return
        _ui.update {
            it.copy(
                input = suggestion.take(MAX_INPUT_LENGTH),
                detectedLang = detector.detect(suggestion),
                clipboardSuggestion = null,
                error = null
            )
        }
    }

    fun dismissClipboardSuggestion() {
        _ui.update { it.copy(clipboardSuggestion = null) }
    }

    fun restoreHistory(item: TranslationHistoryItem) {
        val effectiveSource = Language.fromCode(item.sourceLang).takeIf { it.isConcrete }
            ?: detector.detect(item.sourceText)
        val requestedSource = Language.fromCode(item.requestedSourceLang)
        val target = Language.fromCode(item.targetLang).takeIf { it.isConcrete } ?: Language.ZH
        val providerUsed = runCatching { ProviderUsed.valueOf(item.provider) }.getOrDefault(ProviderUsed.OFFLINE)
        _ui.update {
            it.copy(
                input = item.sourceText,
                sourceLang = requestedSource,
                targetLang = target,
                detectedLang = if (requestedSource == Language.AUTO) effectiveSource else null,
                isTranslating = false,
                error = null,
                clipboardSuggestion = null,
                result = TranslationOutcome(
                    translatedText = item.translatedText,
                    detectedSource = effectiveSource,
                    targetLanguage = target,
                    providerUsed = providerUsed,
                    isFallback = item.isFallback,
                    fallbackReason = if (item.isFallback) item.note else null,
                    isDemo = item.isDemo,
                    note = if (item.isFallback) null else item.note,
                    dictionaryEntry = null
                )
            )
        }
        viewModelScope.launch {
            val entry = learningRepository.findDictionaryEntry(item.sourceText)
                ?: learningRepository.findDictionaryEntry(item.translatedText)
            if (entry != null) {
                _ui.update { state ->
                    if (state.input == item.sourceText) {
                        state.copy(result = state.result?.copy(dictionaryEntry = entry))
                    } else state
                }
            }
        }
    }

    fun toggleHistoryFavorite(item: TranslationHistoryItem) {
        viewModelScope.launch { runCatching { translationRepository.toggleFavorite(item.id) } }
    }

    fun deleteHistory(item: TranslationHistoryItem) {
        viewModelScope.launch { runCatching { translationRepository.deleteHistory(item.id) } }
    }

    fun clearHistory() {
        viewModelScope.launch { runCatching { translationRepository.clearHistory() } }
    }

    fun addResultToVocabulary() {
        val state = _ui.value
        val result = state.result ?: return
        viewModelScope.launch {
            try {
                val dictionary = result.dictionaryEntry ?: learningRepository.findDictionaryEntry(state.input.trim())
                val added = if (dictionary != null) {
                    learningRepository.addFromDictionary(dictionary)
                } else {
                    val trimmed = state.input.trim()
                    val singleWord = trimmed.isNotEmpty() && !trimmed.contains(Regex("\\s")) &&
                        trimmed.length <= 48 && detector.detect(trimmed) == Language.EN
                    if (singleWord) {
                        learningRepository.addWord(
                            VocabularyEntry(
                                word = trimmed,
                                meaning = result.translatedText,
                                mastery = 0
                            )
                        )
                    } else {
                        _events.send(TranslateEvent.NOT_A_WORD)
                        return@launch
                    }
                }
                _events.send(if (added) TranslateEvent.ADDED_VOCAB else TranslateEvent.DUPLICATE_VOCAB)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(TranslateEvent.FAILED)
            }
        }
    }
}
