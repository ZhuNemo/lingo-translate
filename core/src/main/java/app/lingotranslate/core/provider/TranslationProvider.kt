package app.lingotranslate.core.provider

import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderOutput
import app.lingotranslate.core.model.ProviderUsed

open class TranslationException(
    message: String,
    val code: String? = null,
    cause: Throwable? = null
) : Exception(message, cause)

class OfflineUnavailableException(message: String, cause: Throwable? = null) :
    TranslationException(message, "OFFLINE_UNAVAILABLE", cause)

/** A translation backend. Online providers are optional; the offline provider always ships in-app. */
interface TranslationProvider {
    val id: ProviderUsed
    suspend fun isAvailable(): Boolean
    suspend fun translate(text: String, source: Language, target: Language): ProviderOutput
}
