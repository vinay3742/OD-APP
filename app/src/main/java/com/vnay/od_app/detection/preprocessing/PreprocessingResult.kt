package com.vnay.od_app.detection.preprocessing

data class PreprocessingResult(
    val tensorData: FloatArray,
    val ratio: Float,
    val paddingLeft: Float,
    val paddingTop: Float
)
