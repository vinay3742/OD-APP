package com.vnay.od_app.presentation.ui.screens

import android.Manifest
import android.content.Context
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vnay.od_app.camera.CameraController
import com.vnay.od_app.camera.FrameAnalyzer
import com.vnay.od_app.detection.ObjectDetector
import com.vnay.od_app.presentation.ui.components.DetectionOverlay
import com.vnay.od_app.presentation.viewmodel.CameraViewModel
import org.koin.compose.koinInject

@Composable
fun CameraScreen(
    viewModel: CameraViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val detector: ObjectDetector = koinInject()
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onPermissionResult(isGranted)
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.isCameraPermissionGranted) {
            val analyzer = remember { 
                FrameAnalyzer(detector) { detections ->
                    viewModel.onDetectionsUpdated(detections)
                } 
            }
            
            val controller = remember {
                CameraController(context, lifecycleOwner, analyzer)
            }

            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FIT_CENTER
                        controller.startCamera(this)
                        
                        // Initial rotation
                        val windowManager = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                        @Suppress("DEPRECATION")
                        controller.updateRotation(windowManager.defaultDisplay.rotation)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = { _ ->
                    // Rotation updates can be handled via orientation listener or simpler 
                    // by not doing it every frame.
                }
            )

            DetectionOverlay(detections = uiState.detections)
            
            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = Color.Red,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                )
            }
        } else {
            Text(
                text = "Camera Permission Required",
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
