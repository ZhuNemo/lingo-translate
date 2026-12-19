package app.lingotranslate.core.di

import app.lingotranslate.core.local.DictionaryDao
import app.lingotranslate.core.local.HistoryDao
import app.lingotranslate.core.local.LingoDatabase
import app.lingotranslate.core.local.VocabularyDao
import app.lingotranslate.core.provider.BaiduTranslationProvider
import app.lingotranslate.core.provider.OfflineDictionaryProvider
import app.lingotranslate.core.provider.TranslationCache
import app.lingotranslate.core.provider.TranslationEngine
import app.lingotranslate.core.repository.LearningRepository
import app.lingotranslate.core.repository.SettingsRepository
import app.lingotranslate.core.repository.TranslationRepository
import app.lingotranslate.core.util.LanguageDetector
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val coreModule = module {
    single { LanguageDetector() }
    single { TranslationCache() }
    single { SettingsRepository(androidContext()) }

    single<LingoDatabase> { LingoDatabase.build(androidContext()) }
    single<HistoryDao> { get<LingoDatabase>().historyDao() }
    single<VocabularyDao> { get<LingoDatabase>().vocabularyDao() }
    single<DictionaryDao> { get<LingoDatabase>().dictionaryDao() }

    single { LearningRepository(vocabularyDao = get(), dictionaryDao = get()) }
    single { OfflineDictionaryProvider(dictionaryEntries = { get<LearningRepository>().allDictionaryEntries() }) }
    single {
        BaiduTranslationProvider(
            credentialsProvider = { get<SettingsRepository>().baiduCredentials() }
        )
    }
    single {
        TranslationEngine(
            onlineProvider = get(),
            offlineProvider = get(),
            detector = get(),
            cache = get()
        )
    }
    single {
        TranslationRepository(
            historyDao = get(),
            engine = get(),
            cache = get()
        )
    }
}
