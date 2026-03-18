package com.infinilens.ui.screens

import android.Manifest
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.infinilens.camera.CameraController
import com.infinilens.ui.components.*
import com.infinilens.ui.viewmodels.CameraViewModel

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(
    onNavigateToGallery: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: CameraViewModel = viewModel()
) {
    val permissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
    )

    LaunchedEffect(Unit) {
        permissionsState.launchMultiplePermissionRequest()
    }

    if (permissionsState.allPermissionsGranted) {
        CameraContent(
            viewModel = viewModel,
            onNavigateToGallery = onNavigateToGallery,
            onNavigateToSettings = onNavigateToSettings
        )
    } else {
        PermissionDeniedContent(onRequestPermission = { permissionsState.launchMultiplePermissionRequest() })
    }
}

@Composable
private fun CameraContent(
    viewModel: CameraViewModel,
    onNavigateToGallery: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

        // ── Camera Preview ──────────────────────────────────────────────
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    viewModel.initCamera(ctx, lifecycleOwner, this)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // ── Top Controls ─────────────────────────────────────────────────
        TopControlBar(
            flashMode = uiState.flashMode,
            onFlashToggle = viewModel::toggleFlash,
            onSettingsClick = onNavigateToSettings,
            modifier = Modifier.align(Alignment.TopCenter).padding(16.dp)
        )

        // ── Mode Selector (Photo / Video / Pro / Night / Macro) ──────────
        ShootingModePicker(
            selectedMode = uiState.shootingMode,
            onModeSelected = viewModel::setShootingMode,
            modifier = Modifier.align(Alignment.Center).padding(top = 200.dp)
        )

        // ── Zoom Slider ──────────────────────────────────────────────────
        ZoomSlider(
            zoomLevel = uiState.zoomLevel,
            onZoomChange = viewModel::setZoom,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
        )

        // ── Bottom Controls ──────────────────────────────────────────────
        BottomControlBar(
            isRecording = uiState.isRecording,
            isPhotoMode = uiState.isPhotoMode,
            onCaptureClick = viewModel::capture,
            onFlipCamera = viewModel::flipCamera,
            onGalleryClick = onNavigateToGallery,
            lastCapturedUri = uiState.lastCapturedUri,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp, start = 16.dp, end = 16.dp)
        )

        // ── AI Indicator ──────────────────────────────────────────────────
        if (uiState.aiSceneLabel.isNotEmpty()) {
            AISceneBadge(
                label = uiState.aiSceneLabel,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 80.dp, start = 16.dp)
            )
        }
    }
}

@Composable
private fun PermissionDeniedContent(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.CameraAlt, contentDescription = null,
            tint = Color.White, modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("Camera permission required", color = Color.White)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRequestPermission) { Text("Grant Permission") }
    }
}
