package com.vnay.od_app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vnay.od_app.data.settings.SettingsRepository
import com.vnay.od_app.data.settings.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.userSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    fun updateSpeechEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateSpeechEnabled(enabled) }
    }

    fun updateCooldown(cooldownMs: Long) {
        viewModelScope.launch { repository.updateCooldown(cooldownMs) }
    }
}
