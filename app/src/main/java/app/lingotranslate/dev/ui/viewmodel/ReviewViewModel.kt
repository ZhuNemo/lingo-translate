package app.lingotranslate.dev.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.lingotranslate.core.model.ReviewRating
import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.core.repository.LearningRepository
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReviewMode { FLASHCARD, QUIZ, WRONG }

data class ReviewUiState(
    val mode: ReviewMode = ReviewMode.FLASHCARD,
    val isLoading: Boolean = true,
    val quizAvailable: Boolean = true,
    val totalQuestions: Int = 0,
    val index: Int = 0,
    val current: VocabularyEntry? = null,
    val options: List<String> = emptyList(),
    val correctIndex: Int = -1,
    val revealed: Boolean = false,
    val selectedIndex: Int? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val finished: Boolean = false,
    val busy: Boolean = false
) {
    val answered: Boolean get() = selectedIndex != null
}

class ReviewViewModel(private val learningRepository: LearningRepository) : ViewModel() {

    private val _ui = MutableStateFlow(ReviewUiState())
    val ui: StateFlow<ReviewUiState> = _ui.asStateFlow()

    private var queue: List<VocabularyEntry> = emptyList()
    private var started = false
    private var sessionToken = 0

    /** Called when the Review tab becomes visible. Restarts only when idle, empty or finished. */
    fun onScreenEntered() {
        val state = _ui.value
        val untouched = state.index == 0 && !state.revealed && state.selectedIndex == null &&
            state.correctCount == 0 && state.wrongCount == 0
        if (!started || state.finished || untouched) {
            startSession(state.mode)
        }
    }

    fun setMode(mode: ReviewMode) {
        val state = _ui.value
        if (state.mode == mode && !state.finished && started) return
        startSession(mode)
    }

    fun restart() = startSession(_ui.value.mode)

    /** Inserts curated sample words (idempotent) and restarts the current session. */
    fun addSampleWords() {
        viewModelScope.launch {
            runCatching { learningRepository.addSampleWords() }
            startSession(_ui.value.mode)
        }
    }

    fun revealAnswer() {
        val state = _ui.value
        if (state.mode == ReviewMode.QUIZ || state.finished || state.current == null) return
        _ui.update { it.copy(revealed = true) }
    }

    fun rate(rating: ReviewRating) {
        val state = _ui.value
        val current = state.current ?: return
        if (state.mode == ReviewMode.QUIZ || state.finished || state.busy) return
        val token = sessionToken
        _ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            val updated = try {
                learningRepository.gradeReview(current, rating)
            } catch (e: Exception) {
                current
            }
            if (token != sessionToken) return@launch
            val latest = _ui.value
            val nextState = latest.copy(
                busy = false,
                correctCount = latest.correctCount + if (rating == ReviewRating.AGAIN) 0 else 1,
                wrongCount = latest.wrongCount + if (rating == ReviewRating.AGAIN) 1 else 0
            )
            advanceOrFinish(nextState, updated)
        }
    }

    fun selectOption(index: Int) {
        val state = _ui.value
        val current = state.current ?: return
        if (state.mode != ReviewMode.QUIZ || state.answered || state.finished || state.busy) return
        if (index !in state.options.indices) return
        val correct = index == state.correctIndex
        val token = sessionToken
        _ui.update {
            it.copy(
                selectedIndex = index,
                busy = true,
                correctCount = it.correctCount + if (correct) 1 else 0,
                wrongCount = it.wrongCount + if (correct) 0 else 1
            )
        }
        viewModelScope.launch {
            try {
                learningRepository.recordQuizAnswer(current, correct)
            } catch (e: Exception) {
                // A failed stats write must not block the quiz UI.
            }
            if (token != sessionToken) return@launch
            _ui.update { it.copy(busy = false) }
        }
    }

    fun nextQuestion() {
        val state = _ui.value
        if (state.mode != ReviewMode.QUIZ || !state.answered || state.finished || state.busy) return
        advanceOrFinish(state)
    }

    private fun advanceOrFinish(state: ReviewUiState, updatedCurrent: VocabularyEntry? = null) {
        val nextIndex = state.index + 1
        if (updatedCurrent != null && state.index in queue.indices) {
            queue = queue.toMutableList().also { it[state.index] = updatedCurrent }
        }
        if (nextIndex >= state.totalQuestions || nextIndex >= queue.size) {
            _ui.update {
                it.copy(
                    finished = true,
                    current = null,
                    options = emptyList(),
                    correctIndex = -1,
                    revealed = false,
                    selectedIndex = null,
                    busy = false
                )
            }
            return
        }
        val next = queue[nextIndex]
        val quiz = if (state.mode == ReviewMode.QUIZ) buildOptions(next, queue) else null
        _ui.update {
            it.copy(
                index = nextIndex,
                current = next,
                options = quiz?.first.orEmpty(),
                correctIndex = quiz?.second ?: -1,
                revealed = false,
                selectedIndex = null,
                busy = false,
                finished = false
            )
        }
    }

    private fun startSession(mode: ReviewMode) {
        val token = ++sessionToken
        started = true
        queue = emptyList()
        _ui.update {
            ReviewUiState(
                mode = mode,
                isLoading = true,
                quizAvailable = true,
                finished = false
            )
        }
        viewModelScope.launch {
            val all = try {
                learningRepository.allVocabulary()
            } catch (e: Exception) {
                emptyList()
            }
            if (token != sessionToken) return@launch
            val quizPossible = all.map { it.meaning.trim() }.filter { it.isNotEmpty() }.distinct().size >= 4
            val selected = when (mode) {
                ReviewMode.FLASHCARD -> all.shuffled(Random.Default)
                ReviewMode.QUIZ -> if (quizPossible) all.shuffled(Random.Default).take(20) else emptyList()
                ReviewMode.WRONG -> all.filter { it.wrongCount > 0 && it.mastery < 3 }
                    .sortedWith(compareByDescending<VocabularyEntry> { it.wrongCount }.thenBy { it.mastery })
                    .take(20)
            }
            queue = selected
            if (selected.isEmpty()) {
                _ui.update {
                    it.copy(
                        isLoading = false,
                        quizAvailable = mode != ReviewMode.QUIZ || quizPossible,
                        totalQuestions = 0,
                        finished = true,
                        current = null
                    )
                }
                return@launch
            }
            val first = selected.first()
            val quiz = if (mode == ReviewMode.QUIZ) buildOptions(first, all) else null
            _ui.update {
                it.copy(
                    isLoading = false,
                    quizAvailable = quizPossible,
                    totalQuestions = selected.size,
                    index = 0,
                    current = first,
                    options = quiz?.first.orEmpty(),
                    correctIndex = quiz?.second ?: -1,
                    revealed = false,
                    selectedIndex = null,
                    correctCount = 0,
                    wrongCount = 0,
                    finished = false,
                    busy = false
                )
            }
        }
    }

    private fun buildOptions(current: VocabularyEntry, all: List<VocabularyEntry>): Pair<List<String>, Int>? {
        val correct = current.meaning.trim()
        if (correct.isEmpty()) return null
        val distractors = all.asSequence()
            .map { it.meaning.trim() }
            .filter { it.isNotEmpty() && it != correct }
            .distinct()
            .shuffled(Random.Default)
            .take(3)
            .toList()
        if (distractors.size < 3) return null
        val options = (distractors + correct).shuffled(Random.Default)
        return options to options.indexOf(correct)
    }
}
