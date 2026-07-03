package com.exam.app.ui.exam

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.exam.app.data.ai.AiService
import com.exam.app.data.ai.AiSettings
import com.exam.app.data.db.entity.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AiExplainSection(question: Question) {
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column {
        OutlinedButton(
            onClick = {
                if (result != null) {
                    expanded = !expanded
                } else {
                    loading = true
                    error = null
                    scope.launch(Dispatchers.IO) {
                        val config = AiSettings.load()
                        val aiResult = AiService.explain(question, config)
                        withContext(Dispatchers.Main) {
                            loading = false
                            aiResult.fold(
                                onSuccess = { text ->
                                    result = text
                                    expanded = true
                                },
                                onFailure = { e ->
                                    error = e.message ?: "解析失败"
                                }
                            )
                        }
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("AI 解析中...")
            } else {
                Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (result != null && !expanded) "查看 AI 解析" else "AI 解析")
            }
        }

        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        }

        AnimatedVisibility(visible = expanded && result != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("AI 解析", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(result ?: "", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
