package app.lingotranslate.core.repository

import app.lingotranslate.core.local.SyncDao
import app.lingotranslate.core.local.VocabularyDao
import app.lingotranslate.core.model.SyncTombstone
import app.lingotranslate.core.model.VocabularyEntry
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

data class WebDavConfig(
    val url: String,
    val username: String = "",
    val password: String = ""
) {
    val baseUrl: String get() = url.trim()
    val hasValidScheme: Boolean get() = baseUrl.startsWith("https://", true) || baseUrl.startsWith("http://", true)
}

/**
 * Normalised WebDAV endpoints:
 * - [collection] is the parent folder that is PROPFIND/MKCOL'd before reading or writing;
 * - [file] is the JSON snapshot itself (directly under [collection]).
 *
 * Accepts either a folder URL (`/dav/`, `/dav/sub/`) or a full file URL (`/dav/custom.json`).
 */
internal data class WebDavTargets(
    val collection: HttpUrl,
    val file: HttpUrl
)

private const val DEFAULT_FILE_NAME = "lingo-vocabulary.json"

/**
 * Some providers (notably 坚果云) expose `/dav/` as a virtual root: reading it works, but PUT of a
 * file directly at the root returns 404. Writing into a dedicated collection below the root works.
 * When the configured URL is the WebDAV root itself, place the snapshot in this subfolder so GET
 * and PUT always use the same, writable location.
 */
private const val ROOT_COLLECTION_NAME = "LingoTranslate"

private fun WebDavConfig.resolveTargets(): WebDavTargets {
    val parsed = baseUrl.toHttpUrlOrNull()
        ?: throw WebDavException("WebDAV 地址无效，请填写以 https:// 或 http:// 开头的目录地址。")
    if (!parsed.scheme.equals("http", true) && !parsed.scheme.equals("https", true)) {
        throw WebDavException("WebDAV 地址无效，请填写以 https:// 或 http:// 开头的目录地址。")
    }
    // pathSegments are decoded by OkHttp; rebuild them with addPathSegment() so each segment
    // is URL-encoded exactly once (spaces, Chinese folder names, % etc.).
    val segments = parsed.pathSegments.dropLastWhile { it.isEmpty() }
    val last = segments.lastOrNull()
    val fileName: String
    val parentSegments: List<String>
    if (last != null && last.endsWith(".json", ignoreCase = true)) {
        fileName = last
        parentSegments = segments.dropLast(1)
    } else {
        fileName = DEFAULT_FILE_NAME
        parentSegments = segments
    }
    // Root URLs such as `/dav` or `/` have at most one path segment. Put the snapshot in a real
    // collection underneath them so providers that reject root-level writes still work.
    val effectiveParent = if (parentSegments.size <= 1) {
        parentSegments + ROOT_COLLECTION_NAME
    } else {
        parentSegments
    }
    return WebDavTargets(
        collection = parsed.rebuildPath(effectiveParent),
        file = parsed.rebuildPath(effectiveParent + fileName)
    )
}

private fun HttpUrl.rebuildPath(segments: List<String>): HttpUrl {
    val builder = newBuilder()
    builder.encodedPath("/")
    segments.forEach { segment -> if (segment.isNotEmpty()) builder.addPathSegment(segment) }
    // Never carry URL-embedded credentials or fragments into requests or logs.
    builder.username("").password("").fragment(null)
    return builder.build()
}

class WebDavException(message: String, val httpCode: Int? = null, cause: Throwable? = null) : Exception(message, cause)

data class WebDavSyncResult(
    val added: Int,
    val updated: Int,
    val removed: Int,
    val total: Int,
    val syncedAt: Long
)

@Serializable
internal data class VocabularySyncPayload(
    val version: Int = PAYLOAD_VERSION,
    val updatedAt: Long = 0L,
    val entries: List<SyncWord> = emptyList(),
    val tombstones: List<SyncTombstoneDto> = emptyList()
) {
    companion object {
        const val PAYLOAD_VERSION = 1
    }
}

@Serializable
internal data class SyncWord(
    val word: String,
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val meaning: String = "",
    val example: String = "",
    val exampleTranslation: String = "",
    val tags: List<String> = emptyList(),
    val examTags: List<String> = emptyList(),
    val mastery: Int = 0,
    val isFavorite: Boolean = false,
    val reviewCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val lastReviewedAt: Long? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
internal data class SyncTombstoneDto(val word: String, val deletedAt: Long)

/**
 * Optional two-way WebDAV sync for the vocabulary book.
 *
 * A remote JSON snapshot (lingo-vocabulary.json) is merged with the local Room data by word:
 * the newer copy wins; deletions travel as tombstones so removed words are not resurrected.
 * Nothing is deleted locally unless a newer tombstone exists, and network/config failures never
 * touch local data. Credentials are only sent in the Authorization header over the chosen URL.
 */
class WebDavSyncRepository(
    private val vocabularyDao: VocabularyDao,
    private val syncDao: SyncDao,
    private val client: OkHttpClient = defaultClient(),
    private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true },
    private val clock: () -> Long = System::currentTimeMillis,
    /** Receives redacted request diagnostics: method, full URL and HTTP status (never credentials/body). */
    private val logger: (String) -> Unit = {}
) {

    suspend fun testConnection(config: WebDavConfig) = withContext(Dispatchers.IO) {
        val targets = config.resolveTargets()
        val response = execute(
            baseRequest(config, targets.collection)
                .method("PROPFIND", null)
                .header("Depth", "0")
                .build()
        )
        response.use { resp ->
            when {
                resp.isSuccessful -> Unit
                resp.code == 401 -> throw WebDavException("认证失败（HTTP 401），请检查 WebDAV 用户名或应用密码。", 401)
                resp.code == 403 -> throw WebDavException("没有访问权限（HTTP 403），请检查目录权限或应用密码。", 403)
                resp.code == 404 -> throw WebDavException("WebDAV 目录不存在（HTTP 404），请检查地址；同步时会尝试自动创建该目录。", 404)
                resp.code == 405 -> Unit // Some servers reject PROPFIND on collections but accept GET/PUT.
                else -> throw WebDavException("WebDAV 服务器返回 HTTP ${resp.code}，请检查地址与服务器设置。", resp.code)
            }
        }
    }

    suspend fun sync(config: WebDavConfig): WebDavSyncResult = withContext(Dispatchers.IO) {
        val targets = config.resolveTargets()
        val now = clock()
        ensureCollection(config, targets)
        val remote = fetchRemote(config, targets)
        val local = vocabularyDao.getAll()
        val localTombstones = syncDao.getAll()
        val merged = merge(local, localTombstones, remote, now)
        putRemote(config, targets, merged)
        val result = applyMerged(merged, local, now)
        WebDavSyncResult(
            added = result.first,
            updated = result.second,
            removed = result.third,
            total = merged.entries.size,
            syncedAt = now
        )
    }

    internal fun merge(
        local: List<VocabularyEntry>,
        localTombstones: List<SyncTombstone>,
        remote: VocabularySyncPayload,
        now: Long
    ): VocabularySyncPayload {
        val entries = HashMap<String, SyncWord>()
        fun considerEntry(word: SyncWord) {
            val key = word.word.trim().lowercase()
            if (key.isEmpty()) return
            val existing = entries[key]
            if (existing == null || effectiveUpdated(word) >= effectiveUpdated(existing)) {
                entries[key] = word.copy(word = word.word.trim())
            }
        }
        remote.entries.forEach(::considerEntry)
        local.forEach { considerEntry(it.toSyncWord()) }

        val tombstones = HashMap<String, Long>()
        fun considerTombstone(dto: SyncTombstoneDto) {
            val key = dto.word.trim().lowercase()
            if (key.isNotEmpty() && dto.deletedAt > (tombstones[key] ?: Long.MIN_VALUE)) {
                tombstones[key] = dto.deletedAt
            }
        }
        remote.tombstones.forEach(::considerTombstone)
        localTombstones.forEach { considerTombstone(SyncTombstoneDto(it.word, it.deletedAt)) }

        val finalEntries = mutableListOf<SyncWord>()
        val finalTombstones = mutableListOf<SyncTombstoneDto>()
        for ((key, entry) in entries) {
            val deletedAt = tombstones[key]
            if (deletedAt != null && deletedAt >= effectiveUpdated(entry)) {
                finalTombstones += SyncTombstoneDto(key, deletedAt)
            } else {
                finalEntries += entry
            }
        }
        for ((key, deletedAt) in tombstones) {
            if (!entries.containsKey(key)) finalTombstones += SyncTombstoneDto(key, deletedAt)
        }
        return VocabularySyncPayload(
            version = VocabularySyncPayload.PAYLOAD_VERSION,
            updatedAt = now,
            entries = finalEntries.sortedBy { it.word.lowercase() },
            tombstones = finalTombstones.distinctBy { it.word }.sortedBy { it.word }
        )
    }

    private suspend fun fetchRemote(config: WebDavConfig, targets: WebDavTargets): VocabularySyncPayload {
        val request = baseRequest(config, targets.file).get().build()
        execute(request).use { response ->
            return when {
                response.code == 404 || response.code == 409 -> VocabularySyncPayload()
                response.isSuccessful -> {
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        VocabularySyncPayload()
                    } else {
                        try {
                            json.decodeFromString<VocabularySyncPayload>(body)
                        } catch (e: Exception) {
                            throw WebDavException(
                                "远端同步文件格式无法解析，为避免覆盖已取消本次同步。请先备份或删除远端的 ${targets.file}。",
                                cause = e
                            )
                        }
                    }
                }
                response.code == 401 || response.code == 403 -> throw WebDavException(
                    "认证失败（GET ${targets.file}，HTTP ${response.code}），请检查 WebDAV 用户名或应用密码。",
                    response.code
                )
                else -> throw WebDavException(
                    "读取远端数据失败（GET ${targets.file}，HTTP ${response.code}）。",
                    response.code
                )
            }
        }
    }

    /** Ensures the parent folder of [targets.file] exists (including when a full .json URL is configured). */
    private fun ensureCollection(config: WebDavConfig, targets: WebDavTargets) {
        val collectionUrl = targets.collection.toString()
        val propfind = baseRequest(config, targets.collection)
            .method("PROPFIND", null)
            .header("Depth", "0")
            .build()
        execute(propfind).use { response ->
            when {
                response.isSuccessful -> return
                response.code == 405 -> Unit // PROPFIND unsupported: let MKCOL confirm existence or create it.
                response.code == 401 || response.code == 403 -> throw WebDavException(
                    "认证失败（PROPFIND $collectionUrl，HTTP ${response.code}），请检查 WebDAV 用户名或应用密码。",
                    response.code
                )
                response.code == 404 || response.code == 409 -> Unit
                else -> throw WebDavException(
                    "检查 WebDAV 目录失败（PROPFIND $collectionUrl，HTTP ${response.code}）。",
                    response.code
                )
            }
        }
        val mkcol = baseRequest(config, targets.collection).method("MKCOL", null).build()
        execute(mkcol).use { response ->
            when {
                response.isSuccessful -> return
                response.code == 405 -> return // 405 Method Not Allowed: the collection already exists.
                response.code == 401 || response.code == 403 -> throw WebDavException(
                    "认证失败（MKCOL $collectionUrl，HTTP ${response.code}），请检查 WebDAV 用户名或应用密码。",
                    response.code
                )
                response.code == 409 -> throw WebDavException(
                    "无法创建 WebDAV 目录（MKCOL $collectionUrl，HTTP 409），请确认地址的上级目录存在且有写入权限。",
                    409
                )
                else -> throw WebDavException(
                    "创建 WebDAV 目录失败（MKCOL $collectionUrl，HTTP ${response.code}）。",
                    response.code
                )
            }
        }
    }

    private fun putRemote(config: WebDavConfig, targets: WebDavTargets, payload: VocabularySyncPayload) {
        val body = json.encodeToString(payload).toRequestBody(JSON_MEDIA_TYPE)
        val first = baseRequest(config, targets.file).put(body).build()
        execute(first).use { response ->
            when {
                isUploadSuccess(response) -> return
                response.code == 409 || response.code == 404 -> Unit
                response.code == 401 || response.code == 403 -> throw WebDavException(
                    "认证失败（PUT ${targets.file}，HTTP ${response.code}），请检查 WebDAV 用户名或应用密码。",
                    response.code
                )
                else -> throw WebDavException(
                    "上传同步数据失败（PUT ${targets.file}，HTTP ${response.code}）。",
                    response.code
                )
            }
        }
        // Parent could have been missing (404/409): ensure it exists, then retry the upload once.
        logger("WebDAV PUT ${targets.file} was rejected (HTTP 404/409); ensuring parent collection and retrying")
        ensureCollection(config, targets)
        val retry = baseRequest(config, targets.file).put(body).build()
        execute(retry).use { response ->
            if (!isUploadSuccess(response)) {
                throw WebDavException(
                    "上传同步数据失败（PUT ${targets.file}，HTTP ${response.code}）。",
                    response.code
                )
            }
        }
    }

    /** 201 Created / 204 No Content (and any other 2xx) count as a successful upload. */
    private fun isUploadSuccess(response: Response): Boolean =
        response.code == 201 || response.code == 204 || response.isSuccessful

    private suspend fun applyMerged(
        merged: VocabularySyncPayload,
        local: List<VocabularyEntry>,
        now: Long
    ): Triple<Int, Int, Int> {
        val localByKey = local.associateBy { it.word.lowercase() }
        val mergedKeys = merged.entries.map { it.word.lowercase() }.toSet()
        var added = 0
        var updated = 0
        var removed = 0

        for (existing in local) {
            if (existing.word.lowercase() !in mergedKeys) {
                vocabularyDao.deleteById(existing.id)
                removed++
            }
        }
        for (word in merged.entries) {
            val key = word.word.lowercase()
            val existing = localByKey[key]
            if (existing == null) {
                vocabularyDao.insert(word.toEntity(now))
                added++
            } else if (existing.toSyncWord() != word) {
                vocabularyDao.update(word.toEntity(id = existing.id, fallbackCreatedAt = existing.createdAt))
                updated++
            }
        }
        syncDao.clear()
        if (merged.tombstones.isNotEmpty()) {
            syncDao.upsertAll(merged.tombstones.map { SyncTombstone(it.word, it.deletedAt) })
        }
        return Triple(added, updated, removed)
    }

    private fun baseRequest(config: WebDavConfig, url: HttpUrl): Request.Builder {
        val builder = Request.Builder().url(url).header("User-Agent", "LingoTranslate-WebDAV/1.0")
        if (config.username.isNotEmpty() || config.password.isNotEmpty()) {
            builder.header("Authorization", Credentials.basic(config.username, config.password, Charsets.UTF_8))
        }
        return builder
    }

    private fun execute(request: Request): Response {
        val method = request.method
        val safeUrl = sanitizeUrl(request.url)
        return try {
            val response = client.newCall(request).execute()
            logger("WebDAV $method $safeUrl -> HTTP ${response.code}")
            response
        } catch (e: SocketTimeoutException) {
            logger("WebDAV $method $safeUrl -> TIMEOUT")
            throw WebDavException("连接 WebDAV 服务器超时，请检查网络或服务器状态。", cause = e)
        } catch (e: IOException) {
            logger("WebDAV $method $safeUrl -> ERROR ${e.javaClass.simpleName}")
            throw WebDavException("无法连接 WebDAV 服务器，请检查网络和地址。", cause = e)
        } catch (e: IllegalArgumentException) {
            logger("WebDAV $method $safeUrl -> INVALID REQUEST")
            throw WebDavException("WebDAV 地址格式不正确。", cause = e)
        }
    }

    private fun sanitizeUrl(url: HttpUrl): String =
        url.newBuilder().username("").password("").fragment(null).build().toString()

    private fun effectiveUpdated(word: SyncWord): Long = maxOf(word.updatedAt, word.createdAt)

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

private fun VocabularyEntry.toSyncWord(): SyncWord = SyncWord(
    word = word.trim(),
    phonetic = phonetic,
    partOfSpeech = partOfSpeech,
    meaning = meaning,
    example = example,
    exampleTranslation = exampleTranslation,
    tags = tags,
    examTags = examTags,
    mastery = mastery.coerceIn(0, 3),
    isFavorite = isFavorite,
    reviewCount = reviewCount.coerceAtLeast(0),
    correctCount = correctCount.coerceAtLeast(0),
    wrongCount = wrongCount.coerceAtLeast(0),
    lastReviewedAt = lastReviewedAt,
    createdAt = createdAt,
    updatedAt = maxOf(updatedAt, createdAt)
)

private fun SyncWord.toEntity(id: Long = 0, fallbackCreatedAt: Long = 0): VocabularyEntry = VocabularyEntry(
    id = id,
    word = word.trim(),
    phonetic = phonetic,
    partOfSpeech = partOfSpeech,
    meaning = meaning,
    example = example,
    exampleTranslation = exampleTranslation,
    tags = tags,
    examTags = examTags,
    mastery = mastery.coerceIn(0, 3),
    isFavorite = isFavorite,
    reviewCount = reviewCount.coerceAtLeast(0),
    correctCount = correctCount.coerceAtLeast(0),
    wrongCount = wrongCount.coerceAtLeast(0),
    lastReviewedAt = lastReviewedAt,
    createdAt = createdAt.takeIf { it > 0L } ?: fallbackCreatedAt,
    updatedAt = updatedAt
)
