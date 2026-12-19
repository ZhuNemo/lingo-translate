package app.lingotranslate.core.di

import android.util.Log
import app.lingotranslate.core.local.DictionaryDao
import app.lingotranslate.core.local.HistoryDao
import app.lingotranslate.core.local.LingoDatabase
import app.lingotranslate.core.local.SyncDao
import app.lingotranslate.core.local.VocabularyDao
import app.lingotranslate.core.provider.BaiduTranslationProvider
import app.lingotranslate.core.provider.DictionaryEnricher
import app.lingotranslate.core.provider.OfflineDictionaryProvider
import app.lingotranslate.core.provider.TranslationCache
import app.lingotranslate.core.provider.TranslationEngine
import app.lingotranslate.core.provider.TranslationProvider
import app.lingotranslate.core.provider.YoudaoDictionaryEnricher
import app.lingotranslate.core.repository.LearningRepository
import app.lingotranslate.core.repository.SettingsRepository
import app.lingotranslate.core.repository.TranslationRepository
import app.lingotranslate.core.repository.WebDavSyncRepository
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
    single<SyncDao> { get<LingoDatabase>().syncDao() }

    single { LearningRepository(vocabularyDao = get(), dictionaryDao = get(), syncDao = get()) }
    single {
        WebDavSyncRepository(
            vocabularyDao = get(),
            syncDao = get(),
            logger = { message -> Log.d("LingoWebDav", message) }
        )
    }
    single<DictionaryEnricher> { YoudaoDictionaryEnricher() }
    single { OfflineDictionaryProvider(dictionaryEntries = { get<LearningRepository>().allDictionaryEntries() }) }
    // TranslationEngine asks for the TranslationProvider interface, so bind the concrete online
    // provider explicitly under that type (in addition to any future online providers).
    single<TranslationProvider> {
        BaiduTranslationProvider(
            credentialsProvider = { get<SettingsRepository>().baiduCredentials() }
        )
    }
    single {
        TranslationEngine(
            onlineProvider = get(),
            offlineProvider = get(),
            detector = get(),
            cache = get(),
            enricher = get()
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
