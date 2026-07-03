package com.exam.app.ui.exam

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.exam.app.ExamApp
import com.exam.app.data.db.entity.ExamRecord
import com.exam.app.data.db.entity.Question
import com.exam.app.data.db.entity.Subject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ExamUiState(
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswer: String = "",
    val showResult: Boolean = false,
    val isFinished: Boolean = false,
    val score: Int = 0,
    val totalQuestions: Int = 0,
    val correctCount: Int = 0,
    val elapsedSeconds: Int = 0,
    val sessionId: String = ""
)

class ExamViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as ExamApp).repository
    val totalMinutes: Int get() = 30

    private val _uiState = MutableStateFlow(ExamUiState())
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    private var timerJob: kotlinx.coroutines.Job? = null

    fun load(subject: Subject) {
        viewModelScope.launch {
            val questions = repo.getQuestionsSync(subject.id).shuffled()
            val sessionId = repo.generateSessionId()
            _uiState.value = ExamUiState(
                questions = questions,
                totalQuestions = questions.size,
                sessionId = sessionId
            )
            startTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                _uiState.value = _uiState.value.copy(elapsedSeconds = _uiState.value.elapsedSeconds + 1)
                if (_uiState.value.isFinished) break
            }
        }
    }

    fun selectAnswer(answer: String) {
        if (_uiState.value.showResult) return
        _uiState.value = _uiState.value.copy(selectedAnswer = answer)
    }

    fun nextQuestion() {
        val state = _uiState.value
        val question = state.questions.getOrNull(state.currentIndex) ?: return

        val isCorrect = state.selectedAnswer == question.answer
        val newCorrect = state.correctCount + if (isCorrect) 1 else 0

        viewModelScope.launch {
            repo.saveRecord(ExamRecord(
                questionId = question.id, subjectId = question.subjectId,
                userAnswer = state.selectedAnswer, isCorrect = isCorrect,
                mode = "exam", examSessionId = state.sessionId
            ))
        }

        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.questions.size) {
            timerJob?.cancel()
            _uiState.value = state.copy(
                isFinished = true, showResult = false,
                correctCount = newCorrect,
                score = newCorrect * 100 / state.totalQuestions
            )
        } else {
            _uiState.value = state.copy(
                currentIndex = nextIndex, selectedAnswer = "", showResult = false,
                correctCount = newCorrect
            )
        }
    }

    override fun onCleared() { timerJob?.cancel(); super.onCleared() }
}
