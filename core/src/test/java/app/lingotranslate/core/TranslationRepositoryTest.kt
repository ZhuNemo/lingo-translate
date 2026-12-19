package app.lingotranslate.core

import app.lingotranslate.core.dictionary.SeedData
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderOutput
import app.lingotranslate.core.model.ProviderType
import app.lingotranslate.core.model.ProviderUsed
import app.lingotranslate.core.provider.OfflineDictionaryProvider
import app.lingotranslate.core.provider.TranslationCache
import app.lingotranslate.core.provider.TranslationEngine
import app.lingotranslate.core.provider.TranslationProvider
import app.lingotranslate.core.repository.TranslationRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class StubOnlineProvider : TranslationProvider {
    override val id: ProviderUsed = ProviderUsed.BAIDU
    var calls = 0
    override suspend fun isAvailable(): Boolean = true
    override suspend fun translate(text: String, source: Language, target: Language): ProviderOutput {
        calls++
        return ProviderOutput(translatedText = "译文:$text")
    }
}

class TranslationRepositoryTest {

    private val historyDao = FakeHistoryDao()
    private val online = StubOnlineProvider()
    private val cache = TranslationCache()
    private var now = 1_000L
    private val repository: TranslationRepository

    init {
        val engine = TranslationEngine(
            onlineProvider = online,
            offlineProvider = OfflineDictionaryProvider { SeedData.dictionary },
            cache = cache
        )
        repository = TranslationRepository(
            historyDao = historyDao,
            engine = engine,
            cache = cache,
            clock = { now++ },
            maxHistory = 2
        )
    }

    @Test
    fun translate_persistsHistoryAndTrimsToMaximum() = runTest {
        repository.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)
        now = 2_000L
        repository.translate("banana", Language.EN, Language.ZH, ProviderType.AUTO)
        now = 3_000L
        repository.translate("focus", Language.EN, Language.ZH, ProviderType.AUTO)

        val history = historyDao.getAll()
        assertEquals(2, history.size)
        assertEquals("focus", history.first().sourceText)
        assertEquals("译文:focus", history.first().translatedText)
        assertEquals("en", history.first().sourceLang)
        assertEquals("en", history.first().requestedSourceLang)
        assertEquals("zh", history.first().targetLang)
        assertEquals("BAIDU", history.first().provider)
        assertFalse(history.first().isFavorite)
    }

    @Test
    fun favoriteDeleteAndClearHistory() = runTest {
        repository.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)
        repository.translate("focus", Language.EN, Language.ZH, ProviderType.AUTO)
        val newest = historyDao.getAll().first { it.sourceText == "focus" }

        assertTrue(repository.toggleFavorite(newest.id))
        assertTrue(historyDao.getById(newest.id)!!.isFavorite)
        assertFalse(repository.toggleFavorite(newest.id))
        assertFalse(repository.toggleFavorite(9999))

        repository.deleteHistory(newest.id)
        assertEquals(listOf("apple"), historyDao.getAll().map { it.sourceText })

        repository.clearHistory()
        assertTrue(historyDao.getAll().isEmpty())
    }

    @Test
    fun cacheCanBeClearedAndSizeReported() = runTest {
        repository.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)
        assertEquals(1, repository.cacheSize())
        assertEquals(1, repository.clearCache())
        assertEquals(0, repository.cacheSize())

        repository.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)
        // Cache was cleared, so the online provider is called again for the same request.
        assertEquals(2, online.calls)
    }
}
