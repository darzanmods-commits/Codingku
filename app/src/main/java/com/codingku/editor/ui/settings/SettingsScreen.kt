package com.codingku.editor.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codingku.editor.ai.ModelDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val vm: SettingsViewModel = viewModel()

    val themeMode by vm.themeMode.collectAsState()
    val fontSize by vm.fontSize.collectAsState()
    val aiApiKey by vm.aiApiKey.collectAsState()
    val aiBaseUrl by vm.aiBaseUrl.collectAsState()
    val aiModel by vm.aiModel.collectAsState()
    val runEndpoint by vm.runEndpoint.collectAsState()
    val wordWrap by vm.wordWrap.collectAsState()
    val showLineNumbers by vm.showLineNumbers.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { SectionTitle("Appearance") }
            item {
                Text("Theme", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                SingleChoiceRow(
                    options = listOf("system" to "System", "light" to "Light", "dark" to "Dark"),
                    selected = themeMode,
                    onSelect = vm::setThemeMode
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Editor font size: $fontSize sp", modifier = Modifier.weight(1f))
                    Slider(
                        value = fontSize.toFloat(),
                        onValueChange = { vm.setFontSize(it.toInt()) },
                        valueRange = 10f..28f,
                        steps = 17,
                        modifier = Modifier.width(180.dp)
                    )
                }
            }
            item {
                SwitchRow("Word wrap", wordWrap) { vm.setWordWrap(it) }
            }
            item {
                SwitchRow("Show line numbers", showLineNumbers) { vm.setShowLineNumbers(it) }
            }

            item { Divider() }
            item { SectionTitle("AI Coding Assistant") }
            item {
                OutlinedTextField(
                    value = aiApiKey,
                    onValueChange = vm::setAiApiKey,
                    label = { Text("API Key") },
                    placeholder = { Text("Paste your provider API key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = aiBaseUrl,
                    onValueChange = vm::setAiBaseUrl,
                    label = { Text("Base URL") },
                    placeholder = { Text("https://api.example.com/v1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = aiModel,
                    onValueChange = vm::setAiModel,
                    label = { Text("Model") },
                    placeholder = { Text("provider/model-name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(
                    "AI is disabled until you enter an API key, base URL, and model. These values are stored only on this device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item { Divider() }
            item { SectionTitle("Code Runner") }
            item {
                OutlinedTextField(
                    value = runEndpoint,
                    onValueChange = vm::setRunEndpoint,
                    label = { Text("Remote executor endpoint") },
                    placeholder = { Text(ModelDefaults.DEFAULT_RUN_ENDPOINT.takeIf { it.isNotBlank() } ?: "https://your-piston-server") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "HTML / CSS / JavaScript run locally in-app. Other languages are sent to a Piston-compatible API (/execute). Leave blank to disable remote execution.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SwitchRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
private fun SingleChoiceRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) }
            )
        }
    }
}
