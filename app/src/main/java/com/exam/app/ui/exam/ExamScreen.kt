package com.exam.app.ui.exam

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.exam.app.data.db.entity.Subject
import com.exam.app.ui.theme.CorrectGreen
import com.exam.app.ui.theme.WrongRed
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(
    viewModel: ExamViewModel,
    subject: Subject?,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(subject) { subject?.let { viewModel.load(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(subject?.name ?: "考试") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } },
                actions = {
                    val minutes = state.elapsedSeconds / 60
                    val seconds = state.elapsedSeconds % 60
                    Text("%02d:%02d".format(minutes, seconds), style = MaterialTheme.typography.titleMedium)
                }
            )
        }
    ) { padding ->
        if (state.isFinished) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Text("考试结束", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(24.dp))
                    Text("得分", style = MaterialTheme.typography.titleMedium)
                    Text("${state.score}", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("${state.correctCount} / ${state.totalQuestions} 题正确", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = { subject?.let { viewModel.load(it) } }) { Text("重新考试") }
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
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant),
                            onClick = { viewModel.selectAnswer(extractKey(option)) }
                        ) { Text(option, Modifier.padding(16.dp)) }
                    }

                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { viewModel.nextQuestion() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.selectedAnswer.isNotBlank()
                    ) { Text(if (state.currentIndex + 1 >= state.questions.size) "交卷" else "下一题") }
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
