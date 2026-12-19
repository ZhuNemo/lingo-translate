package app.lingotranslate.dev.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.ExamTag
import app.lingotranslate.core.repository.LearningRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DictionaryEvent { ADDED, EXISTS, FAILED }

data class DictionaryUiState(
    val totalCount: Int = 0,
    val filtered: List<DictionaryEntry> = emptyList(),
    val vocabularyWords: Set<String> = emptySet(),
    val query: String = "",
    val selectedTag: ExamTag? = null
)

class DictionaryViewModel(private val learningRepository: LearningRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val selectedTag = MutableStateFlow<ExamTag?>(null)

    private val _events = Channel<DictionaryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val ui: StateFlow<DictionaryUiState> = combine(
        learningRepository.observeDictionary(),
        learningRepository.observeVocabulary(),
        query,
        selectedTag
    ) { entries, vocabulary, q, tag ->
        val normalizedQuery = q.trim()
        val filtered = entries.filter { entry ->
            val matchesTag = tag == null || entry.examTags.any { it.equals(tag.key, ignoreCase = true) }
            val matchesQuery = normalizedQuery.isBlank() ||
                entry.word.contains(normalizedQuery, ignoreCase = true) ||
                entry.definitionZh.contains(normalizedQuery, ignoreCase = true) ||
                entry.definitionEn.contains(normalizedQuery, ignoreCase = true) ||
                entry.phonetic.contains(normalizedQuery, ignoreCase = true)
            matchesTag && matchesQuery
        }
        DictionaryUiState(
            totalCount = entries.size,
            filtered = filtered,
            vocabularyWords = vocabulary.map { it.word.lowercase() }.toSet(),
            query = q,
            selectedTag = tag
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DictionaryUiState())

    fun open(initialTag: ExamTag?) {
        selectedTag.value = initialTag
        query.value = ""
    }

    fun setQuery(value: String) {
        query.value = value.take(60)
    }

    fun setTag(tag: ExamTag?) {
        selectedTag.value = tag
    }

    fun addToVocabulary(entry: DictionaryEntry) {
        viewModelScope.launch {
            try {
                val added = learningRepository.addFromDictionary(entry)
                _events.send(if (added) DictionaryEvent.ADDED else DictionaryEvent.EXISTS)
            } catch (e: Exception) {
                _events.send(DictionaryEvent.FAILED)
            }
        }
    }
}
