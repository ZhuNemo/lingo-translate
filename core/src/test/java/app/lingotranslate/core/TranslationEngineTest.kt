package app.lingotranslate.core

import app.lingotranslate.core.dictionary.SeedData
import app.lingotranslate.core.model.DictionaryDetails
import app.lingotranslate.core.model.DictionaryExample
import app.lingotranslate.core.model.DictionarySenseGroup
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderOutput
import app.lingotranslate.core.model.ProviderType
import app.lingotranslate.core.model.ProviderUsed
import app.lingotranslate.core.model.TranslationOutcome
import app.lingotranslate.core.provider.DictionaryEnricher
import app.lingotranslate.core.provider.OfflineDictionaryProvider
import app.lingotranslate.core.provider.TranslationCache
import app.lingotranslate.core.provider.TranslationEngine
import app.lingotranslate.core.provider.TranslationException
import app.lingotranslate.core.provider.TranslationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private class FakeOnlineProvider(
    var available: Boolean = true,
    var result: String = "在线译文",
    var failure: Exception? = null,
    var detected: Language? = null
) : TranslationProvider {
    override val id: ProviderUsed = ProviderUsed.BAIDU
    var calls: Int = 0

    override suspend fun isAvailable(): Boolean = available

    override suspend fun translate(text: String, source: Language, target: Language): ProviderOutput {
        calls++
        failure?.let { throw it }
        return ProviderOutput(translatedText = result, detectedSource = detected)
    }
}

class TranslationEngineTest {

    private val offline = OfflineDictionaryProvider { SeedData.dictionary }

    private fun engine(online: FakeOnlineProvider, cache: TranslationCache = TranslationCache()): TranslationEngine =
        TranslationEngine(onlineProvider = online, offlineProvider = offline, cache = cache)

    @Test
    fun autoWithoutKey_usesOfflineDictionary() = runTest {
        val online = FakeOnlineProvider(available = false)
        val engine = engine(online)

        val outcome = engine.translate("abandon", Language.EN, Language.ZH, ProviderType.AUTO)

        assertEquals(ProviderUsed.OFFLINE, outcome.providerUsed)
        assertEquals("放弃；抛弃", outcome.translatedText)
        assertFalse(outcome.isFallback)
        assertFalse(outcome.isDemo)
        assertEquals("abandon", outcome.dictionaryEntry?.word)
        assertEquals(0, online.calls)
        assertEquals("来自内置离线词典", outcome.note)
    }

    @Test
    fun repeatedTranslation_isServedFromCache() = runTest {
        val online = FakeOnlineProvider(available = true, result = "苹果")
        val engine = engine(online)

        val first = engine.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)
        val second = engine.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)

        assertEquals(ProviderUsed.BAIDU, first.providerUsed)
        assertFalse(first.fromCache)
        assertTrue(second.fromCache)
        assertEquals(first.translatedText, second.translatedText)
        assertEquals(1, online.calls)
        assertEquals("apple", first.dictionaryEntry?.word)
    }

    @Test
    fun onlineFailure_fallsBackToOfflineAndCachesFallback() = runTest {
        val online = FakeOnlineProvider(available = true, failure = TranslationException("请求超时", "NETWORK"))
        val engine = engine(online)

        val outcome = engine.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)

        assertEquals(ProviderUsed.OFFLINE, outcome.providerUsed)
        assertTrue(outcome.isFallback)
        assertNotNull(outcome.fallbackReason)
        assertTrue(outcome.fallbackReason!!.contains("回退"))
        assertEquals("苹果", outcome.translatedText)
        assertEquals(1, online.calls)

        val cached = engine.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)
        assertTrue(cached.fromCache)
        assertEquals(1, online.calls)
    }

    @Test
    fun explicitBaiduWithoutKey_degradesToOfflineWithNotice() = runTest {
        val engine = engine(FakeOnlineProvider(available = false))

        val outcome = engine.translate("apple", Language.EN, Language.ZH, ProviderType.BAIDU)

        assertEquals(ProviderUsed.OFFLINE, outcome.providerUsed)
        assertTrue(outcome.isFallback)
        assertTrue(outcome.fallbackReason!!.contains("未配置百度翻译 API Key"))
        assertEquals("苹果", outcome.translatedText)
    }

    @Test
    fun unknownSentenceInOfflineMode_throwsReadableException() = runTest {
        val engine = engine(FakeOnlineProvider(available = false))
        try {
            engine.translate("zzzz qqqq wwww", Language.EN, Language.ZH, ProviderType.OFFLINE)
            fail("Expected TranslationException")
        } catch (e: TranslationException) {
            assertEquals("OFFLINE_MISS", e.code)
            assertTrue(e.message!!.contains("离线词典暂未收录"))
        }
    }

    @Test
    fun onlineFailureWithOfflineMiss_throwsAllFailed() = runTest {
        val engine = engine(FakeOnlineProvider(available = true, failure = TranslationException("超时")))
        try {
            engine.translate("zzzz qqqq wwww", Language.EN, Language.ZH, ProviderType.AUTO)
            fail("Expected TranslationException")
        } catch (e: TranslationException) {
            assertEquals("ALL_FAILED", e.code)
            assertTrue(e.message!!.contains("在线翻译失败"))
        }
    }

    @Test
    fun autoDetectChinese_usesPhrasebookForEnglishTarget() = runTest {
        val engine = engine(FakeOnlineProvider(available = false))

        val outcome = engine.translate("熟能生巧。", Language.AUTO, Language.EN, ProviderType.AUTO)

        assertEquals(Language.ZH, outcome.detectedSource)
        assertEquals("Practice makes perfect.", outcome.translatedText)
        assertEquals(ProviderUsed.OFFLINE, outcome.providerUsed)
        assertFalse(outcome.isDemo)
        assertTrue(outcome.note!!.contains("短语库"))
    }

    @Test
    fun wordByWordSentence_isFlaggedAsOfflineDemo() = runTest {
        val engine = engine(FakeOnlineProvider(available = false))

        val outcome = engine.translate("Never abandon your dreams.", Language.EN, Language.ZH, ProviderType.AUTO)

        assertEquals(ProviderUsed.OFFLINE, outcome.providerUsed)
        assertTrue(outcome.isDemo)
        assertTrue(outcome.translatedText.contains("放弃"))
        assertTrue(outcome.note!!.contains("离线演示"))
        assertNull(outcome.dictionaryEntry)
    }

    @Test
    fun onlineDetectedLanguageIsPreserved() = runTest {
        // Local detection resolves "hello" to English; the provider reports French, which must win.
        val online = FakeOnlineProvider(available = true, result = "bonjour", detected = Language.FR)
        val engine = engine(online)

        val outcome = engine.translate("hello", Language.AUTO, Language.ZH, ProviderType.AUTO)

        assertEquals(ProviderUsed.BAIDU, outcome.providerUsed)
        assertEquals(Language.FR, outcome.detectedSource)
        assertEquals("bonjour", outcome.translatedText)
    }

    @Test
    fun sameSourceAndTarget_isRejectedBeforeCallingProviders() = runTest {
        val online = FakeOnlineProvider(available = true)
        val engine = engine(online)
        try {
            engine.translate("apple", Language.EN, Language.EN, ProviderType.AUTO)
            fail("Expected TranslationException")
        } catch (e: TranslationException) {
            assertEquals("SAME_LANGUAGE", e.code)
            assertEquals(0, online.calls)
        }
    }

    @Test
    fun emptyInput_isRejected() = runTest {
        val engine = engine(FakeOnlineProvider(available = false))
        try {
            engine.translate("   ", Language.AUTO, Language.ZH, ProviderType.AUTO)
            fail("Expected TranslationException")
        } catch (e: TranslationException) {
            assertEquals("EMPTY_INPUT", e.code)
        }
    }

    @Test
    fun onlineWord_isEnrichedWithRichDictionary() = runTest {
        val online = FakeOnlineProvider(available = true, result = "跑")
        var lookups = 0
        val enricher = object : DictionaryEnricher {
            override suspend fun lookup(text: String): DictionaryDetails {
                lookups++
                return DictionaryDetails(
                    word = text,
                    phoneticUs = "rʌn",
                    groups = listOf(DictionarySenseGroup("v.", listOf("跑，奔跑", "经营"))),
                    examples = listOf(DictionaryExample("I run every day.", "我每天跑步。"))
                )
            }
        }
        val engine = TranslationEngine(onlineProvider = online, offlineProvider = offline, enricher = enricher)

        val outcome = engine.translate("run", Language.EN, Language.ZH, ProviderType.AUTO)
        assertEquals("跑", outcome.translatedText)
        assertEquals(2, outcome.dictionaryDetails?.groups?.first()?.definitions?.size)
        assertEquals("rʌn", outcome.dictionaryDetails?.phoneticUs)
        assertEquals(1, lookups)

        // Disabling enrichment changes the cache key and skips the dictionary lookup.
        val plain = engine.translate("run", Language.EN, Language.ZH, ProviderType.AUTO, enrichOnline = false)
        assertNull(plain.dictionaryDetails)
        assertEquals(1, lookups)
    }

    @Test
    fun enrichment_isSkippedForSentencesAndOfflineOnly() = runTest {
        var lookups = 0
        val enricher = object : DictionaryEnricher {
            override suspend fun lookup(text: String): DictionaryDetails? {
                lookups++
                return null
            }
        }
        val online = FakeOnlineProvider(available = true, result = "译文")
        val engine = TranslationEngine(onlineProvider = online, offlineProvider = offline, enricher = enricher)

        engine.translate("Run fast now please", Language.EN, Language.ZH, ProviderType.AUTO)
        engine.translate("apple", Language.EN, Language.ZH, ProviderType.OFFLINE)
        assertEquals(0, lookups)
    }

    @Test
    fun enricherFailure_doesNotBreakOnlineTranslation() = runTest {
        val online = FakeOnlineProvider(available = true, result = "苹果")
        val failingEnricher = object : DictionaryEnricher {
            override suspend fun lookup(text: String): DictionaryDetails = error("dictionary down")
        }
        val engine = TranslationEngine(onlineProvider = online, offlineProvider = offline, enricher = failingEnricher)

        val outcome = engine.translate("apple", Language.EN, Language.ZH, ProviderType.AUTO)

        assertEquals(ProviderUsed.BAIDU, outcome.providerUsed)
        assertEquals("苹果", outcome.translatedText)
        assertNull(outcome.dictionaryDetails)
        assertEquals("apple", outcome.dictionaryEntry?.word)
    }

    @Test
    fun cacheHonoursTtlAndLruLimit() {
        var now = 1_000L
        val cache = TranslationCache(maxEntries = 2, ttlMs = 500L, clock = { now })
        val outcome = TranslationOutcome(
            translatedText = "你好",
            detectedSource = Language.EN,
            targetLanguage = Language.ZH,
            providerUsed = ProviderUsed.BAIDU
        )
        cache.put("a", outcome)
        cache.put("b", outcome)
        assertNotNull(cache.get("a")) // refreshes recency of "a"
        cache.put("c", outcome) // evicts "b"
        assertNull(cache.get("b"))
        assertNotNull(cache.get("a"))
        assertNotNull(cache.get("c"))
        now += 501L
        assertNull(cache.get("a"))
        cache.clear()
        assertEquals(0, cache.size())
    }
}
