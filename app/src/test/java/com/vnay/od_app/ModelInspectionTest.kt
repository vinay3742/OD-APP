package com.vnay.od_app

import com.google.ai.edge.litert.CompiledModel
import org.junit.Test
import java.io.File

class ModelInspectionTest {
    @Test
    fun inspectModel() {
        // This test might fail if it can't find the model file in the test environment
        // But we can try to point it to the assets folder
        val modelPath = "src/main/assets/yolo11s.tflite"
        val modelFile = File(modelPath)
        if (!modelFile.exists()) {
            println("Model file not found at $modelPath")
            return
        }

        try {
            // CompiledModel might require JNI which isn't available in standard JVM tests
            // But let's see what happens.
            println("Model file exists at ${modelFile.absolutePath}")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
