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
        // Focus on a single object: Pick the one with the highest confidence
        val topDetection = detections.maxByOrNull { it.confidence }
        val focusedDetections = if (topDetection != null) listOf(topDetection) else emptyList()
        
        _uiState.value = _uiState.value.copy(
            detections = focusedDetections,
            isModelLoaded = detector.isLoaded // Keep updated
        )
        
        // Handle speech for top detection
        if (isSpeechEnabled) {
            topDetection?.let { 
                if (speechPolicy.shouldAnnounce(it)) {
                    speechController.speak(it.label)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        detector.close()
        speechController.release()
    }
}
