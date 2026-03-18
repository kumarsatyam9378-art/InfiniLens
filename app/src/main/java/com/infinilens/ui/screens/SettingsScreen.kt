package com.infinilens.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var saveRaw by remember { mutableStateOf(false) }
    var gridOverlay by remember { mutableStateOf(true) }
    var levelIndicator by remember { mutableStateOf(true) }
    var aiEnhancement by remember { mutableStateOf(true) }
    var nightModeAuto by remember { mutableStateOf(true) }
    var videoResolution by remember { mutableStateOf("4K") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = Color.Black
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsSection(title = "Photo") {
                SettingToggle("Save RAW (DNG)", saveRaw) { saveRaw = it }
                SettingToggle("AI Enhancement", aiEnhancement) { aiEnhancement = it }
            }

            SettingsSection(title = "Video") {
                SettingDropdown(
                    label = "Resolution",
                    selected = videoResolution,
                    options = listOf("1080p", "4K", "8K"),
                    onSelect = { videoResolution = it }
                )
            }

            SettingsSection(title = "Viewfinder") {
                SettingToggle("Grid Overlay", gridOverlay) { gridOverlay = it }
                SettingToggle("Level Indicator", levelIndicator) { levelIndicator = it }
            }

            SettingsSection(title = "AI") {
                SettingToggle("Night Mode (Auto)", nightModeAuto) { nightModeAuto = it }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = Color(0xFF00BFFF),
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))) {
        Column(modifier = Modifier.padding(8.dp)) { content() }
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White)
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun SettingDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White)
        Box {
            TextButton(onClick = { expanded = true }) { Text(selected) }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = { onSelect(option); expanded = false }
                    )
                }
            }
        }
    }
}
