package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sautipap_prefs")

data class UserPreferences(
  val themePreference: ThemePreference = ThemePreference.DARK,
  val speechRate: Float = 1.0f,
  val pitch: Float = 1.0f,
  val selectedVoiceName: String? = null,
  val selectedLanguageTag: String? = null,
  val defaultExportFormat: AudioExportFormat = AudioExportFormat.M4A,
)

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val THEME = stringPreferencesKey("theme_preference")
    val SPEECH_RATE = floatPreferencesKey("speech_rate")
    val PITCH = floatPreferencesKey("pitch")
    val VOICE_NAME = stringPreferencesKey("selected_voice_name")
    val LANGUAGE_TAG = stringPreferencesKey("selected_language_tag")
    val EXPORT_FORMAT = stringPreferencesKey("default_export_format")
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      val theme =
        prefs[Keys.THEME]?.let { name ->
          ThemePreference.entries.firstOrNull { it.name == name }
        } ?: ThemePreference.DARK

      val exportFormat =
        prefs[Keys.EXPORT_FORMAT]?.let { name ->
          AudioExportFormat.entries.firstOrNull { it.name == name }
        } ?: AudioExportFormat.M4A

      UserPreferences(
        themePreference = theme,
        speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 2.0f),
        pitch = (prefs[Keys.PITCH] ?: 1.0f).coerceIn(0.6f, 1.5f),
        selectedVoiceName = prefs[Keys.VOICE_NAME],
        selectedLanguageTag = prefs[Keys.LANGUAGE_TAG],
        defaultExportFormat = exportFormat,
      )
    }

  suspend fun setThemePreference(theme: ThemePreference) {
    context.dataStore.edit { it[Keys.THEME] = theme.name }
  }

  suspend fun setSpeechRate(rate: Float) {
    context.dataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 2.0f) }
  }

  suspend fun setPitch(pitch: Float) {
    context.dataStore.edit { it[Keys.PITCH] = pitch.coerceIn(0.6f, 1.5f) }
  }

  suspend fun setSelectedVoice(voiceName: String?, languageTag: String?) {
    context.dataStore.edit { prefs ->
      if (voiceName != null) prefs[Keys.VOICE_NAME] = voiceName else prefs.remove(Keys.VOICE_NAME)
      if (languageTag != null) prefs[Keys.LANGUAGE_TAG] = languageTag
      else prefs.remove(Keys.LANGUAGE_TAG)
    }
  }

  suspend fun setDefaultExportFormat(format: AudioExportFormat) {
    context.dataStore.edit { it[Keys.EXPORT_FORMAT] = format.name }
  }
}
