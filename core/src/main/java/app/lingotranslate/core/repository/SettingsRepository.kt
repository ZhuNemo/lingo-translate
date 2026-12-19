package app.lingotranslate.core.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.lingotranslate.core.BuildConfig
import app.lingotranslate.core.model.AppLanguage
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.core.model.BaiduCredentials
import app.lingotranslate.core.model.Language
import app.lingotranslate.core.model.ProviderType
import app.lingotranslate.core.model.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "lingo_settings")

/** Persists user settings (including optional API credentials) in app-private DataStore storage. */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val seedColor = longPreferencesKey("seed_color")
        val amoledBlack = booleanPreferencesKey("amoled_black")
        val classroomMode = booleanPreferencesKey("classroom_mode")
        val appLanguage = stringPreferencesKey("app_language")
        val defaultSource = stringPreferencesKey("default_source_language")
        val defaultTarget = stringPreferencesKey("default_target_language")
        val provider = stringPreferencesKey("provider_type")
        val clipboardAutoRead = booleanPreferencesKey("clipboard_auto_read")
        val onlineDictionary = booleanPreferencesKey("online_dictionary_enabled")
        val webDavUrl = stringPreferencesKey("webdav_url")
        val webDavUsername = stringPreferencesKey("webdav_username")
        val webDavPassword = stringPreferencesKey("webdav_password")
        val webDavAutoSync = booleanPreferencesKey("webdav_auto_sync")
        val webDavLastSyncAt = longPreferencesKey("webdav_last_sync_at")
        val webDavLastStatus = stringPreferencesKey("webdav_last_status")
        val baiduAppId = stringPreferencesKey("baidu_app_id")
        val baiduSecretKey = stringPreferencesKey("baidu_secret_key")
        val dictionarySeedVersion = intPreferencesKey("dictionary_seed_version")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw error
        }
        .map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { preferences ->
            val updated = transform(preferences.toSettings())
            preferences.write(updated)
        }
    }

    suspend fun baiduCredentials(): BaiduCredentials? {
        val current = settings.first()
        return if (current.hasEffectiveBaiduConfig) {
            BaiduCredentials(current.effectiveBaiduAppId.trim(), current.effectiveBaiduSecretKey.trim())
        } else null
    }

    suspend fun markDictionarySeeded(version: Int) {
        update { it.copy(dictionarySeedVersion = version) }
    }

    private fun Preferences.toSettings(): AppSettings = AppSettings(
        themeMode = runCatching { ThemeMode.valueOf(this[Keys.themeMode] ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM),
        dynamicColor = this[Keys.dynamicColor] ?: true,
        seedColorArgb = this[Keys.seedColor] ?: AppSettings.DEFAULT_SEED,
        amoledBlack = this[Keys.amoledBlack] ?: false,
        classroomMode = this[Keys.classroomMode] ?: false,
        appLanguage = AppLanguage.fromName(this[Keys.appLanguage]),
        defaultSourceLanguage = Language.fromCode(this[Keys.defaultSource] ?: Language.AUTO.code).takeIf { it in Language.sourceLanguages } ?: Language.AUTO,
        defaultTargetLanguage = Language.fromCode(this[Keys.defaultTarget] ?: Language.ZH.code).takeIf { it.isConcrete } ?: Language.ZH,
        providerType = runCatching { ProviderType.valueOf(this[Keys.provider] ?: ProviderType.AUTO.name) }.getOrDefault(ProviderType.AUTO),
        clipboardAutoRead = this[Keys.clipboardAutoRead] ?: false,
        onlineDictionaryEnabled = this[Keys.onlineDictionary] ?: true,
        webDavUrl = this[Keys.webDavUrl].orEmpty(),
        webDavUsername = this[Keys.webDavUsername].orEmpty(),
        webDavPassword = this[Keys.webDavPassword].orEmpty(),
        webDavAutoSync = this[Keys.webDavAutoSync] ?: true,
        webDavLastSyncAt = this[Keys.webDavLastSyncAt] ?: 0L,
        webDavLastStatus = this[Keys.webDavLastStatus].orEmpty(),
        baiduAppId = this[Keys.baiduAppId].orEmpty(),
        baiduSecretKey = this[Keys.baiduSecretKey].orEmpty(),
        buildBaiduAppId = BuildConfig.BAIDU_APP_ID,
        buildBaiduSecretKey = BuildConfig.BAIDU_SECRET_KEY,
        dictionarySeedVersion = this[Keys.dictionarySeedVersion] ?: 0
    )

    private fun androidx.datastore.preferences.core.MutablePreferences.write(value: AppSettings) {
        this[Keys.themeMode] = value.themeMode.name
        this[Keys.dynamicColor] = value.dynamicColor
        this[Keys.seedColor] = value.seedColorArgb
        this[Keys.amoledBlack] = value.amoledBlack
        this[Keys.classroomMode] = value.classroomMode
        this[Keys.appLanguage] = value.appLanguage.name
        this[Keys.defaultSource] = value.defaultSourceLanguage.code
        this[Keys.defaultTarget] = value.defaultTargetLanguage.code
        this[Keys.provider] = value.providerType.name
        this[Keys.clipboardAutoRead] = value.clipboardAutoRead
        this[Keys.onlineDictionary] = value.onlineDictionaryEnabled
        this[Keys.webDavUrl] = value.webDavUrl.trim()
        this[Keys.webDavUsername] = value.webDavUsername.trim()
        this[Keys.webDavPassword] = value.webDavPassword
        this[Keys.webDavAutoSync] = value.webDavAutoSync
        this[Keys.webDavLastSyncAt] = value.webDavLastSyncAt
        this[Keys.webDavLastStatus] = value.webDavLastStatus
        this[Keys.baiduAppId] = value.baiduAppId.trim()
        this[Keys.baiduSecretKey] = value.baiduSecretKey.trim()
        this[Keys.dictionarySeedVersion] = value.dictionarySeedVersion
    }
}
