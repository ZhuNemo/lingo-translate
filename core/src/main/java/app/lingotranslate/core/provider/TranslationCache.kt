package app.lingotranslate.core.provider

import app.lingotranslate.core.model.TranslationOutcome

/**
 * Small in-memory LRU cache for translation outcomes.
 * It never stores API credentials and is cleared whenever provider settings change.
 */
class TranslationCache(
    private val maxEntries: Int = 120,
    private val ttlMs: Long = 10 * 60 * 1000L,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private data class Entry(val outcome: TranslationOutcome, val storedAt: Long)

    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > maxEntries
    }

    @Synchronized
    fun get(key: String): TranslationOutcome? {
        val entry = entries[key] ?: return null
        if (clock() - entry.storedAt > ttlMs) {
            entries.remove(key)
            return null
        }
        return entry.outcome
    }

    @Synchronized
    fun put(key: String, outcome: TranslationOutcome) {
        entries[key] = Entry(outcome, clock())
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    @Synchronized
    fun size(): Int = entries.size
}
