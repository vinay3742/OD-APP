package com.vnay.od_app.detection.preprocessing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import com.vnay.od_app.detection.ModelConfig

class ImagePreprocessor(private val config: ModelConfig) {
    
    private val pixels = IntArray(config.inputWidth * config.inputHeight)
    private val floatArray = FloatArray(config.inputWidth * config.inputHeight * 3)
    
    private val matrix = Matrix()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var letterboxBitmap: Bitmap? = null
    private var canvas: Canvas? = null

    /**
     * Preprocesses the bitmap by letterboxing it to the model input size.
     * Note: The input bitmap from CameraX (via toBitmap()) is already rotated upright.
     */
    fun preprocess(bitmap: Bitmap): PreprocessingResult {
        val target = getLetterboxBitmapContainer()
        val cvs = getCanvas(target)
        
        cvs.drawColor(Color.BLACK)
        
        val srcWidth = bitmap.width
        val srcHeight = bitmap.height
        
        val ratio = minOf(config.inputWidth.toFloat() / srcWidth, config.inputHeight.toFloat() / srcHeight)
        val nw = (srcWidth * ratio).toInt()
        val nh = (srcHeight * ratio).toInt()
        
        val paddingLeft = (config.inputWidth - nw) / 2f
        val paddingTop = (config.inputHeight - nh) / 2f
        
        matrix.reset()
        matrix.postScale(ratio, ratio)
        matrix.postTranslate(paddingLeft, paddingTop)
        
        cvs.drawBitmap(bitmap, matrix, paint)
        
        target.getPixels(pixels, 0, config.inputWidth, 0, 0, config.inputWidth, config.inputHeight)
        
        // NCHW format: [1, 3, 640, 640] -> [R...R, G...G, B...B]
        val area = config.inputWidth * config.inputHeight
        for (i in pixels.indices) {
            val pixel = pixels[i]
            val r = ((pixel shr 16) and 0xFF) / 255.0f
            val g = ((pixel shr 8) and 0xFF) / 255.0f
            val b = (pixel and 0xFF) / 255.0f
            
            floatArray[i] = r
            floatArray[i + area] = g
            floatArray[i + 2 * area] = b
        }
        
        return PreprocessingResult(
            tensorData = floatArray,
            ratio = ratio,
            paddingLeft = paddingLeft,
            paddingTop = paddingTop
        )
    }

    private fun getLetterboxBitmapContainer(): Bitmap {
        var b = letterboxBitmap
        if (b == null || b.width != config.inputWidth || b.height != config.inputHeight) {
            b = Bitmap.createBitmap(config.inputWidth, config.inputHeight, Bitmap.Config.ARGB_8888)
            letterboxBitmap = b
            canvas = null
        }
        return b
    }

    private fun getCanvas(bitmap: Bitmap): Canvas {
        var c = canvas
        if (c == null) {
            c = Canvas(bitmap)
            canvas = c
        }
        return c
    }
}
