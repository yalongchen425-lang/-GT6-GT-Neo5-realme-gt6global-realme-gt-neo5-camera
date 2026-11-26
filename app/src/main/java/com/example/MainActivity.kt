package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.data.configureAppCheck
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.GalleryScreen
import com.example.viewmodel.CameraViewModel

class MainActivity : ComponentActivity() {

    private val cameraViewModel: CameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MANDATORY: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var currentScreen by remember { mutableStateOf("camera") }

                    if (currentScreen == "camera") {
                        CameraScreen(
                            viewModel = cameraViewModel,
                            onNavigateToGallery = { currentScreen = "gallery" }
                        )
                    } else {
                        GalleryScreen(
                            viewModel = cameraViewModel,
                            onBack = { currentScreen = "camera" }
                        )
                    }
                }
            }
        }
    }
}
