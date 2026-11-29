package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.OutputFormat
import com.example.model.ResampleAlgorithm
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_prefs")

data class UserSettings(
  val themeMode: ThemeMode = ThemeMode.LIGHT,
  val defaultFormat: OutputFormat = OutputFormat.JPG,
  val defaultQuality: Int = 88,
  val defaultAlgorithm: ResampleAlgorithm = ResampleAlgorithm.BICUBIC,
  val filenamePrefix: String = "resized_",
  val language: AppLanguage = AppLanguage.ENGLISH,
  val versionJsonUrl: String =
    "https://raw.githubusercontent.com/jeebanrai05-eng/Image-resizer/main/version.json",
)

class SettingsRepository(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DEFAULT_FORMAT = stringPreferencesKey("default_format")
    val DEFAULT_QUALITY = intPreferencesKey("default_quality")
    val DEFAULT_ALGORITHM = stringPreferencesKey("default_algorithm")
    val FILENAME_PREFIX = stringPreferencesKey("filename_prefix")
    val LANGUAGE = stringPreferencesKey("language")
    val VERSION_JSON_URL = stringPreferencesKey("version_json_url")
  }

  val settingsFlow: Flow<UserSettings> =
    context.dataStore.data.map { prefs ->
      UserSettings(
        themeMode =
          prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.LIGHT,
        defaultFormat =
          prefs[Keys.DEFAULT_FORMAT]?.let { runCatching { OutputFormat.valueOf(it) }.getOrNull() }
            ?: OutputFormat.JPG,
        defaultQuality = (prefs[Keys.DEFAULT_QUALITY] ?: 88).coerceIn(1, 100),
        defaultAlgorithm =
          prefs[Keys.DEFAULT_ALGORITHM]?.let {
            runCatching { ResampleAlgorithm.valueOf(it) }.getOrNull()
          } ?: ResampleAlgorithm.BICUBIC,
        filenamePrefix = prefs[Keys.FILENAME_PREFIX] ?: "resized_",
        language =
          prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.ENGLISH,
        versionJsonUrl =
          prefs[Keys.VERSION_JSON_URL]
            ?: "https://raw.githubusercontent.com/jeebanrai05-eng/Image-resizer/main/version.json",
      )
    }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setDefaultFormat(format: OutputFormat) {
    context.dataStore.edit { it[Keys.DEFAULT_FORMAT] = format.name }
  }

  suspend fun setDefaultQuality(quality: Int) {
    context.dataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.coerceIn(1, 100) }
  }

  suspend fun setDefaultAlgorithm(algorithm: ResampleAlgorithm) {
    context.dataStore.edit { it[Keys.DEFAULT_ALGORITHM] = algorithm.name }
  }

  suspend fun setFilenamePrefix(prefix: String) {
    context.dataStore.edit { it[Keys.FILENAME_PREFIX] = prefix.take(24) }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setVersionJsonUrl(url: String) {
    context.dataStore.edit { it[Keys.VERSION_JSON_URL] = url.trim().take(256) }
  }
}
