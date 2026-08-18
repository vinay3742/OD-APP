package com.vnay.od_app.speech

import com.vnay.od_app.data.settings.SettingsRepository
import com.vnay.od_app.detection.Detection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class SpeechAnnouncementPolicy(
    private val repository: SettingsRepository,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
) {
    private val lastAnnouncedTime = mutableMapOf<String, Long>()
    private var cooldownMs: Long = 3000L

    init {
        repository.userSettings.onEach { settings ->
            cooldownMs = settings.announcementCooldownMs
        }.launchIn(scope)
    }

    fun shouldAnnounce(detection: Detection): Boolean {
        val currentTime = System.currentTimeMillis()
        val lastTime = lastAnnouncedTime[detection.label] ?: 0L
        
        return if (currentTime - lastTime > cooldownMs) {
            lastAnnouncedTime[detection.label] = currentTime
            true
        } else {
            false
        }
    }
}
