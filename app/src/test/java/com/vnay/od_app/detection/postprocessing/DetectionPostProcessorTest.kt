package com.vnay.od_app.detection.postprocessing

import com.vnay.od_app.detection.ModelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionPostProcessorTest {

    @Test
    fun `postProcess filters by confidence threshold`() {
        val config = ModelConfig(confidenceThreshold = 0.5f)
        val processor = DetectionPostProcessor(config)
        
        // Mock output: [1, 84, 8400] flattened
        // row 0-3: cx, cy, w, h
        // row 4: score for class 0
        val output = FloatArray(84 * 8400)
        
        // High confidence detection at index 0
        output[0] = 100f // cx
        output[8400] = 100f // cy
        output[8400 * 2] = 50f // w
        output[8400 * 3] = 50f // h
        output[8400 * 4] = 0.9f // class 0 score
        
        // Low confidence detection at index 1
        output[1] = 200f
        output[8400 + 1] = 200f
        output[8400 * 2 + 1] = 50f
        output[8400 * 3 + 1] = 50f
        output[8400 * 4 + 1] = 0.1f // class 0 score
        
        val results = processor.postProcess(output)
        
        assertEquals(1, results.size)
        assertEquals(0.9f, results[0].confidence, 0.001f)
    }

    @Test
    fun `postProcess applies NMS`() {
        val config = ModelConfig(confidenceThreshold = 0.5f, iouThreshold = 0.45f)
        val processor = DetectionPostProcessor(config)
        
        val output = FloatArray(84 * 8400)
        
        // Detection 1 at index 0
        output[0] = 100f
        output[8400] = 100f
        output[8400 * 2] = 50f
        output[8400 * 3] = 50f
        output[8400 * 4] = 0.9f
        
        // Overlapping detection 2 at index 1 (should be suppressed by NMS)
        output[1] = 105f
        output[8400 + 1] = 105f
        output[8400 * 2 + 1] = 50f
        output[8400 * 3 + 1] = 50f
        output[8400 * 4 + 1] = 0.8f
        
        val results = processor.postProcess(output)
        
        assertEquals(1, results.size)
        assertEquals(0.9f, results[0].confidence, 0.001f)
    }
}
