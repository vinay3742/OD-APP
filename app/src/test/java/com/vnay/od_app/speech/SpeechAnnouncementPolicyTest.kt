package com.vnay.od_app.speech

import com.vnay.od_app.core.utilities.BoundingBox
import com.vnay.od_app.data.settings.SettingsRepository
import com.vnay.od_app.data.settings.UserSettings
import com.vnay.od_app.detection.Detection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechAnnouncementPolicyTest {
    private val testScope = TestScope()

    private class FakeSettingsRepository(override val userSettings: Flow<UserSettings>) : SettingsRepository {
        override suspend fun updateConfidenceThreshold(threshold: Float) {}
        override suspend fun updateSpeechEnabled(enabled: Boolean) {}
        override suspend fun updateCooldown(cooldownMs: Long) {}
    }

    @Test
    fun `shouldAnnounce returns true for first announcement`() {
        val repo = FakeSettingsRepository(flowOf(UserSettings(announcementCooldownMs = 1000L)))
        val policy = SpeechAnnouncementPolicy(repo, testScope)
        val detection = Detection(0, "person", 0.9f, BoundingBox(0f, 0f, 10f, 10f))

        assertTrue(policy.shouldAnnounce(detection))
    }

    @Test
    fun `shouldAnnounce returns false within cooldown`() {
        val repo = FakeSettingsRepository(flowOf(UserSettings(announcementCooldownMs = 1000L)))
        val policy = SpeechAnnouncementPolicy(repo, testScope)
        val detection = Detection(0, "person", 0.9f, BoundingBox(0f, 0f, 10f, 10f))

        policy.shouldAnnounce(detection) // First call
        assertFalse(policy.shouldAnnounce(detection)) // Second call within cooldown
    }
}
