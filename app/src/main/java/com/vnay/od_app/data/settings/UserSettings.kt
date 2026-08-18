package com.vnay.od_app.data.settings

data class UserSettings(
    val isSpeechEnabled: Boolean = true,
    val announcementCooldownMs: Long = 5000L
)
