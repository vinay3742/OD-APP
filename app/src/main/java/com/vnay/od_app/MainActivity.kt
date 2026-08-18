package com.vnay.od_app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vnay.od_app.presentation.ui.screens.CameraScreen
import com.vnay.od_app.presentation.ui.screens.SettingsScreen
import com.vnay.od_app.presentation.viewmodel.CameraViewModel
import com.vnay.od_app.presentation.viewmodel.SettingsViewModel
import com.vnay.od_app.ui.theme.ODAPPTheme
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ODAPPTheme {
                val navController = rememberNavController()
                
                NavHost(navController = navController, startDestination = "camera") {
                    composable("camera") {
                        val viewModel: CameraViewModel = koinViewModel()
                        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                            Box(modifier = Modifier.padding(innerPadding)) {
                                CameraScreen(viewModel = viewModel)
                                
                                IconButton(
                                    onClick = { navController.navigate("settings") },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(16.dp)
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                                }
                            }
                        }
                    }
                    composable("settings") {
                        val viewModel: SettingsViewModel = koinViewModel()
                        SettingsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
