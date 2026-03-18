package com.infinilens.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinilens.ui.viewmodels.CameraViewModel

/**
 * ProControlsOverlay — shown when ShootingMode.PRO is active.
 * Provides sliders for ISO, Shutter Speed, White Balance, and EV Compensation.
 */
@Composable
fun ProControlsOverlay(
    viewModel: CameraViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // ── ISO ──────────────────────────────────────────────────────────
        ProSlider(
            label = "ISO",
            value = uiState.iso.toFloat(),
            displayText = "${uiState.iso}",
            valueRange = 50f..6400f,
            steps = 0,
            onValueChange = { viewModel.setISO(it.toInt()) }
        )

        // ── Shutter Speed ─────────────────────────────────────────────────
        val shutterLabel = formatShutterSpeed(uiState.shutterSpeedMs)
        ProSlider(
            label = "SS",
            value = uiState.shutterSpeedMs.toFloat(),
            displayText = shutterLabel,
            valueRange = 0.1f..30000f,   // 1/10000s to 30s in ms
            steps = 0,
            onValueChange = { viewModel.setShutterSpeed(it.toLong()) }
        )

        // ── White Balance ─────────────────────────────────────────────────
        ProSlider(
            label = "WB",
            value = uiState.whiteBalance.toFloat(),
            displayText = "${uiState.whiteBalance}K",
            valueRange = 2000f..10000f,
            steps = 0,
            onValueChange = { viewModel.setWhiteBalance(it.toInt()) }
        )

        // ── EV Compensation ───────────────────────────────────────────────
        ProSlider(
            label = "EV",
            value = uiState.evCompensation,
            displayText = if (uiState.evCompensation >= 0) "+%.1f".format(uiState.evCompensation)
                          else "%.1f".format(uiState.evCompensation),
            valueRange = -3f..3f,
            steps = 11,
            onValueChange = { viewModel.setEVCompensation(it) }
        )
    }
}

@Composable
private fun ProSlider(
    label: String,
    value: Float,
    displayText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, color = Color(0xFF00BFFF), fontSize = 11.sp,
            modifier = Modifier.width(28.dp))

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.weight(1f).height(32.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF00BFFF),
                activeTrackColor = Color(0xFF00BFFF),
                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
            )
        )

        Text(displayText, color = Color.White, fontSize = 11.sp,
            modifier = Modifier.width(52.dp))
    }
}

private fun formatShutterSpeed(ms: Long): String = when {
    ms < 1    -> "1/${(1000f / ms).toInt()}"
    ms < 1000 -> "${ms}ms"
    else      -> "%.1fs".format(ms / 1000f)
}
