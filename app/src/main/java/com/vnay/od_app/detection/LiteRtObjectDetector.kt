package com.vnay.od_app.detection

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.TensorBuffer
import com.vnay.od_app.data.settings.SettingsRepository
import com.vnay.od_app.detection.postprocessing.DetectionPostProcessor
import com.vnay.od_app.detection.preprocessing.ImagePreprocessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LiteRtObjectDetector(
    private val context: Context,
    private val repository: SettingsRepository,
    private val config: ModelConfig = ModelConfig()
) : ObjectDetector {

    override var isLoaded: Boolean = false
        private set
        
    private var compiledModel: CompiledModel? = null
    private var inputBuffers: List<TensorBuffer>? = null
    private var outputBuffers: List<TensorBuffer>? = null
    
    private val preprocessor = ImagePreprocessor(config)
    private var postProcessor = DetectionPostProcessor(config)
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var frameCount = 0

    init {
        scope.launch(Dispatchers.IO) {
            setup()
        }
        
        repository.userSettings.onEach { 
            postProcessor = DetectionPostProcessor(config)
        }.launchIn(scope)
    }

    private suspend fun setup() {
        val accelerators = listOf(Accelerator.GPU, Accelerator.CPU)
        
        for (accelerator in accelerators) {
            try {
                Log.d("LiteRtObjectDetector", "Attempting setup with $accelerator")
                val options = CompiledModel.Options(accelerator)
                val model = withContext(Dispatchers.IO) {
                    CompiledModel.create(context.assets, config.modelPath, options)
                }
                
                compiledModel = model
                inputBuffers = model.createInputBuffers()
                outputBuffers = model.createOutputBuffers()
                
                isLoaded = true
                Log.d("LiteRtObjectDetector", "Model loaded successfully on $accelerator")
                return
            } catch (e: Exception) {
                Log.w("LiteRtObjectDetector", "$accelerator setup failed", e)
            }
        }
    }

    override fun detect(bitmap: Bitmap): List<Detection> {
        val model = compiledModel ?: return emptyList()
        val inputs = inputBuffers ?: return emptyList()
        val outputs = outputBuffers ?: return emptyList()
        
        // 1. Preprocess (Letterbox to NCHW)
        // bitmap is already upright because CameraX toBitmap() handles rotation.
        val preprocessed = preprocessor.preprocess(bitmap)
        
        // 2. Inference
        inputs[0].writeFloat(preprocessed.tensorData)
        model.run(inputs, outputs)
        
        // 3. Post-process (decode 1x84x8400 output)
        val outputData = outputs[0].readFloat()
        val detections = postProcessor.postProcess(
            output = outputData,
            ratio = preprocessed.ratio,
            paddingLeft = preprocessed.paddingLeft,
            paddingTop = preprocessed.paddingTop
        )
        
        // 4. Final normalization to [0, 1] relative to the input bitmap
        val normalizedDetections = detections.map { d ->
            d.copy(
                boundingBox = d.boundingBox.copy(
                    left = d.boundingBox.left / bitmap.width,
                    top = d.boundingBox.top / bitmap.height,
                    right = d.boundingBox.right / bitmap.width,
                    bottom = d.boundingBox.bottom / bitmap.height
                )
            )
        }
        
        if (frameCount++ % 10 == 0) {
            Log.d("LiteRtObjectDetector", "Inference Done. Found: ${normalizedDetections.size}. Bitmap: ${bitmap.width}x${bitmap.height}")
            if (normalizedDetections.isNotEmpty()) {
                val top = normalizedDetections.maxBy { it.confidence }
                val pos = when {
                    top.boundingBox.centerX < 0.33f -> "Left"
                    top.boundingBox.centerX > 0.66f -> "Right"
                    else -> "Center"
                }
                Log.d("LiteRtObjectDetector", "Top: ${top.label} at $pos (CX=${top.boundingBox.centerX}) conf=${top.confidence}")
            }
        }
        
        return normalizedDetections
    }

    override fun close() {
        compiledModel?.close()
        scope.cancel()
    }
}
