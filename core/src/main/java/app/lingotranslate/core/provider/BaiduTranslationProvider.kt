package app.lingotranslate.core.provider

import app.lingotranslate.core.model.BaiduCredentials
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderOutput
import app.lingotranslate.core.model.ProviderUsed
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Baidu Translate Open Platform provider (mainland China direct connection).
 *
 * Endpoint: https://fanyi-api.baidu.com/api/trans/vip/translate
 * Signature: md5(appId + q + salt + secretKey), lowercase hex.
 *
 * Security: credentials are read at call time from local settings; request text, signature and
 * credentials are never logged. Error messages are mapped to readable Chinese without echoing them.
 */
class BaiduTranslationProvider(
    private val credentialsProvider: suspend () -> BaiduCredentials?,
    private val endpoint: String = DEFAULT_ENDPOINT,
    private val client: OkHttpClient = defaultClient(),
    private val maxAttempts: Int = 2,
    private val clock: () -> Long = System::currentTimeMillis,
    private val md5: (String) -> String = ::md5Hex,
    private val retryDelayMs: Long = 300L
) : TranslationProvider {

    override val id: ProviderUsed = ProviderUsed.BAIDU

    override suspend fun isAvailable(): Boolean = credentialsProvider()?.isComplete == true

    override suspend fun translate(text: String, source: Language, target: Language): ProviderOutput {
        val credentials = credentialsProvider()
        if (credentials == null || !credentials.isComplete) {
            throw TranslationException("未配置百度翻译 API Key", "NO_CREDENTIALS")
        }
        if (text.isBlank()) throw TranslationException("请输入要翻译的内容", "EMPTY_INPUT")
        if (target == Language.AUTO) throw TranslationException("请选择目标语言", "INVALID_TARGET")

        val salt = clock().toString()
        val signature = md5(credentials.appId + text + salt + credentials.secretKey)
        val form = FormBody.Builder()
            .add("q", text)
            .add("from", source.baiduCode())
            .add("to", target.baiduCode())
            .add("appid", credentials.appId)
            .add("salt", salt)
            .add("sign", signature)
            .build()
        val request = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/json")
            .post(form)
            .build()

        return withContext(Dispatchers.IO) {
            var lastFailure: Throwable? = null
            var attempt = 1
            while (attempt <= maxAttempts.coerceAtLeast(1)) {
                try {
                    client.newCall(request).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (response.code == 429 || response.code >= 500) {
                            throw RetryableHttpException(response.code)
                        }
                        if (!response.isSuccessful) {
                            throw TranslationException("百度翻译服务异常（HTTP ${response.code}）", "HTTP_${response.code}")
                        }
                        return@withContext parseResponse(body, target)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: RetryableHttpException) {
                    lastFailure = e
                    if (attempt >= maxAttempts) {
                        throw TranslationException("百度翻译服务暂时不可用，请稍后重试。", "HTTP_${e.code}", e)
                    }
                } catch (e: IOException) {
                    lastFailure = e
                    if (attempt >= maxAttempts) {
                        throw TranslationException("网络连接失败或请求超时，请检查网络后重试。", "NETWORK", e)
                    }
                }
                if (attempt < maxAttempts) delay(retryDelayMs * attempt)
                attempt++
            }
            throw TranslationException("百度翻译请求失败，请稍后重试。", "UNKNOWN", lastFailure)
        }
    }

    private fun parseResponse(body: String, target: Language): ProviderOutput {
        val root: JsonObject = try {
            json.parseToJsonElement(body).jsonObject
        } catch (e: Exception) {
            throw TranslationException("百度翻译返回数据格式异常。", "PARSE", e)
        }
        val errorCode = root["error_code"].stringOrNull()
        if (!errorCode.isNullOrBlank() && errorCode != "0") {
            throw TranslationException(baiduErrorMessage(errorCode), "BAIDU_$errorCode")
        }
        val results = root["trans_result"] as? JsonArray
            ?: throw TranslationException("百度翻译未返回译文，请稍后重试。", "EMPTY_RESULT")
        val translated = results
            .mapNotNull { (it as? JsonObject)?.get("dst").stringOrNull() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
        if (translated.isBlank()) {
            throw TranslationException("百度翻译未返回译文，请稍后重试。", "EMPTY_RESULT")
        }
        val detected = Language.fromBaiduCode(root["from"].stringOrNull()).takeIf { it.isConcrete }
        return ProviderOutput(
            translatedText = translated,
            detectedSource = detected,
            note = "由百度翻译开放平台提供"
        )
    }

    private class RetryableHttpException(val code: Int) : Exception("HTTP $code")

    companion object {
        const val DEFAULT_ENDPOINT = "https://fanyi-api.baidu.com/api/trans/vip/translate"
        const val DEFAULT_TIMEOUT_SECONDS = 8L

        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        internal fun md5Hex(input: String): String {
            val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }

        internal fun baiduErrorMessage(code: String): String = when (code) {
            "52001" -> "百度翻译请求超时，请重试。"
            "52002" -> "百度翻译系统错误，请稍后重试。"
            "52003" -> "百度翻译 App ID 无效或未授权，请检查设置。"
            "54000" -> "百度翻译必填参数为空。"
            "54001" -> "百度翻译签名错误，请检查 Secret Key。"
            "54003" -> "百度翻译访问频率受限，请稍后再试。"
            "54004" -> "百度翻译账户余额不足。"
            "54005" -> "百度翻译长文本请求过于频繁，请稍后再试。"
            "58000" -> "客户端 IP 不在百度翻译白名单内。"
            "58001" -> "百度翻译不支持该语言方向。"
            "58002" -> "百度翻译服务已关闭。"
            "90107" -> "百度翻译认证未通过或未生效。"
            else -> "百度翻译请求失败（错误码 $code）。"
        }

        private fun JsonElement?.stringOrNull(): String? =
            if (this == null || this is JsonNull) null else (this as? JsonPrimitive)?.contentOrNull
    }
}

private fun Language.baiduCode(): String = when (this) {
    Language.AUTO -> "auto"
    Language.ZH -> "zh"
    Language.EN -> "en"
    Language.JA -> "jp"
    Language.KO -> "kor"
    Language.FR -> "fra"
    Language.DE -> "de"
    Language.ES -> "spa"
    Language.RU -> "ru"
}
