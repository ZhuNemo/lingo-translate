package app.lingotranslate.core.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.lingotranslate.core.model.DictionaryEntry
import app.lingotranslate.core.model.SyncTombstone
import app.lingotranslate.core.model.TranslationHistoryItem
import app.lingotranslate.core.model.VocabularyEntry
import kotlinx.coroutines.flow.Flow

class StringListConverters {
    @TypeConverter
    fun fromList(value: List<String>?): String = value.orEmpty().joinToString(SEPARATOR)

    @TypeConverter
    fun toList(value: String?): List<String> =
        value?.split(SEPARATOR)?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    private companion object {
        const val SEPARATOR = "\u001F"
    }
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<TranslationHistoryItem>>

    @Query("SELECT * FROM history ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<TranslationHistoryItem>

    @Query("SELECT * FROM history WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TranslationHistoryItem?

    @Insert
    suspend fun insert(item: TranslationHistoryItem): Long

    @Query("UPDATE history SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clear()

    @Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY createdAt DESC, id DESC LIMIT :maxRows)")
    suspend fun trimTo(maxRows: Int)

    @Query("SELECT COUNT(*) FROM history")
    suspend fun count(): Int
}

@Dao
interface VocabularyDao {
    @Query("SELECT * FROM vocabulary ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<VocabularyEntry>>

    @Query("SELECT * FROM vocabulary ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<VocabularyEntry>

    @Query("SELECT * FROM vocabulary WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VocabularyEntry?

    @Query("SELECT * FROM vocabulary WHERE LOWER(word) = LOWER(:word) LIMIT 1")
    suspend fun findByWord(word: String): VocabularyEntry?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: VocabularyEntry): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entries: List<VocabularyEntry>): List<Long>

    @Update
    suspend fun update(entry: VocabularyEntry)

    @Delete
    suspend fun delete(entry: VocabularyEntry)

    @Query("DELETE FROM vocabulary WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM vocabulary")
    suspend fun clear()
}

@Dao
interface DictionaryDao {
    @Query("SELECT * FROM dictionary ORDER BY word COLLATE NOCASE")
    fun observeAll(): Flow<List<DictionaryEntry>>

    @Query("SELECT * FROM dictionary ORDER BY word COLLATE NOCASE")
    suspend fun getAll(): List<DictionaryEntry>

    @Query("SELECT * FROM dictionary WHERE LOWER(word) = LOWER(:word) LIMIT 1")
    suspend fun findExact(word: String): DictionaryEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DictionaryEntry>)

    @Query("SELECT COUNT(*) FROM dictionary")
    suspend fun count(): Int
}

@Dao
interface SyncDao {
    @Query("SELECT * FROM sync_tombstones")
    suspend fun getAll(): List<SyncTombstone>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tombstone: SyncTombstone)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tombstones: List<SyncTombstone>)

    @Query("DELETE FROM sync_tombstones WHERE word = :word")
    suspend fun delete(word: String)

    @Query("DELETE FROM sync_tombstones")
    suspend fun clear()
}

@Database(
    entities = [TranslationHistoryItem::class, VocabularyEntry::class, DictionaryEntry::class, SyncTombstone::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(StringListConverters::class)
abstract class LingoDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun dictionaryDao(): DictionaryDao
    abstract fun syncDao(): SyncDao

    companion object {
        private const val DB_NAME = "lingo_translate.db"

        /** v2: vocabulary.updatedAt for WebDAV merge + deletion tombstones. Keeps local data intact. */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vocabulary ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS sync_tombstones (" +
                        "word TEXT NOT NULL, deletedAt INTEGER NOT NULL, PRIMARY KEY(word))"
                )
            }
        }

        fun build(context: Context): LingoDatabase =
            Room.databaseBuilder(context.applicationContext, LingoDatabase::class.java, DB_NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
