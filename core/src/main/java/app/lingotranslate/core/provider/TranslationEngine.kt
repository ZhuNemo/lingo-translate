package app.lingotranslate.core.provider

import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderOutput
import app.lingotranslate.core.model.ProviderType
import app.lingotranslate.core.model.ProviderUsed
import app.lingotranslate.core.model.TranslationOutcome
import app.lingotranslate.core.util.LanguageDetector
import kotlinx.coroutines.CancellationException

/**
 * Orchestrates translation providers:
 *  - resolves `AUTO` source languages locally, before any network call;
 *  - prefers Baidu when configured, falls back to the offline provider on any online failure;
 *  - caches successful outcomes (LRU + TTL) and enriches single words with local dictionary data.
 */
class TranslationEngine(
    private val onlineProvider: TranslationProvider,
    private val offlineProvider: OfflineDictionaryProvider,
    private val detector: LanguageDetector = LanguageDetector(),
    private val cache: TranslationCache = TranslationCache(),
    private val enricher: DictionaryEnricher? = null
) {
    private enum class Plan { OFFLINE_ONLY, ONLINE_FIRST_AUTO, ONLINE_FIRST_EXPLICIT, OFFLINE_NO_KEY }

    suspend fun translate(
        text: String,
        source: Language,
        target: Language,
        preferred: ProviderType = ProviderType.AUTO,
        enrichOnline: Boolean = true
    ): TranslationOutcome {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) throw TranslationException("请输入要翻译的内容", "EMPTY_INPUT")
        if (target == Language.AUTO) throw TranslationException("请选择目标语言", "INVALID_TARGET")
        val effectiveSource = if (source == Language.AUTO) detector.detect(trimmed) else source
        if (effectiveSource == target) {
            throw TranslationException("源语言与目标语言相同，请切换语言", "SAME_LANGUAGE")
        }

        val onlineAvailable = try {
            onlineProvider.isAvailable()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
        val plan = when (preferred) {
            ProviderType.OFFLINE -> Plan.OFFLINE_ONLY
            ProviderType.AUTO -> if (onlineAvailable) Plan.ONLINE_FIRST_AUTO else Plan.OFFLINE_ONLY
            ProviderType.BAIDU -> if (onlineAvailable) Plan.ONLINE_FIRST_EXPLICIT else Plan.OFFLINE_NO_KEY
        }
        val cacheKey = "${plan.name}|${effectiveSource.code}|${target.code}|e=$enrichOnline|$trimmed"
        cache.get(cacheKey)?.let { return it.copy(fromCache = true) }

        val outcome: TranslationOutcome = when (plan) {
            Plan.OFFLINE_ONLY -> offlineOnly(
                trimmed, effectiveSource, target,
                fallbackReason = null,
                missMessage = "离线词典暂未收录该内容。在设置中配置百度翻译 API Key 后，可翻译长句与更多语言。"
            )

            Plan.OFFLINE_NO_KEY -> offlineOnly(
                trimmed, effectiveSource, target,
                fallbackReason = "未配置百度翻译 API Key，已使用离线词典。",
                missMessage = "离线词典暂未收录该内容。请在设置中配置百度翻译 API Key 后重试，或尝试常见单词与短语。"
            )

            Plan.ONLINE_FIRST_AUTO, Plan.ONLINE_FIRST_EXPLICIT -> {
                try {
                    val output = onlineProvider.translate(trimmed, effectiveSource, target)
                    val base = buildOutcome(trimmed, output, effectiveSource, target, ProviderUsed.BAIDU, false, null)
                    if (enrichOnline) enrichIfUseful(trimmed, base) else base
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val reason = if (plan == Plan.ONLINE_FIRST_AUTO) {
                        "在线翻译暂不可用，已自动回退到离线词典。"
                    } else {
                        "百度翻译不可用（${e.message?.take(80) ?: "未知错误"}），已回退到离线词典。"
                    }
                    try {
                        offlineOnly(trimmed, effectiveSource, target, reason, "")
                    } catch (offlineError: TranslationException) {
                        throw TranslationException(
                            "在线翻译失败，且离线词典暂未收录该内容。请检查网络后重试。",
                            "ALL_FAILED",
                            offlineError
                        )
                    }
                }
            }
        }
        cache.put(cacheKey, outcome)
        return outcome
    }

    /** Adds POS-grouped senses, examples and word forms for single words / short phrases. Best effort. */
    private suspend fun enrichIfUseful(text: String, outcome: TranslationOutcome): TranslationOutcome {
        val provider = enricher ?: return outcome
        if (!looksLikeWordOrPhrase(text)) return outcome
        val details = try {
            provider.lookup(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return outcome
        return if (details.hasContent) outcome.copy(dictionaryDetails = details) else outcome
    }

    private fun looksLikeWordOrPhrase(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > 32) return false
        val parts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty() || parts.size > 3) return false
        return trimmed.all { it.isLetter() || it == '\'' || it == '-' || it.isWhitespace() }
    }

    private suspend fun offlineOnly(
        text: String,
        source: Language,
        target: Language,
        fallbackReason: String?,
        missMessage: String
    ): TranslationOutcome {
        val output = try {
            offlineProvider.translate(text, source, target)
        } catch (e: OfflineUnavailableException) {
            throw TranslationException(missMessage.ifBlank { e.message ?: "离线词典暂未收录该内容。" }, "OFFLINE_MISS", e)
        }
        return buildOutcome(text, output, source, target, ProviderUsed.OFFLINE, fallbackReason != null, fallbackReason)
    }

    private suspend fun buildOutcome(
        sourceText: String,
        output: ProviderOutput,
        effectiveSource: Language,
        target: Language,
        providerUsed: ProviderUsed,
        isFallback: Boolean,
        fallbackReason: String?
    ): TranslationOutcome {
        var entry = output.dictionaryEntry
        if (entry == null && !output.isDemo) {
            entry = try {
                offlineProvider.lookupEntry(sourceText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } ?: try {
                offlineProvider.lookupEntry(output.translatedText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
        return TranslationOutcome(
            translatedText = output.translatedText,
            detectedSource = output.detectedSource ?: effectiveSource,
            targetLanguage = target,
            providerUsed = providerUsed,
            isFallback = isFallback,
            fallbackReason = fallbackReason,
            isDemo = output.isDemo,
            note = output.note,
            dictionaryEntry = entry
        )
    }
}
