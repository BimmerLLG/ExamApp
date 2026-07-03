package com.exam.app.ui.subject

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.exam.app.data.db.entity.Subject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectListScreen(
    viewModel: SubjectViewModel,
    onSettings: () -> Unit = {},
    onSubjectClick: (Subject) -> Unit = {},
    onImportExcel: (Subject) -> Unit = {},
    onImportWord: (Subject) -> Unit = {}
) {
    val subjects by viewModel.subjects.collectAsState()
    val showDialog by viewModel.showDialog.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("考题通") }, actions = {
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "AI 设置") }
                IconButton(onClick = { viewModel.showNewSubjectDialog() }) { Icon(Icons.Default.Add, "新建科目") }
            })
        }
    ) { padding ->
        if (subjects.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.MenuBook, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Text("还没有科目", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("点击右上角 + 创建第一个科目", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(subjects, key = { it.id }) { subject ->
                    val count by viewModel.getQuestionCount(subject.id).collectAsState()
                    SubjectCard(
                        subject = subject, questionCount = count,
                        onClick = { onSubjectClick(subject) },
                        onImportExcel = { onImportExcel(subject) },
                        onImportWord = { onImportWord(subject) },
                        onDelete = { viewModel.deleteSubject(subject) }
                    )
                }
            }
        }
    }

    if (showDialog) {
        NewSubjectDialog(
            onDismiss = { viewModel.dismissDialog() },
            onSave = { name, desc -> viewModel.saveSubject(name, desc) }
        )
    }
}

@Composable
private fun SubjectCard(
    subject: Subject, questionCount: Int,
    onClick: () -> Unit, onImportExcel: () -> Unit, onImportWord: () -> Unit, onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Folder, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(subject.name, style = MaterialTheme.typography.titleMedium)
                    if (subject.description.isNotEmpty()) {
                        Text(subject.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${questionCount} 道题", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, "更多") }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(text = { Text("导入 Excel") }, onClick = { onImportExcel(); expanded = false }, leadingIcon = { Icon(Icons.Default.GridOn, null) })
                        DropdownMenuItem(text = { Text("导入 Word") }, onClick = { onImportWord(); expanded = false }, leadingIcon = { Icon(Icons.Default.Article, null) })
                        Divider()
                        DropdownMenuItem(text = { Text("删除", color = MaterialTheme.colorScheme.error) }, onClick = { onDelete(); expanded = false }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) })
                    }
                }
            }
        }
    }
}

@Composable
private fun NewSubjectDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建科目") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("科目名称") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("描述（可选）") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(name.trim(), desc.trim()) }, enabled = name.isNotBlank()) { Text("创建") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
