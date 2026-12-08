package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vrDataStore: DataStore<Preferences> by preferencesDataStore(name = "vr_arena_prefs")

data class UserPrefsSnapshot(
    val activeUserEmail: String? = null,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.85f,
    val preferredMusicStyle: String = "AUTO",
    val selectedLanguageCode: String = "en"
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val ACTIVE_USER_EMAIL = stringPreferencesKey("active_user_email")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val PREFERRED_MUSIC_STYLE = stringPreferencesKey("preferred_music_style")
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language_code")
    }

    val prefsFlow: Flow<UserPrefsSnapshot> = context.vrDataStore.data.map { prefs ->
        UserPrefsSnapshot(
            activeUserEmail = prefs[Keys.ACTIVE_USER_EMAIL],
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.65f,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.85f,
            preferredMusicStyle = prefs[Keys.PREFERRED_MUSIC_STYLE] ?: "AUTO",
            selectedLanguageCode = prefs[Keys.SELECTED_LANGUAGE] ?: "en"
        )
    }

    suspend fun setActiveUserEmail(email: String?) {
        context.vrDataStore.edit { prefs ->
            if (email.isNullOrBlank()) prefs.remove(Keys.ACTIVE_USER_EMAIL)
            else prefs[Keys.ACTIVE_USER_EMAIL] = email
        }
    }

    suspend fun setLanguageCode(code: String) {
        context.vrDataStore.edit { prefs ->
            prefs[Keys.SELECTED_LANGUAGE] = code
        }
    }

    suspend fun saveAudioPreferences(
        musicEnabled: Boolean,
        sfxEnabled: Boolean,
        musicVolume: Float,
        sfxVolume: Float,
        preferredMusicStyle: String
    ) {
        context.vrDataStore.edit { prefs ->
            prefs[Keys.MUSIC_ENABLED] = musicEnabled
            prefs[Keys.SFX_ENABLED] = sfxEnabled
            prefs[Keys.MUSIC_VOLUME] = musicVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOLUME] = sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.PREFERRED_MUSIC_STYLE] = preferredMusicStyle
        }
    }

    suspend fun restoreDefaultAudioPreferences() {
        saveAudioPreferences(
            musicEnabled = true,
            sfxEnabled = true,
            musicVolume = 0.65f,
            sfxVolume = 0.85f,
            preferredMusicStyle = "AUTO"
        )
    }
}
