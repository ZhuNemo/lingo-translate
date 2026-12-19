package app.lingotranslate.core.provider

import app.lingotranslate.core.model.DictionaryDetails
import app.lingotranslate.core.model.DictionaryExample
import app.lingotranslate.core.model.DictionarySenseGroup
import app.lingotranslate.core.model.DictionaryWordForm
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/** Optional online dictionary enrichment for word/phrase translations. */
interface DictionaryEnricher {
    suspend fun lookup(text: String): DictionaryDetails?
}

/**
 * Enriches single-word translations with phonetics, POS-grouped senses, examples and word forms.
 *
 * Data source: Youdao Dictionary public web endpoint (https://dict.youdao.com/jsonapi?q=...).
 * It needs no key and is directly reachable from mainland China, but is not a contracted SLA API:
 * every failure returns null so the translation itself is never affected, and the UI falls back to
 * the local dictionary panel. Only word/phrase inputs are sent; full sentences are never queried.
 */
class YoudaoDictionaryEnricher(
    private val client: OkHttpClient = defaultClient(),
    private val endpoint: String = DEFAULT_ENDPOINT,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }
) : DictionaryEnricher {

    override suspend fun lookup(text: String): DictionaryDetails? = withContext(Dispatchers.IO) {
        val query = text.trim()
        if (query.isEmpty()) return@withContext null
        val url = endpoint.toHttpUrlOrNull()?.newBuilder()?.addQueryParameter("q", query)?.build()
            ?: return@withContext null
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) LingoTranslate/1.0")
            .header("Accept", "application/json")
            .get()
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext null
                parse(body, query)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    internal fun parse(body: String, fallbackWord: String): DictionaryDetails? {
        val root = try {
            json.parseToJsonElement(body).jsonObject
        } catch (e: Exception) {
            return null
        }
        val examples = parseExamples(root["blng_sents_part"]?.asObject())

        // English headword (英汉词典 ec)
        val ecWord = root["ec"]?.asObject()?.get("word")?.asArray()?.firstOrNull()?.asObject()
        if (ecWord != null) {
            val groups = parseEcGroups(ecWord["trs"])
            val forms = parseForms(ecWord["wfs"])
            if (groups.isNotEmpty() || examples.isNotEmpty() || forms.isNotEmpty()) {
                return DictionaryDetails(
                    word = ecWord["return-phrase"].deepText().orEmpty().ifBlank { fallbackWord },
                    phoneticUk = ecWord["ukphone"].plainText().orEmpty(),
                    phoneticUs = ecWord["usphone"].plainText().orEmpty(),
                    groups = groups,
                    examples = examples,
                    forms = forms,
                    source = SOURCE
                )
            }
        }

        // Chinese headword (新汉汉英 + 汉英 ce)
        val newhh = root["newhh"]?.asObject()?.get("dataList")?.asArray()?.firstOrNull()?.asObject()
        val ceWord = root["ce"]?.asObject()?.get("word")?.asArray()?.firstOrNull()?.asObject()
        if (newhh != null || ceWord != null) {
            val groups = mutableListOf<DictionarySenseGroup>()
            val ceSenses = mutableListOf<String>()
            ceWord?.get("trs")?.asArray()?.forEach { trsItem ->
                trsItem.asObject()?.get("tr")?.asArray()?.forEach { trItem ->
                    val l = trItem.asObject()?.get("l")?.asObject() ?: return@forEach
                    val text = l["#tran"].plainText().orEmpty().ifBlank {
                        l["i"].stringList().joinToString("；")
                    }
                    ceSenses += splitSenses(text)
                }
            }
            if (ceSenses.isNotEmpty()) {
                groups += DictionarySenseGroup("英汉", ceSenses.distinct().take(MAX_SENSES))
            }
            newhh?.get("sense")?.asArray()?.forEach { senseEl ->
                val sense = senseEl.asObject() ?: return@forEach
                val category = sense["cat"].plainText().orEmpty()
                    .ifBlank { newhh["cat"].plainText().orEmpty() }
                    .ifBlank { "释义" }
                val defs = sense["def"].stringList().flatMap { splitSenses(it) }
                if (defs.isNotEmpty()) groups += DictionarySenseGroup(category, defs.distinct().take(MAX_SENSES))
            }
            val pinyin = newhh?.get("pinyin").plainText().orEmpty()
            if (groups.isNotEmpty() || examples.isNotEmpty() || pinyin.isNotBlank()) {
                val word = newhh?.get("word").plainText()
                    ?: ceWord?.get("return-phrase").deepText()
                    ?: fallbackWord
                return DictionaryDetails(
                    word = word,
                    phoneticUk = if (pinyin.isNotBlank()) "拼音 $pinyin" else "",
                    groups = groups,
                    examples = examples,
                    source = SOURCE
                )
            }
        }
        return null
    }

    private fun parseEcGroups(trs: JsonElement?): List<DictionarySenseGroup> {
        val merged = LinkedHashMap<String, MutableList<String>>()
        trs?.asArray()?.forEach { trsItem ->
            trsItem.asObject()?.get("tr")?.asArray()?.forEach { trItem ->
                val l = trItem.asObject()?.get("l")?.asObject() ?: return@forEach
                val raw = l["#tran"].plainText().orEmpty().ifBlank {
                    l["i"].stringList().filter { it.isNotBlank() && it != "null" }.joinToString("；")
                }
                splitPosAndSenses(raw).forEach { (pos, senses) ->
                    val bucket = merged.getOrPut(pos) { mutableListOf() }
                    senses.forEach { sense ->
                        if (sense !in bucket && bucket.size < MAX_SENSES) bucket += sense
                    }
                }
            }
        }
        return merged.map { (pos, defs) -> DictionarySenseGroup(pos, defs) }.filter { it.definitions.isNotEmpty() }
    }

    private fun splitPosAndSenses(raw: String): List<Pair<String, List<String>>> {
        val cleaned = raw.replace(TAG_REGEX, "").trim()
        if (cleaned.isEmpty()) return emptyList()
        val match = POS_REGEX.find(cleaned)
        if (match != null) {
            val pos = match.groupValues[1].trim()
            val body = cleaned.substring(match.range.last + 1).trim()
            val senses = splitSenses(body)
            if (senses.isNotEmpty()) return listOf(pos to senses)
        }
        val senses = splitSenses(cleaned)
        return if (senses.isEmpty()) emptyList() else listOf("释义" to senses)
    }

    private fun splitSenses(raw: String): List<String> =
        raw.replace(TAG_REGEX, "")
            .split('；', ';')
            .map { it.trim().trim('、', '，', ',', '。', '.') }
            .filter { it.isNotEmpty() }
            .distinct()

    private fun parseForms(element: JsonElement?): List<DictionaryWordForm> =
        element.asArray()?.mapNotNull { item ->
            val wf = item.asObject()?.get("wf")?.asObject() ?: return@mapNotNull null
            val name = wf["name"].plainText().orEmpty()
            val value = wf["value"].plainText().orEmpty()
            if (name.isNotBlank() && value.isNotBlank()) DictionaryWordForm(name, value) else null
        }?.distinctBy { it.name to it.value }.orEmpty()

    private fun parseExamples(part: JsonObject?): List<DictionaryExample> {
        val pairs = part?.get("sentence-pair")?.asArray()
            ?: part?.get("sentences")?.asArray()
            ?: return emptyList()
        return pairs.mapNotNull { item ->
            val obj = item.asObject() ?: return@mapNotNull null
            val english = (obj["sentence"] ?: obj["sentence-eng"])
                ?.plainText().orEmpty().replace(TAG_REGEX, "").trim()
            val chinese = obj["sentence-translation"].plainText().orEmpty().trim()
            if (english.isNotBlank() && chinese.isNotBlank()) DictionaryExample(english, chinese) else null
        }.distinctBy { it.english }.take(4)
    }

    private fun JsonElement?.plainText(): String? = when (this) {
        null, is JsonNull -> null
        is JsonPrimitive -> contentOrNull
        else -> null
    }

    private fun JsonElement?.deepText(): String? = when (this) {
        null, is JsonNull -> null
        is JsonPrimitive -> contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        is JsonObject -> this["#text"]?.deepText() ?: this["i"]?.deepText() ?: this["l"]?.deepText()
        is JsonArray -> this.firstNotNullOfOrNull { it.deepText() }
    }

    private fun JsonElement?.asObject(): JsonObject? = this as? JsonObject

    private fun JsonElement?.asArray(): JsonArray? = this as? JsonArray

    private fun JsonElement?.stringList(): List<String> = when (this) {
        null, is JsonNull -> emptyList()
        is JsonPrimitive -> listOfNotNull(contentOrNull)
        is JsonArray -> flatMap { it.stringList() }
        else -> emptyList()
    }

    companion object {
        const val DEFAULT_ENDPOINT = "https://dict.youdao.com/jsonapi"
        const val SOURCE = "youdao"
        private const val MAX_SENSES = 24
        private val TAG_REGEX = Regex("<[^>]+>")
        private val POS_REGEX = Regex("^([a-zA-Z]{1,6}\\.(?:\\s*&\\s*[a-zA-Z]{1,6}\\.)?)\\s*")

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
