package com.vnay.od_app.detection

import android.graphics.Bitmap

interface ObjectDetector {
    val isLoaded: Boolean
    fun detect(bitmap: Bitmap): List<Detection>
    fun close()
}
