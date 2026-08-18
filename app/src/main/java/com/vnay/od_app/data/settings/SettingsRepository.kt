package com.vnay.od_app.data.settings

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val userSettings: Flow<UserSettings>
    suspend fun updateSpeechEnabled(enabled: Boolean)
    suspend fun updateCooldown(cooldownMs: Long)
}
