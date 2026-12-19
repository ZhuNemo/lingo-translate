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
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class WebDavConfig(
    val url: String,
    val username: String = "",
    val password: String = ""
) {
    val baseUrl: String get() = url.trim().trimEnd('/')
    val fileUrl: String get() = if (baseUrl.endsWith(".json", ignoreCase = true)) baseUrl else "$baseUrl/lingo-vocabulary.json"
    val collectionUrl: String get() = if (baseUrl.endsWith(".json", ignoreCase = true)) baseUrl.substringBeforeLast('/') else baseUrl
    val hasValidScheme: Boolean get() = baseUrl.startsWith("https://", true) || baseUrl.startsWith("http://", true)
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
    private val clock: () -> Long = System::currentTimeMillis
) {

    suspend fun testConnection(config: WebDavConfig) = withContext(Dispatchers.IO) {
        validate(config)
        val response = execute(
            baseRequest(config, config.collectionUrl)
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
        validate(config)
        val now = clock()
        ensureCollection(config)
        val remote = fetchRemote(config)
        val local = vocabularyDao.getAll()
        val localTombstones = syncDao.getAll()
        val merged = merge(local, localTombstones, remote, now)
        putRemote(config, merged)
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

    private suspend fun fetchRemote(config: WebDavConfig): VocabularySyncPayload {
        val request = baseRequest(config, config.fileUrl).get().build()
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
                                "远端同步文件格式无法解析，为避免覆盖已取消本次同步。请先备份或删除远端的 lingo-vocabulary.json。",
                                cause = e
                            )
                        }
                    }
                }
                response.code == 401 || response.code == 403 -> throw WebDavException(
                    "认证失败（HTTP ${response.code}），请检查 WebDAV 用户名或应用密码。",
                    response.code
                )
                else -> throw WebDavException("读取远端数据失败（HTTP ${response.code}）。", response.code)
            }
        }
    }

    private fun ensureCollection(config: WebDavConfig) {
        if (config.baseUrl.endsWith(".json", ignoreCase = true)) return
        val propfind = baseRequest(config, config.collectionUrl)
            .method("PROPFIND", null)
            .header("Depth", "0")
            .build()
        execute(propfind).use { response ->
            when {
                response.isSuccessful || response.code == 405 -> return
                response.code == 401 || response.code == 403 -> throw WebDavException(
                    "认证失败（HTTP ${response.code}），请检查 WebDAV 用户名或应用密码。",
                    response.code
                )
                response.code == 404 || response.code == 409 -> Unit
                else -> throw WebDavException("检查 WebDAV 目录失败（HTTP ${response.code}）。", response.code)
            }
        }
        val mkcol = baseRequest(config, config.collectionUrl).method("MKCOL", null).build()
        execute(mkcol).use { response ->
            if (response.isSuccessful || response.code == 405) return
            throw when (response.code) {
                401, 403 -> WebDavException(
                    "认证失败（HTTP ${response.code}），请检查 WebDAV 用户名或应用密码。",
                    response.code
                )
                409 -> WebDavException("无法创建 WebDAV 目录（HTTP 409），请确认地址的上级目录存在且有写入权限。", 409)
                else -> WebDavException("创建 WebDAV 目录失败（HTTP ${response.code}）。", response.code)
            }
        }
    }

    private fun putRemote(config: WebDavConfig, payload: VocabularySyncPayload) {
        val body = json.encodeToString(payload).toRequestBody(JSON_MEDIA_TYPE)
        val request = baseRequest(config, config.fileUrl).put(body).build()
        execute(request).use { response ->
            when {
                response.isSuccessful -> return
                response.code == 409 || response.code == 404 -> Unit
                response.code == 401 || response.code == 403 -> throw WebDavException(
                    "认证失败（HTTP ${response.code}），请检查 WebDAV 用户名或应用密码。",
                    response.code
                )
                else -> throw WebDavException("上传同步数据失败（HTTP ${response.code}）。", response.code)
            }
        }
        // Directory might have disappeared or been created lazily: try once after ensuring it.
        ensureCollection(config)
        val retry = baseRequest(config, config.fileUrl).put(body).build()
        execute(retry).use { response ->
            if (!response.isSuccessful) {
                throw WebDavException("上传同步数据失败（HTTP ${response.code}）。", response.code)
            }
        }
    }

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

    private fun baseRequest(config: WebDavConfig, url: String): Request.Builder {
        val builder = Request.Builder().url(url).header("User-Agent", "LingoTranslate-WebDAV/1.0")
        if (config.username.isNotEmpty() || config.password.isNotEmpty()) {
            builder.header("Authorization", Credentials.basic(config.username, config.password, Charsets.UTF_8))
        }
        return builder
    }

    private fun validate(config: WebDavConfig) {
        if (!config.hasValidScheme || config.baseUrl.toHttpUrlOrNull() == null) {
            throw WebDavException("WebDAV 地址无效，请填写以 https:// 或 http:// 开头的目录地址。")
        }
    }

    private fun execute(request: Request) = try {
        client.newCall(request).execute()
    } catch (e: SocketTimeoutException) {
        throw WebDavException("连接 WebDAV 服务器超时，请检查网络或服务器状态。", cause = e)
    } catch (e: IOException) {
        throw WebDavException("无法连接 WebDAV 服务器，请检查网络和地址。", cause = e)
    } catch (e: IllegalArgumentException) {
        throw WebDavException("WebDAV 地址格式不正确。", cause = e)
    }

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
