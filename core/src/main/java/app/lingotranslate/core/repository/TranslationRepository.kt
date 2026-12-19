package app.lingotranslate.core.repository

import app.lingotranslate.core.local.HistoryDao
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderType
import app.lingotranslate.core.model.TranslationHistoryItem
import app.lingotranslate.core.model.TranslationOutcome
import app.lingotranslate.core.provider.TranslationCache
import app.lingotranslate.core.provider.TranslationEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/** Translates through the engine and persists history with favorites management. */
class TranslationRepository(
    private val historyDao: HistoryDao,
    private val engine: TranslationEngine,
    private val cache: TranslationCache,
    private val clock: () -> Long = System::currentTimeMillis,
    private val maxHistory: Int = 300
) {
    fun observeHistory(): Flow<List<TranslationHistoryItem>> = historyDao.observeAll()

    suspend fun translate(
        text: String,
        source: Language,
        target: Language,
        preferred: ProviderType = ProviderType.AUTO,
        enrichOnline: Boolean = true
    ): TranslationOutcome {
        val outcome = engine.translate(text, source, target, preferred, enrichOnline)
        val item = TranslationHistoryItem(
            sourceText = text.trim(),
            translatedText = outcome.translatedText,
            sourceLang = outcome.detectedSource.code,
            requestedSourceLang = source.code,
            targetLang = target.code,
            provider = outcome.providerUsed.name,
            isFallback = outcome.isFallback,
            isDemo = outcome.isDemo,
            note = outcome.fallbackReason ?: outcome.note,
            createdAt = clock()
        )
        try {
            historyDao.insert(item)
            historyDao.trimTo(maxHistory)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A local persistence hiccup must never discard an already successful translation.
        }
        return outcome
    }

    suspend fun toggleFavorite(id: Long): Boolean {
        val current = historyDao.getById(id) ?: return false
        val next = !current.isFavorite
        historyDao.setFavorite(id, next)
        return next
    }

    suspend fun deleteHistory(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearHistory() {
        historyDao.clear()
    }

    /** Clears in-memory translation cache and returns how many entries were removed. */
    fun clearCache(): Int {
        val count = cache.size()
        cache.clear()
        return count
    }

    fun cacheSize(): Int = cache.size()
}
