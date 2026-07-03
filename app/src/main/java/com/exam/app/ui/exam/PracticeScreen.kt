package com.exam.app.ui.exam

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.exam.app.data.db.entity.Subject
import com.exam.app.ui.theme.CorrectGreen
import com.exam.app.ui.theme.WrongRed
import com.exam.app.ui.exam.AiExplainSection
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    viewModel: PracticeViewModel,
    subject: Subject?,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(subject) { subject?.let { viewModel.load(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(subject?.name ?: "练习") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        if (state.isFinished) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Check, null, Modifier.size(80.dp), tint = CorrectGreen)
                    Text("练习完成！", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("共 ${state.questions.size} 题")
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { subject?.let { viewModel.load(it) } }) { Text("重新练习") }
                }
            }
        } else {
            val question = state.questions.getOrNull(state.currentIndex)
            if (question == null) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("暂无题目") }
            } else {
                Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Text("第 ${state.currentIndex + 1}/${state.questions.size} 题", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text(question.content, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)

                    Spacer(Modifier.height(16.dp))

                    val options = parseOptions(question.options)
                    options.forEach { option ->
                        val isSelected = state.selectedAnswer == extractKey(option)
                        val isCorrectAnswer = state.showResult && extractKey(option) == question.answer
                        val isWrongAnswer = state.showResult && isSelected && extractKey(option) != question.answer

                        val bgColor = when {
                            isCorrectAnswer -> CorrectGreen.copy(alpha = 0.15f)
                            isWrongAnswer -> WrongRed.copy(alpha = 0.15f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val borderColor = when {
                            isCorrectAnswer -> CorrectGreen
                            isWrongAnswer -> WrongRed
                            else -> MaterialTheme.colorScheme.outline
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = bgColor),
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = androidx.compose.ui.graphics.SolidColor(borderColor),
                                width = if (isCorrectAnswer || isWrongAnswer) 2.dp else 0.dp
                            ),
                            onClick = { viewModel.selectAnswer(extractKey(option)) },
                            enabled = !state.showResult
                        ) { Text(option, Modifier.padding(16.dp)) }
                    }

                    Spacer(Modifier.weight(1f))

                    if (state.showResult) {
                        val isCurrentCorrect = state.selectedAnswer == question.answer
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrentCorrect) CorrectGreen.copy(alpha = 0.1f) else WrongRed.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(if (isCurrentCorrect) "✓ 回答正确" else "✗ 回答错误", fontWeight = FontWeight.Bold, color = if (isCurrentCorrect) CorrectGreen else WrongRed)
                                if (!isCurrentCorrect) {
                                    Text("正确答案：${question.answer}", fontWeight = FontWeight.Medium)
                                }
                                if (question.explanation.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("解析：${question.explanation}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AiExplainSection(question = question)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { viewModel.nextQuestion() }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (state.currentIndex + 1 >= state.questions.size) "完成" else "下一题")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.confirmAnswer() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = state.selectedAnswer.isNotBlank()
                        ) { Text("确认答案") }
                    }
                }
            }
        }
    }
}

private fun parseOptions(json: String): List<String> {
    return try { Gson().fromJson(json, object : TypeToken<List<String>>() {}.type) } catch (_: Exception) { emptyList() }
}

private fun extractKey(option: String): String {
    return option.substringBefore(".").substringBefore("、").trim()
}
