package com.vnay.od_app.detection.postprocessing

import com.vnay.od_app.core.utilities.BoundingBox
import com.vnay.od_app.detection.Detection
import com.vnay.od_app.detection.ModelConfig

class DetectionPostProcessor(private val config: ModelConfig) {
    
    fun postProcess(
        output: FloatArray, 
        ratio: Float, 
        paddingLeft: Float, 
        paddingTop: Float
    ): List<Detection> {
        val candidates = mutableListOf<Detection>()
        val numCandidates = 8400
        
        // Standard YOLOv11 output: [1, 84, 8400]
        // Flattened: Row-major [84 rows x 8400 cols]
        
        for (i in 0 until numCandidates) {
            var maxConf = 0.0f
            var maxClass = -1
            
            // Classes are in rows 4 to 83
            for (c in 0 until 80) {
                val score = output[(4 + c) * numCandidates + i]
                if (score > maxConf) {
                    maxConf = score
                    maxClass = c
                }
            }
            
            if (maxConf > config.confidenceThreshold) {
                // Determine if coordinates are normalized (0-1) or absolute (0-640)
                // We check cx and cy. If they are very small, they are likely normalized.
                val rawCx = output[i]
                val rawCy = output[numCandidates + i]
                val rawW = output[2 * numCandidates + i]
                val rawH = output[3 * numCandidates + i]

                val isNormalized = rawCx <= 1.5f && rawCy <= 1.5f && rawW <= 1.5f && rawH <= 1.5f
                val scale = if (isNormalized) 640f else 1f

                val cx = rawCx * scale
                val cy = rawCy * scale
                val w = rawW * scale
                val h = rawH * scale
                
                // Map from Letterboxed Model Space (0-640) back to Source Image Space (pixels)
                val sourceX = (cx - paddingLeft) / ratio
                val sourceY = (cy - paddingTop) / ratio
                val sourceW = w / ratio
                val sourceH = h / ratio

                candidates.add(
                    Detection(
                        classId = maxClass,
                        label = config.labels.getOrElse(maxClass) { "unknown" },
                        confidence = maxConf,
                        boundingBox = BoundingBox(
                            left = sourceX - sourceW / 2f,
                            top = sourceY - sourceH / 2f,
                            right = sourceX + sourceW / 2f,
                            bottom = sourceY + sourceH / 2f
                        )
                    )
                )
            }
        }
        
        return applyNMS(candidates)
    }

    private fun applyNMS(detections: List<Detection>): List<Detection> {
        val sortedDetections = detections.sortedByDescending { it.confidence }
        val result = mutableListOf<Detection>()
        val ignored = BooleanArray(sortedDetections.size)
        
        for (i in sortedDetections.indices) {
            if (ignored[i]) continue
            
            val current = sortedDetections[i]
            result.add(current)
            
            for (j in i + 1 until sortedDetections.size) {
                if (ignored[j]) continue
                
                if (calculateIoU(current.boundingBox, sortedDetections[j].boundingBox) > config.iouThreshold) {
                    ignored[j] = true
                }
            }
        }
        
        return result
    }

    private fun calculateIoU(box1: BoundingBox, box2: BoundingBox): Float {
        val intersectionLeft = maxOf(box1.left, box2.left)
        val intersectionTop = maxOf(box1.top, box2.top)
        val intersectionRight = minOf(box1.right, box2.right)
        val intersectionBottom = minOf(box1.bottom, box2.bottom)
        
        val intersectionWidth = maxOf(0f, intersectionRight - intersectionLeft)
        val intersectionHeight = maxOf(0f, intersectionBottom - intersectionTop)
        val intersectionArea = intersectionWidth * intersectionHeight
        
        if (intersectionArea <= 0f) return 0f
        
        return intersectionArea / (box1.area + box2.area - intersectionArea)
    }
}
