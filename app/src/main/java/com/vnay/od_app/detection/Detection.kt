package com.vnay.od_app.detection

import com.vnay.od_app.core.utilities.BoundingBox

data class Detection(
    val classId: Int,
    val label: String,
    val confidence: Float,
    val boundingBox: BoundingBox
)
