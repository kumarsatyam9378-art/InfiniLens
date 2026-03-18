package com.infinilens.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.infinilens.camera.FlashMode
import com.infinilens.camera.ShootingMode

// ── Top Bar ────────────────────────────────────────────────────────────────
@Composable
fun TopControlBar(
    flashMode: FlashMode,
    onFlashToggle: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onFlashToggle) {
            Icon(
                imageVector = when (flashMode) {
                    FlashMode.AUTO -> Icons.Default.FlashAuto
                    FlashMode.ON   -> Icons.Default.FlashOn
                    FlashMode.OFF  -> Icons.Default.FlashOff
                },
                contentDescription = "Flash",
                tint = Color.White
            )
        }
        Text(
            "INFINILENS PRO",
            color = Color(0xFF00BFFF),
            fontSize = 14.sp,
            style = MaterialTheme.typography.labelLarge
        )
        IconButton(onClick = onSettingsClick) {
            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
        }
    }
}

// ── Mode Picker ────────────────────────────────────────────────────────────
@Composable
fun ShootingModePicker(
    selectedMode: ShootingMode,
    onModeSelected: (ShootingMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = listOf(
        ShootingMode.MACRO    to "MACRO",
        ShootingMode.PORTRAIT to "PORTRAIT",
        ShootingMode.PHOTO    to "PHOTO",
        ShootingMode.VIDEO    to "VIDEO",
        ShootingMode.NIGHT    to "NIGHT",
        ShootingMode.PRO      to "PRO"
    )

    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        items(modes) { (mode, label) ->
            val selected = mode == selectedMode
            Text(
                text = label,
                color = if (selected) Color(0xFF00BFFF) else Color.White.copy(alpha = 0.6f),
                fontSize = if (selected) 14.sp else 12.sp,
                modifier = Modifier.clickable { onModeSelected(mode) }
            )
        }
    }
}

// ── Zoom Slider ────────────────────────────────────────────────────────────
@Composable
fun ZoomSlider(
    zoomLevel: Float,
    onZoomChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (zoomLevel < 10f) "%.1fx".format(zoomLevel) else "${zoomLevel.toInt()}x",
            color = Color.White,
            fontSize = 12.sp
        )
        Slider(
            value = zoomLevel,
            onValueChange = onZoomChange,
            valueRange = 1f..100f,
            modifier = Modifier
                .height(200.dp)
                .width(48.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF00BFFF),
                activeTrackColor = Color(0xFF00BFFF)
            )
        )
        Text("1x", color = Color.Gray, fontSize = 10.sp)
    }
}

// ── Bottom Controls ────────────────────────────────────────────────────────
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun BottomControlBar(
    isRecording: Boolean,
    isPhotoMode: Boolean,
    onCaptureClick: () -> Unit,
    onFlipCamera: () -> Unit,
    onGalleryClick: () -> Unit,
    lastCapturedUri: Uri?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Gallery Thumbnail
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.DarkGray)
                .clickable { onGalleryClick() }
        ) {
            if (lastCapturedUri != null) {
                GlideImage(
                    model = lastCapturedUri,
                    contentDescription = "Last photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.Photo, contentDescription = null,
                    tint = Color.White, modifier = Modifier.align(Alignment.Center))
            }
        }

        // Shutter / Record Button
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(if (isRecording) Color.Red else Color.White)
                .clickable { onCaptureClick() },
            contentAlignment = Alignment.Center
        ) {
            if (!isPhotoMode) {
                Icon(
                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                    contentDescription = if (isRecording) "Stop" else "Record",
                    tint = if (isRecording) Color.White else Color.Red,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // Flip Camera
        IconButton(onClick = onFlipCamera, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Default.Cameraswitch, contentDescription = "Flip Camera",
                tint = Color.White, modifier = Modifier.size(36.dp))
        }
    }
}

// ── AI Scene Badge ─────────────────────────────────────────────────────────
@Composable
fun AISceneBadge(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text("✦ $label", color = Color(0xFF00BFFF), fontSize = 12.sp)
    }
}
