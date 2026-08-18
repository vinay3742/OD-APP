package com.vnay.od_app.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "user_settings")

class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    private object PreferencesKeys {
        val SPEECH_ENABLED = booleanPreferencesKey("speech_enabled")
        val COOLDOWN_MS = longPreferencesKey("cooldown_ms")
    }

    override val userSettings: Flow<UserSettings> = context.dataStore.data.map { preferences ->
        UserSettings(
            isSpeechEnabled = preferences[PreferencesKeys.SPEECH_ENABLED] ?: true,
            announcementCooldownMs = preferences[PreferencesKeys.COOLDOWN_MS] ?: 5000L
        )
    }

    override suspend fun updateSpeechEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.SPEECH_ENABLED] = enabled }
    }

    override suspend fun updateCooldown(cooldownMs: Long) {
        context.dataStore.edit { it[PreferencesKeys.COOLDOWN_MS] = cooldownMs }
    }
}
