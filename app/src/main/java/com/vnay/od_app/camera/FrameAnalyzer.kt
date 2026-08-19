package com.vnay.od_app.camera

import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.vnay.od_app.detection.Detection
import com.vnay.od_app.detection.ObjectDetector

class FrameAnalyzer(
    private val detector: ObjectDetector,
    private val onDetections: (List<Detection>) -> Unit
) : ImageAnalysis.Analyzer {

    private var lastAnalysisTime = 0L

    override fun analyze(image: ImageProxy) {
        val currentTime = System.currentTimeMillis()
        
        // Analyze only once every 5 seconds (5000ms)
        if (currentTime - lastAnalysisTime < 5000) {
            image.close()
            return
        }
        
        try {
            // CameraX toBitmap() already handles rotation based on ImageInfo
            val bitmap = image.toBitmap()
            
            val detections = detector.detect(bitmap)
            onDetections(detections)
            
            lastAnalysisTime = currentTime
        } catch (e: Exception) {
            Log.e("FrameAnalyzer", "Analysis failed", e)
        } finally {
            image.close()
        }
    }
}
