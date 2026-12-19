package app.lingotranslate.dev.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.core.repository.LearningRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class VocabFilter { ALL, LEARNING, MASTERED, FAVORITE, WRONG }

sealed interface VocabEvent {
    data object Added : VocabEvent
    data object Exists : VocabEvent
    data object Updated : VocabEvent
    data object Deleted : VocabEvent
    data class SamplesAdded(val count: Int) : VocabEvent
    data object Failed : VocabEvent
}

data class VocabularyUiState(
    val all: List<VocabularyEntry> = emptyList(),
    val filtered: List<VocabularyEntry> = emptyList(),
    val query: String = "",
    val filter: VocabFilter = VocabFilter.ALL
) {
    val hasActiveFilters: Boolean get() = query.isNotBlank() || filter != VocabFilter.ALL
}

class VocabularyViewModel(private val learningRepository: LearningRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(VocabFilter.ALL)

    private val _events = Channel<VocabEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val ui: StateFlow<VocabularyUiState> = combine(
        learningRepository.observeVocabulary(),
        query,
        filter
    ) { all, q, f ->
        val normalizedQuery = q.trim()
        val filtered = all.filter { entry ->
            val matchesFilter = when (f) {
                VocabFilter.ALL -> true
                VocabFilter.LEARNING -> entry.mastery < 3
                VocabFilter.MASTERED -> entry.mastery >= 3
                VocabFilter.FAVORITE -> entry.isFavorite
                VocabFilter.WRONG -> entry.wrongCount > 0
            }
            val matchesQuery = normalizedQuery.isBlank() ||
                entry.word.contains(normalizedQuery, ignoreCase = true) ||
                entry.meaning.contains(normalizedQuery, ignoreCase = true) ||
                entry.phonetic.contains(normalizedQuery, ignoreCase = true) ||
                entry.example.contains(normalizedQuery, ignoreCase = true) ||
                entry.tags.any { it.contains(normalizedQuery, ignoreCase = true) } ||
                entry.examTags.any { it.contains(normalizedQuery, ignoreCase = true) }
            matchesFilter && matchesQuery
        }
        VocabularyUiState(all = all, filtered = filtered, query = q, filter = f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VocabularyUiState())

    fun setQuery(value: String) {
        query.value = value.take(60)
    }

    fun setFilter(value: VocabFilter) {
        filter.value = value
    }

    fun clearFilters() {
        query.value = ""
        filter.value = VocabFilter.ALL
    }

    fun addWord(entry: VocabularyEntry) {
        viewModelScope.launch {
            runCatching { learningRepository.addWord(entry) }
                .onSuccess { _events.send(if (it) VocabEvent.Added else VocabEvent.Exists) }
                .onFailure { _events.send(VocabEvent.Failed) }
        }
    }

    fun addFromDictionary(entry: DictionaryEntry) {
        viewModelScope.launch {
            runCatching { learningRepository.addFromDictionary(entry) }
                .onSuccess { _events.send(if (it) VocabEvent.Added else VocabEvent.Exists) }
                .onFailure { _events.send(VocabEvent.Failed) }
        }
    }

    fun updateWord(entry: VocabularyEntry) {
        viewModelScope.launch {
            runCatching { learningRepository.updateWord(entry) }
                .onSuccess { updated -> _events.send(if (updated != null) VocabEvent.Updated else VocabEvent.Failed) }
                .onFailure { _events.send(VocabEvent.Failed) }
        }
    }

    fun deleteWord(id: Long) {
        viewModelScope.launch {
            runCatching { learningRepository.deleteWord(id) }
                .onSuccess { _events.send(VocabEvent.Deleted) }
                .onFailure { _events.send(VocabEvent.Failed) }
        }
    }

    fun toggleFavorite(entry: VocabularyEntry) {
        viewModelScope.launch { runCatching { learningRepository.toggleFavorite(entry.id) } }
    }

    fun markMastered(entry: VocabularyEntry) {
        viewModelScope.launch {
            runCatching { learningRepository.setMastery(entry.id, 3) }
                .onSuccess { _events.send(VocabEvent.Updated) }
                .onFailure { _events.send(VocabEvent.Failed) }
        }
    }

    fun addSampleWords() {
        viewModelScope.launch {
            runCatching { learningRepository.addSampleWords() }
                .onSuccess { _events.send(VocabEvent.SamplesAdded(it)) }
                .onFailure { _events.send(VocabEvent.Failed) }
        }
    }

    /** CSV with BOM, ready to be written to a user-picked document. */
    fun buildCsv(): String = learningRepository.exportCsv(ui.value.all, includeBom = true)
}
