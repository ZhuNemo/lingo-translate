package app.lingotranslate.core

import app.lingotranslate.core.di.coreModule
import app.lingotranslate.core.local.DictionaryDao
import app.lingotranslate.core.local.HistoryDao
import app.lingotranslate.core.local.SyncDao
import app.lingotranslate.core.local.VocabularyDao
import app.lingotranslate.core.provider.DictionaryEnricher
import app.lingotranslate.core.provider.OfflineDictionaryProvider
import app.lingotranslate.core.repository.LearningRepository
import app.lingotranslate.core.repository.TranslationRepository
import app.lingotranslate.core.repository.WebDavSyncRepository
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/**
 * Guards the real Koin module against missing bindings (e.g. registering only the concrete
 * Baidu provider while TranslationEngine asks for the TranslationProvider interface).
 *
 * Android-only leaves (Room database and settings DataStore) are replaced with in-memory fakes.
 */
class CoreModuleTest {

    @Test
    fun translationGraph_resolvesOnlineProviderInterfaceBinding() {
        val app = koinApplication {
            allowOverride(true)
            modules(
                coreModule,
                module {
                    single<HistoryDao> { FakeHistoryDao() }
                    single<VocabularyDao> { FakeVocabularyDao() }
                    single<DictionaryDao> { FakeDictionaryDao() }
                    single<SyncDao> { FakeSyncDao() }
                }
            )
        }
        try {
            val translationRepository = app.koin.get<TranslationRepository>()
            val learningRepository = app.koin.get<LearningRepository>()
            val offlineProvider = app.koin.get<OfflineDictionaryProvider>()
            val enricher = app.koin.get<DictionaryEnricher>()
            val webDav = app.koin.get<WebDavSyncRepository>()
            assertNotNull(translationRepository)
            assertNotNull(learningRepository)
            assertNotNull(offlineProvider)
            assertNotNull(enricher)
            assertNotNull(webDav)
        } finally {
            app.close()
        }
    }
}
