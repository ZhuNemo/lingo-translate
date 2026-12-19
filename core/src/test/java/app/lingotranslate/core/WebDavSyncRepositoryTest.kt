package app.lingotranslate.core

import app.lingotranslate.core.model.SyncTombstone
import app.lingotranslate.core.model.VocabularyEntry
import app.lingotranslate.core.repository.SyncTombstoneDto
import app.lingotranslate.core.repository.SyncWord
import app.lingotranslate.core.repository.VocabularySyncPayload
import app.lingotranslate.core.repository.WebDavConfig
import app.lingotranslate.core.repository.WebDavException
import app.lingotranslate.core.repository.WebDavSyncRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class WebDavSyncRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var vocabularyDao: FakeVocabularyDao
    private lateinit var syncDao: FakeSyncDao
    private lateinit var repository: WebDavSyncRepository
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val logs = mutableListOf<String>()
    private var now = 1_000L

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        vocabularyDao = FakeVocabularyDao()
        syncDao = FakeSyncDao()
        repository = WebDavSyncRepository(
            vocabularyDao,
            syncDao,
            clock = { now },
            logger = { logs += it }
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun config() = WebDavConfig(
        url = server.url("/dav/").toString(),
        username = "alice",
        password = "secret"
    )

    private fun word(
        word: String,
        meaning: String = "释义:$word",
        updatedAt: Long = 100L,
        createdAt: Long = 50L
    ) = VocabularyEntry(
        word = word,
        meaning = meaning,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    @Test
    fun merge_keepsNewerCopiesAndAppliesTombstones() {
        val local = listOf(
            word("apple", meaning = "本地苹果", updatedAt = 200L),
            word("focus", updatedAt = 100L),
            word("deletedLocal", updatedAt = 100L),
            word("remoteDeleted", updatedAt = 100L)
        )
        val localTombstones = listOf(SyncTombstone("deletedLocal", deletedAt = 300L))
        val remote = VocabularySyncPayload(
            updatedAt = 400L,
            entries = listOf(
                SyncWord(word = "apple", meaning = "远端旧苹果", createdAt = 50L, updatedAt = 150L),
                SyncWord(word = "banana", meaning = "远端香蕉", createdAt = 60L, updatedAt = 350L),
                SyncWord(word = "focus", meaning = "远端焦点", createdAt = 50L, updatedAt = 250L),
                SyncWord(word = "deletedLocal", meaning = "待删除", createdAt = 40L, updatedAt = 120L),
                SyncWord(word = "remoteDeleted", meaning = "远端删", createdAt = 40L, updatedAt = 90L)
            ),
            tombstones = listOf(SyncTombstoneDto("remoteDeleted", deletedAt = 200L))
        )

        val merged = repository.merge(local, localTombstones, remote, now = 500L)

        val byWord = merged.entries.associateBy { it.word }
        assertEquals(setOf("apple", "banana", "focus"), byWord.keys)
        assertEquals("本地苹果", byWord.getValue("apple").meaning) // 200 beats 150
        assertEquals("远端焦点", byWord.getValue("focus").meaning) // 250 beats 100
        assertEquals("远端香蕉", byWord.getValue("banana").meaning)
        assertEquals(setOf("deletedlocal", "remotedeleted"), merged.tombstones.map { it.word }.toSet())
        assertEquals(500L, merged.updatedAt)
    }

    @Test
    fun merge_newerEntryWinsOverOlderTombstone() {
        val merged = repository.merge(
            local = listOf(word("reborn", meaning = "新词", updatedAt = 500L)),
            localTombstones = emptyList(),
            remote = VocabularySyncPayload(
                entries = emptyList(),
                tombstones = listOf(SyncTombstoneDto("reborn", deletedAt = 300L))
            ),
            now = 600L
        )
        assertEquals(listOf("reborn"), merged.entries.map { it.word })
        assertTrue(merged.tombstones.isEmpty())
    }

    @Test
    fun sync_mergesRemoteUploadsSnapshotAndUpdatesLocalDatabase() = runTest {
        vocabularyDao.insert(word("apple", meaning = "本地苹果", updatedAt = 200L))
        vocabularyDao.insert(word("localOnly", updatedAt = 100L))
        vocabularyDao.insert(word("deletedLocal", updatedAt = 100L))
        vocabularyDao.insert(word("remoteDeleted", updatedAt = 100L))
        syncDao.upsert(SyncTombstone("deletedLocal", deletedAt = 300L))

        val remote = VocabularySyncPayload(
            entries = listOf(
                SyncWord(word = "apple", meaning = "远端旧苹果", createdAt = 50L, updatedAt = 150L),
                SyncWord(word = "banana", meaning = "远端香蕉", createdAt = 60L, updatedAt = 350L),
                SyncWord(word = "deletedLocal", meaning = "应删除", createdAt = 40L, updatedAt = 120L),
                SyncWord(word = "remoteDeleted", meaning = "应删除", createdAt = 40L, updatedAt = 90L)
            ),
            tombstones = listOf(SyncTombstoneDto("remoteDeleted", deletedAt = 400L))
        )
        val remoteBody = json.encodeToString(remote)
        server.enqueue(MockResponse().setResponseCode(207))
        server.enqueue(MockResponse().setResponseCode(200).setBody(remoteBody))
        server.enqueue(MockResponse().setResponseCode(201))

        val result = repository.sync(config())

        assertEquals(1, result.added) // banana
        assertEquals(0, result.updated)
        assertEquals(2, result.removed) // deletedLocal, remoteDeleted
        assertEquals(3, result.total)
        assertEquals(1_000L, result.syncedAt)

        val words = vocabularyDao.getAll().associateBy { it.word }
        assertEquals(3, words.size)
        assertEquals(setOf("apple", "localOnly", "banana"), words.keys)
        assertEquals("本地苹果", words.getValue("apple").meaning)
        assertNotNull(words.getValue("banana").id.takeIf { it > 0 })

        val tombstones = syncDao.getAll().associate { it.word to it.deletedAt }
        assertEquals(mapOf("deletedlocal" to 300L, "remotedeleted" to 400L), tombstones)

        val propfind = server.takeRequest()
        assertEquals("PROPFIND", propfind.method)
        assertEquals("/dav/LingoTranslate", propfind.path)
        val expectedAuth = okhttp3.Credentials.basic("alice", "secret", Charsets.UTF_8)
        assertEquals(expectedAuth, propfind.getHeader("Authorization"))

        val get = server.takeRequest()
        assertEquals("GET", get.method)
        assertEquals("/dav/LingoTranslate/lingo-vocabulary.json", get.path)

        val put = server.takeRequest()
        assertEquals("PUT", put.method)
        assertEquals("/dav/LingoTranslate/lingo-vocabulary.json", put.path)
        assertEquals(expectedAuth, put.getHeader("Authorization"))
        val uploaded = json.decodeFromString<VocabularySyncPayload>(put.body.readUtf8())
        assertEquals(setOf("apple", "banana", "localOnly"), uploaded.entries.map { it.word }.toSet())
        assertEquals(setOf("deletedlocal", "remotedeleted"), uploaded.tombstones.map { it.word }.toSet())
        assertEquals("本地苹果", uploaded.entries.first { it.word == "apple" }.meaning)
    }

    @Test
    fun sync_createsMissingCollectionThenHandlesEmptyRemote() = runTest {
        server.enqueue(MockResponse().setResponseCode(404)) // PROPFIND collection missing
        server.enqueue(MockResponse().setResponseCode(201)) // MKCOL
        server.enqueue(MockResponse().setResponseCode(404)) // GET file missing
        server.enqueue(MockResponse().setResponseCode(201)) // PUT new file

        val result = repository.sync(config())

        assertEquals(0, result.added)
        assertEquals(0, result.total)
        val requests = (1..4).map { server.takeRequest() }
        assertEquals(listOf("PROPFIND", "MKCOL", "GET", "PUT"), requests.map { it.method })
        val uploaded = json.decodeFromString<VocabularySyncPayload>(requests[3].body.readUtf8())
        assertTrue(uploaded.entries.isEmpty())
        assertTrue(uploaded.tombstones.isEmpty())
    }

    @Test
    fun sync_invalidRemoteJson_abortsWithoutUploadingOrChangingLocal() = runTest {
        vocabularyDao.insert(word("apple"))
        server.enqueue(MockResponse().setResponseCode(207))
        server.enqueue(MockResponse().setResponseCode(200).setBody("not-json"))

        try {
            repository.sync(config())
            fail("Expected WebDavException")
        } catch (e: WebDavException) {
            assertTrue(e.message!!.contains("无法解析"))
        }

        assertEquals(2, server.requestCount)
        assertEquals(1, vocabularyDao.getAll().size)
    }

    @Test
    fun testConnection_mapsAuthFailureAndMissingFolder() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))
        try {
            repository.testConnection(config())
            fail("Expected WebDavException")
        } catch (e: WebDavException) {
            assertEquals(401, e.httpCode)
            assertTrue(e.message!!.contains("认证失败"))
        }

        server.enqueue(MockResponse().setResponseCode(404))
        try {
            repository.testConnection(config())
            fail("Expected WebDavException")
        } catch (e: WebDavException) {
            assertEquals(404, e.httpCode)
            assertTrue(e.message!!.contains("目录不存在"))
        }

        server.enqueue(MockResponse().setResponseCode(207))
        repository.testConnection(config())
        assertEquals(3, server.requestCount)
    }

    @Test
    fun sync_fullJsonUrl_ensuresParentAndAccepts204Upload() = runTest {
        val fileUrl = server.url("/dav/notes/custom.json").toString()
        val config = WebDavConfig(url = fileUrl, username = "alice", password = "secret")
        server.enqueue(MockResponse().setResponseCode(404)) // PROPFIND /dav/notes (parent missing)
        server.enqueue(MockResponse().setResponseCode(405)) // MKCOL /dav/notes -> already exists
        server.enqueue(MockResponse().setResponseCode(404)) // GET custom.json missing
        server.enqueue(MockResponse().setResponseCode(204)) // PUT created (204 No Content)

        val result = repository.sync(config)

        assertEquals(0, result.total)
        val requests = (1..4).map { server.takeRequest() }
        assertEquals(listOf("PROPFIND", "MKCOL", "GET", "PUT"), requests.map { it.method })
        assertEquals(
            listOf("/dav/notes", "/dav/notes", "/dav/notes/custom.json", "/dav/notes/custom.json"),
            requests.map { it.path }
        )
        assertTrue(logs.any { it == "WebDAV PROPFIND ${server.url("/dav/notes")} -> HTTP 404" })
        assertTrue(logs.any { it == "WebDAV MKCOL ${server.url("/dav/notes")} -> HTTP 405" })
        assertTrue(logs.any { it == "WebDAV PUT $fileUrl -> HTTP 204" })
    }

    @Test
    fun sync_percentEncodesFolderPathForAllRequests() = runTest {
        val folderUrl = server.url("/dav/")
            .newBuilder()
            .addPathSegment("我的 词库")
            .build()
            .toString()
        val encodedFolder = "/dav/%E6%88%91%E7%9A%84%20%E8%AF%8D%E5%BA%93"
        val encodedFile = "$encodedFolder/lingo-vocabulary.json"
        server.enqueue(MockResponse().setResponseCode(207))
        server.enqueue(MockResponse().setResponseCode(200).setBody(json.encodeToString(VocabularySyncPayload())))
        server.enqueue(MockResponse().setResponseCode(201))

        repository.sync(WebDavConfig(url = folderUrl, username = "alice", password = "secret"))

        val requests = (1..3).map { server.takeRequest() }
        assertEquals(listOf("PROPFIND", "GET", "PUT"), requests.map { it.method })
        assertEquals(listOf(encodedFolder, encodedFile, encodedFile), requests.map { it.path })
        assertEquals("$encodedFolder", requests[0].path)
        assertTrue(logs.any { it.contains("PROPFIND ") && it.contains(encodedFolder) && it.contains("HTTP 207") })
        assertTrue(logs.any { it.contains("PUT ") && it.contains(encodedFile) && it.contains("HTTP 201") })
    }

    @Test
    fun sync_webDavRoot_createsAppCollectionBeforeWritingSnapshot() = runTest {
        // 坚果云-style root: write into a dedicated collection instead of the virtual root.
        server.enqueue(MockResponse().setResponseCode(404)) // PROPFIND /dav/LingoTranslate missing
        server.enqueue(MockResponse().setResponseCode(201)) // MKCOL created
        server.enqueue(MockResponse().setResponseCode(404)) // GET snapshot missing
        server.enqueue(MockResponse().setResponseCode(201)) // PUT snapshot created

        repository.sync(config())

        val requests = (1..4).map { server.takeRequest() }
        assertEquals(listOf("PROPFIND", "MKCOL", "GET", "PUT"), requests.map { it.method })
        assertEquals(
            listOf(
                "/dav/LingoTranslate",
                "/dav/LingoTranslate",
                "/dav/LingoTranslate/lingo-vocabulary.json",
                "/dav/LingoTranslate/lingo-vocabulary.json"
            ),
            requests.map { it.path }
        )
    }

    @Test
    fun invalidUrl_isRejectedBeforeAnyNetworkCall() = runTest {
        try {
            repository.testConnection(WebDavConfig(url = "ftp://example.com/dav", username = "a", password = "b"))
            fail("Expected WebDavException")
        } catch (e: WebDavException) {
            assertTrue(e.message!!.contains("地址无效"))
        }
        assertEquals(0, server.requestCount)
    }
}
