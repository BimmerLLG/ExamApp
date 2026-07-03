package com.exam.app.ui.wrongbook

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.exam.app.data.db.entity.Subject
import com.exam.app.ui.exam.AiExplainSection
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrongBookScreen(
    viewModel: WrongBookViewModel,
    subject: Subject?,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(subject) { subject?.let { viewModel.load(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${subject?.name ?: ""} 错题本") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        if (state.isEmpty) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CheckCircle, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(16.dp))
                    Text("暂无错题", style = MaterialTheme.typography.titleLarge)
                    Text("继续保持！", style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            val question = state.questions.getOrNull(state.currentIndex)
            if (question == null) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("暂无错题") }
            } else {
                Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Text("第 ${state.currentIndex + 1}/${state.questions.size} 题", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text(question.content, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(16.dp))

                    val options = parseOptions(question.options)
                    options.forEach { option ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) { Text(option, Modifier.padding(16.dp)) }
                    }

                    Spacer(Modifier.height(16.dp))

                    if (state.showAnswer) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("正确答案：${question.answer}", fontWeight = FontWeight.Bold)
                                if (question.explanation.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("解析：${question.explanation}")
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AiExplainSection(question = question)
                    }

                    Spacer(Modifier.weight(1f))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { viewModel.toggleAnswer() }, modifier = Modifier.weight(1f)) {
                            Text(if (state.showAnswer) "隐藏答案" else "显示答案")
                        }
                        Button(onClick = { viewModel.removeFromWrongBook() }, modifier = Modifier.weight(1f)) {
                            Text("已掌握，移除")
                        }
                    }
                }
            }
        }
    }
}

private fun parseOptions(json: String): List<String> {
    return try { Gson().fromJson(json, object : TypeToken<List<String>>() {}.type) } catch (_: Exception) { emptyList() }
}
