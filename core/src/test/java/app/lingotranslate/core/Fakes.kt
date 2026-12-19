package app.lingotranslate.core

import app.lingotranslate.core.local.DictionaryDao
import app.lingotranslate.core.local.HistoryDao
import app.lingotranslate.core.local.SyncDao
import app.lingotranslate.core.local.VocabularyDao
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.SyncTombstone
import app.lingotranslate.core.model.TranslationHistoryItem
import app.lingotranslate.core.model.VocabularyEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory DAO fakes that mirror the parts of Room's behaviour used by the repositories. */
class FakeVocabularyDao : VocabularyDao {
    private val items = MutableStateFlow<List<VocabularyEntry>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<VocabularyEntry>> = items

    override suspend fun getAll(): List<VocabularyEntry> = items.value

    override suspend fun getById(id: Long): VocabularyEntry? = items.value.firstOrNull { it.id == id }

    override suspend fun findByWord(word: String): VocabularyEntry? =
        items.value.firstOrNull { it.word.equals(word, ignoreCase = true) }

    override suspend fun insert(entry: VocabularyEntry): Long {
        if (items.value.any { it.word.equals(entry.word, ignoreCase = true) }) return -1L
        val id = if (entry.id != 0L) entry.id else nextId
        if (id >= nextId) nextId = id + 1
        items.value = items.value + entry.copy(id = id)
        return id
    }

    override suspend fun insertAll(entries: List<VocabularyEntry>): List<Long> = entries.map { insert(it) }

    override suspend fun update(entry: VocabularyEntry) {
        items.value = items.value.map { if (it.id == entry.id) entry else it }
    }

    override suspend fun delete(entry: VocabularyEntry) {
        items.value = items.value.filterNot { it.id == entry.id }
    }

    override suspend fun deleteById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun clear() {
        items.value = emptyList()
    }
}

class FakeDictionaryDao : DictionaryDao {
    private val items = MutableStateFlow<List<DictionaryEntry>>(emptyList())

    override fun observeAll(): Flow<List<DictionaryEntry>> = items

    override suspend fun getAll(): List<DictionaryEntry> = items.value.sortedBy { it.word.lowercase() }

    override suspend fun findExact(word: String): DictionaryEntry? =
        items.value.firstOrNull { it.word.equals(word, ignoreCase = true) }

    override suspend fun insertAll(entries: List<DictionaryEntry>) {
        val map = items.value.associateBy { it.word }.toMutableMap()
        entries.forEach { map[it.word] = it }
        items.value = map.values.toList()
    }

    override suspend fun count(): Int = items.value.size
}

class FakeSyncDao : SyncDao {
    private val items = MutableStateFlow<List<SyncTombstone>>(emptyList())

    override suspend fun getAll(): List<SyncTombstone> = items.value

    override suspend fun upsert(tombstone: SyncTombstone) {
        items.value = items.value.filterNot { it.word == tombstone.word } + tombstone
    }

    override suspend fun upsertAll(tombstones: List<SyncTombstone>) {
        val words = tombstones.map { it.word }.toSet()
        items.value = items.value.filterNot { it.word in words } + tombstones
    }

    override suspend fun delete(word: String) {
        items.value = items.value.filterNot { it.word == word }
    }

    override suspend fun clear() {
        items.value = emptyList()
    }
}

class FakeHistoryDao : HistoryDao {
    private val items = MutableStateFlow<List<TranslationHistoryItem>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<TranslationHistoryItem>> = items

    override suspend fun getAll(): List<TranslationHistoryItem> = sortedDesc()

    override suspend fun getById(id: Long): TranslationHistoryItem? = items.value.firstOrNull { it.id == id }

    override suspend fun insert(item: TranslationHistoryItem): Long {
        val id = nextId++
        items.value = items.value + item.copy(id = id)
        return id
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        items.value = items.value.map { if (it.id == id) it.copy(isFavorite = favorite) else it }
    }

    override suspend fun deleteById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun clear() {
        items.value = emptyList()
    }

    override suspend fun trimTo(maxRows: Int) {
        items.value = sortedDesc().take(maxRows)
    }

    override suspend fun count(): Int = items.value.size

    private fun sortedDesc(): List<TranslationHistoryItem> =
        items.value.sortedWith(compareByDescending<TranslationHistoryItem> { it.createdAt }.thenByDescending { it.id })
}
