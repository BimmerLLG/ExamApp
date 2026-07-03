package com.exam.app.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exam.app.data.db.entity.Subject
import com.exam.app.ui.theme.CorrectGreen
import com.exam.app.ui.theme.WrongRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    viewModel: SubjectDetailViewModel,
    subjectId: Long,
    onBack: () -> Unit,
    onWrongBook: (Long) -> Unit,
    onFavorites: (Long) -> Unit,
    onMastered: (Long) -> Unit,
    onSequentialPractice: (Long) -> Unit,
    onRandomPractice: (Long) -> Unit,
    onMockExam: (Long) -> Unit,
    onTypePractice: (Long) -> Unit
) {
    val subject by viewModel.subject.collectAsState()
    val wrongCount by viewModel.wrongCount.collectAsState()
    val favoriteCount by viewModel.favoriteCount.collectAsState()
    val masteredCount by viewModel.masteredCount.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()

    LaunchedEffect(subjectId) { viewModel.load(subjectId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(subject?.name ?: "") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
        ) {
            // ===== 题库信息 =====
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Book, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(subject?.name ?: "", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${totalCount}题", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ===== 三功能：我的错题 / 我的收藏 / 我的展题 =====
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard(
                    icon = Icons.Default.ErrorOutline,
                    label = "我的错题",
                    count = wrongCount,
                    color = WrongRed,
                    modifier = Modifier.weight(1f),
                    onClick = { onWrongBook(subjectId) }
                )
                StatCard(
                    icon = Icons.Default.Favorite,
                    label = "我的收藏",
                    count = favoriteCount,
                    color = Color(0xFFFF9800),
                    modifier = Modifier.weight(1f),
                    onClick = { onFavorites(subjectId) }
                )
                StatCard(
                    icon = Icons.Default.AutoAwesome,
                    label = "我的展题",
                    count = masteredCount,
                    color = CorrectGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onMastered(subjectId) }
                )
            }

            Spacer(Modifier.height(16.dp))

            // ===== 四模式：顺序练习 / 随机练习 / 模拟考试 / 题型练习 =====
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PracticeModeCard(
                        icon = Icons.Default.FormatListNumbered,
                        label = "顺序练习",
                        sub = "${totalCount}题",
                        modifier = Modifier.weight(1f),
                        onClick = { onSequentialPractice(subjectId) }
                    )
                    PracticeModeCard(
                        icon = Icons.Default.Shuffle,
                        label = "随机练习",
                        sub = "随机挑战",
                        modifier = Modifier.weight(1f),
                        onClick = { onRandomPractice(subjectId) }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PracticeModeCard(
                        icon = Icons.Default.Timer,
                        label = "模拟考试",
                        sub = "仿真模拟",
                        modifier = Modifier.weight(1f),
                        onClick = { onMockExam(subjectId) }
                    )
                    PracticeModeCard(
                        icon = Icons.Default.Category,
                        label = "题型练习",
                        sub = "按题型分类",
                        modifier = Modifier.weight(1f),
                        onClick = { onTypePractice(subjectId) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector, label: String, count: Int, color: Color,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            Spacer(Modifier.height(2.dp))
            Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun PracticeModeCard(
    icon: ImageVector, label: String, sub: String,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Card(
        modifier = modifier.aspectRatio(1.5f).clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
