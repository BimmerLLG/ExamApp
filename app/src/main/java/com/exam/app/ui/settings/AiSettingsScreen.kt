package com.exam.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(
    viewModel: AiSettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI 解析设置") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionTitle("基础信息")

            OutlinedTextField(
                value = state.config.baseUrl,
                onValueChange = { viewModel.updateBaseUrl(it) },
                label = { Text("Base URL") },
                placeholder = { Text("https://api.openai.com") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )

            SectionTitle("认证与参数")

            var showKey by remember { mutableStateOf(false) }
            OutlinedTextField(
                value = state.config.apiKey,
                onValueChange = { viewModel.updateApiKey(it) },
                label = { Text("API 密钥") },
                placeholder = { Text("sk-...") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility, "切换可见")
                    }
                }
            )

            SectionTitle("模型选择")

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { viewModel.fetchModels() },
                    enabled = !state.loadingModels && state.config.apiKey.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.loadingModels) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(Icons.Default.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("获取模型列表")
                }
            }

            if (state.modelError.isNotBlank()) {
                Text(state.modelError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            val modelOptions = state.models + "自定义"
            var expanded by remember { mutableStateOf(false) }

            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(
                    readOnly = !state.config.useCustomModel,
                    value = if (state.config.useCustomModel) "自定义" else state.config.model,
                    onValueChange = {},
                    label = { Text("模型") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    modelOptions.forEach { modelName ->
                        DropdownMenuItem(
                            text = { Text(modelName) },
                            onClick = {
                                if (modelName == "自定义") {
                                    viewModel.toggleCustomModel(true)
                                } else {
                                    viewModel.updateModel(modelName)
                                }
                                expanded = false
                            }
                        )
                    }
                }
            }

            if (state.config.useCustomModel) {
                OutlinedTextField(
                    value = state.config.customModelName,
                    onValueChange = { viewModel.updateCustomModelName(it) },
                    label = { Text("自定义模型名称") },
                    placeholder = { Text("例如: gpt-4o") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }

            SectionTitle("思考设置")

            Text("思考长度（max_tokens）: ${state.config.maxTokens}", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = state.config.maxTokens.toFloat(),
                onValueChange = { viewModel.updateMaxTokens(it.roundToInt()) },
                valueRange = 256f..8192f,
                steps = 30
            )

            Text("思考强度（temperature）: ${"%.1f".format(state.config.temperature)}", style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("精确", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("创意", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Slider(
                value = state.config.temperature,
                onValueChange = { viewModel.updateTemperature(it) },
                valueRange = 0.0f..1.0f,
                steps = 19
            )

            Spacer(Modifier.height(8.dp))
            Button(onClick = { viewModel.save() }, modifier = Modifier.fillMaxWidth()) {
                Text("保存设置")
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
}
