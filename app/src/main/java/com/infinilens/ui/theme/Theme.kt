package com.infinilens.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val InfiniDarkColors = darkColorScheme(
    primary         = Color(0xFF00BFFF),   // Electric blue
    onPrimary       = Color.Black,
    secondary       = Color(0xFF1E90FF),
    onSecondary     = Color.White,
    background      = Color.Black,
    onBackground    = Color.White,
    surface         = Color(0xFF121212),
    onSurface       = Color.White,
    error           = Color(0xFFCF6679),
    onError         = Color.Black
)

@Composable
fun InfiniLensTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = InfiniDarkColors,
        content = content
    )
}
