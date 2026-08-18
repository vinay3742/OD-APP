package com.vnay.od_app.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.vnay.od_app.detection.Detection

@Composable
fun DetectionOverlay(
    detections: List<Detection>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        detections.forEach { detection ->
            val box = detection.boundingBox
            
            // Detections are now strictly normalized [0, 1] relative to source image
            // Since PreviewView is FIT_CENTER, we might have extra space on Canvas.
            // However, the ImageProxy size matched PreviewView ratio usually.
            // For now, assume Canvas is exactly the target area.
            
            val left = box.left * size.width
            val top = box.top * size.height
            val right = box.right * size.width
            val bottom = box.bottom * size.height
            
            drawRect(
                color = Color.Green,
                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                style = Stroke(width = 2.dp.toPx())
            )
            
            drawContext.canvas.nativeCanvas.drawText(
                "${detection.label} ${(detection.confidence * 100).toInt()}%",
                left,
                top - 10,
                android.graphics.Paint().apply {
                    color = android.graphics.Color.GREEN
                    textSize = 48f
                    isFakeBoldText = true
                    setShadowLayer(5f, 0f, 0f, android.graphics.Color.BLACK)
                }
            )
        }
    }
}
