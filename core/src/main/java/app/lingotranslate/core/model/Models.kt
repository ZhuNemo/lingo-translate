package app.lingotranslate.core.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Languages supported by the UI and translation providers. */
enum class Language(val code: String) {
    AUTO("auto"),
    ZH("zh"),
    EN("en"),
    JA("ja"),
    KO("ko"),
    FR("fr"),
    DE("de"),
    ES("es"),
    RU("ru");

    val isConcrete: Boolean get() = this != AUTO

    companion object {
        val concreteLanguages: List<Language> = listOf(ZH, EN, JA, KO, FR, DE, ES, RU)
        val sourceLanguages: List<Language> = listOf(AUTO) + concreteLanguages
        val targetLanguages: List<Language> = concreteLanguages

        fun fromCode(code: String): Language = entries.firstOrNull { it.code == code } ?: AUTO

        fun fromBaiduCode(code: String?): Language = when (code?.lowercase()) {
            "zh" -> ZH
            "en" -> EN
            "jp", "ja" -> JA
            "kor", "ko" -> KO
            "fra", "fr" -> FR
            "de" -> DE
            "spa", "es" -> ES
            "ru" -> RU
            else -> AUTO
        }
    }
}

/** Translation provider selection shown in settings. */
enum class ProviderType { AUTO, BAIDU, OFFLINE }

/** Provider that actually produced a translation. */
enum class ProviderUsed { BAIDU, OFFLINE }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    ZH_CN("zh-CN"),
    EN("en");

    companion object {
        fun fromName(name: String?): AppLanguage =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class ExamTag(val key: String, val labelZh: String, val labelEn: String) {
    ZHONGKAO("ZHONGKAO", "中考", "Middle School"),
    GAOKAO("GAOKAO", "高考", "Gaokao"),
    CET4("CET4", "四级", "CET-4"),
    CET6("CET6", "六级", "CET-6"),
    KAOYAN("KAOYAN", "考研", "Postgraduate"),
    IELTS("IELTS", "雅思", "IELTS"),
    TOEFL("TOEFL", "托福", "TOEFL");

    companion object {
        fun fromKey(key: String): ExamTag? = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

/** Mastery level of a vocabulary entry, backed by an integer 0..3 in Room. */
enum class Mastery(val level: Int) {
    NEW(0),
    LEARNING(1),
    FAMILIAR(2),
    MASTERED(3);

    companion object {
        fun fromLevel(level: Int): Mastery = entries.firstOrNull { it.level == level.coerceIn(0, 3) } ?: NEW
    }
}

/** Self-assessment on a flashcard. */
enum class ReviewRating { AGAIN, HARD, GOOD }

data class BaiduCredentials(val appId: String, val secretKey: String) {
    val isComplete: Boolean get() = appId.isNotBlank() && secretKey.isNotBlank()
}

/** Persisted user preferences. API credentials never ship inside the repository. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val seedColorArgb: Long = DEFAULT_SEED,
    val amoledBlack: Boolean = false,
    val classroomMode: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val defaultSourceLanguage: Language = Language.AUTO,
    val defaultTargetLanguage: Language = Language.ZH,
    val providerType: ProviderType = ProviderType.AUTO,
    val clipboardAutoRead: Boolean = false,
    val baiduAppId: String = "",
    val baiduSecretKey: String = "",
    val buildBaiduAppId: String = "",
    val buildBaiduSecretKey: String = "",
    val dictionarySeedVersion: Int = 0
) {
    val effectiveBaiduAppId: String get() = baiduAppId.ifBlank { buildBaiduAppId }
    val effectiveBaiduSecretKey: String get() = baiduSecretKey.ifBlank { buildBaiduSecretKey }
    val hasStoredBaiduConfig: Boolean get() = baiduAppId.isNotBlank() && baiduSecretKey.isNotBlank()
    val hasEffectiveBaiduConfig: Boolean get() = effectiveBaiduAppId.isNotBlank() && effectiveBaiduSecretKey.isNotBlank()
    val hasBuildBaiduConfig: Boolean get() = buildBaiduAppId.isNotBlank() && buildBaiduSecretKey.isNotBlank()

    companion object {
        const val DEFAULT_SEED: Long = 0xFF006A6A
        const val CURRENT_DICTIONARY_SEED_VERSION: Int = 1
    }
}

/** A translation provider result before it is turned into an outcome / history row. */
data class ProviderOutput(
    val translatedText: String,
    val detectedSource: Language? = null,
    val isDemo: Boolean = false,
    val note: String? = null,
    val dictionaryEntry: DictionaryEntry? = null
)

/** Final translation result returned to the UI. */
data class TranslationOutcome(
    val translatedText: String,
    val detectedSource: Language,
    val targetLanguage: Language,
    val providerUsed: ProviderUsed,
    val isFallback: Boolean = false,
    val fallbackReason: String? = null,
    val isDemo: Boolean = false,
    val note: String? = null,
    val dictionaryEntry: DictionaryEntry? = null,
    val fromCache: Boolean = false
)

@Entity(tableName = "history")
data class TranslationHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLang: String,
    val requestedSourceLang: String,
    val targetLang: String,
    val provider: String,
    val isFallback: Boolean = false,
    val isDemo: Boolean = false,
    val isFavorite: Boolean = false,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vocabulary",
    indices = [Index(value = ["word"], unique = true)]
)
data class VocabularyEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val meaning: String,
    val example: String = "",
    val exampleTranslation: String = "",
    val tags: List<String> = emptyList(),
    val examTags: List<String> = emptyList(),
    /** 0 = new, 1 = learning, 2 = familiar, 3 = mastered. */
    val mastery: Int = 0,
    val isFavorite: Boolean = false,
    val reviewCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val lastReviewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dictionary")
data class DictionaryEntry(
    @PrimaryKey val word: String,
    val phonetic: String,
    val partOfSpeech: String,
    val definitionZh: String,
    val definitionEn: String,
    val exampleEn: String,
    val exampleZh: String,
    val examTags: List<String> = emptyList(),
    val band: String = ""
)
