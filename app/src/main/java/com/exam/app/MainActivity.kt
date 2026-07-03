package com.exam.app

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.exam.app.data.db.entity.Subject
import com.exam.app.data.import.QuestionImporter
import com.exam.app.ui.detail.SubjectDetailScreen
import com.exam.app.ui.detail.SubjectDetailViewModel
import com.exam.app.ui.question.QuestionMode
import com.exam.app.ui.question.QuestionScreen
import com.exam.app.ui.question.QuestionViewModel
import com.exam.app.ui.settings.AiSettingsScreen
import com.exam.app.ui.settings.AiSettingsViewModel
import com.exam.app.ui.subject.SubjectListScreen
import com.exam.app.ui.subject.SubjectViewModel
import com.exam.app.ui.theme.ExamAppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class Screen {
    data object SubjectList : Screen()
    data object AiSettings : Screen()
    data class SubjectDetail(val subjectId: Long) : Screen()
    data class QuestionBank(val subjectId: Long, val mode: QuestionMode = QuestionMode.MEMORIZE, val filter: String = "all") : Screen()
}

private enum class ImportType { EXCEL, WORD }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExamAppTheme { AppContent() }
        }
    }
}

@Composable
private fun AppContent() {
    val subjectVM: SubjectViewModel = viewModel()
    val detailVM: SubjectDetailViewModel = viewModel()
    val questionVM: QuestionViewModel = viewModel()
    val aiSettingsVM: AiSettingsViewModel = viewModel()

    var currentScreen by remember { mutableStateOf<Screen>(Screen.SubjectList) }
    var importingSubjectId by remember { mutableStateOf<Long?>(null) }
    var importingType by remember { mutableStateOf(ImportType.EXCEL) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { uriVal ->
            importingSubjectId?.let { subjectId ->
                val app = subjectVM.getApplication<ExamApp>()
                scope.launch(Dispatchers.IO) {
                    val repo = app.repository
                    val result = when (importingType) {
                        ImportType.EXCEL -> QuestionImporter.importExcel(app, uriVal, subjectId, repo)
                        ImportType.WORD -> QuestionImporter.importWord(app, uriVal, subjectId, repo)
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context,
                            if (result.success > 0) "成功导入 ${result.success} 道题" else "导入失败：${result.error}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    val goHome: () -> Unit = { currentScreen = Screen.SubjectList }

    when (val screen = currentScreen) {
        // ===== 科目列表 =====
        is Screen.SubjectList -> SubjectListScreen(
            viewModel = subjectVM,
            onSettings = { currentScreen = Screen.AiSettings },
            onSubjectClick = { currentScreen = Screen.SubjectDetail(it.id) },
            onImportExcel = { subject ->
                importingSubjectId = subject.id
                importingType = ImportType.EXCEL
                importLauncher.launch("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            },
            onImportWord = { subject ->
                importingSubjectId = subject.id
                importingType = ImportType.WORD
                importLauncher.launch("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
            }
        )

        // ===== AI 设置 =====
        is Screen.AiSettings -> AiSettingsScreen(viewModel = aiSettingsVM, onBack = goHome)

        // ===== 科目详情（仿考试宝主界面）=====
        is Screen.SubjectDetail -> SubjectDetailScreen(
            viewModel = detailVM,
            subjectId = screen.subjectId,
            onBack = goHome,
            onWrongBook = { id -> currentScreen = Screen.QuestionBank(id, QuestionMode.MEMORIZE, "wrong") },
            onFavorites = { id -> currentScreen = Screen.QuestionBank(id, QuestionMode.MEMORIZE, "favorite") },
            onMastered = { id -> currentScreen = Screen.QuestionBank(id, QuestionMode.MEMORIZE, "mastered") },
            onSequentialPractice = { id -> currentScreen = Screen.QuestionBank(id, QuestionMode.MEMORIZE) },
            onRandomPractice = { id -> currentScreen = Screen.QuestionBank(id, QuestionMode.MEMORIZE, "random") },
            onMockExam = { id -> currentScreen = Screen.QuestionBank(id, QuestionMode.EXAM) },
            onTypePractice = { id -> currentScreen = Screen.QuestionBank(id, QuestionMode.MEMORIZE, "type_select") }
        )

        // ===== 答题界面（统一）=====
        is Screen.QuestionBank -> QuestionScreen(
            viewModel = questionVM,
            subjectId = screen.subjectId,
            initialMode = screen.mode,
            filter = screen.filter,
            onBack = { currentScreen = Screen.SubjectDetail(screen.subjectId) }
        )
    }
}
