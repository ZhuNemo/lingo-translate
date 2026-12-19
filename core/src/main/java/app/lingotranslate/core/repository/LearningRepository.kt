package app.lingotranslate.core.repository

import app.lingotranslate.core.dictionary.SeedData
import app.lingotranslate.core.local.DictionaryDao
import app.lingotranslate.core.local.SyncDao
import app.lingotranslate.core.local.VocabularyDao
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.ExamTag
import app.lingotranslate.core.model.ReviewRating
import app.lingotranslate.core.model.SyncTombstone
import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.core.util.CsvExporter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Dictionary seeding, vocabulary CRUD, review scheduling and CSV export. */
class LearningRepository(
    private val vocabularyDao: VocabularyDao,
    private val dictionaryDao: DictionaryDao,
    private val syncDao: SyncDao? = null,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val seedMutex = Mutex()

    fun observeVocabulary(): Flow<List<VocabularyEntry>> = vocabularyDao.observeAll()

    fun observeDictionary(): Flow<List<DictionaryEntry>> = dictionaryDao.observeAll()

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (dictionaryDao.count() < SeedData.dictionary.size) {
                dictionaryDao.insertAll(SeedData.dictionary)
            }
        }
    }

    suspend fun allDictionaryEntries(): List<DictionaryEntry> = dictionaryDao.getAll()

    suspend fun allVocabulary(): List<VocabularyEntry> = vocabularyDao.getAll()

    suspend fun findDictionaryEntry(text: String): DictionaryEntry? {
        val query = text.trim().trim('"', '“', '”').trim()
        if (query.isEmpty()) return null
        dictionaryDao.findExact(query)?.let { return it }
        val candidates = allDictionaryEntries().filter { entry ->
            entry.definitionZh.split('；', ';').map { it.trim() }.any { it.equals(query, ignoreCase = true) }
        }
        return candidates.firstOrNull { it.definitionZh.trim().equals(query, ignoreCase = true) }
            ?: candidates.firstOrNull()
    }

    /** @return true when a new word was inserted, false when it already exists or is invalid. */
    suspend fun addWord(entry: VocabularyEntry): Boolean {
        val normalized = normalize(entry).copy(updatedAt = clock())
        if (normalized.word.isBlank() || normalized.meaning.isBlank()) return false
        if (vocabularyDao.findByWord(normalized.word) != null) return false
        val inserted = vocabularyDao.insert(normalized) != -1L
        if (inserted) syncDao?.delete(normalized.word.lowercase())
        return inserted
    }

    suspend fun addFromDictionary(entry: DictionaryEntry): Boolean = addWord(
        VocabularyEntry(
            word = entry.word,
            phonetic = entry.phonetic,
            partOfSpeech = entry.partOfSpeech,
            meaning = entry.definitionZh,
            example = entry.exampleEn,
            exampleTranslation = entry.exampleZh,
            examTags = entry.examTags
        )
    )

    suspend fun addSampleWords(): Int {
        var inserted = 0
        for (sample in SeedData.sampleVocabulary) {
            val now = clock()
            if (addWord(sample.copy(createdAt = now, lastReviewedAt = sample.lastReviewedAt?.let { now - 86_400_000L }))) {
                inserted++
            }
        }
        return inserted
    }

    suspend fun updateWord(entry: VocabularyEntry): VocabularyEntry? {
        val current = vocabularyDao.getById(entry.id) ?: return null
        val normalized = normalize(entry.copy(createdAt = current.createdAt)).copy(updatedAt = clock())
        if (normalized.word.isBlank() || normalized.meaning.isBlank()) return null
        vocabularyDao.update(normalized)
        syncDao?.delete(normalized.word.lowercase())
        return normalized
    }

    suspend fun deleteWord(id: Long) {
        val current = vocabularyDao.getById(id)
        if (current != null) {
            syncDao?.upsert(SyncTombstone(word = current.word.lowercase(), deletedAt = clock()))
        }
        vocabularyDao.deleteById(id)
    }

    suspend fun clearVocabulary() {
        val current = vocabularyDao.getAll()
        if (current.isNotEmpty()) {
            val now = clock()
            syncDao?.upsertAll(current.map { SyncTombstone(word = it.word.lowercase(), deletedAt = now) })
        }
        vocabularyDao.clear()
    }

    suspend fun toggleFavorite(id: Long): Boolean {
        val current = vocabularyDao.getById(id) ?: return false
        val updated = current.copy(isFavorite = !current.isFavorite, updatedAt = clock())
        vocabularyDao.update(updated)
        return updated.isFavorite
    }

    suspend fun setMastery(id: Long, mastery: Int): VocabularyEntry? {
        val current = vocabularyDao.getById(id) ?: return null
        val updated = current.copy(mastery = mastery.coerceIn(0, 3), updatedAt = clock())
        vocabularyDao.update(updated)
        return updated
    }

    /** Spaced self-assessment update for flashcard review. */
    suspend fun gradeReview(entry: VocabularyEntry, rating: ReviewRating): VocabularyEntry {
        val current = vocabularyDao.getById(entry.id) ?: entry
        val mastery = current.mastery.coerceIn(0, 3)
        val nextMastery = when (rating) {
            ReviewRating.AGAIN -> (mastery - 1).coerceAtLeast(0)
            ReviewRating.HARD -> if (mastery == 0) 1 else mastery
            ReviewRating.GOOD -> (mastery + 1).coerceAtMost(3)
        }
        val updated = current.copy(
            mastery = nextMastery,
            reviewCount = current.reviewCount + 1,
            correctCount = current.correctCount + if (rating == ReviewRating.AGAIN) 0 else 1,
            wrongCount = current.wrongCount + if (rating == ReviewRating.AGAIN) 1 else 0,
            lastReviewedAt = clock(),
            updatedAt = clock()
        )
        vocabularyDao.update(updated)
        return updated
    }

    /** Records a multiple-choice quiz answer and adjusts mastery/wrong counts. */
    suspend fun recordQuizAnswer(entry: VocabularyEntry, correct: Boolean): VocabularyEntry {
        val current = vocabularyDao.getById(entry.id) ?: entry
        val mastery = current.mastery.coerceIn(0, 3)
        val updated = current.copy(
            mastery = if (correct) (mastery + 1).coerceAtMost(3) else (mastery - 1).coerceAtLeast(0),
            reviewCount = current.reviewCount + 1,
            correctCount = current.correctCount + if (correct) 1 else 0,
            wrongCount = current.wrongCount + if (correct) 0 else 1,
            lastReviewedAt = clock(),
            updatedAt = clock()
        )
        vocabularyDao.update(updated)
        return updated
    }

    fun exportCsv(entries: List<VocabularyEntry>, includeBom: Boolean = false): String =
        CsvExporter.exportVocabulary(entries, includeBom)

    private fun normalize(entry: VocabularyEntry): VocabularyEntry = entry.copy(
        word = entry.word.trim(),
        phonetic = entry.phonetic.trim(),
        partOfSpeech = entry.partOfSpeech.trim(),
        meaning = entry.meaning.trim(),
        example = entry.example.trim(),
        exampleTranslation = entry.exampleTranslation.trim(),
        tags = entry.tags.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
        examTags = entry.examTags.mapNotNull { ExamTag.fromKey(it.trim())?.key }.distinct(),
        mastery = entry.mastery.coerceIn(0, 3),
        reviewCount = entry.reviewCount.coerceAtLeast(0),
        correctCount = entry.correctCount.coerceAtLeast(0),
        wrongCount = entry.wrongCount.coerceAtLeast(0)
    )
}
