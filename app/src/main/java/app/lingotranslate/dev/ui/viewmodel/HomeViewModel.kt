package app.lingotranslate.dev.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.TranslationHistoryItem
import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.core.repository.LearningRepository
import app.lingotranslate.core.repository.TranslationRepository
import java.time.LocalDate
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeEvent {
    data object Added : HomeEvent
    data object Exists : HomeEvent
    data class SamplesAdded(val count: Int) : HomeEvent
    data object Failed : HomeEvent
}

data class HomeUiState(
    val vocabulary: List<VocabularyEntry> = emptyList(),
    val dictionary: List<DictionaryEntry> = emptyList(),
    val history: List<TranslationHistoryItem> = emptyList(),
    val wordOfTheDay: DictionaryEntry? = null,
    val ready: Boolean = false
)

class HomeViewModel(
    private val learningRepository: LearningRepository,
    private val translationRepository: TranslationRepository
) : ViewModel() {

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val ui: StateFlow<HomeUiState> = combine(
        learningRepository.observeVocabulary(),
        learningRepository.observeDictionary(),
        translationRepository.observeHistory()
    ) { vocabulary, dictionary, history ->
        val date = LocalDate.now()
        val dayIndex = date.year * 366 + date.dayOfYear
        HomeUiState(
            vocabulary = vocabulary,
            dictionary = dictionary,
            history = history,
            wordOfTheDay = if (dictionary.isEmpty()) null else dictionary[dayIndex % dictionary.size],
            ready = dictionary.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun addWord(entry: DictionaryEntry) {
        viewModelScope.launch {
            try {
                val added = learningRepository.addFromDictionary(entry)
                _events.send(if (added) HomeEvent.Added else HomeEvent.Exists)
            } catch (e: Exception) {
                _events.send(HomeEvent.Failed)
            }
        }
    }

    fun addSampleWords() {
        viewModelScope.launch {
            try {
                _events.send(HomeEvent.SamplesAdded(learningRepository.addSampleWords()))
            } catch (e: Exception) {
                _events.send(HomeEvent.Failed)
            }
        }
    }

    fun toggleHistoryFavorite(item: TranslationHistoryItem) {
        viewModelScope.launch { runCatching { translationRepository.toggleFavorite(item.id) } }
    }

    fun deleteHistory(item: TranslationHistoryItem) {
        viewModelScope.launch { runCatching { translationRepository.deleteHistory(item.id) } }
    }
}
