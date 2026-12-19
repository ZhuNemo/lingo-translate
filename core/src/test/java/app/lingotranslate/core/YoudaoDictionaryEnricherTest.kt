package app.lingotranslate.core

import app.lingotranslate.core.provider.YoudaoDictionaryEnricher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class YoudaoDictionaryEnricherTest {

    private lateinit var server: MockWebServer
    private lateinit var enricher: YoudaoDictionaryEnricher

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        enricher = YoudaoDictionaryEnricher(endpoint = server.url("/jsonapi").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun englishWord_parsesPhoneticsPosSensesExamplesAndForms() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {"ec":{"word":[{"return-phrase":{"l":{"i":"run"}},"ukphone":"rʌn","usphone":"rʌn",
                "trs":[
                  {"tr":[{"l":{"i":["v. 跑，奔跑；经营，管理；<美>运行"]}}]},
                  {"tr":[{"l":{"i":["n. 跑步；连续上演"]}}]}
                ],
                "wfs":[{"wf":{"name":"过去式","value":"ran"}},{"wf":{"name":"复数","value":"runs"}}]}]},
                "blng_sents_part":{"sentence-pair":[
                  {"sentence":"Let her <b>run</b> wild.","sentence-translation":"让她尽情奔跑吧。"},
                  {"sentence":"She has a good run of luck.","sentence-translation":"她近来运气很好。"}
                ]}}
                """.trimIndent()
            )
        )

        val details = enricher.lookup("run")

        assertNotNull(details)
        assertEquals("run", details!!.word)
        assertEquals("rʌn", details.phoneticUk)
        assertEquals("rʌn", details.phoneticUs)
        assertEquals(listOf("v.", "n."), details.groups.map { it.partOfSpeech })
        assertEquals(listOf("跑，奔跑", "经营，管理", "运行"), details.groups[0].definitions)
        assertEquals(listOf("跑步", "连续上演"), details.groups[1].definitions)
        assertEquals("Let her run wild.", details.examples.first().english)
        assertEquals("让她尽情奔跑吧。", details.examples.first().chinese)
        assertEquals(2, details.examples.size)
        assertEquals("ran", details.forms.first().value)

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertTrue(request.path.orEmpty().startsWith("/jsonapi?q=run"))
    }

    @Test
    fun chineseWord_parsesCeAndNewhhGroups() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {"ce":{"word":[{"return-phrase":{"l":{"i":"苹果"}},"trs":[{"tr":[{"l":{"l":"x","i":["",{"#text":"apple"}],
                "#tran":"apple；苹果树；苹果公司（Apple Inc.）；"}}]}]}]},
                "newhh":{"dataList":[{"pinyin":"píngguǒ","cat":"名词","word":"苹果",
                "sense":[{"cat":"名词","def":["落叶乔木；果实也叫苹果"]}]}]},
                "blng_sents_part":{"sentence-pair":[{"sentence":"An apple a day.","sentence-translation":"一天一苹果。"}]}}
                """.trimIndent()
            )
        )

        val details = enricher.lookup("苹果")

        assertNotNull(details)
        assertEquals("苹果", details!!.word)
        assertEquals("拼音 píngguǒ", details.phoneticUk)
        assertEquals(listOf("英汉", "名词"), details.groups.map { it.partOfSpeech })
        assertEquals(listOf("apple", "苹果树", "苹果公司（Apple Inc.）"), details.groups[0].definitions)
        assertEquals(listOf("落叶乔木", "果实也叫苹果"), details.groups[1].definitions)
        assertEquals(1, details.examples.size)
    }

    @Test
    fun httpFailureOrMalformedJson_returnsNullWithoutThrowing() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        assertNull(enricher.lookup("run"))

        server.enqueue(MockResponse().setResponseCode(200).setBody("not-json"))
        assertNull(enricher.lookup("apple"))

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"web_trans":{}}"""))
        assertNull(enricher.lookup("unknownword"))
    }

    @Test
    fun emptyInput_skipsNetwork() = runTest {
        assertNull(enricher.lookup("   "))
        assertEquals(0, server.requestCount)
    }
}
