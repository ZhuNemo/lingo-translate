package app.lingotranslate.core

import app.lingotranslate.core.dictionary.SeedData
import app.lingotranslate.core.model.ReviewRating
import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.core.repository.LearningRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningRepositoryTest {

    private val vocabularyDao = FakeVocabularyDao()
    private val dictionaryDao = FakeDictionaryDao()
    private var now = 1_000L
    private val repository = LearningRepository(vocabularyDao, dictionaryDao, syncDao = null) { now }

    @Test
    fun ensureSeeded_loadsBuiltInDictionaryOnlyOnce() = runTest {
        assertEquals(0, dictionaryDao.count())
        repository.ensureSeeded()
        assertEquals(SeedData.dictionary.size, dictionaryDao.count())
        repository.ensureSeeded()
        assertEquals(SeedData.dictionary.size, dictionaryDao.count())
    }

    @Test
    fun addWord_rejectsInvalidAndDuplicateEntries() = runTest {
        assertTrue(repository.addWord(VocabularyEntry(word = " Focus ", meaning = " 专注 ")))
        assertFalse(repository.addWord(VocabularyEntry(word = "focus", meaning = "焦点")))
        assertFalse(repository.addWord(VocabularyEntry(word = "empty", meaning = "   ")))
        assertFalse(repository.addWord(VocabularyEntry(word = "  ", meaning = "无词")))

        val all = repository.allVocabulary()
        assertEquals(1, all.size)
        assertEquals("Focus", all.first().word)
        assertEquals("专注", all.first().meaning)
    }

    @Test
    fun updateWord_normalizesTagsExamTagsAndMastery() = runTest {
        repository.addWord(VocabularyEntry(word = "focus", meaning = "焦点"))
        val original = repository.allVocabulary().first()

        val updated = repository.updateWord(
            original.copy(
                word = " focus ",
                phonetic = " /ˈfəʊkəs/ ",
                meaning = " 专注；焦点 ",
                tags = listOf(" 高频 ", "", "写作", "高频"),
                examTags = listOf("cet4", "NOT_A_TAG", "CET4", "KAOYAN"),
                mastery = 99,
                wrongCount = -3
            )
        )

        assertNotNull(updated)
        val stored = repository.allVocabulary().first()
        assertEquals("focus", stored.word)
        assertEquals("/ˈfəʊkəs/", stored.phonetic)
        assertEquals("专注；焦点", stored.meaning)
        assertEquals(listOf("高频", "写作"), stored.tags)
        assertEquals(listOf("CET4", "KAOYAN"), stored.examTags)
        assertEquals(3, stored.mastery)
        assertEquals(0, stored.wrongCount)
        assertEquals(original.createdAt, stored.createdAt)

        assertNull(repository.updateWord(original.copy(id = 9999, meaning = "不存在")))
        assertNull(repository.updateWord(original.copy(meaning = "  ")))
    }

    @Test
    fun favoriteDeleteAndClear_workAsExpected() = runTest {
        repository.addWord(VocabularyEntry(word = "apple", meaning = "苹果"))
        repository.addWord(VocabularyEntry(word = "banana", meaning = "香蕉"))
        val apple = repository.allVocabulary().first { it.word == "apple" }

        assertTrue(repository.toggleFavorite(apple.id))
        assertTrue(repository.allVocabulary().first { it.id == apple.id }.isFavorite)
        assertFalse(repository.toggleFavorite(apple.id))
        assertFalse(repository.toggleFavorite(9999))

        repository.deleteWord(apple.id)
        assertEquals(listOf("banana"), repository.allVocabulary().map { it.word })
        repository.clearVocabulary()
        assertTrue(repository.allVocabulary().isEmpty())
    }

    @Test
    fun addSampleWords_populatesReviewDataAndIsIdempotent() = runTest {
        assertEquals(8, repository.addSampleWords())
        assertEquals(0, repository.addSampleWords())
        val words = repository.allVocabulary()
        assertEquals(8, words.size)
        assertEquals(5, words.count { it.wrongCount > 0 })
        assertEquals(1, words.count { it.mastery == 3 && it.wrongCount == 0 })
    }

    @Test
    fun gradeReview_updatesMasteryCountsAndTimestamp() = runTest {
        repository.addWord(VocabularyEntry(word = "focus", meaning = "专注"))
        var entry = repository.allVocabulary().first()

        now = 2_000L
        entry = repository.gradeReview(entry, ReviewRating.HARD)
        assertEquals(1, entry.mastery)
        assertEquals(1, entry.reviewCount)
        assertEquals(1, entry.correctCount)
        assertEquals(0, entry.wrongCount)
        assertEquals(2_000L, entry.lastReviewedAt)

        entry = repository.gradeReview(entry, ReviewRating.GOOD)
        assertEquals(2, entry.mastery)
        entry = repository.gradeReview(entry, ReviewRating.GOOD)
        assertEquals(3, entry.mastery)
        entry = repository.gradeReview(entry, ReviewRating.GOOD)
        assertEquals(3, entry.mastery)

        entry = repository.gradeReview(entry, ReviewRating.AGAIN)
        assertEquals(2, entry.mastery)
        assertEquals(1, entry.wrongCount)
        assertEquals(4, entry.correctCount)
        assertEquals(5, entry.reviewCount)
    }

    @Test
    fun recordQuizAnswer_adjustsMasteryAndCounts() = runTest {
        repository.addWord(VocabularyEntry(word = "quiz", meaning = "测验"))
        var entry = repository.allVocabulary().first()

        entry = repository.recordQuizAnswer(entry, correct = false)
        assertEquals(0, entry.mastery)
        assertEquals(1, entry.wrongCount)
        assertEquals(1, entry.reviewCount)

        entry = repository.recordQuizAnswer(entry, correct = true)
        assertEquals(1, entry.mastery)
        assertEquals(1, entry.correctCount)
        assertEquals(1, entry.wrongCount)
        assertEquals(2, entry.reviewCount)
    }

    @Test
    fun findDictionaryEntry_supportsEnglishAndChineseLookup() = runTest {
        repository.ensureSeeded()

        assertEquals("apple", repository.findDictionaryEntry("APPLE")?.word)
        assertEquals("apple", repository.findDictionaryEntry("苹果")?.word)
        assertEquals("abandon", repository.findDictionaryEntry("放弃")?.word)
        assertNull(repository.findDictionaryEntry("not-in-dictionary"))
    }

    @Test
    fun vocabularyMutations_updateTimestampAndTombstonesForSync() = runTest {
        val vocab = FakeVocabularyDao()
        val sync = FakeSyncDao()
        var time = 1_000L
        val repo = LearningRepository(vocab, FakeDictionaryDao(), sync) { time }

        repo.addWord(VocabularyEntry(word = "Focus", meaning = "焦点"))
        val added = repo.allVocabulary().single()
        assertEquals(1_000L, added.updatedAt)

        time = 2_000L
        repo.toggleFavorite(added.id)
        assertEquals(2_000L, repo.allVocabulary().single().updatedAt)

        time = 3_000L
        repo.deleteWord(added.id)
        assertTrue(repo.allVocabulary().isEmpty())
        assertEquals("focus", sync.getAll().single().word)
        assertEquals(3_000L, sync.getAll().single().deletedAt)

        time = 4_000L
        repo.addWord(VocabularyEntry(word = "focus", meaning = "焦点"))
        assertTrue(sync.getAll().isEmpty())
        assertEquals(4_000L, repo.allVocabulary().single().updatedAt)

        time = 5_000L
        repo.clearVocabulary()
        assertEquals(5_000L, sync.getAll().single().deletedAt)
    }

    @Test
    fun addFromDictionary_copiesDictionaryFields() = runTest {
        repository.ensureSeeded()
        val apple = SeedData.dictionary.first { it.word == "apple" }

        assertTrue(repository.addFromDictionary(apple))
        assertFalse(repository.addFromDictionary(apple))

        val saved = repository.allVocabulary().single()
        assertEquals("apple", saved.word)
        assertEquals("苹果", saved.meaning)
        assertEquals(apple.phonetic, saved.phonetic)
        assertEquals(apple.exampleEn, saved.example)
        assertEquals(listOf("ZHONGKAO"), saved.examTags)
        assertEquals(0, saved.mastery)
    }
}
