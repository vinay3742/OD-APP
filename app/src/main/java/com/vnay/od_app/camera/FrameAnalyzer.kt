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

    private var frameCount = 0

    override fun analyze(image: ImageProxy) {
        frameCount++
        
        // Reset to 25 frames as requested
        if (frameCount % 25 != 0) {
            image.close()
            return
        }
        
        try {
            val bitmap = image.toBitmap()
            val detections = detector.detect(bitmap)
            onDetections(detections)
        } catch (e: Exception) {
            Log.e("FrameAnalyzer", "Analysis failed", e)
        } finally {
            image.close()
        }
    }
}
