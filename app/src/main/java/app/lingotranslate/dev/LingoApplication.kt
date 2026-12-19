package app.lingotranslate.dev

import android.app.Application
import app.lingotranslate.core.di.coreModule
import app.lingotranslate.dev.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class LingoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            // Suppress info/debug logs so user text and settings never end up in logcat.
            androidLogger(if (BuildConfig.DEBUG) Level.ERROR else Level.NONE)
            androidContext(this@LingoApplication)
            modules(coreModule, appModule)
        }
    }
}
