package app.lingotranslate.core

import app.lingotranslate.core.model.BaiduCredentials
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.provider.BaiduTranslationProvider
import app.lingotranslate.core.provider.TranslationException
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class BaiduTranslationProviderTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun provider(
        credentials: BaiduCredentials? = BaiduCredentials("test-app", "test-secret"),
        maxAttempts: Int = 2
    ) = BaiduTranslationProvider(
        credentialsProvider = { credentials },
        endpoint = server.url("/api/trans/vip/translate").toString(),
        client = BaiduTranslationProvider.defaultClient(),
        maxAttempts = maxAttempts,
        clock = { 1234567890L },
        retryDelayMs = 1L
    )

    @Test
    fun md5Hex_matchesKnownVector() {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", BaiduTranslationProvider.md5Hex("abc"))
    }

    @Test
    fun success_sendsSignedFormAndParsesTranslation() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json; charset=utf-8")
                .setBody("""{"from":"en","to":"zh","trans_result":[{"src":"Hello","dst":"你好"}]}""")
        )

        val output = provider().translate("Hello", Language.EN, Language.ZH)

        assertEquals("你好", output.translatedText)
        assertEquals(Language.EN, output.detectedSource)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/trans/vip/translate", request.path)
        val body = request.body.readUtf8()
        assertTrue(body.contains("q=Hello"))
        assertTrue(body.contains("from=en"))
        assertTrue(body.contains("to=zh"))
        assertTrue(body.contains("appid=test-app"))
        assertTrue(body.contains("salt=1234567890"))
        val expectedSign = BaiduTranslationProvider.md5Hex("test-appHello1234567890test-secret")
        assertTrue(body.contains("sign=$expectedSign"))
        assertFalse(body.contains("test-secret"))
    }

    @Test
    fun mapsLanguageCodesForBaidu() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"from":"zh","to":"jp","trans_result":[{"src":"苹果","dst":"りんご"}]}""")
        )

        val output = provider().translate("苹果", Language.ZH, Language.JA)

        assertEquals("りんご", output.translatedText)
        assertEquals(Language.ZH, output.detectedSource)
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("from=zh"))
        assertTrue(body.contains("to=jp"))
    }

    @Test
    fun missingCredentials_failsBeforeNetworkCall() = runTest {
        try {
            provider(credentials = null).translate("Hello", Language.EN, Language.ZH)
            fail("Expected TranslationException")
        } catch (e: TranslationException) {
            assertEquals("NO_CREDENTIALS", e.code)
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun apiErrorCode_isMappedToFriendlyMessageWithoutLeakingSecrets() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"error_code":"54001","error_msg":"Invalid Sign"}""")
        )
        try {
            provider().translate("Hello", Language.EN, Language.ZH)
            fail("Expected TranslationException")
        } catch (e: TranslationException) {
            assertEquals("BAIDU_54001", e.code)
            assertTrue(e.message!!.contains("签名错误"))
            assertFalse(e.message!!.contains("test-secret"))
            assertFalse(e.message!!.contains("Hello"))
        }
    }

    @Test
    fun numericErrorCode_isHandledAsString() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"error_code":54003,"error_msg":"limit"}"""))
        try {
            provider().translate("Hello", Language.EN, Language.ZH)
            fail("Expected TranslationException")
        } catch (e: TranslationException) {
            assertEquals("BAIDU_54003", e.code)
            assertTrue(e.message!!.contains("频率受限"))
        }
    }

    @Test
    fun serverError_isRetriedThenSucceeds() = runTest {
        server.enqueue(MockResponse().setResponseCode(503).setBody("unavailable"))
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"from":"en","to":"zh","trans_result":[{"src":"apple","dst":"苹果"}]}""")
        )

        val output = provider(maxAttempts = 2).translate("apple", Language.EN, Language.ZH)

        assertEquals("苹果", output.translatedText)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun malformedBody_throwsParseError() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("not-json"))
        try {
            provider().translate("Hello", Language.EN, Language.ZH)
            fail("Expected TranslationException")
        } catch (e: TranslationException) {
            assertEquals("PARSE", e.code)
        }
    }
}
