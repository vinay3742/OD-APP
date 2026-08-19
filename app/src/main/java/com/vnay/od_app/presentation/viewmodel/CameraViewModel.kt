package com.vnay.od_app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.vnay.od_app.data.settings.SettingsRepository
import com.vnay.od_app.detection.Detection
import com.vnay.od_app.detection.ObjectDetector
import com.vnay.od_app.speech.SpeechAnnouncementPolicy
import com.vnay.od_app.speech.SpeechController
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

data class CameraUiState(
    val isCameraPermissionGranted: Boolean = false,
    val detections: List<Detection> = emptyList(),
    val isModelLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

class CameraViewModel(
    private val detector: ObjectDetector,
    private val speechController: SpeechController,
    private val speechPolicy: SpeechAnnouncementPolicy,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()
    
    private var isSpeechEnabled = true
    
    init {
        _uiState.value = _uiState.value.copy(isModelLoaded = detector.isLoaded)
        
        settingsRepository.userSettings.onEach { settings ->
            isSpeechEnabled = settings.isSpeechEnabled
        }.launchIn(viewModelScope)
    }

    fun onPermissionResult(isGranted: Boolean) {
        _uiState.value = _uiState.value.copy(isCameraPermissionGranted = isGranted)
    }

    fun onError(message: String) {
        _uiState.value = _uiState.value.copy(error = message)
    }

    fun onDetectionsUpdated(detections: List<Detection>) {
        // Update UI state with all detections to show boxes
        _uiState.value = _uiState.value.copy(
            detections = detections,
            isModelLoaded = detector.isLoaded
        )
        
        // Generate and announce scene description every 5 seconds (triggered by FrameAnalyzer)
        if (isSpeechEnabled && detections.isNotEmpty()) {
            val description = generateSceneDescription(detections)
            if (description.isNotEmpty()) {
                speechController.speak(description)
            }
        }
    }

    private fun generateSceneDescription(detections: List<Detection>): String {
        val left = mutableMapOf<String, Int>()
        val center = mutableMapOf<String, Int>()
        val right = mutableMapOf<String, Int>()

        detections.forEach { detection ->
            val cx = detection.boundingBox.centerX
            val targetMap = when {
                cx < 0.33f -> left
                cx > 0.66f -> right
                else -> center
            }
            targetMap[detection.label] = (targetMap[detection.label] ?: 0) + 1
        }

        val parts = mutableListOf<String>()
        
        val leftDesc = formatSector("on the left", left)
        if (leftDesc.isNotEmpty()) parts.add(leftDesc)
        
        val centerDesc = formatSector("in the center", center)
        if (centerDesc.isNotEmpty()) parts.add(centerDesc)
        
        val rightDesc = formatSector("on the right", right)
        if (rightDesc.isNotEmpty()) parts.add(rightDesc)

        return if (parts.isEmpty()) "" else "I see " + parts.joinToString(" and ")
    }

    private fun formatSector(position: String, counts: Map<String, Int>): String {
        if (counts.isEmpty()) return ""
        val items = counts.map { (label, count) ->
            if (count > 1) "$count ${label}s" else "a $label"
        }.joinToString(", ")
        return "$items $position"
    }

    override fun onCleared() {
        super.onCleared()
        detector.close()
        speechController.release()
    }
}
