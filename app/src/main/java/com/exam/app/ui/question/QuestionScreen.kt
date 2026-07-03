package com.exam.app.ui.question

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.exam.app.data.ai.AiService
import com.exam.app.data.ai.AiSettings
import com.exam.app.data.db.entity.Question
import com.exam.app.data.db.entity.Subject
import com.exam.app.ui.theme.CorrectGreen
import com.exam.app.ui.theme.WrongRed
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionScreen(
    viewModel: QuestionViewModel,
    subjectId: Long,
    initialMode: QuestionMode = QuestionMode.MEMORIZE,
    filter: String = "all",
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(subjectId, filter) {
        viewModel.load(subjectId, initialMode, filter)
    }

    if (state.showTypeSelect) {
        TypeSelectScreen(
            subjectId = subjectId,
            mode = initialMode,
            onSelectType = { type -> viewModel.loadByType(subjectId, type, initialMode) },
            onBack = onBack
        )
        return
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("第 ${state.currentIndex + 1}/${state.totalQuestions} 题") },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } },
                    actions = {
                        if (state.mode == QuestionMode.EXAM && !state.isFinished) {
                            Text(state.elapsedFormatted, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                )
                TabRow(selectedTabIndex = state.mode.ordinal) {
                    Tab(selected = state.mode == QuestionMode.MEMORIZE,
                        onClick = { viewModel.switchMode(QuestionMode.MEMORIZE) },
                        text = { Text("背题") })
                    Tab(selected = state.mode == QuestionMode.EXAM,
                        onClick = { viewModel.switchMode(QuestionMode.EXAM) },
                        text = { Text("考试") })
                }
            }
        },
        bottomBar = {
            if (!state.isFinished && state.questions.isNotEmpty()) {
                Surface(tonalElevation = 3.dp) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.previous() },
                            enabled = state.hasPrevious && (state.mode == QuestionMode.MEMORIZE || state.showResult)
                        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null); Spacer(Modifier.width(4.dp)); Text("上一题") }

                        OutlinedButton(
                            onClick = {
                                if (state.hasNext) viewModel.next()
                                else viewModel.finish()
                            },
                            enabled = state.mode == QuestionMode.MEMORIZE || state.showResult
                        ) { Text(if (state.hasNext) "下一题" else "交卷"); Spacer(Modifier.width(4.dp)); Icon(Icons.AutoMirrored.Filled.ArrowForward, null) }
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (state.isFinished) {
                ExamResultPanel(state)
            } else {
                val question = state.currentQuestion
                if (question == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("暂无题目") }
                } else {
                    QuestionContent(
                        question = question, state = state,
                        onSelectSingle = { viewModel.selectSingle(it) },
                        onToggleMulti = { viewModel.toggleMulti(it) },
                        onTextInput = { viewModel.updateTextInput(it) },
                        onConfirm = { viewModel.confirmAnswer() },
                        onToggleFavorite = { viewModel.toggleFavorite() }
                    )
                }
            }
        }
    }
}

// ==================== 题型选择界面 ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeSelectScreen(
    subjectId: Long, mode: QuestionMode,
    onSelectType: (Int) -> Unit, onBack: () -> Unit
) {
    val types = listOf(
        1 to "单选题", 2 to "多选题", 3 to "判断题",
        4 to "填空题", 5 to "简答题", 6 to "不定项选择题"
    )
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("题型练习") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } })
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            types.forEach { (type, label) ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectType(type) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ==================== 答题内容 ====================

@Composable
private fun QuestionContent(
    question: Question, state: QuestionUiState,
    onSelectSingle: (String) -> Unit,
    onToggleMulti: (String) -> Unit,
    onTextInput: (String) -> Unit,
    onConfirm: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        // Type badge
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Text(typeLabel(question.type), modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            if (state.showResult && state.isCorrect != null) {
                Spacer(Modifier.width(8.dp))
                Text(if (state.isCorrect) "✓ 正确" else "✗ 错误",
                    color = if (state.isCorrect) CorrectGreen else WrongRed,
                    fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(12.dp))

        // Question stem
        Text(question.content, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(16.dp))

        // Options
        when (question.type) {
            1 -> SingleChoiceOptions(question, state, onSelectSingle)
            2 -> MultiChoiceOptions(question, state, onToggleMulti)
            3 -> TrueFalseOptions(question, state, onSelectSingle)
            4 -> FillBlankInput(state, onTextInput)
            5, 6 -> EssayInput(state, onTextInput)
            7 -> SingleChoiceOptions(question, state, onSelectSingle)
            else -> SingleChoiceOptions(question, state, onSelectSingle)
        }

        Spacer(Modifier.height(16.dp))

        // Answer & Explanation (背题 mode or after confirm)
        if (state.showResult) {
            AnswerResultCard(question, state)
            Spacer(Modifier.height(12.dp))
            AiExplainSection(question)
        } else {
            // Confirm button (only in exam mode)
            if (state.mode == QuestionMode.EXAM) {
                Spacer(Modifier.height(12.dp))
                val canConfirm = when (question.type) {
                    1, 3, 6, 7 -> state.selectedAnswer.isNotBlank()
                    2 -> state.multiSelected.isNotEmpty()
                    4, 5 -> state.textInput.isNotBlank()
                    else -> false
                }
                Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth(), enabled = canConfirm) {
                    Text("确认答案")
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

// ==================== 选项渲染 ====================

@Composable
private fun SingleChoiceOptions(question: Question, state: QuestionUiState, onSelect: (String) -> Unit) {
    val options = parseOptions(question.options)
    options.forEach { option ->
        val key = extractKey(option)
        val isSelected = state.selectedAnswer == key
        val isCorrectAns = state.showResult && key == question.answer
        val isWrongAns = state.showResult && isSelected && key != question.answer

        OptionCard(
            text = option, selected = isSelected,
            bgColor = when { isCorrectAns -> CorrectGreen.copy(alpha = 0.15f); isWrongAns -> WrongRed.copy(alpha = 0.15f); else -> MaterialTheme.colorScheme.surfaceVariant },
            borderColor = when { isCorrectAns -> CorrectGreen; isWrongAns -> WrongRed; isSelected && !state.showResult -> MaterialTheme.colorScheme.primary; else -> Color.Transparent },
            onClick = { onSelect(key) }, enabled = !state.showResult
        )
    }
}

@Composable
private fun MultiChoiceOptions(question: Question, state: QuestionUiState, onToggle: (String) -> Unit) {
    val options = parseOptions(question.options)
    Column {
        Text("（多选题，可多选）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        options.forEach { option ->
            val key = extractKey(option)
            val isSelected = state.multiSelected.contains(key)
            val isCorrectAns = state.showResult && key in question.answer.map { it.toString() }
            val isWrongAns = state.showResult && isSelected && !(key in question.answer.map { it.toString() })

            OptionCard(
                text = option, selected = isSelected,
                bgColor = when { isCorrectAns -> CorrectGreen.copy(alpha = 0.15f); isWrongAns -> WrongRed.copy(alpha = 0.15f); else -> MaterialTheme.colorScheme.surfaceVariant },
                borderColor = when { isCorrectAns -> CorrectGreen; isWrongAns -> WrongRed; isSelected && !state.showResult -> MaterialTheme.colorScheme.primary; else -> Color.Transparent },
                onClick = { onToggle(key) }, enabled = !state.showResult
            )
        }
    }
}

@Composable
private fun TrueFalseOptions(question: Question, state: QuestionUiState, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf("正确", "错误").forEach { value ->
            val isSelected = state.selectedAnswer == value
            val isCorrectAns = state.showResult && value == question.answer
            val isWrongAns = state.showResult && isSelected && value != question.answer

            Card(
                modifier = Modifier.weight(1f).height(100.dp)
                    .clickable(enabled = !state.showResult) { onSelect(value) },
                colors = CardDefaults.cardColors(
                    containerColor = when { isCorrectAns -> CorrectGreen.copy(alpha = 0.15f); isWrongAns -> WrongRed.copy(alpha = 0.15f); isSelected -> MaterialTheme.colorScheme.primaryContainer; else -> MaterialTheme.colorScheme.surfaceVariant }
                ),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(
                        when { isCorrectAns -> CorrectGreen; isWrongAns -> WrongRed; isSelected -> MaterialTheme.colorScheme.primary; else -> Color.Transparent }
                    ),
                    width = if (isSelected || isCorrectAns || isWrongAns) 2.dp else 0.dp
                )
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FillBlankInput(state: QuestionUiState, onInput: (String) -> Unit) {
    OutlinedTextField(
        value = state.textInput, onValueChange = onInput,
        label = { Text("请输入答案") },
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.showResult, singleLine = false, minLines = 2
    )
}

@Composable
private fun EssayInput(state: QuestionUiState, onInput: (String) -> Unit) {
    OutlinedTextField(
        value = state.textInput, onValueChange = onInput,
        label = { Text("请输入答案") },
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.showResult, singleLine = false, minLines = 4
    )
}

// ==================== 答案结果卡片 ====================

@Composable
private fun AnswerResultCard(question: Question, state: QuestionUiState) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = when (state.isCorrect) { true -> CorrectGreen.copy(alpha = 0.1f); false -> WrongRed.copy(alpha = 0.1f); null -> MaterialTheme.colorScheme.surfaceVariant }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp)) {
            if (state.mode == QuestionMode.MEMORIZE) {
                Text("正确答案", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Text(question.answer, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
            } else {
                when (state.isCorrect) {
                    true -> Text("✓ 回答正确", fontWeight = FontWeight.Bold, color = CorrectGreen)
                    false -> Text("✗ 回答错误", fontWeight = FontWeight.Bold, color = WrongRed)
                    null -> {}
                }
                if (state.isCorrect == false) {
                    Spacer(Modifier.height(4.dp))
                    Text("正确答案：${question.answer}", fontWeight = FontWeight.Medium)
                }
            }
            if (question.explanation.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("解析：${question.explanation}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// ==================== 考试结果 ====================

@Composable
private fun ExamResultPanel(state: QuestionUiState) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Text("考试结束", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Text("得分", style = MaterialTheme.typography.titleMedium)
            Text("${state.score}", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text("${state.correctCount} / ${state.totalQuestions} 题正确", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            Text("用时: ${state.elapsedFormatted}", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

// ==================== 通用选项卡片 ====================

@Composable
private fun OptionCard(
    text: String, selected: Boolean, bgColor: Color, borderColor: Color,
    onClick: () -> Unit, enabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = if (borderColor != Color.Transparent) CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(borderColor), width = 2.dp
        ) else null,
        onClick = onClick, enabled = enabled
    ) {
        Text(text, Modifier.padding(16.dp))
    }
}

// ==================== AI 解析 ====================

@Composable
private fun AiExplainSection(question: Question) {
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column {
        OutlinedButton(
            onClick = {
                if (result != null) { expanded = !expanded }
                else {
                    loading = true; error = null
                    scope.launch(Dispatchers.IO) {
                        val config = AiSettings.load()
                        val aiResult = AiService.explain(question, config)
                        withContext(Dispatchers.Main) {
                            loading = false
                            aiResult.fold(
                                onSuccess = { result = it; expanded = true },
                                onFailure = { error = it.message ?: "解析失败" }
                            )
                        }
                    }
                }
            },
            enabled = !loading, modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp)); Text("AI 解析中...")
            } else {
                Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (result != null && !expanded) "查看 AI 解析" else "AI 解析")
            }
        }
        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        if (expanded && result != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("AI 解析", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(result ?: "", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

// ==================== 工具函数 ====================

private fun typeLabel(type: Int): String = when (type) {
    1 -> "单选题"; 2 -> "多选题"; 3 -> "判断题"; 4 -> "填空题"
    5 -> "简答题"; 6 -> "不定项选择题"; 7 -> "排序题"; else -> "题目"
}

private fun parseOptions(json: String): List<String> {
    return try { Gson().fromJson(json, object : TypeToken<List<String>>() {}.type) } catch (_: Exception) { emptyList() }
}

private fun extractKey(option: String): String {
    return option.substringBefore(".").substringBefore("、").trim()
}
